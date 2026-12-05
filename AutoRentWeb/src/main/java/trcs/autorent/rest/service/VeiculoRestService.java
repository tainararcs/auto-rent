package trcs.autorent.rest.service;

import java.util.List;

import jakarta.ejb.EJB;
import jakarta.enterprise.context.ApplicationScoped;
import trcs.autorent.dto.VehicleDTO;
import trcs.autorent.enums.VehicleCategory;
import trcs.autorent.enums.VehicleStatus;
import trcs.autorent.exception.BusinessException;
import trcs.autorent.exception.BusinessException.Type;
import trcs.autorent.model.Vehicle;
import trcs.autorent.rest.mapper.VehicleMapper;
import trcs.autorent.sessionbean.IAgency;
import trcs.autorent.sessionbean.IVehicle;

/**
 * Camada de serviço REST para veículos: delega aos EJBs — onde estão as regras de negócio —
 * e converte o resultado em DTO.
 */
@ApplicationScoped
public class VeiculoRestService {

	@EJB
	private IVehicle iVehicle;

	@EJB
	private IAgency iAgency;

	/**
	 * Lista veículos com filtros opcionais e combináveis. Sem filtros, retorna todos.
	 */
	public List<VehicleDTO> listar(Long agenciaId, String categoria, String status) throws BusinessException {
		VehicleCategory category = VehicleMapper.toEnum(VehicleCategory.class, categoria);
		VehicleStatus vehicleStatus = VehicleMapper.toEnum(VehicleStatus.class, status);

		if (agenciaId != null && iAgency.findById(agenciaId) == null)
			throw new BusinessException(Type.NOT_FOUND, "Agência " + agenciaId + " não encontrada");

		return iVehicle.search(agenciaId, category, vehicleStatus).stream().map(VehicleMapper::toDTO).toList();
	}

	public VehicleDTO buscar(Long id) throws BusinessException {
		Vehicle vehicle = iVehicle.findById(id);
		if (vehicle == null) throw new BusinessException(Type.NOT_FOUND, "Veículo " + id + " não encontrado");

		return VehicleMapper.toDTO(vehicle);
	}

	public VehicleDTO cadastrar(VehicleDTO dto) throws BusinessException {
		return VehicleMapper.toDTO(iVehicle.create(VehicleMapper.toEntity(dto)));
	}

	public VehicleDTO atualizar(Long id, VehicleDTO dto) throws BusinessException {
		Vehicle vehicle = VehicleMapper.toEntity(dto);
		vehicle.setId(id); // O ID vem da URL, não do corpo.
		return VehicleMapper.toDTO(iVehicle.update(vehicle));
	}
}
