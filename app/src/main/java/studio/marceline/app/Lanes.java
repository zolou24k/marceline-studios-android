package studio.marceline.app;

import java.util.Calendar;
import java.util.TimeZone;

/** The two publishing lanes and their posting times. YouTube is open; Facebook is money education only. */
final class Lanes {
    static final String YOUTUBE = "youtube", FACEBOOK = "facebook";
    /** Jobs for the Facebook lane carry this at the start of their journal key. */
    static final String FACEBOOK_KEY = "fb:";
    static final String DISCLAIMER = "Educational only, not financial advice. Made with AI tools.";
    static final String MONEY_RULES =
            " This video is money, saving, banking or investing education for adults over 40 in plain, calm language. "
            + "Explain one idea. Never tell the viewer what to buy or sell, never name products or companies to invest in, "
            + "never promise returns, and do not invent statistics, rates or laws.";

    private Lanes() {}

    static String of(String jobKey) { return jobKey != null && jobKey.startsWith(FACEBOOK_KEY) ? FACEBOOK : YOUTUBE; }

    static ScriptPackage withDisclaimer(ScriptPackage s) {
        return new ScriptPackage(s.title, (s.description + "\n\n" + DISCLAIMER).trim(), s.tags, s.scenes, s.offlineDraft);
    }

    /** The next 9:00 AM or 2:30 PM US Eastern time after the given moment. */
    static long nextSlot(long now) {
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone("America/New_York"));
        for (int day = 0; ; day++) {
            for (int[] slot : new int[][]{{9, 0}, {14, 30}}) {
                c.setTimeInMillis(now);
                c.add(Calendar.DAY_OF_MONTH, day);
                c.set(Calendar.HOUR_OF_DAY, slot[0]);
                c.set(Calendar.MINUTE, slot[1]);
                c.set(Calendar.SECOND, 0);
                c.set(Calendar.MILLISECOND, 0);
                if (c.getTimeInMillis() > now) return c.getTimeInMillis();
            }
        }
    }
}
