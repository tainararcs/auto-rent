package trcs.autorent.rest.resource;

import java.util.List;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import trcs.autorent.dto.AgencyDTO;
import trcs.autorent.dto.VehicleDTO;
import trcs.autorent.exception.BusinessException;
import trcs.autorent.rest.service.AgenciaRestService;

/**
 * Recurso REST de agências. Faz apenas o mapeamento HTTP e delega ao {@link AgenciaRestService}.
 *
 * <ul>
 *   <li>GET /api/agencias → 200</li>
 *   <li>GET /api/agencias/{id} → 200, 404</li>
 *   <li>GET /api/agencias/{id}/veiculos?status=&amp;categoria= → 200, 400, 404</li>
 * </ul>
 */
@Path("/agencias")
@Produces(MediaType.APPLICATION_JSON)
@RequestScoped
public class AgenciaResource {

	@Inject
	private AgenciaRestService service;

	@GET
	public List<AgencyDTO> listar() {
		return service.listar();
	}

	@GET
	@Path("/{id}")
	public AgencyDTO buscar(@PathParam("id") Long id) throws BusinessException {
		return service.buscar(id);
	}

	@GET
	@Path("/{id}/veiculos")
	public List<VehicleDTO> listarVeiculos(@PathParam("id") Long id,
			@QueryParam("status") String status,
			@QueryParam("categoria") String categoria) throws BusinessException {
		return service.listarVeiculos(id, status, categoria);
	}
}
