package se.ltu.grupp10.schema.canvas;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import se.ltu.grupp10.schema.canvas.CanvasException.Typ;
import se.ltu.grupp10.schema.model.Kalenderhandelse;
import se.ltu.grupp10.schema.model.Kalenderhandelse.Status;

/**
 * Kalendertjänst
 * Skapar och uppdaterar händelser i Canvas-kalendern via Canvas REST-API.
 */
@Service
public class KalenderService {

    private static final String HANDELSER = "/api/v1/calendar_events.json";
    private static final String HANDELSE = "/api/v1/calendar_events/{id}.json";

    private final RestClient restClient;
    private final String token;

    /**
     * Anger vilken Canvas-kalender händelserna skapas i, t.ex. user_1234 (personlig kalender)
     * eller course_21649 (kurskalender). Konfigurerbart så att varje person kan testa mot sin
     * egen kalender och samma kod kan användas mot en kurskalender utan kodändring.
     */
    private final String kontext;

    public KalenderService(RestClient.Builder builder,
                           @Value("${canvas.base-url}") String baseUrl,
                           @Value("${canvas.token:}") String token,
                           @Value("${canvas.context-code:}") String kontext) {
        this.restClient = builder.baseUrl(baseUrl).build();
        this.token = token;
        this.kontext = kontext;
    }

    // Överföra kalenderhändelser (Kalendertjänst i fokusvyn)

    /**
     * Överför alla markerade händelser. Varje händelse får status och eventuellt felmeddelande.
     * Fel som drabbar alla händelser (konfiguration, token, för många anrop) avbryter och kastas vidare.
     */
    public List<Kalenderhandelse> overforAlla(List<Kalenderhandelse> handelser) {
        for (Kalenderhandelse h : handelser) {
            if (!h.isInkludera()) {
                continue;
            }
            try {
                overfor(h);
            } catch (CanvasException e) {
                if (drabbarAlla(e)) {
                    throw e;
                }
                h.setStatus(Status.MISSLYCKAD);
                h.setFelmeddelande(e.getMessage());
            }
        }
        return handelser;
    }

    // Skapar händelsen i Canvas, eller uppdaterar den om den redan har ett Canvas-id.
    public void overfor(Kalenderhandelse h) {
        if (h.arOverford()) {
            try {
                uppdatera(h.getCanvasId(), h);
                h.setStatus(Status.UPPDATERAD);
            } catch (CanvasException e) {
                if (e.getTyp() != Typ.HITTAS_INTE && e.getTyp() != Typ.INGEN_BEHORIGHET) {
                    throw e;
                }
                // Händelsen är raderad i Canvas (404 eller 403): skapa en ny.
                h.setCanvasId(skapa(h));
                h.setStatus(Status.SKAPAD);
            }
        } else {
            h.setCanvasId(skapa(h));
            h.setStatus(Status.SKAPAD);
        }
        h.setFelmeddelande(null);
    }

    // Skapar händelsen i Canvas och returnerar Canvas-id:t.
    public String skapa(Kalenderhandelse handelse) {
        kontrolleraKonfiguration();
        kontrolleraHandelse(handelse);
        JsonNode svar = anropa(() -> restClient.post()
                .uri(HANDELSER)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(tillFormular(handelse, true))
                .retrieve()
                .body(JsonNode.class));
        return hamtaId(svar);
    }

    // Uppdatera ändrade händelser

    // Uppdaterar en befintlig händelse i Canvas.
    public void uppdatera(String canvasId, Kalenderhandelse handelse) {
        kontrolleraKonfiguration();
        kontrolleraHandelse(handelse);
        if (!harText(canvasId)) {
            throw new CanvasException(Typ.OGILTIGA_FALT, "Canvas-id saknas för uppdateringen.");
        }
        anropa(() -> restClient.put()
                .uri(HANDELSE, canvasId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(tillFormular(handelse, false))
                .retrieve()
                .toBodilessEntity());
    }

    // Hjälpmetoder

    private MultiValueMap<String, String> tillFormular(Kalenderhandelse h, boolean ny) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("calendar_event[title]", h.getTitel());
        form.add("calendar_event[start_at]", h.startForCanvas());
        form.add("calendar_event[end_at]", h.slutForCanvas());
        if (ny) {
            form.add("calendar_event[context_code]", kontext);
            if (harText(h.getPlats())) {
                form.add("calendar_event[location_name]", h.getPlats());
            }
            if (harText(h.getBeskrivning())) {
                form.add("calendar_event[description]", h.getBeskrivning());
            }
        } else {
            // Vid uppdatering skickas alltid plats och beskrivning, så att en borttagen text rensas.
            form.add("calendar_event[location_name]", h.getPlats() == null ? "" : h.getPlats());
            form.add("calendar_event[description]", h.getBeskrivning() == null ? "" : h.getBeskrivning());
        }
        return form;
    }

    private <T> T anropa(Supplier<T> anrop) {
        try {
            return anrop.get();
        } catch (RestClientResponseException e) {
            throw oversatt(e);
        } catch (ResourceAccessException e) {
            throw new CanvasException(Typ.ONATBART, "Canvas svarar inte. Försök igen senare.", e);
        }
    }

    private boolean drabbarAlla(CanvasException e) {
        return e.getTyp() == Typ.KONFIGURATION
                || e.getTyp() == Typ.OGILTIG_TOKEN
                || e.getTyp() == Typ.FOR_MANGA_ANROP;
    }

    private void kontrolleraKonfiguration() {
        if (!harText(token)) {
            throw new CanvasException(Typ.KONFIGURATION,
                    "Canvas-token saknas. Sätt miljövariabeln CANVAS_TOKEN.");
        }
        if (!harText(kontext)) {
            throw new CanvasException(Typ.KONFIGURATION,
                    "Canvas-kalender saknas. Sätt miljövariabeln CANVAS_CONTEXT_CODE (t.ex. user_1234).");
        }
    }

    private void kontrolleraHandelse(Kalenderhandelse h) {
        if (h == null || !harText(h.getTitel()) || h.getStart() == null || h.getSlut() == null) {
            throw new CanvasException(Typ.OGILTIGA_FALT, "Händelsen saknar titel, starttid eller sluttid.");
        }
        if (h.getSlut().isBefore(h.getStart())) {
            throw new CanvasException(Typ.OGILTIGA_FALT, "Sluttiden ligger före starttiden.");
        }
    }

    private String hamtaId(JsonNode svar) {
        if (svar == null || !svar.hasNonNull("id")) {
            throw new CanvasException(Typ.ONATBART, "Canvas gav ett oväntat svar.");
        }
        return svar.get("id").asText();
    }

    private CanvasException oversatt(RestClientResponseException e) {
        int status = e.getStatusCode().value();
        String kropp = e.getResponseBodyAsString().toLowerCase();
        if (status == 401) {
            return new CanvasException(Typ.OGILTIG_TOKEN, "Token saknas, är ogiltig eller har gått ut.", e);
        }
        if (status == 403 && kropp.contains("rate limit")) {
            return new CanvasException(Typ.FOR_MANGA_ANROP, "För många anrop till Canvas. Försök igen strax.", e);
        }
        if (status == 403) {
            return new CanvasException(Typ.INGEN_BEHORIGHET, "Du saknar behörighet att ändra eller skapa händelser i den här kalendern.", e);
        }
        if (status == 404) {
            return new CanvasException(Typ.HITTAS_INTE, "Canvas hittar inte kalendern eller händelsen.", e);
        }
        if (status == 400 || status == 422) {
            return new CanvasException(Typ.OGILTIGA_FALT, "Händelsen innehåller ogiltiga uppgifter.", e);
        }
        return new CanvasException(Typ.ONATBART, "Canvas svarade med fel (" + status + ").", e);
    }

    private static boolean harText(String s) {
        return s != null && !s.isBlank();
    }
}
