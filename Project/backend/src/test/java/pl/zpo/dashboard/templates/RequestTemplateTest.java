package pl.zpo.dashboard.templates;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import pl.zpo.dashboard.org.Role;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Testy jednostkowe domeny szablonów (czysta Java, bez Springa i bez bazy).
 */
class RequestTemplateTest {

  private static final Instant CREATED_AT = Instant.parse("2026-01-01T08:00:00Z");

  @Test
  void shouldRejectDuplicateFieldKeys() {
    var first = new FieldDefinition.TextField("reason", "Powód", false, 500);
    var duplicate = new FieldDefinition.TextField("reason", "Duplikat", false, 500);

    assertThatThrownBy(() -> new RequestTemplate(
        "Wniosek ogólny",
        "Szablon testowy ze zduplikowanym kluczem",
        RequestTemplateKind.GENERIC,
        RequestTemplatePathType.FIXED,
        List.of(Role.HR),
        List.of(first, duplicate),
        true,
        CREATED_AT
    ))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("reason");
  }

  @Test
  void shouldRejectLeaveTemplateWithoutLeavePeriodField() {
    var nonLeaveRange = new FieldDefinition.DateRangeField("period", "Okres", true, false);

    assertThatThrownBy(() -> new RequestTemplate(
        "Wniosek urlopowy",
        "Szablon bez oznaczonego okresu urlopu",
        RequestTemplateKind.LEAVE,
        RequestTemplatePathType.DEFAULT,
        null,
        List.of(nonLeaveRange),
        true,
        CREATED_AT
    ))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("dokładnie jedno");
  }

  @Test
  void shouldRejectLeaveTemplateWithMultipleLeavePeriodFields() {
    var firstLeaveRange = new FieldDefinition.DateRangeField("firstPeriod", "Okres 1", true, true);
    var secondLeaveRange = new FieldDefinition.DateRangeField("secondPeriod", "Okres 2", true, true);

    assertThatThrownBy(() -> new RequestTemplate(
        "Wniosek urlopowy",
        "Szablon z dwoma okresami urlopu",
        RequestTemplateKind.LEAVE,
        RequestTemplatePathType.DEFAULT,
        null,
        List.of(firstLeaveRange, secondLeaveRange),
        true,
        CREATED_AT
    ))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("dokładnie jedno");
  }

  @Test
  void shouldRejectLeavePeriodFieldInNonLeaveTemplate() {
    var leaveRange = new FieldDefinition.DateRangeField("leavePeriod", "Przedział nieobecności", true, true);

    assertThatThrownBy(() -> new RequestTemplate(
        "Wniosek ogólny",
        "Szablon ogólny z niepoprawnym polem urlopowym",
        RequestTemplateKind.GENERIC,
        RequestTemplatePathType.DEFAULT,
        null,
        List.of(leaveRange),
        true,
        CREATED_AT
    ))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("urlopowy");
  }

  @Test
  void shouldRejectDefaultPathWithFixedRoles() {
    var field = new FieldDefinition.TextField("reason", "Powód", true, 200);

    assertThatThrownBy(() -> new RequestTemplate(
        "Wniosek ogólny",
        null,
        RequestTemplateKind.GENERIC,
        RequestTemplatePathType.DEFAULT,
        List.of(Role.HR),
        List.of(field),
        true,
        CREATED_AT
    ))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("domyślną");
  }

  @ParameterizedTest
  @NullAndEmptySource
  void shouldRejectFixedPathWithoutRoles(List<Role> roles) {
    var field = new FieldDefinition.TextField("reason", "Powód", true, 200);

    assertThatThrownBy(() -> new RequestTemplate(
        "Zaświadczenie",
        null,
        RequestTemplateKind.ADMINISTRATIVE,
        RequestTemplatePathType.FIXED,
        roles,
        List.of(field),
        true,
        CREATED_AT
    ))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("niepustej listy ról");
  }

  @Test
  void shouldRejectBlankKeyAndLabelInFieldDefinitions() {
    assertThatThrownBy(() -> new FieldDefinition.TextField("   ", "Powód", true, 100))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("Klucz");

    assertThatThrownBy(() -> new FieldDefinition.DateField("startDay", " ", true))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("Nazwa pola");
  }

  @Test
  void shouldRejectNonPositiveMaxLengthInTextField() {
    assertThatThrownBy(() -> new FieldDefinition.TextField("notes", "Uwagi", false, 0))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("Maksymalna długość");

    assertThatThrownBy(() -> new FieldDefinition.TextField("notes", "Uwagi", false, -10))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("Maksymalna długość");
  }

  @Test
  void shouldRejectEmptyOrBlankOptionsAndDefensivelyCopyInSelectField() {
    assertThatThrownBy(() -> new FieldDefinition.SelectField("type", "Typ", true, List.of()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("Pole wyboru nie może być puste");

    assertThatThrownBy(() -> new FieldDefinition.SelectField("type", "Typ", true, List.of("A", "   ")))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("nie mogą być puste");

    List<String> mutable = new ArrayList<>(List.of("Opcja 1", "Opcja 2"));
    var select = new FieldDefinition.SelectField("type", "Typ", true, mutable);
    mutable.add("Opcja 3");

    assertThat(select.options()).containsExactly("Opcja 1", "Opcja 2");
  }
}
