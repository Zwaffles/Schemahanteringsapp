package se.ltu.grupp10.schema.timeedit;

import org.springframework.stereotype.Service;
import se.ltu.grupp10.schema.model.Kalenderhandelse;

import java.util.List;

/**
 * Schemahämtningstjänst – Person A.
 * Hämtar schemat från TimeEdit som JSON och omvandlar det till Kalenderhandelse-objekt.
 */
@Service
public class SchemahamtningService {

    /**
     * Hämtar schemat för en TimeEdit-länk och returnerar förslag på kalenderhändelser.
     *
     * FÖRESLAGEN SIGNATUR (Person D, 2026-12-09) – Person A bekräftar eller ändrar.
     * Person D:s flöde och tester bygger på den här signaturen, så meddela gruppen vid ändring.
     *
     * @param timeeditUrl länken till schemat i TimeEdit, som den ser ut i webbläsaren
     */
    public List<Kalenderhandelse> hamtaSchema(String timeeditUrl) {
        throw new UnsupportedOperationException("TODO Person A");
    }
}
