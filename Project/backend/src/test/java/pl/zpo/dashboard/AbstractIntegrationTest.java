package pl.zpo.dashboard;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/**
 * Klasa bazowa dla testów integracyjnych uruchamianych na pełnym kontekście Springa
 * i prawdziwej bazie PostgreSQL w Testcontainers.
 *
 * Profil "test" wyłącza konfigurację i przyszłe dane startowe profilu "dev",
 * a @ServiceConnection automatycznie podpina kontener jako DataSource.
 */
@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
public abstract class AbstractIntegrationTest {
}
