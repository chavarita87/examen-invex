package com.invex.examen.dto;

import static com.invex.examen.constant.EmployeeConstants.NAME_MAX_LENGTH;

import com.invex.examen.constant.ValidationMessages;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.stream.Stream;
import javax.validation.constraints.Size;
import lombok.Builder;

/**
 * Optional filters for the employee search. Every filter sent must match (AND), each one as a
 * case-insensitive partial match. {@code name} looks in all four name fields at once.
 */
@Builder
public record EmployeeSearchCriteria(

        @Parameter(description = "Text to look for in any name field", example = "jua")
        @Size(max = NAME_MAX_LENGTH, message = ValidationMessages.MAX_LENGTH)
        String name,

        @Parameter(description = "Text to look for in the first name", example = "jua")
        @Size(max = NAME_MAX_LENGTH, message = ValidationMessages.MAX_LENGTH)
        String firstName,

        @Parameter(description = "Text to look for in the middle name", example = "car")
        @Size(max = NAME_MAX_LENGTH, message = ValidationMessages.MAX_LENGTH)
        String middleName,

        @Parameter(description = "Text to look for in the paternal last name", example = "per")
        @Size(max = NAME_MAX_LENGTH, message = ValidationMessages.MAX_LENGTH)
        String paternalLastName,

        @Parameter(description = "Text to look for in the maternal last name", example = "lop")
        @Size(max = NAME_MAX_LENGTH, message = ValidationMessages.MAX_LENGTH)
        String maternalLastName) {

    /**
     * Returns a copy with every value trimmed and blank values removed.
     *
     * @return the normalized criteria
     */
    public EmployeeSearchCriteria normalized() {
        return new EmployeeSearchCriteria(clean(name), clean(firstName), clean(middleName),
                clean(paternalLastName), clean(maternalLastName));
    }

    /**
     * Tells whether no filter has a value.
     *
     * @return {@code true} when every filter is null or blank
     */
    public boolean isEmpty() {
        return Stream.of(name, firstName, middleName, paternalLastName, maternalLastName)
                .allMatch(value -> clean(value) == null);
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
