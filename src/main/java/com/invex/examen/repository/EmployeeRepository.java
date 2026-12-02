package com.invex.examen.repository;

import com.invex.examen.model.entity.Employee;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Data access for {@link Employee}.
 */
public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    /**
     * Case-insensitive partial search. Null filters are ignored and the rest must all match.
     *
     * @param name             text to look for in any of the four name fields
     * @param firstName        text to look for in the first name
     * @param middleName       text to look for in the middle name
     * @param paternalLastName text to look for in the paternal last name
     * @param maternalLastName text to look for in the maternal last name
     * @return matching employees, ordered by last name and first name
     */
    @Query("SELECT e FROM Employee e WHERE "
            + "(:name IS NULL "
            + "  OR LOWER(e.firstName) LIKE LOWER(CONCAT('%', :name, '%')) "
            + "  OR LOWER(e.middleName) LIKE LOWER(CONCAT('%', :name, '%')) "
            + "  OR LOWER(e.paternalLastName) LIKE LOWER(CONCAT('%', :name, '%')) "
            + "  OR LOWER(e.maternalLastName) LIKE LOWER(CONCAT('%', :name, '%'))) "
            + "AND (:firstName IS NULL OR LOWER(e.firstName) LIKE LOWER(CONCAT('%', :firstName, '%'))) "
            + "AND (:middleName IS NULL OR LOWER(e.middleName) LIKE LOWER(CONCAT('%', :middleName, '%'))) "
            + "AND (:paternalLastName IS NULL "
            + "  OR LOWER(e.paternalLastName) LIKE LOWER(CONCAT('%', :paternalLastName, '%'))) "
            + "AND (:maternalLastName IS NULL "
            + "  OR LOWER(e.maternalLastName) LIKE LOWER(CONCAT('%', :maternalLastName, '%'))) "
            + "ORDER BY e.paternalLastName, e.firstName")
    List<Employee> search(@Param("name") String name,
                          @Param("firstName") String firstName,
                          @Param("middleName") String middleName,
                          @Param("paternalLastName") String paternalLastName,
                          @Param("maternalLastName") String maternalLastName);
}
