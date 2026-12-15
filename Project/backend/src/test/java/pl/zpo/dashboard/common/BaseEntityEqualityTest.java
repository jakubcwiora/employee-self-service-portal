package pl.zpo.dashboard.common;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import pl.zpo.dashboard.AbstractIntegrationTest;
import pl.zpo.dashboard.TestData;
import pl.zpo.dashboard.org.Department;
import pl.zpo.dashboard.org.DepartmentRepository;
import pl.zpo.dashboard.org.Role;
import pl.zpo.dashboard.org.User;
import pl.zpo.dashboard.org.UserRepository;

import static org.assertj.core.api.Assertions.assertThat;

class BaseEntityEqualityTest extends AbstractIntegrationTest {

  @Autowired
  private DepartmentRepository departmentRepository;

  @Autowired
  private UserRepository userRepository;

  @Test
  void shouldNotTreatDifferentEntityTypesWithSameIdAsEqual() {
    Department department = departmentRepository.save(TestData.department("Produkcja"));
    User user = userRepository.save(TestData.user("jan.kowalski", department, null, Role.EMPLOYEE));

    assertThat(department.getId()).isEqualTo(user.getId());
    assertThat(department).isNotEqualTo(user);
    assertThat(user).isNotEqualTo(department);
  }
}
