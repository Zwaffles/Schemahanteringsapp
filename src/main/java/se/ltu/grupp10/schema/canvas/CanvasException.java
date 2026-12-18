package se.ltu.grupp10.schema.canvas;

// Fel vid anrop mot Canvas. Meddelandet är skrivet för att kunna visas för användaren.
public class CanvasException extends RuntimeException {

    public enum Typ {
        KONFIGURATION, OGILTIG_TOKEN, INGEN_BEHORIGHET, FOR_MANGA_ANROP,
        OGILTIGA_FALT, HITTAS_INTE, ONATBART
    }

    private final Typ typ;

    public CanvasException(Typ typ, String meddelande) {
        super(meddelande);
        this.typ = typ;
    }

    public CanvasException(Typ typ, String meddelande, Throwable orsak) {
        super(meddelande, orsak);
        this.typ = typ;
    }

    public Typ getTyp() {
        return typ;
    }
}
