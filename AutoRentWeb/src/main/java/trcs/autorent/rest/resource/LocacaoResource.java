package trcs.autorent.rest.resource;

import java.net.URI;
import java.util.Map;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import trcs.autorent.dto.RentalDTO;
import trcs.autorent.dto.RentalRequestDTO;
import trcs.autorent.exception.BusinessException;
import trcs.autorent.rest.service.LocacaoRestService;

/**
 * Recurso REST de locações. Faz apenas o mapeamento HTTP e delega ao {@link LocacaoRestService}.
 *
 * <ul>
 *   <li>POST  /api/locacoes → 201, 400, 404, 409</li>
 *   <li>GET   /api/locacoes/{id} → 200, 404</li>
 *   <li>PATCH /api/locacoes/{id}/retirada → 200, 404, 409</li>
 *   <li>PATCH /api/locacoes/{id}/devolucao?agenciaDevolucaoId= → 200, 404, 409</li>
 *   <li>POST  /api/locacoes/atrasos/verificacao → 200 (publica as notificações de atraso pendentes)</li>
 * </ul>
 */
@Path("/locacoes")
@Produces(MediaType.APPLICATION_JSON)
@RequestScoped
public class LocacaoResource {

	@Inject
	private LocacaoRestService service;

	@Context
	private UriInfo uriInfo;

	@POST
	@Consumes(MediaType.APPLICATION_JSON)
	public Response registrar(RentalRequestDTO dto) throws BusinessException {
		RentalDTO saved = service.registrar(dto);
		URI location = uriInfo.getAbsolutePathBuilder().path(String.valueOf(saved.getId())).build();
		return Response.created(location).entity(saved).build();
	}

	@GET
	@Path("/{id}")
	public RentalDTO buscar(@PathParam("id") Long id) throws BusinessException {
		return service.buscar(id);
	}

	@PATCH
	@Path("/{id}/retirada")
	public RentalDTO registrarRetirada(@PathParam("id") Long id) throws BusinessException {
		return service.registrarRetirada(id);
	}

	/**
	 * A agência onde o veículo foi devolvido vem pela URL: {@code ?agenciaDevolucaoId=2}.
	 * Se não for informada, usa a agência de devolução prevista na locação.
	 */
	@PATCH
	@Path("/{id}/devolucao")
	public RentalDTO registrarDevolucao(@PathParam("id") Long id, 
			@QueryParam("agenciaDevolucaoId") Long agenciaDevolucaoId) throws BusinessException {
		return service.registrarDevolucao(id, agenciaDevolucaoId);
	}

	/**
	 * Verificação explícita de atrasos: publica uma notificação (mensageria) para cada locação
	 * em atraso ainda não notificada. A mesma verificação roda de hora em hora no servidor.
	 */
	@POST
	@Path("/atrasos/verificacao")
	public Map<String, Integer> verificarAtrasos() {
		return Map.of("notificacoesPublicadas", service.verificarAtrasos());
	}
}
