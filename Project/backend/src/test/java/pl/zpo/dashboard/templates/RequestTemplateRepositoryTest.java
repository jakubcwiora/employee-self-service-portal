package pl.zpo.dashboard.templates;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import pl.zpo.dashboard.AbstractIntegrationTest;
import pl.zpo.dashboard.TestData;
import pl.zpo.dashboard.org.Role;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RequestTemplateRepositoryTest extends AbstractIntegrationTest {

  @Autowired
  private RequestTemplateRepository requestTemplateRepository;

  @Test
  void shouldPersistAndDeserializeAllFieldDefinitionsAndFixedRolesAsJsonb() {
    var textField = new FieldDefinition.TextField("reason", "Powód", false, 500);
    var dateField = new FieldDefinition.DateField("handoverDate", "Data przekazania obowiązków", true);
    var dateRangeField = new FieldDefinition.DateRangeField("leavePeriod", "Okres urlopu", true, true);
    var selectField = new FieldDefinition.SelectField(
        "leaveType",
        "Rodzaj urlopu",
        true,
        List.of("Wypoczynkowy", "Na żądanie", "Okolicznościowy")
    );

    var template = new RequestTemplate(
        "Wniosek urlopowy (ścieżka stała)",
        "Szablon testowy ze wszystkimi 4 typami pól",
        RequestTemplateKind.LEAVE,
        RequestTemplatePathType.FIXED,
        List.of(Role.HR, Role.BOARD, Role.CEO),
        List.of(textField, dateField, dateRangeField, selectField),
        true,
        TestData.DEFAULT_INSTANT
    );

    RequestTemplate saved = requestTemplateRepository.save(template);
    assertThat(saved.getId()).isNotNull();
    RequestTemplate reloaded = requestTemplateRepository.findById(saved.getId()).orElseThrow();

    assertThat(reloaded.getName()).isEqualTo("Wniosek urlopowy (ścieżka stała)");
    assertThat(reloaded.getDescription()).isEqualTo("Szablon testowy ze wszystkimi 4 typami pól");
    assertThat(reloaded.getKind()).isEqualTo(RequestTemplateKind.LEAVE);
    assertThat(reloaded.getPathType()).isEqualTo(RequestTemplatePathType.FIXED);
    assertThat(reloaded.getFixedRoles()).containsExactly(Role.HR, Role.BOARD, Role.CEO);
    assertThat(reloaded.getFieldDefinitions())
        .containsExactly(textField, dateField, dateRangeField, selectField);
  }

  @Test
  void shouldPersistDefaultPathTemplateWithEmptyFixedRoles() {
    var dateRangeField = new FieldDefinition.DateRangeField("leavePeriod", "Okres urlopu", true, true);
    var template = new RequestTemplate(
        "Wniosek urlopowy",
        null,
        RequestTemplateKind.LEAVE,
        RequestTemplatePathType.DEFAULT,
        null,
        List.of(dateRangeField),
        true,
        TestData.DEFAULT_INSTANT
    );

    RequestTemplate saved = requestTemplateRepository.save(template);
    RequestTemplate reloaded = requestTemplateRepository.findById(saved.getId()).orElseThrow();

    assertThat(reloaded.getPathType()).isEqualTo(RequestTemplatePathType.DEFAULT);
    assertThat(reloaded.getFixedRoles()).isEmpty();
    assertThat(reloaded.getDescription()).isNull();
    assertThat(reloaded.getFieldDefinitions()).containsExactly(dateRangeField);
  }

  @Test
  void shouldUpdateJsonbColumnsAndUpdatedAtWithoutChangingCreatedAt() {
    Instant createdAt = TestData.DEFAULT_INSTANT;
    Instant updatedAt = createdAt.plusSeconds(3600);

    var initialField = new FieldDefinition.DateRangeField("leavePeriod", "Okres urlopu", true, true);
    RequestTemplate saved = requestTemplateRepository.save(new RequestTemplate(
        "Wniosek urlopowy",
        "Wersja początkowa",
        RequestTemplateKind.LEAVE,
        RequestTemplatePathType.DEFAULT,
        null,
        List.of(initialField),
        true,
        createdAt
    ));

    var newField = new FieldDefinition.TextField("justification", "Uzasadnienie", true, 300);
    var newDate = new FieldDefinition.DateField("neededBy", "Potrzebne na dzień", false);
    saved.update(
        "Wniosek o zaświadczenie",
        "Wersja zaktualizowana",
        RequestTemplateKind.ADMINISTRATIVE,
        RequestTemplatePathType.FIXED,
        List.of(Role.HR),
        List.of(newField, newDate),
        updatedAt
    );

    requestTemplateRepository.saveAndFlush(saved);
    RequestTemplate reloaded = requestTemplateRepository.findById(saved.getId()).orElseThrow();

    assertThat(reloaded.getName()).isEqualTo("Wniosek o zaświadczenie");
    assertThat(reloaded.getDescription()).isEqualTo("Wersja zaktualizowana");
    assertThat(reloaded.getKind()).isEqualTo(RequestTemplateKind.ADMINISTRATIVE);
    assertThat(reloaded.getPathType()).isEqualTo(RequestTemplatePathType.FIXED);
    assertThat(reloaded.getFixedRoles()).containsExactly(Role.HR);
    assertThat(reloaded.getFieldDefinitions()).containsExactly(newField, newDate);
    assertThat(reloaded.getCreatedAt()).isEqualTo(createdAt);
    assertThat(reloaded.getUpdatedAt()).isEqualTo(updatedAt);
  }

  @Test
  void shouldFindAllByActiveTrueOrderByNameAsc() {
    var textField = new FieldDefinition.TextField("reason", "Powód", false, 500);

    var inactive = new RequestTemplate(
        "Awans",
        "Nieaktywny szablon",
        RequestTemplateKind.GENERIC,
        RequestTemplatePathType.DEFAULT,
        null,
        List.of(textField),
        false,
        TestData.DEFAULT_INSTANT
    );
    var activeFirst = new RequestTemplate(
        "Bilet służbowy",
        "Aktywny szablon B",
        RequestTemplateKind.FINANCE,
        RequestTemplatePathType.FIXED,
        List.of(Role.HR, Role.BOARD),
        List.of(textField),
        true,
        TestData.DEFAULT_INSTANT
    );
    var activeSecond = new RequestTemplate(
        "Złożenie skargi",
        "Aktywny szablon Z",
        RequestTemplateKind.ADMINISTRATIVE,
        RequestTemplatePathType.FIXED,
        List.of(Role.HR),
        List.of(textField),
        true,
        TestData.DEFAULT_INSTANT
    );

    requestTemplateRepository.saveAll(List.of(activeSecond, activeFirst, inactive));
    var result = requestTemplateRepository.findAllByActiveTrueOrderByNameAsc();

    assertThat(result).containsExactly(activeFirst, activeSecond);
  }

  @Test
  void shouldRejectDuplicateTemplateName() {
    var textField = new FieldDefinition.TextField("reason", "Powód", false, 500);
    var first = new RequestTemplate(
        "Duplikat nazwy",
        "Pierwszy",
        RequestTemplateKind.GENERIC,
        RequestTemplatePathType.FIXED,
        List.of(Role.HR),
        List.of(textField),
        true,
        TestData.DEFAULT_INSTANT
    );
    var second = new RequestTemplate(
        "Duplikat nazwy",
        "Drugi",
        RequestTemplateKind.GENERIC,
        RequestTemplatePathType.FIXED,
        List.of(Role.HR),
        List.of(textField),
        true,
        TestData.DEFAULT_INSTANT
    );

    assertThatThrownBy(() -> requestTemplateRepository.saveAll(List.of(first, second)))
        .isInstanceOf(DataIntegrityViolationException.class);
  }
}
