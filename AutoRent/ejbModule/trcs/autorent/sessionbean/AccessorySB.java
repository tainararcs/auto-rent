package trcs.autorent.sessionbean;

import java.util.List;

import jakarta.ejb.Remote;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import trcs.autorent.util.Utils;
import jakarta.persistence.TypedQuery;
import trcs.autorent.exception.BusinessException;
import trcs.autorent.model.Accessory;

/**
 * Implementação do Session Bean Stateless para a gestão de acessórios.
 */
@Stateless
@Remote(IAccessory.class)
public class AccessorySB implements IAccessory {
	private static String ERROR_ACCESSORY_DATA = "Informe os dados do acessório";
	
	@PersistenceContext(unitName = Utils.DATABASE_NAME)
	private EntityManager em;
	
	/**
	 * {@inheritDoc}
	 */
	@Override
	public Accessory create(Accessory accessory) throws BusinessException {
		if (accessory == null) throw new BusinessException(ERROR_ACCESSORY_DATA);
		em.persist(accessory);
		em.flush();
		return detachForTransfer(accessory);
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public Accessory update(Accessory accessory) throws BusinessException {
		if (accessory == null) throw new BusinessException(ERROR_ACCESSORY_DATA);
		Accessory merged = em.merge(accessory);
		em.flush();
		return detachForTransfer(merged);
	}
	
	/**
	 * {@inheritDoc}
	 */
	@Override
	public boolean remove(Long id) {
		Accessory accessory = findById(id);
		if (accessory == null) return false;
		em.remove(accessory);
		return true;
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public Accessory findById(Long id) {
		return em.find(Accessory.class, id);
	}
	
	/**
	 * {@inheritDoc}
	 */
	@Override
	public List<Accessory> listAll() {
		TypedQuery<Accessory> query = em.createQuery("SELECT a FROM Accessory a", Accessory.class);
	    List<Accessory> accessories = query.getResultList();
	    
	    // Evita o erro de PersistentBag limpando a lista de veículos associada a cada agência
	    if (accessories != null) 
	        for (Accessory accessory : accessories) 
	        	accessory.setVehiclesList(null);
	    
	    return accessories;
	}

	/**
	 * Desanexa o acessório antes de limpar a lista de veículos, 
	 * para que ele possa ser enviado ao cliente remoto sem coleções do Hibernate.
	 */
	private Accessory detachForTransfer(Accessory accessory) {
		em.detach(accessory);
		accessory.setVehiclesList(null);
		return accessory;
	}
}
