package trcs.autorent.managedbean;

import java.io.Serializable;
import java.util.List;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Named;
import trcs.autorent.model.Agency;
import trcs.autorent.sessionbean.IAgency;

/**
 * Managed Bean com escopo de requisição para gerir as agências na camada web.
 */
@RequestScoped
@Named("agencyMB")
public class AgencyMB implements Serializable {
	
	/** Constante de serialização. */
	private static final long serialVersionUID = 1L;

	@EJB
	private IAgency iAgency;
	
	/** Lista de agências cadastradas. */
	private List<Agency> agenciesList;
	
	/**
	 * Inicializa o bean carregando todas as agências disponíveis.
	 */
	@PostConstruct
	private void init() {
		agenciesList = iAgency.listAll();
	}

	/**
	 * Retorna a lista de agências.
	 * 
	 * @return Lista de agências
	 */
	public List<Agency> getAgenciesList() {
		return agenciesList;
	}

	/**
	 * Define a lista de agências.
	 * 
	 * @param agenciesList Lista a ser configurada
	 */
	public void setAgenciesList(List<Agency> agenciesList) {
		this.agenciesList = agenciesList;
	}
	
}