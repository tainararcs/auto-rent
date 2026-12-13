package trcs.autorent.graphql.controller;

import java.util.List;

import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import trcs.autorent.dto.FleetDashboardDTO;
import trcs.autorent.dto.RentalDTO;
import trcs.autorent.dto.VehicleDTO;
import trcs.autorent.enums.VehicleCategory;
import trcs.autorent.enums.VehicleStatus;
import trcs.autorent.exception.BusinessException;
import trcs.autorent.exception.BusinessException.Type;
import trcs.autorent.graphql.input.VehicleFilter;
import trcs.autorent.mapper.RentalMapper;
import trcs.autorent.mapper.VehicleMapper;
import trcs.autorent.sessionbean.IAgency;
import trcs.autorent.sessionbean.IFleet;
import trcs.autorent.sessionbean.IRental;
import trcs.autorent.sessionbean.IVehicle;

/**
 * GraphQL resolvers. The business rules live in the remote EJBs; each resolver only
 * converts arguments, calls the EJB and maps the result to the DTOs exposed by the schema.
 * GraphQL field names come from the assignment's contract (schema.graphqls).
 */
@Controller
public class AutoRentController {

	private final IVehicle vehicleBean;
	private final IAgency agencyBean;
	private final IRental rentalBean;
	private final IFleet fleetBean;

	public AutoRentController(IVehicle vehicleBean, IAgency agencyBean, IRental rentalBean, IFleet fleetBean) {
		this.vehicleBean = vehicleBean;
		this.agencyBean = agencyBean;
		this.rentalBean = rentalBean;
		this.fleetBean = fleetBean;
	}

	@QueryMapping(name = "veiculoByPlaca")
	public VehicleDTO findVehicleByPlate(@Argument("placa") String plate) throws BusinessException {
		if (plate.isBlank()) throw new BusinessException("Informe a placa do veículo");
		return VehicleMapper.toDTO(vehicleBean.findByPlate(plate));
	}

	/** Available vehicles; both filters are optional and combinable. */
	@QueryMapping(name = "veiculosDisponiveis")
	public List<VehicleDTO> findAvailableVehicles(@Argument("filtro") VehicleFilter filter) throws BusinessException {
		Long agencyId = (filter != null) ? filter.agenciaId() : null;
		VehicleCategory category = VehicleMapper.toEnum(VehicleCategory.class, (filter != null) ? filter.categoria() : null);

		if (agencyId != null && agencyBean.findById(agencyId) == null)
			throw new BusinessException(Type.NOT_FOUND, "Agência " + agencyId + " não encontrada");

		return vehicleBean.search(agencyId, category, VehicleStatus.AVAILABLE).stream().map(VehicleMapper::toDTO).toList();
	}

	@QueryMapping(name = "locacoesAtivasCliente")
	public List<RentalDTO> findActiveRentals(@Argument("clienteId") Long clientId) throws BusinessException {
		return rentalBean.getActiveRentalsByUser(clientId).stream().map(RentalMapper::toDTO).toList();
	}

	/** One remote call, resolved by the EJB with a single aggregated query. */
	@QueryMapping(name = "dashboardFrota")
	public FleetDashboardDTO getFleetDashboard() {
		return fleetBean.getDashboard();
	}

	@MutationMapping(name = "cadastrarVeiculo")
	public VehicleDTO createVehicle(@Argument("veiculo") VehicleDTO vehicle) throws BusinessException {
		return VehicleMapper.toDTO(vehicleBean.create(VehicleMapper.toEntity(vehicle)));
	}

	@MutationMapping(name = "alterarStatusVeiculo")
	public VehicleDTO changeVehicleStatus(@Argument("veiculoId") Long vehicleId, @Argument("status") String status) throws BusinessException {
		return VehicleMapper.toDTO(vehicleBean.changeStatus(vehicleId, VehicleMapper.toEnum(VehicleStatus.class, status)));
	}
}
