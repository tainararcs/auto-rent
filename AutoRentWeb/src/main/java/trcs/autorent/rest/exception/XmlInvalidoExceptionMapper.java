package trcs.autorent.rest.exception;

import java.util.Map;

import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import jakarta.xml.bind.UnmarshalException;

/**
 * XML malformado no corpo da requisição (ex.: importação de veículos): responde 400.
 */
@Provider
public class XmlInvalidoExceptionMapper implements ExceptionMapper<UnmarshalException> {

	@Override
	public Response toResponse(UnmarshalException e) {
		return Response.status(Response.Status.BAD_REQUEST)
				.entity(Map.of("message", "XML inválido. Verifique a estrutura do arquivo (<frota><veiculo>...</veiculo></frota>)"))
				.type(MediaType.APPLICATION_JSON).build();
	}
}
