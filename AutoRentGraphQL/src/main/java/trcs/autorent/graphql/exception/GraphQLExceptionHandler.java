package trcs.autorent.graphql.exception;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.graphql.data.method.annotation.GraphQlExceptionHandler;
import org.springframework.graphql.execution.ErrorType;
import graphql.GraphqlErrorBuilder;
import org.springframework.web.bind.annotation.ControllerAdvice;

import graphql.ErrorClassification;
import graphql.GraphQLError;
import graphql.schema.DataFetchingEnvironment;
import jakarta.ejb.EJBException;
import trcs.autorent.exception.BusinessException;

/**
 * Converts EJB exceptions into GraphQL errors. {@code extensions.code} mirrors the REST
 * status codes: VALIDATION (400) → BAD_REQUEST, NOT_FOUND (404) → NOT_FOUND, CONFLICT (409) → CONFLICT.
 */
@ControllerAdvice
public class GraphQLExceptionHandler {

	private static final Logger LOG = LoggerFactory.getLogger(GraphQLExceptionHandler.class);

	/** Spring's {@link ErrorType} has no CONFLICT. */
	private enum AutoRentErrorType implements ErrorClassification { CONFLICT }

	@GraphQlExceptionHandler
	public GraphQLError handleBusiness(BusinessException e, DataFetchingEnvironment env) {
		ErrorClassification type = switch (e.getType()) {
			case NOT_FOUND -> ErrorType.NOT_FOUND;
			case CONFLICT -> AutoRentErrorType.CONFLICT;
			default -> ErrorType.BAD_REQUEST;
		};
		return error(env, type, e.getMessage());
	}

	/** Failures in the remote call itself (WildFly down, EJB not deployed...). */
	@GraphQlExceptionHandler
	public GraphQLError handleEjb(EJBException e, DataFetchingEnvironment env) {
		LOG.error("Remote EJB invocation failed", e);
		return error(env, ErrorType.INTERNAL_ERROR, "Falha ao comunicar com o servidor AutoRent (EJB)");
	}

	/** Both classifications are enums, so toString() is the constant name used as extensions.code. */
	private static GraphQLError error(DataFetchingEnvironment env, ErrorClassification type, String message) {
		return GraphqlErrorBuilder.newError(env).errorType(type).message(message).extensions(Map.of("code", type.toString())).build();
	}
}
