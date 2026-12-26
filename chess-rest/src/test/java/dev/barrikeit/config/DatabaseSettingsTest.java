package dev.barrikeit.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;

/**
 * The connection, Hibernate and Flyway each name the schema on their own. If one differs, the tables
 * or {@code unaccent} end up where the others do not look.
 */
class DatabaseSettingsTest {

  @Test
  void connectionHibernateAndFlywayUseTheSameSchema() throws IOException {
    PropertySource<?> base = load("application-base.yaml");
    PropertySource<?> flyway = load("application-flyway.yaml");

    assertEquals(
        "chessdb", base.getProperty("spring.datasource.hikari.datasource-properties.currentSchema"));
    assertEquals("chessdb", base.getProperty("spring.jpa.properties.hibernate.default_schema"));
    assertEquals("chessdb", flyway.getProperty("spring.flyway.default-schema"));
  }

  @Test
  void theDefaultDatabaseIsChessdb() throws IOException {
    assertEquals(
        "jdbc:postgresql://localhost:2345/chessdb",
        load("application-base.yaml").getProperty("spring.datasource.url"));
  }

  private static PropertySource<?> load(String file) throws IOException {
    return new YamlPropertySourceLoader()
        .load(file, new ClassPathResource("config/" + file))
        .get(0);
  }
}
