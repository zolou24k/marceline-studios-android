package studio.marceline.app;

import java.util.ArrayList;
import java.util.List;

/** Splits a spoken line into short on-screen groups and times each by its share of the letters. */
final class Words {
    private Words() {}

    static List<String> groups(String line) {
        List<String> groups = new ArrayList<>();
        StringBuilder group = new StringBuilder();
        int words = 0;
        for (String word : line.trim().split("\\s+")) {
            if (words > 0 && (words == 3 || group.length() + word.length() > 16)) {
                groups.add(group.toString());
                group.setLength(0);
                words = 0;
            }
            if (words > 0) group.append(' ');
            group.append(word);
            words++;
            if (word.matches(".*[.!?,;:]$")) {
                groups.add(group.toString());
                group.setLength(0);
                words = 0;
            }
        }
        if (group.length() > 0) groups.add(group.toString());
        return groups;
    }

    /** Which group is on screen after this fraction (0 to 1) of the spoken line. */
    static int at(List<String> groups, float fraction) {
        int total = 0;
        for (String g : groups) total += g.length() + 1;
        int passed = 0;
        for (int i = 0; i < groups.size(); i++) {
            passed += groups.get(i).length() + 1;
            if (fraction * total < passed) return i;
        }
        return groups.size() - 1;
    }
}
