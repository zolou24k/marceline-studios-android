package studio.marceline.app;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Chooses which drawn backgrounds suit the words of a video. */
final class Scenery {
    enum Kind { NIGHT, SEWER, VENTS, FOREST, CITY, OCEAN, SPACE }

    private static final String[] WORDS = {
            "sewers?|drains?|underground|slime|gutters?", "vents?|ducts?|pipes?|factory|lab(oratory)?",
            "forests?|woods|trees?|jungle|camp(ing)?", "city|cities|streets?|buildings?|downtown|rooftops?",
            "ocean|sea|beach|underwater|fish|sharks?|boats?", "space|planets?|rockets?|aliens?|galaxy|astronauts?"};

    private Scenery() {}

    private static List<Kind> matches(String text) {
        List<Kind> found = new ArrayList<>();
        String lower = text == null ? "" : text.toLowerCase(Locale.ROOT);
        for (int i = 0; i < WORDS.length; i++) {
            if (Pattern.compile("\\b(" + WORDS[i] + ")\\b").matcher(lower).find()) found.add(Kind.values()[i + 1]);
        }
        return found;
    }

    /** The scene's own words come first, then the video's theme, then the night sky. */
    static Kind pick(String sceneText, String wholeScript, int index) {
        List<Kind> found = matches(sceneText);
        if (found.isEmpty()) found = matches(wholeScript);
        return found.isEmpty() ? Kind.NIGHT : found.get(index % found.size());
    }
}
