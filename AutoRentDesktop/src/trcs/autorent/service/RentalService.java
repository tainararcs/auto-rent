package trcs.autorent.service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;

import mos.io.InputOutput;
import trcs.autorent.consts.Consts;
import trcs.autorent.exception.BusinessException;
import trcs.autorent.model.Agency;
import trcs.autorent.model.Rental;
import trcs.autorent.model.User;
import trcs.autorent.model.Vehicle;
import trcs.autorent.sessionbean.IAgency;
import trcs.autorent.sessionbean.IRental;
import trcs.autorent.sessionbean.IUser;
import trcs.autorent.sessionbean.IVehicle; 

/**
 * Serviço de lógica de apresentação/cliente para a gestão de locações na consola.
 */
public class RentalService {

	private IRental iRental;

	/** Formato de data utilizado na entrada de dados da consola (dd/MM/aaaa). */
	private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

	/**
     * Construtor que efetua a busca (lookup) remota do EJB RentalSB.
     */
    public RentalService() {
        // Faz o lookup do Session Bean Stateless de locações.
        iRental = new Lookup<IRental>().lookup("RentalSB", "IRental");
    }

    /**
     * Solicita os IDs necessários ao utilizador via consola para criar uma nova locação/reserva.
     * 
     * @return true se a locação for criada com sucesso, false caso contrário
     */
    public boolean createRental() {
    	if (iRental == null) return false;
    	
    	long clientId = Long.parseLong(InputOutput.readString("ID do Cliente:", Consts.CREATE_RENTAL));
		long vehicleId = Long.parseLong(InputOutput.readString("ID do Veículo:", Consts.CREATE_RENTAL));
		long pickupAgencyId = Long.parseLong(InputOutput.readString("ID da Agência de Retirada:", Consts.CREATE_RENTAL));

		String answer = InputOutput.readString("ID da Agência de Devolução (em branco = mesma da retirada):", Consts.CREATE_RENTAL);
		if (answer == null) return false; // Operação cancelada.

		Long returnAgencyId;
		try {
			returnAgencyId = parseOptionalId(answer);
		} catch (NumberFormatException e) {
			InputOutput.showError("ID de agência inválido", Consts.CREATE_RENTAL);
			return false;
		}
		if (returnAgencyId == null) returnAgencyId = pickupAgencyId;

		// Entidades básicas necessárias para a locação.
		IAgency iAgency = new Lookup<IAgency>().lookup("AgencySB", "IAgency");
		User client = new Lookup<IUser>().lookup("UserSB", "IUser").findById(clientId);
		Vehicle vehicle = new Lookup<IVehicle>().lookup("VehicleSB", "IVehicle").findById(vehicleId);
		Agency pickupAgency = iAgency.findById(pickupAgencyId);
		Agency returnAgency = iAgency.findById(returnAgencyId);

		if (client == null || vehicle == null || pickupAgency == null || returnAgency == null) {
			InputOutput.showInfo("Cliente, Veículo ou Agência inválidos/não encontrados", Consts.CREATE_RENTAL);
		    return false;
		}
		
		// Período da locação informado pelo utilizador.
		LocalDate pickupDate, dueDate;
		try {
			pickupDate = LocalDate.parse(InputOutput.readString("Data de Retirada (dd/MM/aaaa):", Consts.CREATE_RENTAL).trim(), DATE_FORMAT);
			dueDate = LocalDate.parse(InputOutput.readString("Data de Devolução (dd/MM/aaaa):", Consts.CREATE_RENTAL).trim(), DATE_FORMAT);
		} catch (DateTimeParseException | NullPointerException e) {
			InputOutput.showInfo("Data inválida. Utilize o formato dd/MM/aaaa", Consts.CREATE_RENTAL);
			return false;
		}

		String periodError = Rental.validatePeriod(pickupDate, dueDate);
		if (periodError != null) {
			InputOutput.showInfo(periodError, Consts.CREATE_RENTAL);
			return false;
		}

		Rental rental = new Rental(client, vehicle, pickupAgency, returnAgency, pickupDate, dueDate);
		try {
			iRental.create(rental);
		} catch (BusinessException e) {
			InputOutput.showInfo("Erro ao realizar locação: " + e.getMessage(), Consts.CREATE_RENTAL);
			return false;
		}
		
		InputOutput.showInfo("Locação/Reserva realizada com sucesso!", Consts.CREATE_RENTAL);
		return true;
    }
    
    /**
     * Lista todas as locações ativas na consola.
     * 
     * @return true se houver registos e forem exibidos, false caso contrário
     */
    public boolean listActiveRentals() {
    	if (iRental == null) return false;
    	   
    	List<Rental> activeRentalsList = iRental.getActiveRentals();
		if (activeRentalsList == null || activeRentalsList.isEmpty()) {
			InputOutput.showInfo("Nenhuma locação ativa no momento", Consts.LIST_ACTIVE_RENTALS);
			return false;
		}
		
		InputOutput.writeTextArea(null);
		InputOutput.writeTextArea("--- Locações em Andamento ---\n\n");
		for (Rental rental : activeRentalsList) 
			InputOutput.writeTextArea(String.format("%s\n\n", rental));
		
		InputOutput.showTextArea(InputOutput.getTextArea(), Consts.LIST_ACTIVE_RENTALS);
		return true;
    }

    /**
     * Regista a retirada física de um veículo através do ID da locação na consola.
     * 
     * @return true se o registo for bem-sucedido, false caso contrário
     */
    public boolean registerPickup() {
        if (iRental == null) return false;
        
        long rentalId = Long.parseLong(InputOutput.readString("Digite o ID da Locação para registrar a retirada:", Consts.REGISTER_PICKUP));
		try {
			iRental.registerPickup(rentalId);
		} catch (BusinessException e) {
			InputOutput.showInfo("Erro ao processar retirada do veículo: " + e.getMessage(), Consts.CREATE_RENTAL);
			return false;
		}
		
		InputOutput.showInfo("Processo de retirada finalizado", Consts.CREATE_RENTAL);
        return true;
    }

    /**
     * Regista a devolução de um veículo através do ID da locação na consola.
     * 
     * @return true se o registo for bem-sucedido, false caso contrário
     */
    public boolean registerReturn() {
    	if (iRental == null) return false;
        
        long rentalId = Long.parseLong(InputOutput.readString("Digite o ID da Locação para registrar a devolução:", Consts.REGISTER_RETURN));
        Rental rental = iRental.findById(rentalId);
        if (rental == null) {
        	InputOutput.showInfo("Locação não encontrada", Consts.REGISTER_RETURN);
        	return false;
        }

        // Agência onde o veículo foi realmente devolvido (em branco = agência prevista na locação).
        Agency plannedAgency = rental.getReturnAgency();
        String answer = InputOutput.readString(String.format(
        		"Agência prevista para devolução: %s (ID %d)\nID da agência onde o veículo foi devolvido (em branco = agência prevista):",
        		plannedAgency.getName(), plannedAgency.getId()), Consts.REGISTER_RETURN);
        if (answer == null) return false; // Operação cancelada.

        Long returnAgencyId;
        try {
        	returnAgencyId = parseOptionalId(answer);
        } catch (NumberFormatException e) {
        	InputOutput.showError("ID de agência inválido", Consts.REGISTER_RETURN);
        	return false;
        }

        Rental returned;
		try {
			// O servidor transfere o veículo para a agência de devolução.
			returned = iRental.registerReturn(rentalId, returnAgencyId);
		} catch (BusinessException e) {
			InputOutput.showInfo("Erro ao processar devolução do veículo: " + e.getMessage(), Consts.REGISTER_RETURN);
			return false;
		}

		Agency returnAgency = returned.getReturnAgency();
		String message = String.format("Devolução registrada! O veículo %s agora está na agência %s.",
				returned.getVehicle().getPlate(), returnAgency.getName());
		if (!returnAgency.getId().equals(rental.getPickupAgency().getId()))
			message += String.format("\n(Transferido da agência %s)", rental.getPickupAgency().getName());

		InputOutput.showInfo(message, Consts.REGISTER_RETURN);
        return true;
    }

    /**
     * Converte um ID opcional digitado na consola: texto em branco resulta em null.
     *
     * @throws NumberFormatException Se o texto não for um número válido
     */
    private static Long parseOptionalId(String text) {
    	if (text == null || text.isBlank()) return null;
    	return Long.parseLong(text.trim());
    }
    
}