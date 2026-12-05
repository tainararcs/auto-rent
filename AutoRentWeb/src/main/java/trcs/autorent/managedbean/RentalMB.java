package trcs.autorent.managedbean;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.servlet.http.HttpServletRequest;
import trcs.autorent.enums.VehicleStatus;
import trcs.autorent.exception.BusinessException;
import trcs.autorent.model.Accessory;
import trcs.autorent.model.Agency;
import trcs.autorent.model.Rental;
import trcs.autorent.model.User;
import trcs.autorent.model.Vehicle;
import trcs.autorent.sessionbean.IAccessory;
import trcs.autorent.sessionbean.IAgency;
import trcs.autorent.sessionbean.IRental;
import trcs.autorent.sessionbean.IUser;
import trcs.autorent.sessionbean.IVehicle;

/**
 * Managed Bean com escopo de sessão para gerir o fluxo de locações e formulários na camada web (JSF).
 */
@RequestScoped
@Named("rentalMB")
public class RentalMB implements Serializable {
	
	/** Constante de serialização. */
	private static final long serialVersionUID = 1L;
	
	@EJB
	private IRental iRental;
	
	@EJB
	private IUser iUser;
	
	@EJB
	private IAgency iAgency; 
	
	@EJB
	private IVehicle iVehicle; 
	
	@EJB
	private IAccessory iAccessory;
	
	@Inject
	private UserMB userMB;
	
	@Inject
	private HttpServletRequest request;
	
	private Long returnAgencyId;
	private Long vehicleId;
	private Long accessoryId;
	private List<Long> selectedAccessoryIds;
	
	/** Veículo escolhido na listagem da frota (carregado sob demanda a partir de vehicleId). */
	private Vehicle selectedVehicle;
	private LocalDate pickupDate;
	private LocalDate dueDate;

	private List<Rental> rentalsUserList;
	private List<Vehicle> availableVehiclesList;
	private List<Agency> agenciesList;
	private List<Accessory> accessoriesList;
	
	/** Retorna o ID do acessório escolhido previamente na listagem de acessórios. */
	public Long getAccessoryId() {
		return accessoryId;
	}

	/** Define o ID do acessório escolhido previamente na listagem de acessórios. */
	public void setAccessoryId(Long accessoryId) {
		this.accessoryId = accessoryId;
	}

	/**
	 * Retorna o veículo escolhido na listagem da frota. Só é considerado válido se
	 * estiver entre os veículos disponíveis (já carregados com a respetiva agência).
	 * 
	 * @return O veículo selecionado ou null se nenhum veículo válido foi escolhido
	 */
	public Vehicle getSelectedVehicle() {
		if (selectedVehicle == null && vehicleId != null && availableVehiclesList != null) {
			for (Vehicle vehicle : availableVehiclesList) {
				if (vehicleId.equals(vehicle.getId())) {
					selectedVehicle = vehicle;
					break;
				}
			}
		}
		return selectedVehicle;
	}

	/**
	 * Retorna a agência de retirada, definida obrigatoriamente pela agência onde o veículo escolhido está alocado.
	 * 
	 * @return A agência de retirada ou null se nenhum veículo foi escolhido
	 */
	public Agency getSelectedPickupAgency() {
		Vehicle vehicle = getSelectedVehicle();
		return (vehicle != null) ? vehicle.getAgency() : null;
	}

	/**
	 * Executada ao abrir o formulário: marca o acessório escolhido previamente na listagem de acessórios.
	 */
	public void loadSelection() {
		if (accessoryId == null || accessoriesList == null) return;
		
		for (Accessory acc : accessoriesList) {
			if (accessoryId.equals(acc.getId())) {
				selectedAccessoryIds = new ArrayList<>();
				selectedAccessoryIds.add(accessoryId);
				return;
			}
		}
	}

	/** Retorna o ID da agência de devolução. */
	public Long getReturnAgencyId() {
		return returnAgencyId;
	}

	/** Define o ID da agência de devolução. */
	public void setReturnAgencyId(Long returnAgencyId) {
		this.returnAgencyId = returnAgencyId;
	}

	/** Retorna a data de início (retirada) da locação. */
	public LocalDate getPickupDate() {
		return pickupDate;
	}

	/** Define a data de início (retirada) da locação. */
	public void setPickupDate(LocalDate pickupDate) {
		this.pickupDate = pickupDate;
	}

	/** Retorna a data de término (devolução prevista) da locação. */
	public LocalDate getDueDate() {
		return dueDate;
	}

	/** Define a data de término (devolução prevista) da locação. */
	public void setDueDate(LocalDate dueDate) {
		this.dueDate = dueDate;
	}

	/** Retorna a data atual, usada como limite mínimo nos campos de data. */
	public LocalDate getToday() {
		return LocalDate.now();
	}

	/** Retorna o ID do veículo selecionado. */
	public Long getVehicleId() {
		return vehicleId;
	}

	/** Define o ID do veículo selecionado. */
	public void setVehicleId(Long vehicleId) {
		this.vehicleId = vehicleId;
	}
	
	/** Retorna a lista de acessórios disponíveis. */
	public List<Accessory> getAccessoriesList() {
		return accessoriesList;
	}

	/** Define a lista de acessórios disponíveis. */
	public void setAccessoriesList(List<Accessory> accessoriesList) {
		this.accessoriesList = accessoriesList;
	}

	/** Retorna a lista de locações do utilizador. */
	public List<Rental> getRentalsUserList() {
		return rentalsUserList;
	}

	/** Define a lista de locações do utilizador. */
	public void setRentalsUserList(List<Rental> rentalsUserList) {
		this.rentalsUserList = rentalsUserList;
	}
	
	/** Retorna a lista de veículos disponíveis. */
	public List<Vehicle> getAvailableVehiclesList() {
		return availableVehiclesList;
	}

	/** Define a lista de veículos disponíveis. */
	public void setAvailableVehiclesList(List<Vehicle> availableVehiclesList) {
		this.availableVehiclesList = availableVehiclesList;
	}
	
	/** Retorna a lista de agências. */
	public List<Agency> getAgenciesList() {
		return agenciesList;
	}

	/** Define a lista de agências. */
	public void setAgenciesList(List<Agency> agenciesList) {
		this.agenciesList = agenciesList;
	}
	
	/** Retorna os IDs dos acessórios selecionados. */
	public List<Long> getSelectedAccessoryIds() {
		return selectedAccessoryIds;
	}

	/** Define os IDs dos acessórios selecionados. */
	public void setSelectedAccessoryIds(List<Long> selectedAccessoryIds) {
		this.selectedAccessoryIds = selectedAccessoryIds;
	}

	/**
	 * Inicializa os dados e listas necessários para o painel de locações.
	 */
	@PostConstruct
	public void init() {
		try {
			agenciesList = iAgency.listAll();
			if (agenciesList == null) agenciesList = new ArrayList<>();

			availableVehiclesList = iVehicle.getByStatus(VehicleStatus.AVAILABLE);
			if (availableVehiclesList == null) availableVehiclesList = new ArrayList<>();

			accessoriesList = iAccessory.listAll();
			if (accessoriesList == null) accessoriesList = new ArrayList<>();

			// Veículo escolhido na frota: vem da URL (?vehicleId=) ou do campo oculto do formulário no envio.
			// É lido já na criação do bean para estar disponível em todas as fases do ciclo JSF.
			vehicleId = readLongParameter("rentalForm:vehicleId");
			if (vehicleId == null) vehicleId = readLongParameter("vehicleId");

			if (userMB != null && userMB.getLoggedUser() != null) {
			    User loggedUser = userMB.getLoggedUser();
			    
			    // Imprime no console do WildFly o que vem gravado.
			    System.out.println("=== UTILIZADOR LOGADO: " + loggedUser.getEmail() + " | TIPO: " + loggedUser.getType() + " ===");
			    
			    // Validação flexível cobrindo variações comuns (EMPLOYEE ou ADMIN).
			    String userType = (loggedUser.getType() != null) ? loggedUser.getType().name().toUpperCase() : "";
			    boolean isAdmin = userType.contains("EMPLOYEE") || userType.contains("ADMIN");
			    
			    if (isAdmin) {
			        rentalsUserList = iRental.listAll();
			        System.out.println("=== ADMIN DETETADO: A carregar TODAS as locações. Total: " + (rentalsUserList != null ? rentalsUserList.size() : 0) + " ===");
			    } else {
			        rentalsUserList = iRental.getRentalsByUser(loggedUser.getId());
			        System.out.println("=== CLIENTE DETETADO: A carregar locações do ID: " + loggedUser.getId() + " ===");
			    }
			} else {
			    rentalsUserList = new ArrayList<>();
			}
		} catch (Exception e) {
			e.printStackTrace();
			rentalsUserList = new ArrayList<>();
			agenciesList = new ArrayList<>();
			availableVehiclesList = new ArrayList<>();
			accessoriesList = new ArrayList<>();
		}
	}

	/**
	 * Lê um parâmetro numérico da requisição atual.
	 * 
	 * @param name O nome do parâmetro
	 * @return O valor convertido ou null se ausente ou inválido
	 */
	private Long readLongParameter(String name) {
		if (request == null) return null;
		String raw = request.getParameter(name);
		if (raw == null || raw.isBlank()) return null;
		try {
			return Long.valueOf(raw.trim());
		} catch (NumberFormatException e) {
			return null;
		}
	}

	/**
	 * Processa a criação de uma nova locação a partir dos dados do formulário web.
	 * 
	 * @return O redirecionamento para a página de listagem ou null em caso de erro
	 */
	public String createRental() {
		if (userMB == null || userMB.getLoggedUser() == null) 
			return "login?faces-redirect=true";

		User client = userMB.getLoggedUser();
		// Veículo e agência de retirada vêm da escolha feita na listagem da frota (não editáveis no formulário).
		Vehicle vehicle = getSelectedVehicle();
		Agency pickupAgency = (vehicle != null && vehicle.getAgency() != null) ? iAgency.findById(vehicle.getAgency().getId()) : null;
		Agency returnAgency = (returnAgencyId != null) ? iAgency.findById(returnAgencyId) : null;

		if (client == null || vehicle == null || pickupAgency == null || returnAgency == null) 
			return null; 

		// Valida o período de locação informado pelo utilizador.
		String periodError = Rental.validatePeriod(pickupDate, dueDate);
		if (periodError != null) {
			// addErrorMessage(periodError);
			return null;
		}

		Rental rental = new Rental(client, vehicle, pickupAgency, returnAgency, pickupDate, dueDate);

		// Busca os objetos Accessory reais através dos IDs selecionados e atribui à locação.
		// O valor total (diárias + acessórios) é calculado pelo RentalSB.
		if (selectedAccessoryIds != null && !selectedAccessoryIds.isEmpty()) {
		    List<Accessory> chosenAccessories = new ArrayList<>();

		    for (Long accId : selectedAccessoryIds) {
		        Accessory acc = iAccessory.findById(accId);
		        if (acc != null)
		            chosenAccessories.add(acc);
		    }
		    rental.setAccessoriesList(chosenAccessories);
		}

		try {
			iRental.create(rental);
		} catch (BusinessException e) {
			// addErrorMessage(e.getMessage());
			return null;
		}

		returnAgencyId = null;
		vehicleId = null;
		accessoryId = null;
		selectedVehicle = null;
		selectedAccessoryIds = null;
		pickupDate = null;
		dueDate = null;

		return "listrental?faces-redirect=true";
	}

	/**
	 * Adiciona uma mensagem de erro global ao contexto JSF.
	 *
	 * @param message O texto da mensagem
	 
	private void addErrorMessage(String message) {
		FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, message, null));
	}
*/
}