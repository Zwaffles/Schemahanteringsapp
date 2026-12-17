package se.ltu.grupp10.schema.timeedit;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SchemahamtningstjanstTest {

    private Schemahamtningstjanst tjanst;
    private String exempelJson;

    @BeforeEach
    void setUp() throws IOException {
        TimeEditKlient klient = new RestClientTimeEditKlient(RestClient.builder());
        TimeEditParser parser = new JsonTimeEditParser(new ObjectMapper());
        tjanst = new Schemahamtningstjanst(klient, parser);

        Path path = Path.of("src/test/resources/timeedit/exempel-D0023E.json");
        exempelJson = Files.readString(path, StandardCharsets.UTF_8);
    }

    @Test
    void parsarExempelJsonTillKalenderhandelserOchFiltrerarBortHelgdagar() {
        List<Kalenderhandelse> handelser = tjanst.parsaJson(exempelJson);

        assertThat(handelser).hasSize(4);

        Kalenderhandelse forsta = handelser.get(0);
        assertThat(forsta.timeEditId()).isEqualTo("1234809");
        assertThat(forsta.titel()).isEqualTo("Seminarium – D0023E. Forskningsmetoder inom informationssystem");
        assertThat(forsta.startTid()).isEqualTo(LocalDateTime.of(2026, 12, 9, 16, 30));
        assertThat(forsta.slutTid()).isEqualTo(LocalDateTime.of(2026, 12, 9, 18, 0));
        assertThat(forsta.plats()).isEqualTo("Zoom");
        assertThat(forsta.detaljer()).contains("Diana Chroneer", "https://ltu-se.zoom.us/j/138791984");
    }

    @Test
    void kastarFelVidTomtSchema() {
        String tomReservations = """
                {
                  "columnheaders": ["Plats, Lokal", "Aktivitet"],
                  "info": { "reservationlimit": 1000, "reservationcount": 0 },
                  "reservations": []
                }
                """;

        assertThatThrownBy(() -> tjanst.parsaJson(tomReservations))
                .isInstanceOf(TimeEditException.class);
    }

    @Test
    void kastarFelVidOgiltigUrl() {
        assertThatThrownBy(() -> tjanst.hamtaFranUrl("inte-en-giltig-url"))
                .isInstanceOf(TimeEditException.class);
    }
}