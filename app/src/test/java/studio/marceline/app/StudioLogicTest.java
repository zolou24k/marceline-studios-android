package studio.marceline.app;

import static org.junit.Assert.*;

import java.io.File;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;
import org.json.JSONObject;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class StudioLogicTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    @Test public void ideasSurviveSavingAndOldFormatIsRepaired() {
        assertEquals(Arrays.asList("one", "two lines"), IdeaCodec.decode(IdeaCodec.encode(Arrays.asList("one", "two\nlines"))));
        assertEquals(Arrays.asList("a", "b"), IdeaCodec.decode("a\\nb"));
    }

    @Test public void parsesModelReplyWithExtraText() throws Exception {
        String line = "Here are ten plain words that make one spoken line number ";
        ScriptPackage s = ScriptPackage.parse("Sure! {\"title\":\"T\",\"scenes\":[{\"narration\":\"" + line + "1\"},{\"narration\":\""
                + line + "2\"},{\"narration\":\"" + line + "3\"}]} Enjoy");
        assertEquals(3, s.scenes.size());
        assertTrue(s.editorialProblems().toString(), s.editorialProblems().isEmpty());
    }

    @Test public void editorialCheckBlocksProfitPromises() {
        assertFalse(ScriptPackage.fromText("This trick has guaranteed returns.").editorialProblems().isEmpty());
        assertTrue(ScriptPackage.fromText("Bats sleep upside down. They wake at night.").editorialProblems().isEmpty());
    }

    @Test public void voiceLinesAreJoinedWithPauses() throws Exception {
        File a = wav("a.wav", 16000), b = wav("b.wav", 1600);
        File out = tmp.newFile("out.wav");
        List<Long> millis = WavAudio.join(Arrays.asList(a, b), out, 250, 1000);
        assertEquals(Arrays.asList(1250L, 1000L), millis);
        assertEquals(44 + (20000 + 16000) * 2, out.length());
    }

    private File wav(String name, int samples) throws Exception {
        ByteBuffer b = ByteBuffer.allocate(44 + samples * 2).order(ByteOrder.LITTLE_ENDIAN);
        b.put("RIFF".getBytes()).putInt(36 + samples * 2).put("WAVEfmt ".getBytes()).putInt(16).putShort((short) 1).putShort((short) 1)
                .putInt(16000).putInt(32000).putShort((short) 2).putShort((short) 16).put("data".getBytes()).putInt(samples * 2);
        File f = tmp.newFile(name);
        Files.write(f.toPath(), b.array());
        return f;
    }

    @Test public void trendTitlesAreRead() {
        assertEquals(Arrays.asList("Full moon", "Cats & dogs"), TrendFeed.parse(
                "<rss><title>Feed</title><item>\n<title>Full moon</title></item><item><title>Cats &amp; dogs</title></item></rss>"));
    }

    @Test public void uploadDetailsAreSafeForYouTube() throws Exception {
        JSONObject m = YouTube.metadata("<" + "x".repeat(150) + ">", "d", null, "private");
        assertTrue(m.getJSONObject("snippet").getString("title").length() <= 100);
        assertEquals("private", m.getJSONObject("status").getString("privacyStatus"));
        assertTrue(m.getJSONObject("status").getBoolean("containsSyntheticMedia"));
    }

    @Test public void backgroundsFollowTheWords() {
        String story = "a pickle has adventures in the sewer and vents";
        assertEquals(Scenery.Kind.SEWER, Scenery.pick(story, story, 0));
        assertEquals(Scenery.Kind.VENTS, Scenery.pick(story, story, 1));
        assertEquals(Scenery.Kind.NIGHT, Scenery.pick("hello there", "hello there", 0));
        assertEquals("whole words only", Scenery.Kind.NIGHT, Scenery.pick("seasonal events", "", 0));
    }

    @Test public void cleartextOnlyForThisPhone() {
        assertTrue(Http.isAllowed("http://127.0.0.1:8000/health"));
        assertTrue(Http.isAllowed("https://example.com"));
        assertFalse(Http.isAllowed("http://example.com"));
        assertFalse(Http.isAllowed("http://127.0.0.1.evil.com/"));
    }

    @Test public void batchesLandAtNineAndHalfPastTwoEastern() {
        java.util.TimeZone zone = java.util.TimeZone.getTimeZone("America/New_York");
        java.util.Calendar c = java.util.Calendar.getInstance(zone);
        c.clear();
        c.set(2026, java.util.Calendar.DECEMBER, 31, 8, 0);
        long morning = c.getTimeInMillis();
        assertEquals(morning + 3_600_000L, Lanes.nextSlot(morning));
        assertEquals(morning + 6 * 3_600_000L + 1_800_000L, Lanes.nextSlot(morning + 3_600_000L));
        c.set(2026, java.util.Calendar.DECEMBER, 31, 15, 0);
        long afternoon = c.getTimeInMillis();
        assertEquals(afternoon + 18 * 3_600_000L, Lanes.nextSlot(afternoon));
    }

    @Test public void facebookLaneIsMarkedAndNeverMixed() throws Exception {
        assertEquals(Lanes.FACEBOOK, Lanes.of(Lanes.FACEBOOK_KEY + "x"));
        assertEquals(Lanes.YOUTUBE, Lanes.of("idea:x"));
        assertTrue(Lanes.withDisclaimer(ScriptPackage.fromText("Save a little.")).description.contains("not financial advice"));
        JSONObject money = new JSONObject().put("title", "t").put("lane", Lanes.FACEBOOK).put("upload", "").put("fb_upload", "");
        assertTrue(Publisher.waiting(money, Lanes.FACEBOOK));
        assertFalse(Publisher.waiting(money, Lanes.YOUTUBE));
        assertFalse(Publisher.waiting(money.put("fb_upload", Library.UPLOADING), Lanes.FACEBOOK));
        assertFalse(Publisher.waiting(new JSONObject().put("title", "t").put("offline_draft", true).put("upload", ""), Lanes.YOUTUBE));
    }

    @Test public void captionsComeInShortGroupsThatFollowTheVoice() {
        List<String> groups = Words.groups("The moon woke up. She grabbed her red guitar quickly");
        assertEquals("The moon woke", groups.get(0));
        assertEquals("up.", groups.get(1));
        assertEquals("She grabbed her", groups.get(2));
        assertEquals(0, Words.at(groups, 0f));
        assertEquals(groups.size() - 1, Words.at(groups, 1.2f));
    }

    @Test public void pastedTokensAreTidiedAndRefusalsExplained() {
        assertEquals("abc_123", Cloudflare.cleanToken(" Bearer abc_123\n"));
        assertEquals("abc", Cloudflare.cleanToken("Authorization: Bearer \"abc\""));
        assertTrue(Cloudflare.explain("Server returned HTTP 401: x").contains("Workers AI"));
    }

    @Test public void bmoResearchTitlesAreRead() throws Exception {
        assertEquals(Arrays.asList("BMO: It's here"), Research.bmoTitles("{\"items\":[{\"title\":\"It&#39;s here\"},{\"title\":\"\"}]}"));
    }

    @Test public void animationNeverPassesTheMonthlyLimit() {
        assertEquals(5, Fal.seconds(2_000));
        assertEquals(7, Fal.seconds(6_100));
        assertEquals(0, Fal.seconds(9_000));
        assertTrue(Fal.fits(625, 25, 650));
        assertFalse(Fal.fits(626, 25, 650));
        assertFalse(Fal.fits(0, 25, 0));
    }

    @Test public void usedUpSourcesRestLongerThanHiccups() {
        assertTrue(Rest.howLong("HTTP 429") > Rest.howLong("HTTP 401"));
        assertTrue(Rest.howLong("HTTP 401") > Rest.howLong("connection reset"));
    }

    @Test public void aShortIdeaStillGetsSeveralScenes() {
        ScriptPackage story = Storyboard.plan("a video about a robot who finds a map", "Mystery");
        assertEquals(5, story.scenes.size());
        assertEquals("A robot who finds a map.", story.scenes.get(1).narration);
        assertTrue(story.editorialProblems().isEmpty());
        assertEquals(3, Storyboard.plan("One. Two. Three.", "Comedy").scenes.size());
    }
}
