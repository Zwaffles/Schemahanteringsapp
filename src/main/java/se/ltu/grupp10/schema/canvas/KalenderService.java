package se.ltu.grupp10.schema.canvas;

import org.springframework.stereotype.Service;
import se.ltu.grupp10.schema.model.Kalenderhandelse;

/**
 * Kalendertjänst – Nelly.
 * Skapar och uppdaterar händelser i Canvas-kalendern via Canvas REST-API.
 *
 * FÖRESLAGNA SIGNATURER (Andreas, 2026-12-09) – Nelly bekräftar eller ändrar.
 * Person D:s flöde och tester bygger på dem, så meddela gruppen vid ändring.
 */
@Service
public class KalenderService {

    /**
     * Skapar händelsen i Canvas och returnerar Canvas id för den.
     *
     * @param kontext Canvas-kalendern, t.ex. "user_1234" (egen kalender) eller "course_21649"
     */
    public String skapa(Kalenderhandelse handelse, String kontext) {
        throw new UnsupportedOperationException("TODO Person B");
    }

    /**
     * Uppdaterar en händelse som redan finns i Canvas. handelse.getCanvasId() är satt.
     */
    public void uppdatera(Kalenderhandelse handelse) {
        throw new UnsupportedOperationException("TODO Person B");
    }
}
