package pl.zpo.dashboard;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

/**
 * Klasa bazowa dla testów integracyjnych uruchamianych na pełnym kontekście Springa
 * i prawdziwej bazie PostgreSQL w Testcontainers.
 * <p>
 * Profil "test" wyłącza konfigurację i przyszłe dane startowe profilu "dev",
 * a @ServiceConnection automatycznie podpina kontener jako DataSource.
 */
@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
public abstract class AbstractIntegrationTest {

  // Lista tabel aplikacji: każda nowa tabela z migracji trafia tutaj.
  // NIGDY nie dopisuj flyway_schema_history (Flyway uznałby, że migracji nie było).
  private static final String TRUNCATE_ALL_TABLES = """
      TRUNCATE TABLE
          request_history_entries,
          request_steps,
          requests,
          request_templates,
          user_roles,
          app_users,
          departments,
          absences,
          deputy_assignments
      RESTART IDENTITY CASCADE
      """;

  @Autowired
  private JdbcTemplate jdbcTemplate;

  // Nazwa celowo unikalna: podklasa z metodą o tej samej sygnaturze nadpisałaby ją
  // i sprzątanie po cichu przestałoby działać.
  @BeforeEach
  void truncateAllTables() {
    jdbcTemplate.execute(TRUNCATE_ALL_TABLES);
  }
}
