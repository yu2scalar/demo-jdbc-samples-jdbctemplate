package com.example.demo_jdbc_samples.repository;

import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

// DELETE, not TRUNCATE: ScalarDB Native JDBC refuses TRUNCATE on a ScalarDB table
@Component
@Profile("!interlock")
public class NativeTableEraser implements TableEraser {
    private final JdbcTemplate jdbcTemplate;

    public NativeTableEraser(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void erase(String table) {
        jdbcTemplate.update("DELETE FROM " + table);
    }
}
