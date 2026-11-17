package com.example.demo_jdbc_samples.interlock;

import com.scalar.interlock.core.IlError;
import com.scalar.interlock.core.InterlockConfig;
import com.scalar.interlock.core.InterlockException;
import com.scalar.interlock.jdbc.InterlockDataSource;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * Profile "interlock": the DataSource is Interlock's (libs/interlock-core.jar, built only when that jar is there).
 * The SQL of the sample qualifies every table with its schema (customer.customers ...), and Interlock reads that
 * qualifier as the backend name, so config/interlock-*.properties has one backend per schema (customer, ordering,
 * inventory), all pointing at the same database with ?currentSchema=<schema>. The business code is unchanged.
 */
@Slf4j
@Configuration
@Profile("interlock")
public class InterlockConfiguration {

    private static final String[][] TABLES = {
        {"customer", "customers"}, {"ordering", "orders"}, {"ordering", "statements"}, {"inventory", "items"}};

    @Bean(destroyMethod = "close")
    public InterlockDataSource dataSource(@Value("${interlock.config}") String configPath) throws IOException {
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(Path.of(configPath))) {
            props.load(in);
        }
        InterlockDataSource ds = new InterlockDataSource(InterlockConfig.of(props));
        for (String[] t : TABLES) {
            try {
                ds.manager().register(t[0], t[1]);  // the write mode = interlock.write.mode of the config
                log.info("Interlock: registered {}.{}", t[0], t[1]);
            } catch (InterlockException e) {
                if (e.error() != IlError.OBJECT_NAME_COLLISION) {
                    throw e;
                }
                log.info("Interlock: {}.{} is already registered", t[0], t[1]);
            }
        }
        return ds;
    }

    @Bean
    public PlatformTransactionManager transactionManager(InterlockDataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }
}
