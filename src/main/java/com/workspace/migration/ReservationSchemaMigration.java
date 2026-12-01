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

        jdbcTemplate.execute("""
                create table if not exists archive_retour_reservation (
                    reservation_id bigint primary key,
                    objet varchar(200) not null,
                    organisateur varchar(201) not null,
                    salle varchar(100) not null,
                    equipements clob not null,
                    date_fin timestamp not null,
                    statut varchar(20) not null,
                    note integer,
                    commentaire varchar(2000),
                    signalement varchar(2000),
                    date_decision timestamp not null
                )
                """);

        jdbcTemplate.update("""
                insert into retour_reservation (reservation_id, statut)
                select reservation.id, 'EN_ATTENTE' from reservation
                where not exists (
                    select 1 from retour_reservation retour where retour.reservation_id = reservation.id
                )
                """);
    }
}
