package pl.zpo.dashboard;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import static org.assertj.core.api.Assertions.assertThat;

class EmployeedashboardApplicationTests extends AbstractIntegrationTest {

    @Autowired
    private JdbcClient jdbcClient;

    @Test
    void contextLoadsAndAppliesFlywayMigrationsOnPostgres() {
        String dbVersion = jdbcClient.sql("SELECT version()")
                .query(String.class)
                .single();

        assertThat(dbVersion).contains("PostgreSQL 17");

        Integer successfulMigrations = jdbcClient.sql(
                        "SELECT COUNT(*) FROM flyway_schema_history WHERE version = '1' AND success = true")
                .query(Integer.class)
                .single();

        assertThat(successfulMigrations).isEqualTo(1);
    }
}
