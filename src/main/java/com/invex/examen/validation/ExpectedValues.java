package com.invex.examen.validation;

import com.invex.examen.constant.ValidationMessages;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Describes, for an error message, the kind of value a field expects.
 */
public final class ExpectedValues {

    private ExpectedValues() {
    }

    /**
     * Returns the message that tells what a field of the given type expects.
     *
     * @param type the Java type of the field, may be {@code null}
     * @return a message such as "must be a number, without quotes"
     */
    public static String describe(Class<?> type) {
        if (type == null) {
            return ValidationMessages.INVALID_TYPE;
        }
        if (type.isEnum()) {
            return String.format(ValidationMessages.EXPECTED_ONE_OF, Arrays.stream(type.getEnumConstants())
                    .map(String::valueOf)
                    .collect(Collectors.joining(", ")));
        }
        if (type == Boolean.class || type == boolean.class) {
            return ValidationMessages.EXPECTED_BOOLEAN;
        }
        if (Number.class.isAssignableFrom(type) || type.isPrimitive()) {
            return ValidationMessages.EXPECTED_NUMBER;
        }
        if (type == LocalDate.class) {
            return ValidationMessages.EXPECTED_DATE;
        }
        if (type == String.class) {
            return ValidationMessages.EXPECTED_TEXT;
        }
        return ValidationMessages.INVALID_TYPE;
    }
}
