package trcs.autorent.messaging;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import jakarta.ejb.Stateless;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import trcs.autorent.enums.VehicleStatus;
import trcs.autorent.event.VehicleAvailableMessage;
import trcs.autorent.model.Agency;
import trcs.autorent.model.AvailabilityInterest;
import trcs.autorent.model.User;
import trcs.autorent.model.Vehicle;
import trcs.autorent.util.Utils;

/**
 * Decide se a mudança de um veículo para AVAILABLE deve gerar notificações de disponibilidade.
 *
 * <p>É chamado pelos EJBs de negócio (VehicleSB, RentalSB) dentro da mesma transação, logo depois
 * de o veículo passar para AVAILABLE. Uma mensagem só é gerada quando:</p>
 * <ol>
 *   <li>antes da alteração não havia nenhum outro veículo disponível da mesma categoria na agência; e</li>
 *   <li>existe pelo menos um interesse vigente para aquela agência e categoria.</li>
 * </ol>
 *
 * <p>Este bean não conhece JMS: apenas dispara eventos CDI. A publicação na fila é feita pelo
 * {@link NotificationPublisher} depois do commit, de forma assíncrona.</p>
 */
@Stateless
public class AvailabilityNotifier {

	@PersistenceContext(unitName = Utils.DATABASE_NAME)
	private EntityManager em;

	@Inject
	private Event<VehicleAvailableMessage> availableEvent;

	/**
	 * Deve ser chamado após o veículo (gerenciado) ter passado para AVAILABLE na sua agência atual.
	 * O chamador garante que houve de fato a transição (o veículo não estava disponível nessa agência).
	 *
	 * @param vehicle Veículo que acabou de ficar disponível
	 * @return Quantidade de notificações geradas (uma por usuário interessado)
	 */
	public int vehicleBecameAvailable(Vehicle vehicle) {
		if (vehicle == null || vehicle.getStatus() != VehicleStatus.AVAILABLE || vehicle.getAgency() == null) return 0;

		Agency agency = vehicle.getAgency();

		// 1. Contando os outros veículos disponíveis obtemos a situação de antes da alteração.
		Long othersAvailable = em.createQuery("SELECT COUNT(v) FROM Vehicle v WHERE v.agency.id = :agencyId "
				+ "AND v.category = :category AND v.status = :status AND v.id <> :vehicleId", Long.class)
				.setParameter("agencyId", agency.getId())
				.setParameter("category", vehicle.getCategory())
				.setParameter("status", VehicleStatus.AVAILABLE)
				.setParameter("vehicleId", vehicle.getId())
				.getSingleResult();
		if (othersAvailable > 0) return 0;

		// 2. Interesses vigentes (período ainda não encerrado) para a agência e categoria.
		List<AvailabilityInterest> interests = em.createQuery("SELECT i FROM AvailabilityInterest i JOIN FETCH i.user "
				+ "WHERE i.agency.id = :agencyId AND i.category = :category AND i.expectedReturnDate >= :today "
				+ "ORDER BY i.subscriptionDate", AvailabilityInterest.class)
				.setParameter("agencyId", agency.getId())
				.setParameter("category", vehicle.getCategory())
				.setParameter("today", LocalDate.now())
				.getResultList();
		if (interests.isEmpty()) return 0;

		// Uma mensagem por usuário (o mesmo usuário pode ter mais de um interesse na mesma agência/categoria).
		LocalDateTime now = LocalDateTime.now();
		int count = 0;
		Set<Long> notifiedUsers = new HashSet<>();
		for (AvailabilityInterest interest : interests) {
			User user = interest.getUser();
			if (!notifiedUsers.add(user.getId())) continue;

			availableEvent.fire(new VehicleAvailableMessage(VehicleAvailableMessage.TYPE, vehicle.getId(), vehicle.getPlate(),
					vehicle.getBrand(), vehicle.getModel(), vehicle.getCategory().name(), agency.getId(), agency.getName(),
					now, user.getId(), user.getName(), user.getEmail()));
			count++;
		}
		return count;
	}
}
