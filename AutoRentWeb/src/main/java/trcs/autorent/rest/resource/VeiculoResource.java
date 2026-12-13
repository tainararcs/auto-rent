package trcs.autorent.rest.resource;

import java.net.URI;
import java.util.List;
import java.util.Map;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.FormParam;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import trcs.autorent.dto.FrotaDTO;
import trcs.autorent.dto.VehicleDTO;
import trcs.autorent.exception.BusinessException;
import trcs.autorent.rest.service.VeiculoRestService;

/**
 * Recurso REST de veículos. Faz apenas o mapeamento HTTP e delega ao {@link VeiculoRestService}.
 *
 * <ul>
 *   <li>POST /api/veiculos (formulário HTML) → 201, 400, 404, 409</li>
 *   <li>GET  /api/veiculos/{id} → 200, 404</li>
 *   <li>PUT  /api/veiculos/{id} (JSON) → 200, 400, 404, 409</li>
 *   <li>GET  /api/veiculos?agencia=&amp;categoria=&amp;status= → 200, 400, 404</li>
 *   <li>POST /api/veiculos/importacao (XML ou JSON) → 200 com relatório, 400</li>
 * </ul>
 */
@Path("/veiculos")
@Produces(MediaType.APPLICATION_JSON)
@RequestScoped
public class VeiculoResource {

	@Inject
	private VeiculoRestService service;

	@GET
	public List<VehicleDTO> listar(@QueryParam("agencia") Long agencia,
			@QueryParam("categoria") String categoria,
			@QueryParam("status") String status) throws BusinessException {
		return service.listar(agencia, categoria, status);
	}

	@GET
	@Path("/{id}")
	public VehicleDTO buscar(@PathParam("id") Long id) throws BusinessException {
		return service.buscar(id);
	}

	/**
	 * Cadastro de veículo enviado por formulário HTML (application/x-www-form-urlencoded).
	 */
	@POST
	@Consumes(MediaType.APPLICATION_FORM_URLENCODED)
	public Response cadastrar(@FormParam("placa") String placa,
			@FormParam("marca") String marca,
			@FormParam("modelo") String modelo,
			@FormParam("ano") Long ano,
			@FormParam("categoria") String categoria,
			@FormParam("valorDiaria") Double valorDiaria,
			@FormParam("agenciaId") Long agenciaId,
			@Context UriInfo uriInfo) throws BusinessException {

		VehicleDTO dto = new VehicleDTO();
		dto.setPlaca(placa);
		dto.setMarca(marca);
		dto.setModelo(modelo);
		dto.setAno(ano);
		dto.setCategoria(categoria);
		dto.setValorDiaria(valorDiaria);
		dto.setAgenciaId(agenciaId);

		VehicleDTO saved = service.cadastrar(dto);
		URI location = uriInfo.getAbsolutePathBuilder().path(String.valueOf(saved.getId())).build();
		return Response.created(location).entity(saved).build();   // 201
	}

	/**
	 * Importação de veículos de parceiros (Parte 3). Aceita o arquivo em XML ou JSON e devolve
	 * 200 com o relatório (placas criadas, ignoradas e erros).
	 */
	@POST
	@Path("/importacao")
	@Consumes({ MediaType.APPLICATION_XML, MediaType.APPLICATION_JSON })
	public Map<String, List<String>> importar(FrotaDTO frota) throws BusinessException {
		return service.importar(frota);
	}

	@PUT
	@Path("/{id}")
	@Consumes(MediaType.APPLICATION_JSON)
	public VehicleDTO atualizar(@PathParam("id") Long id, VehicleDTO dto) throws BusinessException {
		return service.atualizar(id, dto);
	}
}
