package se.ltu.grupp10.schema.sync;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Kopplingstabell – Andreas.
 *
 * Motsvarar dataobjektet Kopplingstabell i börläget (designbeslut D5). Sparar vilket Canvas-id
 * som hör till vilken TimeEdit-händelse, så att en ändrad händelse kan uppdateras i Canvas
 * i stället för att skapas på nytt som en dubblett.
 *
 * Nyckeln är Canvas-kalendern (t.ex. "user_1234" eller "course_21649") plus TimeEdit-id.
 * Samma TimeEdit-händelse kan alltså föras över till flera kalendrar utan att de blandas ihop,
 * vilket behövs när vi först testar mot vår egen kalender och sedan mot en kurs.
 *
 * Tabellen sparas som JSON i en fil så att den finns kvar efter omstart:
 * <pre>
 * {
 *   "user_1234": { "1234809": "98765", "1234811": "98766" }
 * }
 * </pre>
 */
@Component
public class Kopplingstabell {

    private static final TypeReference<Map<String, Map<String, String>>> FORMAT = new TypeReference<>() {
    };

    private final Path fil;
    private final ObjectMapper json = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

    private final Map<String, Map<String, String>> kopplingar = new ConcurrentHashMap<>();

    public Kopplingstabell(@Value("${kopplingstabell.fil:data/kopplingstabell.json}") String fil) {
        this.fil = Path.of(fil);
        lasIn();
    }

    /** Canvas-id för händelsen i den angivna kalendern, om den redan har förts över dit. */
    public Optional<String> canvasIdFor(String kontext, String timeeditId) {
        Map<String, String> iKalendern = kopplingar.get(kontext);
        return iKalendern == null ? Optional.empty() : Optional.ofNullable(iKalendern.get(timeeditId));
    }

    /** Sparar (eller ersätter) kopplingen och skriver tabellen till fil direkt. */
    public synchronized void spara(String kontext, String timeeditId, String canvasId) {
        kopplingar.computeIfAbsent(kontext, k -> new ConcurrentHashMap<>()).put(timeeditId, canvasId);
        skrivTillFil();
    }

    /** Tar bort kopplingen, t.ex. om händelsen har raderats i Canvas. */
    public synchronized void taBort(String kontext, String timeeditId) {
        Map<String, String> iKalendern = kopplingar.get(kontext);
        if (iKalendern != null && iKalendern.remove(timeeditId) != null) {
            if (iKalendern.isEmpty()) {
                kopplingar.remove(kontext);
            }
            skrivTillFil();
        }
    }

    /** Totalt antal kopplingar i alla kalendrar. */
    public int antal() {
        return kopplingar.values().stream().mapToInt(Map::size).sum();
    }

    private void lasIn() {
        if (!Files.exists(fil)) {
            return;
        }
        try {
            Map<String, Map<String, String>> franFil = json.readValue(fil.toFile(), FORMAT);
            if (franFil != null) {
                franFil.forEach((kontext, lista) -> kopplingar.put(kontext, new ConcurrentHashMap<>(lista)));
            }
        } catch (IOException e) {
            // Hellre stoppa starten än att fortsätta med en tom tabell: då skulle alla redan
            // överförda händelser skapas en gång till som dubbletter i Canvas.
            throw new IllegalStateException("Kunde inte läsa kopplingstabellen från " + fil.toAbsolutePath()
                    + ". Rätta eller ta bort filen och starta om.", e);
        }
    }

    private void skrivTillFil() {
        try {
            Path mapp = fil.toAbsolutePath().getParent();
            Files.createDirectories(mapp);
            // Skriv först till en tillfällig fil och flytta sedan, så att en krasch mitt i
            // skrivningen aldrig lämnar en halvskriven kopplingstabell.
            Path tillfallig = Files.createTempFile(mapp, "kopplingstabell", ".tmp");
            json.writeValue(tillfallig.toFile(), kopplingar);
            try {
                Files.move(tillfallig, fil, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tillfallig, fil, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Kunde inte spara kopplingstabellen till " + fil.toAbsolutePath(), e);
        }
    }
}
