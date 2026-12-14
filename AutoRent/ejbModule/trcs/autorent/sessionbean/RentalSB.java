package trcs.autorent.sessionbean;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import jakarta.ejb.EJB;
import jakarta.ejb.Remote;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import trcs.autorent.util.Utils;
import jakarta.persistence.TypedQuery;
import trcs.autorent.enums.RentalStatus;
import trcs.autorent.enums.VehicleStatus;
import trcs.autorent.exception.BusinessException;
import trcs.autorent.exception.BusinessException.Type;
import trcs.autorent.event.RentalOverdueMessage;
import trcs.autorent.messaging.AvailabilityNotifier;
import trcs.autorent.model.Accessory;
import trcs.autorent.model.Agency;
import trcs.autorent.model.Rental;
import trcs.autorent.model.User;
import trcs.autorent.model.Vehicle;

/**
 * Implementação do Session Bean Stateless para a gestão de locações.
 */
@Stateless
@Remote(IRental.class)
public class RentalSB implements IRental {

	/** Consulta base que carrega a locação com cliente, veículo (e sua agência) e agências. */
	private static final String FETCH_ALL =
			"SELECT r FROM Rental r JOIN FETCH r.client JOIN FETCH r.vehicle JOIN FETCH r.vehicle.agency "
			+ "JOIN FETCH r.pickupAgency JOIN FETCH r.returnAgency";

	@PersistenceContext(unitName = Utils.DATABASE_NAME)
	private EntityManager em;

	/** Gera as notificações de disponibilidade (mensageria) quando um veículo é devolvido. */
	@EJB
	private AvailabilityNotifier availabilityNotifier;

	/** Evento de atraso: publicado na fila pelo NotificationPublisher após o commit. */
	@Inject
	private Event<RentalOverdueMessage> overdueEvent;

	/**
	 * Registra uma nova locação e reserva o veículo (RESERVED). A locação recebida
	 * precisa apenas dos IDs do cliente, do veículo e das agências, além das datas e,
	 * opcionalmente, dos acessórios. O valor total é calculado considerando as diárias d
	 * o veículo mais o valor dos acessórios escolhidos.
	 *
	 * <p>Regras: cliente, veículo e agências devem existir; o período deve ser válido;
	 * o veículo deve estar AVAILABLE, pertencer à agência de retirada e não possuir outra
	 * locação ativa.</p>
	 *
	 * @throws BusinessException VALIDATION, NOT_FOUND ou CONFLICT
	 */
	@Override
	public Rental create(Rental rental) throws BusinessException {
		if (rental == null) throw new BusinessException("Informe os dados da locação");

		Long clientId = (rental.getClient() != null) ? rental.getClient().getId() : null;
		Long vehicleId = (rental.getVehicle() != null) ? rental.getVehicle().getId() : null;
		Long pickupAgencyId = (rental.getPickupAgency() != null) ? rental.getPickupAgency().getId() : null;
		Long returnAgencyId = (rental.getReturnAgency() != null) ? rental.getReturnAgency().getId() : null;

		if (clientId == null) throw new BusinessException("Informe o cliente da locação");
		if (vehicleId == null) throw new BusinessException("Informe o veículo da locação");
		if (pickupAgencyId == null) throw new BusinessException("Informe a agência de retirada");
		if (returnAgencyId == null) throw new BusinessException("Informe a agência de devolução");

		// Garante que o período informado respeita as regras de negócio.
		String periodError = Rental.validatePeriod(rental.getPickupDate(), rental.getDueDate());
		if (periodError != null) throw new BusinessException(periodError);

		User client = em.find(User.class, clientId);
		if (client == null) throw new BusinessException(Type.NOT_FOUND, "Cliente " + clientId + " não encontrado");

		Agency pickupAgency = em.find(Agency.class, pickupAgencyId);
		if (pickupAgency == null) throw new BusinessException(Type.NOT_FOUND, "Agência de retirada " + pickupAgencyId + " não encontrada");

		Agency returnAgency = em.find(Agency.class, returnAgencyId);
		if (returnAgency == null) throw new BusinessException(Type.NOT_FOUND, "Agência de devolução " + returnAgencyId + " não encontrada");

		// Bloqueia o veículo para evitar que duas requisições simultâneas o reservem.
		Vehicle vehicle = em.find(Vehicle.class, vehicleId, LockModeType.PESSIMISTIC_WRITE);
		if (vehicle == null) throw new BusinessException(Type.NOT_FOUND, "Veículo " + vehicleId + " não encontrado");

		if (!vehicle.getAgency().getId().equals(pickupAgencyId))
			throw new BusinessException("O veículo " + vehicle.getPlate() + " não pertence à agência de retirada informada");

		// Um veículo alugado/reservado/em manutenção não pode ser disponibilizado para outra locação.
		if (vehicle.getStatus() != VehicleStatus.AVAILABLE)
			throw new BusinessException(Type.CONFLICT, "O veículo " + vehicle.getPlate() + " não está disponível (status: " + vehicle.getStatus().getStatus() + ")");

		// Um veículo não pode estar associado a duas locações ativas simultâneas.
		if (hasActiveRental(vehicleId))
			throw new BusinessException(Type.CONFLICT, "O veículo " + vehicle.getPlate() + " já está associado a outra locação ativa");

		Rental newRental = new Rental(client, vehicle, pickupAgency, returnAgency, rental.getPickupDate(), rental.getDueDate());

		// Acessórios opcionais: carrega os registros reais e soma seus valores ao total.
		if (rental.getAccessoriesList() != null && !rental.getAccessoriesList().isEmpty()) {
			List<Accessory> accessories = new ArrayList<>();
			double extraValue = 0.0;

			for (Accessory item : rental.getAccessoriesList()) {
				if (item == null || item.getId() == null) continue;

				Accessory accessory = em.find(Accessory.class, item.getId());
				if (accessory == null) throw new BusinessException(Type.NOT_FOUND, "Acessório " + item.getId() + " não encontrado");

				accessories.add(accessory);
				if (accessory.getDailyRate() != null) extraValue += accessory.getDailyRate();
			}

			newRental.setAccessoriesList(accessories);
			newRental.setTotalValue(newRental.getTotalValue() + extraValue);
		}

		vehicle.setStatus(VehicleStatus.RESERVED);

		em.persist(newRental);
		em.flush(); // Força o envio imediato para o banco de dados
		return detachForTransfer(newRental);
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public Rental update(Rental rental) throws BusinessException {
		if (rental == null) throw new BusinessException("Informe os dados da locação");

		Rental merged = em.merge(rental);
		em.flush();
		return detachForTransfer(merged);
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public boolean remove(Long id) {
		Rental rental = em.find(Rental.class, id);
		if (rental == null) return false;
		em.remove(rental);
		return true;
	}

	/**
	 * Busca a locação pelo ID já com cliente, veículo e agências carregados.
	 *
	 * @return A locação encontrada ou null se não existir
	 */
	@Override
	public Rental findById(Long id) {
		if (id == null) return null;

		List<Rental> result = em.createQuery(FETCH_ALL + " WHERE r.id = :id", Rental.class)
				.setParameter("id", id)
				.getResultList();

		return result.isEmpty() ? null : detachForTransfer(result.get(0));
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public List<Rental> listAll() {
		TypedQuery<Rental> query = em.createQuery(FETCH_ALL, Rental.class);
		return detachForTransfer(query.getResultList());
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public List<Rental> getByStatus(RentalStatus status) {
		TypedQuery<Rental> query = em.createQuery("SELECT r FROM Rental r WHERE r.status = :status", Rental.class);
		query.setParameter("status", status);
		return query.getResultList();
	}

	/**
	 * Lista locações ativas/em andamento.
	 *
	 * @return Lista de locações ativas ou reservadas
	 */
	@Override
	public List<Rental> getActiveRentals() {
        TypedQuery<Rental> query = em.createQuery(FETCH_ALL + " WHERE r.status = :status1 OR r.status = :status2", Rental.class);
        query.setParameter("status1", RentalStatus.RESERVED);
        query.setParameter("status2", RentalStatus.ACTIVE);

        List<Rental> rentalsList = query.getResultList();
        if (rentalsList == null) return new ArrayList<>();

        return detachForTransfer(rentalsList);
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public List<Rental> getRentalsByUser(Long userId) throws BusinessException {
		if (userId == null) throw new BusinessException("Informe o ID do cliente");
		if (em.find(User.class, userId) == null) throw new BusinessException(Type.NOT_FOUND, "Cliente " + userId + " não encontrado");
		
		TypedQuery<Rental> query = em.createQuery(FETCH_ALL + " WHERE r.client.id = :userId ORDER BY r.id", Rental.class);
		query.setParameter("userId", userId);
		return detachForTransfer(query.getResultList());
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public List<Rental> getActiveRentalsByUser(Long userId) throws BusinessException {
		if (userId == null) throw new BusinessException("Informe o ID do cliente");
		if (em.find(User.class, userId) == null) throw new BusinessException(Type.NOT_FOUND, "Cliente " + userId + " não encontrado");

		TypedQuery<Rental> query = em.createQuery(FETCH_ALL + " WHERE r.client.id = :userId AND r.status = :status ORDER BY r.id", Rental.class);
		query.setParameter("userId", userId);
		query.setParameter("status", RentalStatus.ACTIVE);
		return detachForTransfer(query.getResultList());
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public List<Rental> getRentalsByPickupCity(String city) {
		TypedQuery<Rental> query = em.createQuery("SELECT r FROM Rental r JOIN FETCH r.pickupAgency JOIN FETCH r.client JOIN FETCH r.vehicle WHERE r.pickupAgency.city = :city", Rental.class);
		query.setParameter("city", city);
		return query.getResultList();
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public Rental registerPickup(Long rentalId) throws BusinessException {
		Rental rental = findLocked(rentalId);

		// Uma locação não pode ser retirada mais de uma vez.
		switch (rental.getStatus()) {
			case RESERVED: break;
			case ACTIVE:    throw new BusinessException(Type.CONFLICT, "A retirada desta locação já foi registrada");
			case COMPLETED: throw new BusinessException(Type.CONFLICT, "Esta locação já foi finalizada");
			default:        throw new BusinessException(Type.CONFLICT, "Esta locação está cancelada");
		}

		Vehicle vehicle = rental.getVehicle();
		if (vehicle.getStatus() == VehicleStatus.RENTED || vehicle.getStatus() == VehicleStatus.MAINTENANCE)
			throw new BusinessException(Type.CONFLICT, "O veículo " + vehicle.getPlate() + " não pode ser retirado (status: "
					+ vehicle.getStatus().getStatus() + ")");

		rental.setStatus(RentalStatus.ACTIVE);
		rental.setActualPickupDate(LocalDate.now());
		vehicle.setStatus(VehicleStatus.RENTED); // Confirma a saída física do veículo.

		em.flush();
		return detachForTransfer(rental);
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public Rental registerReturn(Long rentalId, Long returnAgencyId) throws BusinessException {
		Rental rental = findLocked(rentalId);

		// Só locações em andamento podem ser devolvidas, e apenas uma vez.
		switch (rental.getStatus()) {
			case ACTIVE: break;
			case RESERVED: throw new BusinessException(Type.CONFLICT, "O veículo desta locação ainda não foi retirado");
			case COMPLETED: throw new BusinessException(Type.CONFLICT, "A devolução desta locação já foi registrada");
			default: throw new BusinessException(Type.CONFLICT, "Esta locação está cancelada");
		}

		Agency returnAgency = rental.getReturnAgency();
		if (returnAgencyId != null) {
			returnAgency = em.find(Agency.class, returnAgencyId);
			if (returnAgency == null) throw new BusinessException(Type.NOT_FOUND, "Agência de devolução " + returnAgencyId + " não encontrada");
		}

		rental.setStatus(RentalStatus.COMPLETED);
		rental.setReturnDate(LocalDate.now());
		rental.setReturnAgency(returnAgency); // Registra onde a devolução realmente ocorreu.

		// Libera o veículo e o transfere para a agência onde foi devolvido.
		Vehicle vehicle = rental.getVehicle();
		vehicle.setStatus(VehicleStatus.AVAILABLE);
		vehicle.setAgency(returnAgency);

		em.flush();

		// Avisa interessados se este for o único disponível da categoria na agência.
		availabilityNotifier.vehicleBecameAvailable(vehicle);
		return detachForTransfer(rental);
	}

	/**
	 * {@inheritDoc}
	 *
	 * <p>As locações encontradas são bloqueadas (PESSIMISTIC_WRITE) e marcadas com {@code overdueNotifiedAt}, 
	 * de modo que execuções simultâneas (agendamento + chamada manual) não publiquem a mesma ocorrência duas vezes. 
	 * As mensagens só seguem para a fila após o commit.</p>
	 */
	@Override
	public int checkOverdueRentals() {
		LocalDate today = LocalDate.now();
		List<Rental> overdue = em.createQuery("SELECT r FROM Rental r JOIN FETCH r.client JOIN FETCH r.vehicle "
				+ "WHERE r.status = :status AND r.dueDate < :today AND r.returnDate IS NULL AND r.overdueNotifiedAt IS NULL "
				+ "ORDER BY r.id", Rental.class)
				.setParameter("status", RentalStatus.ACTIVE)
				.setParameter("today", today)
				.setLockMode(LockModeType.PESSIMISTIC_WRITE)
				.getResultList();

		LocalDateTime now = LocalDateTime.now();
		for (Rental rental : overdue) {
			rental.setOverdueNotifiedAt(today);

			User client = rental.getClient();
			Vehicle vehicle = rental.getVehicle();
			overdueEvent.fire(new RentalOverdueMessage(RentalOverdueMessage.TYPE, client.getId(), rental.getId(),
					vehicle.getId(), vehicle.getPlate(), rental.getDueDate(), ChronoUnit.DAYS.between(rental.getDueDate(), today),
					client.getName(), client.getEmail(), now));
		}
		
		em.flush();
		return overdue.size();
	}
	
	/**
	 * Busca a locação para evitar que uma retirada/devolução sejam
	 * registradas duas vezes por requisições simultâneas.
	 */
	private Rental findLocked(Long rentalId) throws BusinessException {
		if (rentalId == null) throw new BusinessException("Informe o ID da locação");

		Rental rental = em.find(Rental.class, rentalId, LockModeType.PESSIMISTIC_WRITE);
		if (rental == null) throw new BusinessException(Type.NOT_FOUND, "Locação " + rentalId + " não encontrada");

		return rental;
	}

	/**
	 * Verifica se o veículo possui alguma locação ativa (reservada ou em andamento).
	 */
	private boolean hasActiveRental(Long vehicleId) {
		Long count = em.createQuery("SELECT COUNT(r) FROM Rental r WHERE r.vehicle.id = :id AND r.status IN (:s1, :s2)", Long.class)
				.setParameter("id", vehicleId)
				.setParameter("s1", RentalStatus.RESERVED)
				.setParameter("s2", RentalStatus.ACTIVE)
				.getSingleResult();
		return count > 0;
	}

	/**
	 * Desanexa as entidades do contexto de persistência antes de limpar as coleções,
	 * para que ela possa ser enviada ao cliente remoto sem coleções do Hibernate.
	 */
	private Rental detachForTransfer(Rental rental) {
		if (rental == null) return null;

		User client = rental.getClient();
		Vehicle vehicle = rental.getVehicle();
		Agency vehicleAgency = (vehicle != null) ? vehicle.getAgency() : null;
		Agency pickupAgency = rental.getPickupAgency();
		Agency returnAgency = rental.getReturnAgency();

		// Inicializa eventuais proxies enquanto ainda estão gerenciados.
		if (client != null) client.getName();
		if (vehicle != null) vehicle.getPlate();
		if (vehicleAgency != null) vehicleAgency.getName();
		if (pickupAgency != null) pickupAgency.getName();
		if (returnAgency != null) returnAgency.getName();

		em.detach(rental);
		if (client != null) em.detach(client);
		if (vehicle != null) em.detach(vehicle);
		if (vehicleAgency != null) em.detach(vehicleAgency);
		if (pickupAgency != null) em.detach(pickupAgency);
		if (returnAgency != null) em.detach(returnAgency);

		rental.setAccessoriesList(null);
		if (client != null) client.setRentalsList(null);
		if (vehicle != null) vehicle.setAccessoriesList(null);
		if (vehicleAgency != null) vehicleAgency.setVehiclesList(null);
		if (pickupAgency != null) pickupAgency.setVehiclesList(null);
		if (returnAgency != null) returnAgency.setVehiclesList(null);

		return rental;
	}

	/**
	 * Aplica {@link #detachForTransfer(Rental)} a todas as locações da lista.
	 */
	private List<Rental> detachForTransfer(List<Rental> rentals) {
		if (rentals != null)
			for (Rental rental : rentals)
				detachForTransfer(rental);
		return rentals;
	}
}
