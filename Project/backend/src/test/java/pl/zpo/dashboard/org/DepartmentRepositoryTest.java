package pl.zpo.dashboard.org;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import pl.zpo.dashboard.AbstractIntegrationTest;
import pl.zpo.dashboard.TestData;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Wzorzec testu repozytorium na prawdziwej bazie PostgreSQL (Testcontainers).
 * Celowo nie oznaczamy klasy @Transactional, aby testować rzeczywiste zatwierdzanie transakcji,
 * ograniczenia bazy danych (UNIQUE/CHECK) oraz granice leniwego ładowania (LAZY).
 */
class DepartmentRepositoryTest extends AbstractIntegrationTest {

    @Autowired
    private DepartmentRepository departmentRepository;

    @BeforeEach
    void cleanUp() {
        departmentRepository.deleteAll();
    }

    @Test
    void shouldSaveAndFindDepartmentByIdAndNameIgnoreCase() {
        Department saved = departmentRepository.save(TestData.department("Produkcja"));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getName()).isEqualTo("Produkcja");
        assertThat(saved.getCreatedAt()).isEqualTo(TestData.DEFAULT_INSTANT);

        Optional<Department> found = departmentRepository.findByNameIgnoreCase("produkcja");
        assertThat(found).isPresent();
        assertThat(found.get()).isEqualTo(saved);
        assertThat(found.get().getName()).isEqualTo("Produkcja");
        assertThat(departmentRepository.existsByNameIgnoreCase("PRODUKCJA")).isTrue();
    }

    @Test
    void shouldTreatTwoUnsavedDepartmentsAsNotEqual() {
        Department first = TestData.department("Kadry");
        Department second = TestData.department("Kadry");

        assertThat(first).isNotEqualTo(second);
    }

    @Test
    void shouldRejectDuplicateDepartmentNameWithDatabaseConstraint() {
        departmentRepository.save(TestData.department("Kadry"));

        assertThatThrownBy(() -> departmentRepository.saveAndFlush(TestData.department("Kadry")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t\n"})
    void shouldRejectBlankDepartmentName(String invalidName) {
        assertThatThrownBy(() -> TestData.department(invalidName))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
