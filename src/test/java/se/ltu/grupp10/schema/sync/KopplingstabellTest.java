package se.ltu.grupp10.schema.sync;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class KopplingstabellTest {

    @TempDir
    Path mapp;

    private Path fil() {
        return mapp.resolve("data").resolve("kopplingstabell.json");
    }

    /** En ny instans mot samma fil motsvarar en omstart av servern. */
    private Kopplingstabell starta() {
        return new Kopplingstabell(fil().toString());
    }

    @Test
    void arTomNarFilenSaknas() {
        Kopplingstabell tabell = starta();

        assertThat(tabell.antal()).isZero();
        assertThat(tabell.canvasIdFor("user_1", "1234809")).isEmpty();
        assertThat(fil()).doesNotExist();
    }

    @Test
    void sparadKopplingHittas() {
        Kopplingstabell tabell = starta();

        tabell.spara("user_1", "1234809", "98765");

        assertThat(tabell.canvasIdFor("user_1", "1234809")).contains("98765");
        assertThat(tabell.antal()).isEqualTo(1);
    }

    @Test
    void kopplingFinnsKvarEfterOmstart() {
        starta().spara("user_1", "1234809", "98765");

        assertThat(fil()).exists();
        assertThat(starta().canvasIdFor("user_1", "1234809")).contains("98765");
    }

    @Test
    void sammaHandelseIOlikaKalendrarHallsIsar() {
        Kopplingstabell tabell = starta();

        tabell.spara("user_1", "1234809", "111");
        tabell.spara("course_2", "1234809", "222");

        assertThat(tabell.canvasIdFor("user_1", "1234809")).contains("111");
        assertThat(tabell.canvasIdFor("course_2", "1234809")).contains("222");
        assertThat(tabell.antal()).isEqualTo(2);
    }

    @Test
    void nyKopplingErsatterGammal() {
        Kopplingstabell tabell = starta();

        tabell.spara("user_1", "1234809", "111");
        tabell.spara("user_1", "1234809", "333");

        assertThat(tabell.canvasIdFor("user_1", "1234809")).contains("333");
        assertThat(tabell.antal()).isEqualTo(1);
    }

    @Test
    void borttagenKopplingFinnsInteKvarEfterOmstart() {
        Kopplingstabell tabell = starta();
        tabell.spara("user_1", "1234809", "98765");

        tabell.taBort("user_1", "1234809");

        assertThat(starta().canvasIdFor("user_1", "1234809")).isEmpty();
        assertThat(starta().antal()).isZero();
    }

    @Test
    void trasigFilStopparStarten() throws IOException {
        Files.createDirectories(fil().getParent());
        Files.writeString(fil(), "det här är inte json");

        assertThatThrownBy(this::starta)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("kopplingstabellen");
    }
}
