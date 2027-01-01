package studio.marceline.app;

import java.util.ArrayList;
import java.util.List;

/** Stores the idea list as one idea per line. */
final class IdeaCodec {
    private IdeaCodec() {}

    static String encode(List<String> ideas) {
        StringBuilder out = new StringBuilder();
        for (String idea : ideas) {
            if (out.length() > 0) out.append('\n');
            out.append(idea.replaceAll("[\\r\\n]+", " "));
        }
        return out.toString();
    }

    /** Also splits on the two characters backslash-n, which builds up to 0.1.0 wrote by mistake. */
    static List<String> decode(String saved) {
        List<String> ideas = new ArrayList<>();
        if (saved == null) return ideas;
        for (String item : saved.split("\\r?\\n|\\\\n")) if (!item.trim().isEmpty()) ideas.add(item);
        return ideas;
    }
}
