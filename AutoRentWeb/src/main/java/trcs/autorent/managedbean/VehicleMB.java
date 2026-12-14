package trcs.autorent.managedbean;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Named;
import trcs.autorent.enums.VehicleCategory;
import trcs.autorent.enums.VehicleStatus;
import trcs.autorent.model.Agency;
import trcs.autorent.model.Vehicle;
import trcs.autorent.sessionbean.IAgency;
import trcs.autorent.sessionbean.IVehicle;

/**
 * Managed Bean com escopo de requisição para gerir a listagem e filtragem de veículos na camada web.
 */
@RequestScoped
@Named("vehicleMB")
public class VehicleMB implements Serializable {
	
	/** Constante de serialização. */
	private static final long serialVersionUID = 1L;
	
	@EJB
	private IVehicle iVehicle;
	
	@EJB
	private IAgency iAgency;
	
	private List<Vehicle> vehiclesList;
	private List<Agency> agenciesList;
    private VehicleStatus selectedStatus;
    private VehicleCategory selectedCategory;
    private Long selectedAgencyId;
    
    /** Acessório escolhido previamente na listagem de acessórios, repassado ao formulário de locação. */
    private Long accessoryId;

    /** Indica que, para a agência e a categoria filtradas, não há veículo disponível (oferece o "Avise-me"). */
    private boolean notifyOffer;

    /**
     * Inicializa carregando todos os veículos e agências por padrão.
     */
    @PostConstruct
    public void init() {
        vehiclesList = iVehicle.listAll();
        if (vehiclesList == null) vehiclesList = new ArrayList<>();
        
        agenciesList = iAgency.listAll();
        if (agenciesList == null) agenciesList = new ArrayList<>();
    }
    
    /** Aplica os filtros de categoria, status e agência (de forma combinada) na lista de veículos. */
    public void filter() {
        List<Vehicle> allVehicles = iVehicle.listAll();
        List<Vehicle> filtered = new ArrayList<>();
        boolean availableInSelection = false;
        
        if (allVehicles != null) {
        	for (Vehicle vehicle : allVehicles) {
        		if (isAvailableIn(vehicle, selectedAgencyId, selectedCategory)) availableInSelection = true;
        		if (selectedCategory != null && vehicle.getCategory() != selectedCategory) continue;
        		if (selectedStatus != null && vehicle.getStatus() != selectedStatus) continue;
        		if (selectedAgencyId != null && (vehicle.getAgency() == null || !selectedAgencyId.equals(vehicle.getAgency().getId()))) continue;
        		filtered.add(vehicle);
        	}
        }
        
        vehiclesList = filtered;
        // Só faz sentido oferecer o aviso quando agência e categoria estão definidas e nada está disponível.
        notifyOffer = selectedAgencyId != null && selectedCategory != null && !availableInSelection;
    }

    private static boolean isAvailableIn(Vehicle vehicle, Long agencyId, VehicleCategory category) {
    	return vehicle.getStatus() == VehicleStatus.AVAILABLE && vehicle.getCategory() == category
    			&& vehicle.getAgency() != null && vehicle.getAgency().getId().equals(agencyId);
    }

    /** Limpa os filtros aplicados e restaura a lista completa. */
    public void cleanFilters() {
        selectedCategory = null;
        selectedStatus = null;
        selectedAgencyId = null;
        notifyOffer = false;
        vehiclesList = iVehicle.listAll();
    }
    
    /** Retorna a lista de agências para o filtro. */
    public List<Agency> getAgenciesList() {
    	return agenciesList;
    }
    
    /** Indica se deve ser oferecido o cadastro de interesse ("Avise-me") para a seleção atual. */
    public boolean isNotifyOffer() {
    	return notifyOffer;
    }

    /** Retorna o nome da agência selecionada no filtro (ou null). */
    public String getSelectedAgencyName() {
    	if (selectedAgencyId == null) return null;
    	for (Agency agency : agenciesList)
    		if (selectedAgencyId.equals(agency.getId())) return agency.getName();
    	return null;
    }
    
    /** Retorna o ID da agência selecionada para filtro. */
    public Long getSelectedAgencyId() {
    	return selectedAgencyId;
    }
    
    /** Define o ID da agência selecionada para filtro. */
    public void setSelectedAgencyId(Long selectedAgencyId) {
    	this.selectedAgencyId = selectedAgencyId;
    }
    
    /** Retorna o ID do acessório escolhido previamente. */
    public Long getAccessoryId() {
    	return accessoryId;
    }
    
    /** Define o ID do acessório escolhido previamente. */
    public void setAccessoryId(Long accessoryId) {
    	this.accessoryId = accessoryId;
    }

    /** Retorna a lista de veículos. */
    public List<Vehicle> getVehiclesList() {
        return vehiclesList;
    }

    /** Retorna a categoria selecionada para filtro. */
    public VehicleCategory getSelectedCategory() {
        return selectedCategory;
    }

    /** Define a categoria selecionada para filtro. */
    public void setSelectedCategory(VehicleCategory selectedCategory) {
        this.selectedCategory = selectedCategory;
    }

    /** Retorna o status selecionado para filtro. */
    public VehicleStatus getSelectedStatus() {
        return selectedStatus;
    }

    /** Define o status selecionado para filtro. */
    public void setSelectedStatus(VehicleStatus selectedStatus) {
        this.selectedStatus = selectedStatus;
    }
    
    /** Retorna os valores possíveis de status para componentes de seleção. */
    public VehicleStatus[] getStatus() {
        return VehicleStatus.values();
    }

    /** Retorna os valores possíveis de categoria para componentes de seleção. */
    public VehicleCategory[] getCategories() {
        return VehicleCategory.values();
    }
}