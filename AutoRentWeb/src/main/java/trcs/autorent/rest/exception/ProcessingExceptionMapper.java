package trcs.autorent.rest.exception;

import java.util.Map;

import jakarta.ws.rs.ProcessingException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

/**
 * JSON malformado ou data em formato inválido no corpo da requisição: responde 400
 */
@Provider
public class ProcessingExceptionMapper implements ExceptionMapper<ProcessingException> {

	@Override
	public Response toResponse(ProcessingException e) {
		return Response.status(Response.Status.BAD_REQUEST)
				.entity(Map.of("message", "JSON inválido. Verifique o corpo da requisição (datas no formato yyyy-MM-dd)"))
				.type(MediaType.APPLICATION_JSON).build();
	}
}
