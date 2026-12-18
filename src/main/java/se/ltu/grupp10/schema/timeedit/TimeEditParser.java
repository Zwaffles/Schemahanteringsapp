package se.ltu.grupp10.schema.timeedit;
import se.ltu.grupp10.schema.model.Kalenderhandelse;

import java.util.List;

public interface TimeEditParser {
    List<Kalenderhandelse> parsa(String json);
}