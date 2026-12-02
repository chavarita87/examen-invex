package com.invex.examen.validation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.invex.examen.dto.EmployeeRequest;
import com.invex.examen.dto.EmployeeUpdateRequest;
import com.invex.examen.exception.InvalidFieldTypesException;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.util.StreamUtils;

class RequestBodyTypeCheckerTest {

    private static final Type EMPLOYEE_LIST = new ParameterizedTypeReference<List<EmployeeRequest>>() {
    }.getType();
    private static final Type STRING_SET = new ParameterizedTypeReference<Set<String>>() {
    }.getType();

    private final RequestBodyTypeChecker checker = new RequestBodyTypeChecker(new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .configure(MapperFeature.ALLOW_COERCION_OF_SCALARS, false));

    @Test
    @DisplayName("supports records and lists of records only")
    void supportsRecordsOnly() {
        assertThat(supports(EmployeeUpdateRequest.class)).isTrue();
        assertThat(supports(EMPLOYEE_LIST)).isTrue();
        assertThat(supports(String.class)).isFalse();
        assertThat(supports(STRING_SET)).isFalse();
        assertThat(supports(List.class)).isFalse();
    }

    @Test
    @DisplayName("reports every field with a wrong type")
    void reportsEveryWrongField() {
        assertThatThrownBy(() -> read("{\"age\":\"31\",\"active\":\"yes\",\"firstName\":null}",
                EmployeeUpdateRequest.class))
                .isInstanceOfSatisfying(InvalidFieldTypesException.class, ex -> assertThat(ex.getFieldErrors())
                        .extracting(error -> error.field())
                        .containsExactly("age", "active"));
    }

    @Test
    @DisplayName("passes the same body through when every field is valid or the JSON is not readable")
    void passesBodyThrough() throws IOException {
        for (String body : List.of("{\"age\":31}", "[{\"age\":31}, 5]", "{not json", "null", "\"text\"")) {
            Type type = body.startsWith("[") ? EMPLOYEE_LIST : EmployeeUpdateRequest.class;
            HttpInputMessage result = read(body, type);
            assertThat(StreamUtils.copyToString(result.getBody(), StandardCharsets.UTF_8)).isEqualTo(body);
            assertThat(result.getHeaders()).isNotNull();
        }
    }

    private boolean supports(Type type) {
        return checker.supports(null, type, MappingJackson2HttpMessageConverter.class);
    }

    private HttpInputMessage read(String body, Type type) throws IOException {
        MockHttpInputMessage message = new MockHttpInputMessage(body.getBytes(StandardCharsets.UTF_8));
        return checker.beforeBodyRead(message, null, type, MappingJackson2HttpMessageConverter.class);
    }
}
