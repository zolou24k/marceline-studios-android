package studio.marceline.app;

import java.util.ArrayList;
import java.util.List;

/**
 * Turns a one-line idea into five shots when no AI writer is available, so a short idea never
 * becomes one still picture. The lines are a fixed pattern, not creative writing.
 */
final class Storyboard {
    private static final String[][] HOOKS = {
            {"Adventure", "One step decided everything."},
            {"Mystery", "Something here does not add up."},
            {"Spooky", "Do not look behind you yet."},
            {"Comedy", "This plan had one tiny problem."},
            {"Fantasy", "The old magic just woke up."},
            {"Science fiction", "The signal was not supposed to answer."}};
    private static final String[] SHOTS = {
            "Extreme close-up, surprised face, dramatic light: ",
            "Wide establishing shot showing the whole place: ",
            "Low angle action shot, character moving forward: ",
            "Over the shoulder view of a startling discovery: ",
            "Wide cinematic final shot at sunset, character looking ahead: "};

    private Storyboard() {}

    static ScriptPackage plan(String idea, String genre) {
        ScriptPackage plain = ScriptPackage.fromText(idea);
        String clean = idea.trim().replaceAll("\\s+", " ");
        // The owner's own longer text already has its scenes.
        if (plain.scenes.size() >= 3 || clean.split(" ").length > 35) return plain;
        String hook = HOOKS[0][1];
        for (String[] pair : HOOKS) if (pair[0].equals(genre)) hook = pair[1];
        String subject = clean.replaceFirst("(?i)^(make |create )?(me )?(a |an )?(short )?(video|story) (about|of) ", "");
        if (subject.isEmpty()) return plain;
        String sentence = Character.toUpperCase(subject.charAt(0)) + subject.substring(1);
        if (!sentence.matches(".*[.!?]$")) sentence += ".";
        String[] lines = {hook, sentence, "So the first move was made, with no turning back.",
                "Then came the part nobody saw coming.", "Would you have kept going? Tell me below."};
        List<ScriptPackage.Scene> scenes = new ArrayList<>();
        for (int i = 0; i < lines.length; i++)
            scenes.add(new ScriptPackage.Scene(ScriptPackage.shorten(lines[i], 60), lines[i], SHOTS[i] + subject));
        return new ScriptPackage(plain.title, plain.description, plain.tags, scenes, true);
    }
}
