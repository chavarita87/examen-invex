package com.invex.examen.exception;

import com.invex.examen.dto.ErrorResponse.FieldErrorDetail;
import java.util.List;
import lombok.Getter;

/**
 * Thrown when one or more fields of the request body have a value of the wrong type.
 */
@Getter
public class InvalidFieldTypesException extends RuntimeException {

    private final transient List<FieldErrorDetail> fieldErrors;

    public InvalidFieldTypesException(List<FieldErrorDetail> fieldErrors) {
        super("Invalid field types: " + fieldErrors);
        this.fieldErrors = List.copyOf(fieldErrors);
    }
}
