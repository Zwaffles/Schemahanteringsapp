package se.ltu.grupp10.schema.timeedit;
import se.ltu.grupp10.schema.model.Kalenderhandelse;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class Schemahamtningstjanst {

    private final TimeEditKlient klient;
    private final TimeEditParser parser;

    public Schemahamtningstjanst(TimeEditKlient klient, TimeEditParser parser) {
        this.klient = klient;
        this.parser = parser;
    }

    public List<Kalenderhandelse> hamtaFranUrl(String url) {
        String json = klient.hamtaJson(url);
        return parser.parsa(json);
    }

    public List<Kalenderhandelse> parsaJson(String json) {
        return parser.parsa(json);
    }
}