package ru.vtb.rtls.ppsa.block.service.api.configuration;

import lombok.SneakyThrows;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.utility.DockerImageName;

import java.nio.file.Files;
import java.nio.file.Paths;

@ActiveProfiles("test")
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
        "logging.level.root=debug",
        "logging.level.org.jooq=off",
        "logging.level.liquibase=off",
    }
)
public abstract class BaseApplicationTest {
  private static final String SRC_TEST_RESOURCES_API = "src/test/resources/";
  protected static final PostgreSQLContainer<?> postgreSQLContainer =
      new PostgreSQLContainer<>("postgres:15.3")
          .withDatabaseName("test-db")
          .withUsername("test")
          .withPassword("test");

  protected static KafkaContainer kafka =
      new KafkaContainer(DockerImageName.parse("apache/kafka:3.8.0"));

  static {
    postgreSQLContainer.start();
    kafka.start();
  }

  @DynamicPropertySource
  static void dynamicProperties(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", postgreSQLContainer::getJdbcUrl);
    registry.add("spring.datasource.password", postgreSQLContainer::getPassword);
    registry.add("spring.datasource.username", postgreSQLContainer::getUsername);
    registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
  }

  @SneakyThrows
  protected String loadJson(String path) {
    return Files.readString(Paths.get(SRC_TEST_RESOURCES_API + path));
  }
}
