package trcs.autorent.sessionbean;

import java.time.Year;
import java.util.ArrayList;
import java.util.List;

import jakarta.ejb.EJB;
import jakarta.ejb.Remote;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import trcs.autorent.util.Utils;
import jakarta.persistence.TypedQuery;
import trcs.autorent.enums.RentalStatus;
import trcs.autorent.enums.VehicleCategory;
import trcs.autorent.enums.VehicleStatus;
import trcs.autorent.exception.BusinessException;
import trcs.autorent.exception.BusinessException.Type;
import trcs.autorent.messaging.AvailabilityNotifier;
import trcs.autorent.model.Agency;
import trcs.autorent.model.Vehicle;

/**
 * Implementação do Session Bean Stateless para a gestão de veículos da frota.
 */
@Stateless
@Remote(IVehicle.class)
public class VehicleSB implements IVehicle {

	/** Ano mínimo aceito para fabricação de um veículo. */
	private static final long MIN_YEAR = 1950;

	@PersistenceContext(unitName = Utils.DATABASE_NAME)
	private EntityManager em;

	/** Gera as notificações de disponibilidade (mensageria) quando um veículo fica disponível. */
	@EJB
	private AvailabilityNotifier availabilityNotifier;

	/**
	 * Cadastra um novo veículo. Valida os campos, a unicidade da placa e a existência da agência 
	 * (informada em {@code vehicle.getAgency().getId()}). O veículo é criado com status AVAILABLE.
	 *
	 * @throws BusinessException VALIDATION (dados inválidos), NOT_FOUND (agência) ou CONFLICT (placa repetida)
	 */
	@Override
	public Vehicle create(Vehicle vehicle) throws BusinessException {
		if (vehicle == null) throw new BusinessException("Informe os dados do veículo");

		validateFields(vehicle);
		Agency agency = findAgency(vehicle.getAgency());

		if (findManagedByPlate(vehicle.getPlate()) != null)
			throw new BusinessException(Type.CONFLICT, String.format("Já existe um veículo cadastrado com a placa %s", vehicle.getPlate()));

		Vehicle newVehicle = new Vehicle(vehicle.getPlate(), vehicle.getBrand(), vehicle.getModel(), vehicle.getYear(), vehicle.getCategory(), vehicle.getDailyRate(), agency, null);
		newVehicle.setStatus(VehicleStatus.AVAILABLE); 

		em.persist(newVehicle);
		em.flush();

		// Um veículo novo já entra disponível: pode atender interessados da categoria na agência.
		availabilityNotifier.vehicleBecameAvailable(newVehicle);
		return detachForTransfer(newVehicle);
	}

	/**
	 * Atualiza os dados cadastrais do veículo identificado por {@code vehicle.getId()}:
	 * placa, marca, modelo, ano, categoria, diária e agência. O status não é alterado aqui,
	 * pois depende do fluxo de locação. Um veículo alugado ou reservado não pode trocar de agência.
	 *
	 * @throws BusinessException VALIDATION, NOT_FOUND (veículo/agência) ou CONFLICT (placa repetida / veículo em locação)
	 */
	@Override
	public Vehicle update(Vehicle data) throws BusinessException {
		if (data == null) throw new BusinessException("Informe os dados do veículo");
		if (data.getId() == null) throw new BusinessException("Informe o ID do veículo");

		Vehicle vehicle = em.find(Vehicle.class, data.getId(), LockModeType.PESSIMISTIC_WRITE);
		if (vehicle == null) throw new BusinessException(Type.NOT_FOUND, String.format("Veículo %d não encontrado", data.getId()));

		validateFields(data);

		Vehicle samePlate = findManagedByPlate(data.getPlate());
		if (samePlate != null && !samePlate.getId().equals(vehicle.getId()))
			throw new BusinessException(Type.CONFLICT, String.format("Já existe outro veículo cadastrado com a placa %s", data.getPlate()));

		// Agência não informada = mantém a atual.
		Long agencyId = (data.getAgency() != null) ? data.getAgency().getId() : null;
		if (agencyId != null && !agencyId.equals(vehicle.getAgency().getId())) {
			if (vehicle.getStatus() == VehicleStatus.RENTED || vehicle.getStatus() == VehicleStatus.RESERVED)
				throw new BusinessException(Type.CONFLICT, String.format("Não é possível transferir de agência um veículo %s",
						vehicle.getStatus().getStatus().toLowerCase()));

			vehicle.setAgency(findAgency(data.getAgency()));
		}

		vehicle.setPlate(data.getPlate());
		vehicle.setBrand(data.getBrand());
		vehicle.setModel(data.getModel());
		vehicle.setYear(data.getYear());
		vehicle.setCategory(data.getCategory());
		vehicle.setDailyRate(data.getDailyRate());

		em.flush();
		return detachForTransfer(vehicle);
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public boolean remove(Long id) {
		Vehicle vehicle = em.find(Vehicle.class, id);
		if (vehicle == null) return false;
		em.remove(vehicle);
		return true;
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public Vehicle findById(Long id) {
		if (id == null) return null;
		return detachForTransfer(em.find(Vehicle.class, id));
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public List<Vehicle> listAll() {
		return search(null, null, null);
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public List<Vehicle> getByStatus(VehicleStatus status) {
		return search(null, null, status);
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public List<Vehicle> getByAgency(Agency agency) {
		if (agency == null || agency.getId() == null) return new ArrayList<>();
	    return search(agency.getId(), null, null);
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public List<Vehicle> getByCategory(VehicleCategory category) {
		return search(null, category, null);
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public List<Vehicle> search(Long agencyId, VehicleCategory category, VehicleStatus status) {
		// Monta a consulta somente com os filtros informados (todos combináveis).
		StringBuilder jpql = new StringBuilder("SELECT v FROM Vehicle v JOIN FETCH v.agency WHERE 1 = 1");
		if (agencyId != null) jpql.append(" AND v.agency.id = :agencyId");
		if (category != null) jpql.append(" AND v.category = :category");
		if (status != null)   jpql.append(" AND v.status = :status");
		jpql.append(" ORDER BY v.id");

		TypedQuery<Vehicle> query = em.createQuery(jpql.toString(), Vehicle.class);
		if (agencyId != null) query.setParameter("agencyId", agencyId);
		if (category != null) query.setParameter("category", category);
		if (status != null)   query.setParameter("status", status);

		return detachForTransfer(query.getResultList());
	}

	/**
	 * Retorna a lista com os veículos disponíveis em determinada agência.
	 *
	 * @param agencyId O ID da agência
	 * @return Lista de veículos disponíveis
	 */
	public List<Vehicle> getAvailableVehiclesByAgency(Long agencyId) {
		TypedQuery<Vehicle> query = em.createQuery("SELECT v FROM Vehicle v JOIN FETCH v.agency WHERE v.agency.id = :agencyId AND v.status = :status", Vehicle.class);
	    query.setParameter("agencyId", agencyId);
	    query.setParameter("status", VehicleStatus.AVAILABLE);
	    return query.getResultList();
	}

	/**
	 * Retorna a lista com os veículos que estão atualmente alugados.
	 *
	 * @return Lista de veículos alugados
	 */
	public List<Vehicle> getRentedVehicles() {
		TypedQuery<Vehicle> query = em.createQuery("SELECT v FROM Vehicle v JOIN FETCH v.agency WHERE v.status = :status", Vehicle.class);
	    query.setParameter("status", VehicleStatus.RENTED);
	    return query.getResultList();
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public boolean updateStatus(Long vehicleId, VehicleStatus status) {
	    Vehicle vehicle = em.find(Vehicle.class, vehicleId);
	    if (vehicle == null) return false;

	    VehicleStatus previous = vehicle.getStatus();
	    vehicle.setStatus(status);
	    em.merge(vehicle);

	    if (status == VehicleStatus.AVAILABLE && previous != VehicleStatus.AVAILABLE)
	    	availabilityNotifier.vehicleBecameAvailable(vehicle);
	    return true;
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public Vehicle findByPlate(String plate) {
		return detachForTransfer(findManagedByPlate(plate));
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public Vehicle changeStatus(Long vehicleId, VehicleStatus status) throws BusinessException {
		if (vehicleId == null) throw new BusinessException("Informe o ID do veículo");
		if (status == null) throw new BusinessException("Informe o novo status do veículo");

		Vehicle vehicle = em.find(Vehicle.class, vehicleId, LockModeType.PESSIMISTIC_WRITE);
		if (vehicle == null) throw new BusinessException(Type.NOT_FOUND, String.format("Veículo %d não encontrado", vehicleId));

		VehicleStatus current = vehicle.getStatus();
		if (current == status)
			throw new BusinessException(Type.CONFLICT, String.format("O veículo %s já está com o status %s", vehicle.getPlate(), status.name()));

		if (!isManualTransitionAllowed(current, status))
			throw new BusinessException(Type.CONFLICT, String.format(
					"Transição de status não permitida: %s → %s. Reservas, retiradas e devoluções devem ser feitas pelo fluxo de locação",
					current, status));

		if (hasOpenRental(vehicleId))
			throw new BusinessException(Type.CONFLICT, String.format("O veículo %s possui locação reservada ou em andamento", vehicle.getPlate()));

		vehicle.setStatus(status);
		em.flush();

		// Ex.: MAINTENANCE → AVAILABLE (também usado pela mutation GraphQL alterarStatusVeiculo).
		if (status == VehicleStatus.AVAILABLE)
			availabilityNotifier.vehicleBecameAvailable(vehicle);
		return detachForTransfer(vehicle);
	}

	/**
	 * Transições que podem ser feitas manualmente. RESERVED e RENTED dependem do
	 * fluxo de locação (RentalSB) e por isso não entram aqui.
	 */
	private static boolean isManualTransitionAllowed(VehicleStatus from, VehicleStatus to) {
		return (from == VehicleStatus.AVAILABLE && to == VehicleStatus.MAINTENANCE)
				|| (from == VehicleStatus.MAINTENANCE && to == VehicleStatus.AVAILABLE);
	}

	/**
	 * Verifica se o veículo possui alguma locação reservada ou em andamento.
	 */
	private boolean hasOpenRental(Long vehicleId) {
		Long count = em.createQuery("SELECT COUNT(r) FROM Rental r WHERE r.vehicle.id = :id AND r.status IN (:reserved, :active)", Long.class)
				.setParameter("id", vehicleId)
				.setParameter("reserved", RentalStatus.RESERVED)
				.setParameter("active", RentalStatus.ACTIVE)
				.getSingleResult();
		return count > 0;
	}

	/**
	 * Busca um veículo pela placa (sem diferenciar maiúsculas/minúsculas), com a agência carregada.
	 *
	 * @return O veículo encontrado (ainda gerenciado) ou null
	 */
	private Vehicle findManagedByPlate(String plate) {
		if (plate == null || plate.isBlank()) return null;

		List<Vehicle> result = em.createQuery("SELECT v FROM Vehicle v JOIN FETCH v.agency WHERE UPPER(v.plate) = :plate", Vehicle.class)
				.setParameter("plate", normalizePlate(plate))
				.setMaxResults(1)
				.getResultList();

		return result.isEmpty() ? null : result.get(0);
	}

	/**
	 * Carrega a agência informada pelo ID, validando que foi informada e que existe.
	 */
	private Agency findAgency(Agency agency) throws BusinessException {
		if (agency == null || agency.getId() == null) throw new BusinessException("Informe a agência do veículo");

		Agency found = em.find(Agency.class, agency.getId());
		if (found == null) throw new BusinessException(Type.NOT_FOUND, String.format("Agência %d não encontrada", agency.getId()));

		return found;
	}

	/**
	 * Valida os campos obrigatórios do veículo e normaliza a placa (sem espaços, maiúscula).
	 */
	private void validateFields(Vehicle v) throws BusinessException {
		if (v.getPlate() == null || v.getPlate().isBlank()) throw new BusinessException("Informe a placa do veículo");
		v.setPlate(normalizePlate(v.getPlate()));
		if (v.getPlate().length() > 10) throw new BusinessException("A placa deve ter no máximo 10 caracteres");

		if (v.getBrand() == null || v.getBrand().isBlank()) throw new BusinessException("Informe a marca do veículo");
		if (v.getModel() == null || v.getModel().isBlank()) throw new BusinessException("Informe o modelo do veículo");
		v.setBrand(v.getBrand().trim());
		v.setModel(v.getModel().trim());
		if (v.getBrand().length() > 50 || v.getModel().length() > 50)
			throw new BusinessException("Marca e modelo devem ter no máximo 50 caracteres");

		long maxYear = Year.now().getValue() + 1L;
		if (v.getYear() == null) throw new BusinessException("Informe o ano do veículo");
		if (v.getYear() < MIN_YEAR || v.getYear() > maxYear)
			throw new BusinessException(String.format("O ano deve estar entre %d e %d", MIN_YEAR, maxYear));

		if (v.getCategory() == null) throw new BusinessException("Informe a categoria do veículo");
		if (v.getDailyRate() == null || v.getDailyRate() <= 0) throw new BusinessException("O valor da diária deve ser maior que zero");
	}

	/**
	 * Normaliza a placa removendo espaços e convertendo para maiúsculas.
	 */
	private static String normalizePlate(String plate) {
		return plate.trim().toUpperCase();
	}

	/**
	 * Desanexa o veículo do contexto de persistência antes de limpar as coleções preguiçosas.
	 * Limpar a coleção com a entidade ainda gerenciada faria o Hibernate apagar os registros
	 * de vehicle_accessory no commit da transação.
	 */
	private Vehicle detachForTransfer(Vehicle vehicle) {
		if (vehicle == null) return null;

		Agency agency = vehicle.getAgency();
		if (agency != null) agency.getName(); // Inicializa o proxy enquanto ainda está gerenciado.

		em.detach(vehicle);
		vehicle.setAccessoriesList(null);
		if (agency != null) {
			em.detach(agency);
			agency.setVehiclesList(null);
		}

		return vehicle;
	}

	/**
	 * Aplica {@link #detachForTransfer(Vehicle)} a todos os veículos da lista.
	 */
	private List<Vehicle> detachForTransfer(List<Vehicle> vehicles) {
		if (vehicles != null)
			for (Vehicle v : vehicles)
				detachForTransfer(v);
		return vehicles;
	}
}
