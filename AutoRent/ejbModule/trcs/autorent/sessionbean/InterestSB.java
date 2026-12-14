package trcs.autorent.sessionbean;

import java.util.List;

import jakarta.ejb.Remote;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import trcs.autorent.enums.VehicleStatus;
import trcs.autorent.exception.BusinessException;
import trcs.autorent.exception.BusinessException.Type;
import trcs.autorent.model.Agency;
import trcs.autorent.model.AvailabilityInterest;
import trcs.autorent.model.Rental;
import trcs.autorent.model.User;
import trcs.autorent.util.Utils;

/**
 * Implementação do Session Bean Stateless para o cadastro de interesses por disponibilidade.
 * Os interesses são lidos pelo {@link trcs.autorent.messaging.AvailabilityNotifier} quando um
 * veículo volta a ficar disponível.
 */
@Stateless
@Remote(IInterest.class)
public class InterestSB implements IInterest {

	@PersistenceContext(unitName = Utils.DATABASE_NAME)
	private EntityManager em;

	/**
	 * {@inheritDoc}
	 */
	@Override
	public AvailabilityInterest create(AvailabilityInterest interest) throws BusinessException {
		if (interest == null) throw new BusinessException("Informe os dados do interesse");

		Long userId = (interest.getUser() != null) ? interest.getUser().getId() : null;
		Long agencyId = (interest.getAgency() != null) ? interest.getAgency().getId() : null;
		if (userId == null) throw new BusinessException("Informe o usuário interessado");
		if (agencyId == null) throw new BusinessException("Informe a agência");
		if (interest.getCategory() == null) throw new BusinessException("Informe a categoria do veículo");

		// Mesmas regras de período usadas no cadastro de locações.
		String periodError = Rental.validatePeriod(interest.getPickupDate(), interest.getExpectedReturnDate());
		if (periodError != null) throw new BusinessException(periodError);

		User user = em.find(User.class, userId);
		if (user == null) throw new BusinessException(Type.NOT_FOUND, "Usuário " + userId + " não encontrado");

		Agency agency = em.find(Agency.class, agencyId);
		if (agency == null) throw new BusinessException(Type.NOT_FOUND, "Agência " + agencyId + " não encontrada");

		// O interesse só faz sentido quando não há veículo disponível da categoria na agência.
		Long available = em.createQuery("SELECT COUNT(v) FROM Vehicle v WHERE v.agency.id = :agencyId "
				+ "AND v.category = :category AND v.status = :status", Long.class)
				.setParameter("agencyId", agencyId)
				.setParameter("category", interest.getCategory())
				.setParameter("status", VehicleStatus.AVAILABLE)
				.getSingleResult();
		if (available > 0)
			throw new BusinessException(Type.CONFLICT, String.format(
					"Já existe veículo disponível da categoria %s na agência %s: faça a locação diretamente",
					interest.getCategory().getCategory(), agency.getName()));

		// Evita interesses repetidos (mesmo usuário, agência, categoria e período).
		Long duplicates = em.createQuery("SELECT COUNT(i) FROM AvailabilityInterest i WHERE i.user.id = :userId "
				+ "AND i.agency.id = :agencyId AND i.category = :category AND i.pickupDate = :pickup "
				+ "AND i.expectedReturnDate = :expectedReturn", Long.class)
				.setParameter("userId", userId)
				.setParameter("agencyId", agencyId)
				.setParameter("category", interest.getCategory())
				.setParameter("pickup", interest.getPickupDate())
				.setParameter("expectedReturn", interest.getExpectedReturnDate())
				.getSingleResult();
		if (duplicates > 0)
			throw new BusinessException(Type.CONFLICT, "Este interesse já está cadastrado para o usuário");

		AvailabilityInterest newInterest = new AvailabilityInterest(user, agency, interest.getCategory(),
				interest.getPickupDate(), interest.getExpectedReturnDate());
		em.persist(newInterest);
		em.flush();
		return detachForTransfer(newInterest);
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public List<AvailabilityInterest> listByUser(Long userId) throws BusinessException {
		if (userId == null) throw new BusinessException("Informe o ID do usuário");
		if (em.find(User.class, userId) == null) throw new BusinessException(Type.NOT_FOUND, "Usuário " + userId + " não encontrado");

		return detachForTransfer(em.createQuery("SELECT i FROM AvailabilityInterest i JOIN FETCH i.user JOIN FETCH i.agency WHERE i.user.id = :userId ORDER BY i.subscriptionDate DESC", AvailabilityInterest.class)
				.setParameter("userId", userId)
				.getResultList());
	}

	/**
	 * Desanexa o interesse (e seu usuário/agência) antes de limpar as coleções preguiçosas,
	 * para que o objeto possa ser serializado para clientes remotos sem afetar o banco.
	 */
	private AvailabilityInterest detachForTransfer(AvailabilityInterest interest) {
		if (interest == null) return null;

		User user = interest.getUser();
		Agency agency = interest.getAgency();
		if (user != null) user.getName();
		if (agency != null) agency.getName();

		em.detach(interest);
		if (user != null) {
			em.detach(user);
			user.setRentalsList(null);
		}
		if (agency != null) {
			em.detach(agency);
			agency.setVehiclesList(null);
		}
		return interest;
	}
	
	private List<AvailabilityInterest> detachForTransfer(List<AvailabilityInterest> interests) {
		if (interests != null)
			for (AvailabilityInterest interest : interests)
				detachForTransfer(interest);
		return interests;
	}
}
