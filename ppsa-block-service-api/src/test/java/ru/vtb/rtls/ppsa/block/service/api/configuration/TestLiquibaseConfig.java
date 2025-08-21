package ru.vtb.rtls.ppsa.block.service.api.configuration;

import liquibase.integration.spring.SpringLiquibase;
import org.springframework.boot.autoconfigure.liquibase.LiquibaseProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlMergeMode;

import javax.sql.DataSource;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

@Profile("test")
@Configuration
@Sql(scripts = "/preliquibase/default.sql", executionPhase = Sql.ExecutionPhase.BEFORE_TEST_CLASS)
@SqlMergeMode(SqlMergeMode.MergeMode.MERGE)
public class TestLiquibaseConfig {

  @Bean
  @Primary
  @ConfigurationProperties("spring.liquibase.schemas.master")
  public LiquibaseProperties masterLiquibaseProperties() {
    return new LiquibaseProperties();
  }

  @Bean("masterLiquibase")
  public SpringLiquibase masterLiquibase(DataSource dataSource) {
    return createLiquibase(dataSource, masterLiquibaseProperties());
  }

  private SpringLiquibase createLiquibase(DataSource dataSource, LiquibaseProperties properties) {
    SpringLiquibase liquibase = new SpringLiquibase();
    liquibase.setDataSource(dataSource);
    liquibase.setChangeLog(properties.getChangeLog());
    liquibase.setDefaultSchema(properties.getDefaultSchema());
    liquibase.setShouldRun(true);
    liquibase.setDropFirst(false);
    return liquibase;
  }
}