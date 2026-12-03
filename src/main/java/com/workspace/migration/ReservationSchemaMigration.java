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
        jdbcTemplate.execute("""
                create table if not exists reservation_salle (
                    reservation_id bigint not null,
                    salle_id bigint not null,
                    primary key (reservation_id, salle_id),
                    constraint fk_reservation_salle_reservation foreign key (reservation_id) references reservation(id) on delete cascade,
                    constraint fk_reservation_salle_salle foreign key (salle_id) references salle(id) on delete cascade
                )
                """);

        var legacyRoomColumn = jdbcTemplate.queryForList("""
                select column_name from information_schema.columns
                where table_schema = 'PUBLIC' and table_name = 'RESERVATION' and column_name = 'SALLE_ID'
                """);
        if (!legacyRoomColumn.isEmpty()) {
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
            jdbcTemplate.update("""
                    insert into reservation_salle (reservation_id, salle_id)
                    select id, salle_id from reservation
                    where salle_id is not null and not exists (
                        select 1 from reservation_salle rs where rs.reservation_id = reservation.id and rs.salle_id = reservation.salle_id
                    )
                    """);
            jdbcTemplate.update("update reservation set equipement_seul = (salle_id is null) where equipement_seul is null");
            jdbcTemplate.update("update reservation set salle_id = null where salle_id is not null");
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
