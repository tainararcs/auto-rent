package trcs.autorent.rest.resource;

import java.util.List;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import trcs.autorent.dto.RentalDTO;
import trcs.autorent.exception.BusinessException;
import trcs.autorent.rest.service.LocacaoRestService;

/**
 * Recurso REST de clientes. Expõe apenas a consulta de locações de um cliente:
 * GET /api/clientes/{id}/locacoes → 200, 404.
 */
@Path("/clientes")
@Produces(MediaType.APPLICATION_JSON)
@RequestScoped
public class ClienteResource {

	@Inject
	private LocacaoRestService locacaoService;

	@GET
	@Path("/{id}/locacoes")
	public List<RentalDTO> listarLocacoes(@PathParam("id") Long id) throws BusinessException {
		return locacaoService.listarPorCliente(id);
	}
}
