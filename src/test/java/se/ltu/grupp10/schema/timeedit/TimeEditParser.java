package se.ltu.grupp10.schema.timeedit;

import java.util.List;

public interface TimeEditParser {
    List<Kalenderhandelse> parsa(String json);
}