package io.student.rangiffler.data.db;

import com.p6spy.engine.event.CompoundJdbcEventListener;
import com.p6spy.engine.event.DefaultEventListener;
import com.p6spy.engine.spy.P6DataSource;
import io.student.rangiffler.config.TestConfig;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.PlatformTransactionManager;

import javax.sql.DataSource;
import java.util.List;

public enum Databases {

  AUTH("rangiffler-auth", TestConfig.authJdbcUrl()),
  API("rangiffler-api", TestConfig.apiJdbcUrl());

  private final String schema;
  private final DataSource dataSource;
  private final PlatformTransactionManager transactionManager;

  Databases(String schema, String jdbcUrl) {
    this.schema = schema;
    P6DataSource spied = new P6DataSource(
        new DriverManagerDataSource(jdbcUrl, TestConfig.dbUsername(), TestConfig.dbPassword()));
    // DefaultEventListener goes first: it records the parameter values that AllureSql puts into the step name
    spied.setJdbcEventListenerFactory(
        () -> new CompoundJdbcEventListener(List.of(DefaultEventListener.INSTANCE, new AllureSql())));
    this.dataSource = spied;
    this.transactionManager = new DataSourceTransactionManager(dataSource);
  }

  public String schema() {
    return schema;
  }

  public DataSource dataSource() {
    return dataSource;
  }

  public PlatformTransactionManager transactionManager() {
    return transactionManager;
  }
}
