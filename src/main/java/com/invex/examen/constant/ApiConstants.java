package com.invex.examen.constant;

import java.util.Set;

/**
 * Constants for the REST API: paths and query parameters.
 */
public final class ApiConstants {

    public static final String EMPLOYEES_PATH = "/employees";
    public static final String ID_PATH = "/{id}";
    public static final String SEARCH_PATH = "/search";
    public static final Set<String> SEARCH_PARAMS = Set.of(
            "name", "firstName", "middleName", "paternalLastName", "maternalLastName");

    private ApiConstants() {
    }
}
