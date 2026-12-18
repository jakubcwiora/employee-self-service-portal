package pl.zpo.dashboard.templates;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import org.jspecify.annotations.Nullable;

import java.util.List;

@JsonTypeInfo(
    use = JsonTypeInfo.Id.NAME,
    include = JsonTypeInfo.As.PROPERTY,
    property = "type"
)
@JsonSubTypes({
    @JsonSubTypes.Type(value = FieldDefinition.TextField.class, name = "TEXT"),
    @JsonSubTypes.Type(value = FieldDefinition.DateField.class, name = "DATE"),
    @JsonSubTypes.Type(value = FieldDefinition.DateRangeField.class, name = "DATE_RANGE"),
    @JsonSubTypes.Type(value = FieldDefinition.SelectField.class, name = "SELECT")
})
public sealed interface FieldDefinition {

  String key();

  String label();

  boolean required();

  private static void validateCommon(String key, String label) {
    if (key == null || key.isBlank()) {
      throw new IllegalArgumentException("Klucz pola nie może być pusty.");
    }
    if (label == null || label.isBlank()) {
      throw new IllegalArgumentException("Nazwa pola nie może być pusta.");
    }
  }

  record TextField(
      String key,
      String label,
      boolean required,
      @Nullable Integer maxLength
  ) implements FieldDefinition {
    public TextField {
      validateCommon(key, label);
      if (maxLength != null && maxLength <= 0) {
        throw new IllegalArgumentException("Maksymalna długość musi być liczbą naturalną.");
      }
    }
  }

  record DateField(
      String key,
      String label,
      boolean required
  ) implements FieldDefinition {
    public DateField {
      validateCommon(key, label);
    }
  }

  record DateRangeField(
      String key,
      String label,
      boolean required,
      boolean leavePeriod
  ) implements FieldDefinition {
    public DateRangeField {
      validateCommon(key, label);
    }
  }

  record SelectField(
      String key,
      String label,
      boolean required,
      List<String> options
  ) implements FieldDefinition {
    public SelectField {
      validateCommon(key, label);
      if (options == null || options.isEmpty()) {
        throw new IllegalArgumentException("Pole wyboru nie może być puste.");
      }
      options = List.copyOf(options);
      if (options.stream().anyMatch(String::isBlank)) {
        throw new IllegalArgumentException("Opcje z pola wyboru nie mogą być puste.");
      }
    }
  }
}