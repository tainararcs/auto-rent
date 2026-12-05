package trcs.autorent.rest.exception;

import java.util.Map;

import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import trcs.autorent.exception.BusinessException;

/**
 * Converte as violações de regra de negócio lançadas pelos EJBs em respostas HTTP:
 * VALIDATION → 400, NOT_FOUND → 404 e CONFLICT → 409.
 */
@Provider
public class BusinessExceptionMapper implements ExceptionMapper<BusinessException> {

    @Override
    public Response toResponse(BusinessException e) {
        Response.Status status = switch (e.getType()) {
            case NOT_FOUND -> Response.Status.NOT_FOUND;
            case CONFLICT -> Response.Status.CONFLICT;
            default -> Response.Status.BAD_REQUEST;
        };

        return Response.status(status).entity(Map.of("message", e.getMessage())).type(MediaType.APPLICATION_JSON).build();
    }
}
