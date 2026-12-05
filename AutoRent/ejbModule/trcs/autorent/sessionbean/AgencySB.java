package trcs.autorent.sessionbean;

import java.util.List;

import jakarta.ejb.Remote;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import trcs.autorent.util.Utils;
import jakarta.persistence.TypedQuery;
import trcs.autorent.enums.VehicleStatus;
import trcs.autorent.exception.BusinessException;
import trcs.autorent.model.Agency;

/**
 * Implementação do Session Bean Stateless para a gestão de agências.
 */
@Stateless
@Remote(IAgency.class)
public class AgencySB implements IAgency {
	private static String ERROR_AGENCY_DATA = "Informe os dados da agência";
	
	@PersistenceContext(unitName = Utils.DATABASE_NAME)
	private EntityManager em;
	
	/**
	 * {@inheritDoc}
	 */
	@Override
	public Agency create(Agency agency) throws BusinessException {
		if (agency == null) throw new BusinessException(ERROR_AGENCY_DATA);
		em.persist(agency);
		em.flush();
		return detachForTransfer(agency);
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public Agency update(Agency agency) throws BusinessException {
		if (agency == null) throw new BusinessException(ERROR_AGENCY_DATA);
		Agency merged = em.merge(agency);
		em.flush();
		return detachForTransfer(merged);
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public boolean remove(Long id) {
		Agency agency = findById(id);
		if (agency == null) return false; 
		em.remove(agency);
		return true;
	}
	
	/**
	 * {@inheritDoc}
	 */
	@Override
	public Agency findById(Long id) {
	    Agency agency = em.find(Agency.class, id);
	    if (agency == null) return null;
	    agency.setVehiclesList(null);
	    return agency;
	}
	
	/**
	 * {@inheritDoc}
	 */
	@Override
	public List<Agency> listAll() {
	    TypedQuery<Agency> query = em.createQuery("SELECT a FROM Agency a", Agency.class);
	    List<Agency> agencies = query.getResultList();
	    if (agencies == null) return null;

	    for (Agency agency : agencies) 
	    	agency.setVehiclesList(null);
	    
	    return agencies;
	}
	
	/**
	 * Retorna as agências que possuem veículos disponíveis de uma determinada categoria.
	 * 
	 * @param category A categoria do veículo
	 * @return Lista de agências correspondentes
	 */
	public List<Agency> getAgenciesAvailableVehiclesByCategory(String category) {
		TypedQuery<Agency> query = em.createQuery(
				"SELECT DISTINCT v.agency FROM Vehicle v WHERE v.category = :category AND v.status = :status", 
				Agency.class
		);
		query.setParameter("category", category);
		query.setParameter("status", VehicleStatus.AVAILABLE);
	    return query.getResultList();
	}

	/**
	 * Desanexa a agência antes de limpar a lista de veículos, 
	 * para que ela possa ser enviada ao cliente remoto sem coleções do Hibernate.
	 */
	private Agency detachForTransfer(Agency agency) {
		em.detach(agency);
		agency.setVehiclesList(null);
		return agency;
	}
}
