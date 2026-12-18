package se.ltu.grupp10.schema.timeedit;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import se.ltu.grupp10.schema.model.Kalenderhandelse;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class JsonTimeEditParser implements TimeEditParser {

    private static final Pattern KURSKOD_PATTERN =
            Pattern.compile("\\b[A-Z]{1,4}\\d{3}[A-Z0-9]*\\b");

    private final ObjectMapper objectMapper;

    public JsonTimeEditParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public List<Kalenderhandelse> parsa(String json) {
        if (json == null || json.isBlank()) {
            throw new TimeEditException("Tomt svar från TimeEdit.");
        }

        try {
            JsonNode root = objectMapper.readTree(json);
            JsonNode reservations = root.path("reservations");
            if (!reservations.isArray() || reservations.isEmpty()) {
                throw new TimeEditException("Schemat saknar händelser (tom reservations-lista).");
            }

            Map<String, Integer> kolumnIndex = byggKolumnIndex(root.path("columnheaders"));
            List<Kalenderhandelse> handelser = new ArrayList<>();

            for (JsonNode reservation : reservations) {
                JsonNode columns = reservation.path("columns");
                if (!columns.isArray()) {
                    continue;
                }

                String aktivitet = hamtaKolumn(columns, kolumnIndex, "Aktivitet");
                String kurs = hamtaKolumn(columns, kolumnIndex, "Kurskod, Kursnamn");

                if (!arSchemahandelse(aktivitet, kurs)) {
                    continue;
                }

                String id = reservation.path("id").asText("").trim();
                LocalDateTime startTid = kombineraDatumTid(
                        reservation.path("startdate").asText(""),
                        reservation.path("starttime").asText("")
                );
                LocalDateTime slutTid = kombineraDatumTid(
                        reservation.path("enddate").asText(""),
                        reservation.path("endtime").asText("")
                );

                String plats = hamtaKolumn(columns, kolumnIndex, "Plats, Lokal");
                String larare = hamtaKolumn(columns, kolumnIndex, "Anställd, Student");
                String moteslank = hamtaKolumn(columns, kolumnIndex, "Möteslänk");
                String kurskod = extraheraKurskod(kurs);

                Kalenderhandelse handelse = new Kalenderhandelse(
                        id,
                        kurskod,
                        byggTitel(kurs, aktivitet),
                        startTid,
                        slutTid,
                        plats
                );
                handelse.setBeskrivning(byggBeskrivning(kurs, larare, moteslank));
                handelser.add(handelse);
            }

            if (handelser.isEmpty()) {
                throw new TimeEditException("Inga schemahändelser hittades i TimeEdit-svaret.");
            }

            return List.copyOf(handelser);
        } catch (TimeEditException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new TimeEditException("Kunde inte tolka JSON från TimeEdit.", ex);
        }
    }

    protected boolean arSchemahandelse(String aktivitet, String kurs) {
        return !aktivitet.isBlank() || !kurs.isBlank();
    }

    private String extraheraKurskod(String kurs) {
        if (kurs == null || kurs.isBlank()) {
            return "";
        }
        Matcher matcher = KURSKOD_PATTERN.matcher(kurs.toUpperCase(Locale.ROOT));
        return matcher.find() ? matcher.group() : "";
    }

    private Map<String, Integer> byggKolumnIndex(JsonNode headersNode) {
        Map<String, Integer> indexMap = new HashMap<>();
        if (headersNode.isArray()) {
            for (int i = 0; i < headersNode.size(); i++) {
                indexMap.put(headersNode.get(i).asText("").trim(), i);
            }
        }
        return indexMap;
    }

    private String hamtaKolumn(JsonNode columns, Map<String, Integer> kolumnIndex, String rubrik) {
        Integer idx = kolumnIndex.get(rubrik);
        if (idx == null || idx < 0 || idx >= columns.size()) {
            return "";
        }
        return columns.get(idx).asText("").trim();
    }

    private LocalDateTime kombineraDatumTid(String datumStr, String tidStr) {
        return LocalDateTime.of(
                LocalDate.parse(datumStr.trim()),
                LocalTime.parse(tidStr.trim())
        );
    }

    private String byggTitel(String kurs, String aktivitet) {
        if (!kurs.isBlank() && !aktivitet.isBlank()) {
            return aktivitet + " – " + kurs;
        }
        return !aktivitet.isBlank() ? aktivitet : kurs;
    }

    private String byggBeskrivning(String kurs, String larare, String moteslank) {
        List<String> delar = new ArrayList<>();
        if (!kurs.isBlank()) {
            delar.add("Kurs: " + kurs);
        }
        if (!larare.isBlank()) {
            delar.add("Lärare: " + larare);
        }
        if (!moteslank.isBlank()) {
            delar.add("Möteslänk: " + moteslank);
        }
        return String.join(" | ", delar);
    }
}