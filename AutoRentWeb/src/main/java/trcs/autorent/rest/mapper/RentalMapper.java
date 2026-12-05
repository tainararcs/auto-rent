package trcs.autorent.rest.mapper;

import trcs.autorent.dto.RentalDTO;
import trcs.autorent.dto.RentalRequestDTO;
import trcs.autorent.exception.BusinessException;
import trcs.autorent.model.Agency;
import trcs.autorent.model.Rental;
import trcs.autorent.model.User;
import trcs.autorent.model.Vehicle;

/**
 * Converte entre a entidade {@link Rental} e os DTOs expostos pela API.
 */
public final class RentalMapper {

	private RentalMapper() {}

	/**
	 * 
	 * @param rental
	 * @return
	 */
	public static RentalDTO toDTO(Rental rental) {
		if (rental == null) return null;

		RentalDTO dto = new RentalDTO();
		dto.setId(rental.getId());

		if (rental.getClient() != null) {
			dto.setClienteId(rental.getClient().getId());
			dto.setClienteNome(rental.getClient().getName());
		}

		dto.setVeiculo(VehicleMapper.toDTO(rental.getVehicle()));
		dto.setAgenciaRetirada(AgencyMapper.toDTO(rental.getPickupAgency()));
		dto.setAgenciaDevolucao(AgencyMapper.toDTO(rental.getReturnAgency()));
		dto.setDataRetirada(rental.getPickupDate());
		dto.setDataPrevDevolucao(rental.getDueDate());
		dto.setDataRetiradaEfetiva(rental.getActualPickupDate());
		dto.setDataDevolucao(rental.getReturnDate());
		dto.setStatus(rental.getStatus() != null ? rental.getStatus().name() : null);
		dto.setValorTotal(rental.getTotalValue());
		return dto;
	}

	/**
	 * Cria a locação a partir da requisição, preenchendo cliente, veículo e agências apenas
	 * com os IDs. O EJB carrega as entidades reais, valida as regras e calcula o valor total.
	 *
	 * @throws BusinessException se o corpo da requisição não foi informado
	 */
	public static Rental toEntity(RentalRequestDTO dto) throws BusinessException {
		if (dto == null) throw new BusinessException("Informe os dados da locação");

		Rental rental = new Rental();
		rental.setClient(userRef(dto.getClienteId()));
		rental.setVehicle(vehicleRef(dto.getVeiculoId()));
		rental.setPickupAgency(agencyRef(dto.getAgenciaRetiradaId()));
		rental.setReturnAgency(agencyRef(dto.getAgenciaDevolucaoId()));
		rental.setPickupDate(dto.getDataRetirada());
		rental.setDueDate(dto.getDataPrevDevolucao());
		return rental;
	}

	/**
	 * 
	 * @param id
	 * @return
	 */
	private static User userRef(Long id) {
		if (id == null) return null;
		User user = new User();
		user.setId(id);
		return user;
	}

	/**
	 * 
	 * @param id
	 * @return
	 */
	private static Vehicle vehicleRef(Long id) {
		if (id == null) return null;
		Vehicle vehicle = new Vehicle();
		vehicle.setId(id);
		return vehicle;
	}

	/**
	 * 
	 * @param id
	 * @return
	 */
	private static Agency agencyRef(Long id) {
		if (id == null) return null;
		Agency agency = new Agency();
		agency.setId(id);
		return agency;
	}
}
