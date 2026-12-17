package se.ltu.grupp10.schema.timeedit;

import java.time.LocalDateTime;

public record Kalenderhandelse(
        String timeEditId,
        String titel,
        LocalDateTime startTid,
        LocalDateTime slutTid,
        String plats,
        String detaljer
) {
}