package com.invex.examen.validation;

import static org.assertj.core.api.Assertions.assertThat;

import com.invex.examen.model.enums.Gender;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class ExpectedValuesTest {

    static Stream<Arguments> types() {
        return Stream.of(
                Arguments.of(null, "has an invalid value or type"),
                Arguments.of(Gender.class, "must be one of: MALE, FEMALE, OTHER"),
                Arguments.of(Boolean.class, "must be true or false, without quotes"),
                Arguments.of(boolean.class, "must be true or false, without quotes"),
                Arguments.of(Integer.class, "must be a number, without quotes"),
                Arguments.of(int.class, "must be a number, without quotes"),
                Arguments.of(LocalDate.class, "must be a date in the format dd-MM-yyyy"),
                Arguments.of(String.class, "must be text"),
                Arguments.of(List.class, "has an invalid value or type"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("types")
    @DisplayName("describes the value each type expects")
    void describesExpectedValue(Class<?> type, String expected) {
        assertThat(ExpectedValues.describe(type)).isEqualTo(expected);
    }
}
