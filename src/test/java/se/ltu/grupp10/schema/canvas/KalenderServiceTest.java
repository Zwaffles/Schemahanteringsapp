
package se.ltu.grupp10.schema.canvas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import se.ltu.grupp10.schema.canvas.CanvasException.Typ;
import se.ltu.grupp10.schema.model.Kalenderhandelse;
import se.ltu.grupp10.schema.model.Kalenderhandelse.Status;


class KalenderServiceTest {

    private MockRestServiceServer server;
    private KalenderService service;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        service = new KalenderService(
                builder, "https://canvas.test", "test-token", "user_1");
    }

    private static Kalenderhandelse exempel() {
        return new Kalenderhandelse(
                "1055388",
                "D0031N",
                "Lektion",
                LocalDateTime.of(2026, 12, 15, 10, 15),
                LocalDateTime.of(2026, 12, 15, 11, 45),
                "A1301"
        );
    }

    // ==========================================
    // SKAPA OCH UPPDATERA HÄNDELSER
    // ==========================================

    @Test
    void skaparHandelseOchReturnerarCanvasId() {
        server.expect(requestTo(
                        "https://canvas.test/api/v1/calendar_events.json"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer test-token"))
                .andExpect(content().formDataContains(Map.of(
                        "calendar_event[context_code]", "user_1",
                        "calendar_event[title]", "Lektion",
                        "calendar_event[start_at]", "2026-12-15T10:15+01:00",
                        "calendar_event[end_at]", "2026-12-15T11:45+01:00",
                        "calendar_event[location_name]", "A1301")))
                .andRespond(withSuccess(
                        "{\"id\":124017}", MediaType.APPLICATION_JSON));

        assertThat(service.skapa(exempel())).isEqualTo("124017");
        server.verify();
    }

    @Test
    void uppdateraSkickarPutMotRattId() {
        server.expect(requestTo(
                        "https://canvas.test/api/v1/calendar_events/124017.json"))
                .andExpect(method(HttpMethod.PUT))
                .andExpect(header("Authorization", "Bearer test-token"))
                .andExpect(content().formDataContains(
                        Map.of("calendar_event[title]", "Lektion")))
                .andRespond(withSuccess(
                        "{\"id\":124017}", MediaType.APPLICATION_JSON));

        service.uppdatera("124017", exempel());
        server.verify();
    }

    // ==========================================
    // VALIDERING AV OBLIGATORISKA FÄLT
    // ==========================================

    static Stream<Arguments> ogiltigaHandelser() {
        Kalenderhandelse utanTitel = exempel();
        utanTitel.setTitel(null);

        Kalenderhandelse tomTitel = exempel();
        tomTitel.setTitel("");

        Kalenderhandelse blankTitel = exempel();
        blankTitel.setTitel(" ");

        Kalenderhandelse utanStart = exempel();
        utanStart.setStart(null);

        Kalenderhandelse utanSlut = exempel();
        utanSlut.setSlut(null);

        Kalenderhandelse slutForeStart = exempel();
        slutForeStart.setSlut(
                slutForeStart.getStart().minusMinutes(1));

        return Stream.of(
                Arguments.of("titel saknas (null)", utanTitel),
                Arguments.of("titel är tom", tomTitel),
                Arguments.of("titel är bara blanksteg", blankTitel),
                Arguments.of("starttid saknas", utanStart),
                Arguments.of("sluttid saknas", utanSlut),
                Arguments.of("sluttid före starttid", slutForeStart),
                Arguments.of("händelsen är null", null)
        );
    }

    @ParameterizedTest(name = "skapa stoppas: {0}")
    @MethodSource("ogiltigaHandelser")
    void skapaStoppasUtanAnrop(
            String beskrivning, Kalenderhandelse h) {

        assertThatThrownBy(() -> service.skapa(h))
                .isInstanceOf(CanvasException.class)
                .hasFieldOrPropertyWithValue(
                        "typ", Typ.OGILTIGA_FALT);

        server.verify();
    }

    @ParameterizedTest(name = "uppdatera stoppas: {0}")
    @MethodSource("ogiltigaHandelser")
    void uppdateraStoppasUtanAnrop(
            String beskrivning, Kalenderhandelse h) {

        assertThatThrownBy(() -> service.uppdatera("124017", h))
                .isInstanceOf(CanvasException.class)
                .hasFieldOrPropertyWithValue(
                        "typ", Typ.OGILTIGA_FALT);

        server.verify();
    }

    @ParameterizedTest(name = "uppdatera stoppas när Canvas-id är {0}")
    @ValueSource(strings = {"", " "})
    void uppdateraStoppasUtanCanvasId(String canvasId) {

        assertThatThrownBy(
                () -> service.uppdatera(canvasId, exempel()))
                .isInstanceOf(CanvasException.class)
                .hasFieldOrPropertyWithValue(
                        "typ", Typ.OGILTIGA_FALT);

        server.verify();
    }

    @Test
    void uppdateraStoppasNarCanvasIdArNull() {

        assertThatThrownBy(
                () -> service.uppdatera(null, exempel()))
                .isInstanceOf(CanvasException.class)
                .hasFieldOrPropertyWithValue(
                        "typ", Typ.OGILTIGA_FALT);

        server.verify();
    }

    @Test
    void ofullstandigHandelseUtanCanvasIdSkaparInteVidOverfor() {
        Kalenderhandelse h = exempel();
        h.setSlut(null);

        assertThatThrownBy(() -> service.overfor(h))
                .isInstanceOf(CanvasException.class)
                .hasFieldOrPropertyWithValue(
                        "typ", Typ.OGILTIGA_FALT);

        server.verify();
    }

    // ==========================================
    // AUTENTISERING OCH KONFIGURATION
    // ==========================================

    @Test
    void ogiltigTokenGerOgiltigTokenFel() {
        server.expect(requestTo(
                        "https://canvas.test/api/v1/calendar_events.json"))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"errors\":[{\"message\":\"Invalid access token.\"}]}"));

        assertThatThrownBy(() -> service.skapa(exempel()))
                .isInstanceOf(CanvasException.class)
                .hasFieldOrPropertyWithValue(
                        "typ", CanvasException.Typ.OGILTIG_TOKEN);
    }

    @Test
    void saknadTokenGerKonfigurationsfelUtanAnrop() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer s =
                MockRestServiceServer.bindTo(builder).build();

        KalenderService utanToken = new KalenderService(
                builder, "https://canvas.test", "", "user_1");

        assertThatThrownBy(() -> utanToken.skapa(exempel()))
                .isInstanceOf(CanvasException.class)
                .hasFieldOrPropertyWithValue(
                        "typ", Typ.KONFIGURATION)
                .hasMessageContaining("CANVAS_TOKEN");

        s.verify();
    }

    @Test
    void saknadKalenderGerKonfigurationsfelUtanAnrop() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer s =
                MockRestServiceServer.bindTo(builder).build();

        KalenderService utanKontext = new KalenderService(
                builder, "https://canvas.test", "test-token", "");

        assertThatThrownBy(() -> utanKontext.skapa(exempel()))
                .isInstanceOf(CanvasException.class)
                .hasFieldOrPropertyWithValue(
                        "typ", Typ.KONFIGURATION)
                .hasMessageContaining("CANVAS_CONTEXT_CODE");

        s.verify();
    }

    // ==========================================
    // VALFRIA FÄLT: PLATS OCH BESKRIVNING
    // ==========================================

    @Test
    void skapaSkickarInteTommaFaltNarPlatsOchBeskrivningSaknas() {
        Kalenderhandelse h = exempel();
        h.setPlats(null);
        h.setBeskrivning(null);

        server.expect(requestTo(
                        "https://canvas.test/api/v1/calendar_events.json"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(request -> {
                    String body =
                            ((MockClientHttpRequest) request)
                                    .getBodyAsString();

                    assertThat(body).doesNotContain("location_name");
                    assertThat(body).doesNotContain("description");
                })
                .andRespond(withSuccess(
                        "{\"id\":1}", MediaType.APPLICATION_JSON));

        assertThat(service.skapa(h)).isEqualTo("1");
        server.verify();
    }

    @Test
    void skapaSkickarBeskrivningNarDenFinns() {
        Kalenderhandelse h = exempel();
        h.setBeskrivning("Ta med laptop");

        server.expect(requestTo(
                        "https://canvas.test/api/v1/calendar_events.json"))
                .andExpect(content().formDataContains(Map.of(
                        "calendar_event[description]", "Ta med laptop",
                        "calendar_event[location_name]", "A1301")))
                .andRespond(withSuccess(
                        "{\"id\":1}", MediaType.APPLICATION_JSON));

        service.skapa(h);
        server.verify();
    }

    @Test
    void uppdateraRensarPlatsOchBeskrivningNarDeTagitsBort() {
        Kalenderhandelse h = exempel();
        h.setPlats(null);
        h.setBeskrivning(null);

        server.expect(requestTo(
                        "https://canvas.test/api/v1/calendar_events/124017.json"))
                .andExpect(method(HttpMethod.PUT))
                .andExpect(content().formDataContains(Map.of(
                        "calendar_event[location_name]", "",
                        "calendar_event[description]", "")))
                .andRespond(withSuccess(
                        "{\"id\":124017}", MediaType.APPLICATION_JSON));

        service.uppdatera("124017", h);
        server.verify();
    }

    // ==========================================
    // TIDSZONER
    // ==========================================

    @Test
    void sommartidGerOffsetPlus2OchVintertidPlus1() {
        Kalenderhandelse sommar = exempel();

        sommar.setStart(
                LocalDateTime.of(2027, 6, 15, 10, 15));
        sommar.setSlut(
                LocalDateTime.of(2027, 6, 15, 11, 45));

        assertThat(sommar.startForCanvas())
                .isEqualTo("2027-06-15T10:15+02:00");

        assertThat(exempel().startForCanvas())
                .isEqualTo("2026-12-15T10:15+01:00");
    }

    // ==========================================
    // ÖVERFÖRING TILL CANVAS
    // ==========================================

    @Test
    void overforUppdaterarNarCanvasIdFinns() {
        Kalenderhandelse h = exempel();
        h.setCanvasId("124017");

        server.expect(requestTo(
                        "https://canvas.test/api/v1/calendar_events/124017.json"))
                .andExpect(method(HttpMethod.PUT))
                .andRespond(withSuccess(
                        "{\"id\":124017}", MediaType.APPLICATION_JSON));

        service.overfor(h);

        assertThat(h.getStatus()).isEqualTo(Status.UPPDATERAD);
        assertThat(h.getCanvasId()).isEqualTo("124017");

        server.verify();
    }

    @Test
    void overforSkaparNyNarHandelsenRaderatsICanvas() {
        Kalenderhandelse h = exempel();
        h.setCanvasId("124017");

        server.expect(requestTo(
                        "https://canvas.test/api/v1/calendar_events/124017.json"))
                .andExpect(method(HttpMethod.PUT))
                .andRespond(withResourceNotFound());

        server.expect(requestTo(
                        "https://canvas.test/api/v1/calendar_events.json"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(
                        "{\"id\":999}", MediaType.APPLICATION_JSON));

        service.overfor(h);

        assertThat(h.getStatus()).isEqualTo(Status.SKAPAD);
        assertThat(h.getCanvasId()).isEqualTo("999");

        server.verify();
    }

    @Test
    void overforSkaparNyNarCanvasGer403PaRaderadHandelse() {
        Kalenderhandelse h = exempel();
        h.setCanvasId("124017");

        server.expect(requestTo(
                        "https://canvas.test/api/v1/calendar_events/124017.json"))
                .andExpect(method(HttpMethod.PUT))
                .andRespond(withStatus(HttpStatus.FORBIDDEN));

        server.expect(requestTo(
                        "https://canvas.test/api/v1/calendar_events.json"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(
                        "{\"id\":999}", MediaType.APPLICATION_JSON));

        service.overfor(h);

        assertThat(h.getStatus()).isEqualTo(Status.SKAPAD);
        assertThat(h.getCanvasId()).isEqualTo("999");

        server.verify();
    }

    @Test
    void overforKastarBehorighetsfelNarBadePutOchPostGer403() {
        Kalenderhandelse h = exempel();
        h.setCanvasId("124017");

        server.expect(requestTo(
                        "https://canvas.test/api/v1/calendar_events/124017.json"))
                .andExpect(method(HttpMethod.PUT))
                .andRespond(withStatus(HttpStatus.FORBIDDEN));

        server.expect(requestTo(
                        "https://canvas.test/api/v1/calendar_events.json"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.FORBIDDEN));

        assertThatThrownBy(() -> service.overfor(h))
                .isInstanceOf(CanvasException.class)
                .hasFieldOrPropertyWithValue(
                        "typ", Typ.INGEN_BEHORIGHET);

        server.verify();
    }

    // ==========================================
    // BATCHÖVERFÖRING
    // ==========================================

    @Test
    void batchFortsatterEfterEnMisslyckadHandelseOchHopparOverEjInkluderade() {
        Kalenderhandelse ok = exempel();
        Kalenderhandelse felaktig = exempel();
        Kalenderhandelse bortvald = exempel();

        bortvald.setInkludera(false);

        server.expect(requestTo(
                        "https://canvas.test/api/v1/calendar_events.json"))
                .andRespond(withSuccess(
                        "{\"id\":1}", MediaType.APPLICATION_JSON));

        server.expect(requestTo(
                        "https://canvas.test/api/v1/calendar_events.json"))
                .andRespond(withStatus(HttpStatus.UNPROCESSABLE_ENTITY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"errors\":[]}"));

        service.overforAlla(List.of(ok, felaktig, bortvald));

        assertThat(ok.getStatus()).isEqualTo(Status.SKAPAD);
        assertThat(ok.getCanvasId()).isEqualTo("1");

        assertThat(felaktig.getStatus()).isEqualTo(Status.MISSLYCKAD);
        assertThat(felaktig.getFelmeddelande()).isNotBlank();

        assertThat(bortvald.getStatus()).isEqualTo(Status.EJ_OVERFORD);

        server.verify();
    }

    @Test
    void batchAvbryterNarTokenArOgiltig() {
        server.expect(requestTo(
                        "https://canvas.test/api/v1/calendar_events.json"))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"errors\":[]}"));

        assertThatThrownBy(
                () -> service.overforAlla(
                        List.of(exempel(), exempel())))
                .isInstanceOf(CanvasException.class)
                .hasFieldOrPropertyWithValue(
                        "typ", CanvasException.Typ.OGILTIG_TOKEN);

        server.verify();
    }

    @Test
    void ofullstandigHandelseMarkerasMisslyckadUtanAnropOchOvrigaFortsatter() {
        Kalenderhandelse ok = exempel();

        Kalenderhandelse utanTitel = exempel();
        utanTitel.setTitel("");

        Kalenderhandelse bortvaldOchOfullstandig = exempel();
        bortvaldOchOfullstandig.setStart(null);
        bortvaldOchOfullstandig.setInkludera(false);

        // Endast den giltiga händelsen ska nå Canvas.
        server.expect(requestTo(
                        "https://canvas.test/api/v1/calendar_events.json"))
                .andRespond(withSuccess(
                        "{\"id\":1}", MediaType.APPLICATION_JSON));

        service.overforAlla(
                List.of(ok, utanTitel, bortvaldOchOfullstandig));

        assertThat(ok.getStatus()).isEqualTo(Status.SKAPAD);

        assertThat(utanTitel.getStatus()).isEqualTo(Status.MISSLYCKAD);
        assertThat(utanTitel.getFelmeddelande()).contains("titel");

        assertThat(bortvaldOchOfullstandig.getStatus())
                .isEqualTo(Status.EJ_OVERFORD);

        assertThat(bortvaldOchOfullstandig.getFelmeddelande()).isNull();

        server.verify();
    }
}
