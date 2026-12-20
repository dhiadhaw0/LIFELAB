package com.lifelab.assistant.repository;

import java.time.LocalDate;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** The daily counter. Counts only: no text of any request or reply is ever kept. */
@Repository
public class AssistantUsageRepository {

    private final JdbcTemplate jdbc;

    public AssistantUsageRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Takes one use if fewer than {@code limit} were taken that day. Atomic, so two parallel requests cannot both pass the last slot. */
    public boolean tryTake(UUID userId, LocalDate day, int limit) {
        var taken = jdbc.queryForList("""
                INSERT INTO assistant_usage (user_id, day, uses) VALUES (?, ?, 1)
                ON CONFLICT (user_id, day) DO UPDATE SET uses = assistant_usage.uses + 1
                WHERE assistant_usage.uses < ?
                RETURNING uses""", Integer.class, userId, day, limit);
        return !taken.isEmpty();
    }

    /** Gives a use back: a request that failed on the provider's side must not cost the person one. */
    public void giveBack(UUID userId, LocalDate day) {
        jdbc.update("UPDATE assistant_usage SET uses = GREATEST(uses - 1, 0) WHERE user_id = ? AND day = ?", userId, day);
    }

    public int used(UUID userId, LocalDate day) {
        var rows = jdbc.queryForList("SELECT uses FROM assistant_usage WHERE user_id = ? AND day = ?", Integer.class, userId, day);
        return rows.isEmpty() ? 0 : rows.get(0);
    }

    public int deleteBefore(LocalDate day) {
        return jdbc.update("DELETE FROM assistant_usage WHERE day < ?", day);
    }
}
