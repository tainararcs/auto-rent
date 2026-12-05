package trcs.autorent.exception;

import jakarta.ejb.ApplicationException;

/**
 *  O container não a embrulha em EJBException.
 */
@ApplicationException(rollback = true)   
public class BusinessException extends Exception {
    private static final long serialVersionUID = 1L;

    public enum Type { VALIDATION, NOT_FOUND, CONFLICT }

    private final Type type;

    public BusinessException(Type type, String message) {
        super(message);
        this.type = type;
    }

    public BusinessException(String message) {
        this(Type.VALIDATION, message);
    }

    public Type getType() { 
    	return type; 
    }
}