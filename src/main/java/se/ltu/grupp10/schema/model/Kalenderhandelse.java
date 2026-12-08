package se.ltu.grupp10.schema.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Objects;

/**
 * En schemahändelse på väg från TimeEdit till Canvas.
 *
 * Motsvarar dataobjektet Kalenderhändelse i fokusvyn. Klassen är det gemensamma
 * kontraktet mellan delarna:
 *  - Person A (timeedit) skapar objekten från TimeEdits JSON.
 *  - Person C (web) visar dem och låter kursansvarig ändra plats, beskrivning och inkludera.
 *  - Person B (canvas) skickar dem till Canvas och sätter canvasId.
 *  - Person D (sync) sparar kopplingen timeeditId ↔ canvasId.
 *
 * Tider lagras som lokal svensk tid (som i TimeEdit). Omvandlingen till tidszon
 * görs först när händelsen skickas till Canvas, se startForCanvas() och slutForCanvas().
 */
public class Kalenderhandelse implements Serializable {

    /** Tidszonen alla tider avser. Hanterar sommar- och vintertid automatiskt. */
    public static final ZoneId TIDSZON = ZoneId.of("Europe/Stockholm");

    /** Status efter ett överföringsförsök. Visas på resultatsidan. */
    public enum Status { EJ_OVERFORD, SKAPAD, UPPDATERAD, MISSLYCKAD }

    // --- Från TimeEdit (sätts av Person A, ändras inte av användaren) ---
    private String timeeditId;
    private String kurskod;
    private String titel;
    private LocalDateTime start;
    private LocalDateTime slut;

    // --- Kan kompletteras av kursansvarig i gränssnittet (Person C) ---
    private String plats;
    private String beskrivning;
    private boolean inkludera = true;

    // --- Sätts vid överföring (Person B och D) ---
    private String canvasId;
    private Status status = Status.EJ_OVERFORD;
    private String felmeddelande;

    /** Krävs av Spring/Thymeleaf för att binda formulärdata. */
    public Kalenderhandelse() {
    }

    public Kalenderhandelse(String timeeditId, String kurskod, String titel,
                            LocalDateTime start, LocalDateTime slut, String plats) {
        this.timeeditId = timeeditId;
        this.kurskod = kurskod;
        this.titel = titel;
        this.start = start;
        this.slut = slut;
        this.plats = plats;
    }

    // --- Hjälpmetoder ---

    /** Sant om händelsen redan finns i Canvas (då ska den uppdateras, inte skapas). */
    public boolean arOverford() {
        return canvasId != null && !canvasId.isBlank();
    }

    /** Starttid i ISO 8601 med tidszon, det format Canvas API kräver för start_at. */
    public String startForCanvas() {
        return tillCanvasFormat(start);
    }

    /** Sluttid i ISO 8601 med tidszon, det format Canvas API kräver för end_at. */
    public String slutForCanvas() {
        return tillCanvasFormat(slut);
    }

    private static String tillCanvasFormat(LocalDateTime tid) {
        if (tid == null) {
            return null;
        }
        OffsetDateTime medZon = tid.atZone(TIDSZON).toOffsetDateTime();
        return medZon.toString(); // t.ex. 2027-01-19T08:15+01:00
    }

    // --- Getters och setters ---

    public String getTimeeditId() { return timeeditId; }
    public void setTimeeditId(String timeeditId) { this.timeeditId = timeeditId; }

    public String getKurskod() { return kurskod; }
    public void setKurskod(String kurskod) { this.kurskod = kurskod; }

    public String getTitel() { return titel; }
    public void setTitel(String titel) { this.titel = titel; }

    public LocalDateTime getStart() { return start; }
    public void setStart(LocalDateTime start) { this.start = start; }

    public LocalDateTime getSlut() { return slut; }
    public void setSlut(LocalDateTime slut) { this.slut = slut; }

    public String getPlats() { return plats; }
    public void setPlats(String plats) { this.plats = plats; }

    public String getBeskrivning() { return beskrivning; }
    public void setBeskrivning(String beskrivning) { this.beskrivning = beskrivning; }

    public boolean isInkludera() { return inkludera; }
    public void setInkludera(boolean inkludera) { this.inkludera = inkludera; }

    public String getCanvasId() { return canvasId; }
    public void setCanvasId(String canvasId) { this.canvasId = canvasId; }

    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    public String getFelmeddelande() { return felmeddelande; }
    public void setFelmeddelande(String felmeddelande) { this.felmeddelande = felmeddelande; }

    // --- Identitet: samma TimeEdit-händelse = samma objekt ---

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Kalenderhandelse other)) return false;
        return Objects.equals(timeeditId, other.timeeditId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(timeeditId);
    }

    @Override
    public String toString() {
        return "Kalenderhandelse{" + timeeditId + ", " + titel + ", " + start + "–" + slut
                + ", " + plats + ", " + status + "}";
    }
}
