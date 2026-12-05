package trcs.autorent.rest.mapper;

import java.util.Arrays;

import trcs.autorent.dto.VehicleDTO;
import trcs.autorent.enums.VehicleCategory;
import trcs.autorent.exception.BusinessException;
import trcs.autorent.model.Agency;
import trcs.autorent.model.Vehicle;

/**
 * Converte entre a entidade {@link Vehicle} e o {@link VehicleDTO} exposto pela API.
 */
public final class VehicleMapper {

	private VehicleMapper() {}

	/**
	 * 
	 * @param vehicle
	 * @return
	 */
	public static VehicleDTO toDTO(Vehicle vehicle) {
		if (vehicle == null) return null;

		VehicleDTO dto = new VehicleDTO();
		dto.setId(vehicle.getId());
		dto.setPlaca(vehicle.getPlate());
		dto.setMarca(vehicle.getBrand());
		dto.setModelo(vehicle.getModel());
		dto.setAno(vehicle.getYear());
		dto.setCategoria(vehicle.getCategory() != null ? vehicle.getCategory().name() : null);
		dto.setValorDiaria(vehicle.getDailyRate());
		dto.setStatus(vehicle.getStatus() != null ? vehicle.getStatus().name() : null);

		if (vehicle.getAgency() != null) {
			dto.setAgenciaId(vehicle.getAgency().getId());
			dto.setAgencia(AgencyMapper.toDTO(vehicle.getAgency()));
		}
		return dto;
	}

	/**
	 * Cria a entidade a partir do DTO de entrada. O status não é copiado (é definido pelo EJB)
	 * e a agência é enviada apenas com o ID, pois o EJB carrega e valida a agência real.
	 *
	 * @throws BusinessException se a categoria informada for inválida
	 */
	public static Vehicle toEntity(VehicleDTO dto) throws BusinessException {
		if (dto == null) throw new BusinessException("Informe os dados do veículo");

		Vehicle vehicle = new Vehicle();
		vehicle.setPlate(dto.getPlaca());
		vehicle.setBrand(dto.getMarca());
		vehicle.setModel(dto.getModelo());
		vehicle.setYear(dto.getAno());
		vehicle.setCategory(toEnum(VehicleCategory.class, dto.getCategoria()));
		vehicle.setDailyRate(dto.getValorDiaria());
		
		if (dto.getAgenciaId() != null) {
			Agency agency = new Agency();
			agency.setId(dto.getAgenciaId());
			vehicle.setAgency(agency);
		}
		
		return vehicle;
	}

	/**
	 * Converte o texto recebido na constante do enum (ex.: "CAR", "AVAILABLE").
	 * Texto vazio resulta em null (campo/filtro não informado).
	 *
	 * @throws BusinessException 400 se o valor não existir no enum
	 */
	public static <E extends Enum<E>> E toEnum(Class<E> type, String value) throws BusinessException {
		if (value == null || value.isBlank()) return null;
		try {
			return Enum.valueOf(type, value.trim().toUpperCase());
		} catch (IllegalArgumentException e) {
			throw new BusinessException(String.format("Valor inválido: %s\nValores aceitos: ", value, Arrays.toString(type.getEnumConstants())));
		}
	}
}
