package trcs.autorent.rest.service;

import java.util.List;

import jakarta.ejb.EJB;
import jakarta.enterprise.context.ApplicationScoped;
import trcs.autorent.dto.AgencyDTO;
import trcs.autorent.dto.VehicleDTO;
import trcs.autorent.enums.VehicleCategory;
import trcs.autorent.enums.VehicleStatus;
import trcs.autorent.exception.BusinessException;
import trcs.autorent.exception.BusinessException.Type;
import trcs.autorent.model.Agency;
import trcs.autorent.rest.mapper.AgencyMapper;
import trcs.autorent.rest.mapper.VehicleMapper;
import trcs.autorent.sessionbean.IAgency;
import trcs.autorent.sessionbean.IVehicle;

/**
 * Camada de serviço REST para agências: delega aos EJBs e converte as entidades em DTOs.
 */
@ApplicationScoped
public class AgenciaRestService {

	@EJB
	private IAgency iAgency;

	@EJB
	private IVehicle iVehicle;

	public List<AgencyDTO> listar() {
		return iAgency.listAll().stream().map(AgencyMapper::toDTO).toList();
	}

	public AgencyDTO buscar(Long id) throws BusinessException {
		Agency agency = iAgency.findById(id);
		if (agency == null) throw new BusinessException(Type.NOT_FOUND, "Agência " + id + " não encontrada");

		return AgencyMapper.toDTO(agency);
	}

	/**
	 * Lista os veículos de uma agência com filtros opcionais de status e categoria.
	 */
	public List<VehicleDTO> listarVeiculos(Long id, String status, String categoria) throws BusinessException {
		buscar(id); // 404 se a agência não existir.

		VehicleCategory category = VehicleMapper.toEnum(VehicleCategory.class, categoria);
		VehicleStatus vehicleStatus = VehicleMapper.toEnum(VehicleStatus.class, status);

		return iVehicle.search(id, category, vehicleStatus).stream().map(VehicleMapper::toDTO).toList();
	}
}
