package com.workspace.migration;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class ReservationSchemaMigration implements ApplicationRunner {
    private final JdbcTemplate jdbcTemplate;

    public ReservationSchemaMigration(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        String nullable = jdbcTemplate.queryForObject("""
                select is_nullable
                from information_schema.columns
                where table_schema = 'PUBLIC'
                  and table_name = 'RESERVATION'
                  and column_name = 'SALLE_ID'
                """, String.class);
        if ("NO".equals(nullable)) {
            jdbcTemplate.execute("alter table reservation alter column salle_id drop not null");
        }
    }
}
