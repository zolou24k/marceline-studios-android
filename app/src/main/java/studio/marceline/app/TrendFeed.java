package studio.marceline.app;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Public Google Trends RSS feed: titles only, used as loose inspiration. */
final class TrendFeed {
    static final String URL = "https://trends.google.com/trending/rss?geo=US";
    private static final Pattern ITEM_TITLE = Pattern.compile("<item>\\s*<title>(.*?)</title>", Pattern.DOTALL);

    private TrendFeed() {}

    static List<String> parse(String xml) {
        List<String> titles = new ArrayList<>();
        Matcher m = ITEM_TITLE.matcher(xml == null ? "" : xml);
        while (m.find() && titles.size() < 10) {
            String t = m.group(1).replace("<![CDATA[", "").replace("]]>", "").replace("&apos;", "'")
                    .replace("&#39;", "'").replace("&quot;", "\"").replace("&amp;", "&").trim();
            if (!t.isEmpty()) titles.add(t);
        }
        return titles;
    }

    static List<String> fetch() {
        try { return parse(Http.request("GET", URL, null, null)); }
        catch (Exception unavailable) { return new ArrayList<>(); }
    }
}
