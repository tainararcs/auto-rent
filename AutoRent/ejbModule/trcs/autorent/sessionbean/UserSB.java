package trcs.autorent.sessionbean;

import java.util.List;

import jakarta.ejb.Remote;
import jakarta.ejb.Stateful;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import trcs.autorent.enums.UserType;
import trcs.autorent.exception.BusinessException;
import trcs.autorent.model.User;
import trcs.autorent.util.Utils;

/**
 * Gerenciamento de Sessão do Usuário.
 * Implementa Stateful EJB para manter o estado do utilizador autenticado.
 */
@Stateful
@Remote({IUser.class, IAuth.class})
public class UserSB implements IUser {
	private static String ERROR_USER_DATA = "Informe os dados do usuário";

	@PersistenceContext(unitName = "autorent")
	private EntityManager em;
	private User loggedUser;
	
	/**
	 * {@inheritDoc}
	 */
	@Override
	public User create(User user) throws BusinessException {
	    if (user == null) throw new BusinessException(ERROR_USER_DATA);
	    String passwordHash = Utils.getHashPassword(user.getPasswordHash());
	    user.setPasswordHash(passwordHash);
	    em.persist(user);
	    em.flush();
	    return detachForTransfer(user);
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public User update(User user) throws BusinessException {
		if (user == null) throw new BusinessException(ERROR_USER_DATA);
		User merged = em.merge(user);
		em.flush();
		return detachForTransfer(merged);
	}
	
	/**
	 * {@inheritDoc}
	 */
	@Override
	public boolean remove(Long id) {
		User user = findById(id);
		if (user == null) return false;
		em.remove(user);
		return true;
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public User findById(Long id) {
		// Usa JPQL com query explícita em vez de em.find para evitar proxies do Hibernate.
	    User user = em.find(User.class, id);
	    if (user == null) return null;
	    
        user.setRentalsList(null); // Evita o PersistentBag.
        return user;
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public List<User> listAll() {
		List<User> users = em.createQuery("SELECT u FROM User u", User.class).getResultList();
	    if (users == null) return null; 
        
	    for (User user : users) 
        	user.setRentalsList(null); 
	    
	    return users;
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public List<User> getByType(UserType type) {
		TypedQuery<User> query = em.createQuery("SELECT u FROM User u WHERE u.type = :type", User.class);
	    query.setParameter("type", type);
	    
	    List<User> usersList = query.getResultList();
	    
	    // Limpeza de segurança para evitar PersistentBag no cliente remoto.
	    if (usersList != null) 
	        for (User user : usersList) 
	            user.setRentalsList(null);
	    
	    return usersList;
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public boolean isAdmin() {
		return loggedUser.getType() == UserType.EMPLOYEE;
	}
	
	/**
	 * {@inheritDoc}
	 */
	@Override
	public User loginAndReturn(String email, String password) {
		TypedQuery<User> query = em.createQuery("SELECT u FROM User u WHERE u.email = :email AND u.passwordHash = :password", User.class);
		query.setParameter("email", email);
		query.setParameter("password", Utils.getHashPassword(password));
		
		// Utiliza getResultList em vez de getSingleResult para evitar NoResultException quando o login falha.
		List<User> results = query.getResultList();
		if (results == null || results.isEmpty()) return null;
		
		User user = results.get(0);
		user.setRentalsList(null); // Evita PersistentBag.
		
		this.loggedUser = user;
		return user;
	}
	
	/**
	 * {@inheritDoc}
	 */
	@Override
    public boolean login(String email, String password) {
		User user = loginAndReturn(email, password);
        if (user == null) return false;
        return true;
    }

	/**
	 * {@inheritDoc}
	 */
    @Override
    public void logout() {
        this.loggedUser = null;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public User getLoggedUser() {
		return loggedUser;
	}

	/**
	 * Desanexa o usuário antes de limpar a lista de locações, 
	 * para que ele possa ser enviado ao cliente remoto sem coleções do Hibernate.
	 */
	private User detachForTransfer(User user) {
		em.detach(user);
		user.setRentalsList(null);
		return user;
	}
}
