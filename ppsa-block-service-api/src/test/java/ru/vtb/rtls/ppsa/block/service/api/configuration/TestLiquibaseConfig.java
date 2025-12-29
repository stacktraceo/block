package ru.vtb.rtls.ppsa.block.service.api.configuration;

import liquibase.integration.spring.SpringLiquibase;
import org.jooq.DSLContext;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.liquibase.LiquibaseProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlMergeMode;
import ru.vtb.rtls.ppsa.dbmodel.config.JooqMasterProperties;
import ru.vtb.rtls.ppsa.dbmodel.repository.EventRepository;
import ru.vtb.rtls.ppsa.dbmodel.repository.OperationsRepository;
import ru.vtb.rtls.ppsa.dbmodel.repository.ProductInstance229fzBasketHistoryRepository;
import ru.vtb.rtls.ppsa.dbmodel.repository.ProductInstance229fzBasketRepository;
import ru.vtb.rtls.ppsa.dbmodel.repository.ProductInstanceFlagRepository;
import ru.vtb.rtls.ppsa.dbmodel.repository.ProductInstanceOperStatusHistPartitionRepository;
import ru.vtb.rtls.ppsa.dbmodel.repository.ProductInstanceOperations229fAllocationHoldRepository;
import ru.vtb.rtls.ppsa.dbmodel.repository.ProductInstanceOperations229fAllocationPostRepository;
import ru.vtb.rtls.ppsa.dbmodel.repository.ProductInstanceRepository;
import ru.vtb.rtls.ppsa.dbmodel.repository.RegisterValuesRepository;
import ru.vtb.rtls.ppsa.dbmodel.repository.RegistersRepository;
import ru.vtb.rtls.ppsa.dictionary.model.configuration.JooqDictionaryProperties;
import ru.vtb.rtls.ppsa.dictionary.model.repository.CsrbProductRepository;
import ru.vtb.rtls.ppsa.dictionary.model.repository.CurrentOperDaysRepository;
import ru.vtb.rtls.ppsa.dictionary.model.repository.dict.Dict097Tbl1Repository;
import ru.vtb.rtls.ppsa.dictionary.model.repository.dict.DictBranchesRepository;
import ru.vtb.rtls.ppsa.dictionary.model.repository.dict.DictCurrenciesRepository;
import ru.vtb.rtls.ppsa.dictionary.model.repository.dict.DictGsRegtypesRepository;

import javax.sql.DataSource;

@Profile("test")
@Configuration
@Sql(scripts = "/preliquibase/default.sql", executionPhase = Sql.ExecutionPhase.BEFORE_TEST_CLASS)
@SqlMergeMode(SqlMergeMode.MergeMode.MERGE)
@EnableConfigurationProperties(JooqDictionaryProperties.class)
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

  @Bean
  public RegistersRepository registersRepository(JooqMasterProperties properties, DSLContext dsl) {
    return new RegistersRepository(properties, dsl);
  }

  @Bean
  @ConditionalOnMissingBean
  public OperationsRepository operationsRepository(JooqMasterProperties properties, DSLContext dsl) {
    return new OperationsRepository(properties, dsl);
  }

  @Bean
  @ConditionalOnMissingBean
  public ProductInstanceRepository productInstanceRepository(JooqMasterProperties properties, DSLContext dsl) {
    return new ProductInstanceRepository(properties, dsl);
  }

  @Bean
  public ProductInstanceFlagRepository productInstanceFlagRepository(JooqMasterProperties properties, DSLContext dsl) {
    return new ProductInstanceFlagRepository(properties, dsl);
  }

  @Bean
  public ProductInstance229fzBasketRepository productInstance229fzBasketRepository(JooqMasterProperties properties, DSLContext dsl) {
    return new ProductInstance229fzBasketRepository(properties, dsl);
  }

  @Bean
  public ProductInstance229fzBasketHistoryRepository productInstance229fzBasketHistoryRepository(JooqMasterProperties properties, DSLContext dsl) {
    return new ProductInstance229fzBasketHistoryRepository(properties, dsl);
  }

  @Bean
  public ProductInstanceOperations229fAllocationPostRepository productInstanceOperations229fAllocationPostRepository(JooqMasterProperties properties, DSLContext dsl) {
    return new ProductInstanceOperations229fAllocationPostRepository(properties, dsl);
  }

  @Bean
  public ProductInstanceOperations229fAllocationHoldRepository productInstanceOperations229fAllocationHoldRepository(JooqMasterProperties properties, DSLContext dsl) {
    return new ProductInstanceOperations229fAllocationHoldRepository(properties, dsl);
  }

  @Bean
  public ProductInstanceOperStatusHistPartitionRepository productInstanceOperStatusHistPartitionRepository(JooqMasterProperties properties, DSLContext dsl) {
    return new ProductInstanceOperStatusHistPartitionRepository(properties, dsl);
  }

  @Bean
  public EventRepository dmmEventRepository(JooqMasterProperties properties, DSLContext dsl) {
    return new EventRepository(properties, dsl);
  }

  @Bean
  public RegisterValuesRepository dmmRegistersValuesRepository(JooqMasterProperties properties, DSLContext dsl) {
    return new RegisterValuesRepository(properties, dsl);
  }

  @Bean
  public DictCurrenciesRepository dictCurrenciesRepository(JooqDictionaryProperties properties, DSLContext dsl) {
    return new DictCurrenciesRepository(properties, dsl);
  }

  @Bean
  public DictGsRegtypesRepository dictGsRegtypesRepository(JooqDictionaryProperties properties, DSLContext dsl) {
    return new DictGsRegtypesRepository(properties, dsl);
  }

  @Bean
  public DictBranchesRepository dictBranchesRepository(JooqDictionaryProperties properties, DSLContext dsl) {
    return new DictBranchesRepository(properties, dsl);
  }

  @Bean
  public CsrbProductRepository csrbProductRepository(JooqDictionaryProperties properties, DSLContext dsl) {
    return new CsrbProductRepository(properties, dsl);
  }

  @Bean
  public Dict097Tbl1Repository dict097Tbl1Repository(JooqDictionaryProperties properties, DSLContext dsl) {
    return new Dict097Tbl1Repository(properties, dsl);
  }

  @Bean
  public CurrentOperDaysRepository currentOperDaysRepository(JooqDictionaryProperties properties, DSLContext dsl) {
    return new CurrentOperDaysRepository(properties, dsl);
  }
}