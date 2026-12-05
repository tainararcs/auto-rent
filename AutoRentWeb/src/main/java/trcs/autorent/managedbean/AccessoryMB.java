package trcs.autorent.managedbean;

import java.util.List;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Named;
import trcs.autorent.model.Accessory;
import trcs.autorent.sessionbean.IAccessory;

/**
 * Managed Bean com escopo de requisição para gerir a listagem de acessórios na camada web.
 */
@RequestScoped
@Named("accessoryMB")
public class AccessoryMB {
	
	@EJB
	private IAccessory iAccessory;
	
	/** Lista de acessórios disponíveis para exibição. */
	private List<Accessory> accessoriesList;
	
	/**
	 * Inicializa o bean carregando todos os acessórios do sistema.
	 */
	@PostConstruct
	private void init() {
		accessoriesList = iAccessory.listAll();
	}

	/**
	 * Retorna a lista de acessórios.
	 * 
	 * @return Lista de acessórios
	 */
	public List<Accessory> getAccessoriesList() {
		return accessoriesList;
	}

	/**
	 * Define a lista de acessórios.
	 * 
	 * @param accessoriesList Lista a ser configurada
	 */
	public void setAccessoriesList(List<Accessory> accessoriesList) {
		this.accessoriesList = accessoriesList;
	}

}