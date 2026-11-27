package com.invex.examen.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.invex.examen.model.entity.Employee;
import com.invex.examen.model.enums.Gender;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
class EmployeeRepositoryTest {

    @Autowired
    private EmployeeRepository repository;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
        repository.saveAll(List.of(
                employee("Juan", "Carlos", "Perez", "Lopez"),
                employee("Maria", null, "Gonzalez", "Juarez"),
                employee("Pedro", null, "Ramirez", null)));
    }

    @Test
    @DisplayName("save assigns id, creation timestamp and active flag by default")
    void saveAssignsGeneratedValues() {
        Employee saved = repository.save(employee("Ana", null, "Torres", "Diaz"));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getActive()).isTrue();
    }

    @Test
    @DisplayName("search by name matches partially in any name field and ignores case")
    void searchByNameIsPartialAndCaseInsensitive() {
        assertThat(search("JUA", null, null, null, null)).containsExactly("Maria", "Juan");
        assertThat(search("carl", null, null, null, null)).containsExactly("Juan");
        assertThat(search("ramir", null, null, null, null)).containsExactly("Pedro");
    }

    @Test
    @DisplayName("search by field only looks in that field")
    void searchByFieldLooksInThatField() {
        assertThat(search(null, "jua", null, null, null)).containsExactly("Juan");
        assertThat(search(null, null, null, null, "jua")).containsExactly("Maria");
    }

    @Test
    @DisplayName("search requires every filter sent to match")
    void searchCombinesFiltersWithAnd() {
        assertThat(search("jua", null, "car", "per", null)).containsExactly("Juan");
        assertThat(search(null, "jua", "car", "gonz", null)).isEmpty();
    }

    @Test
    @DisplayName("search returns an empty list when nothing matches")
    void searchWithoutMatches() {
        assertThat(search("xyz", null, null, null, null)).isEmpty();
    }

    private List<String> search(String name, String firstName, String middleName, String paternal,
                                String maternal) {
        return repository.search(name, firstName, middleName, paternal, maternal).stream()
                .map(Employee::getFirstName)
                .toList();
    }

    private static Employee employee(String firstName, String middleName, String paternal, String maternal) {
        return Employee.builder()
                .firstName(firstName)
                .middleName(middleName)
                .paternalLastName(paternal)
                .maternalLastName(maternal)
                .age(30)
                .gender(Gender.OTHER)
                .birthDate(LocalDate.of(1995, 1, 15))
                .position("Developer")
                .build();
    }
}
