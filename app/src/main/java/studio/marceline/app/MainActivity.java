package studio.marceline.app;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import java.io.File;
import android.app.AlertDialog;
import android.os.Bundle;
import android.graphics.Typeface;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;

public class MainActivity extends Activity {
    private final int bg = Theme.BG, panel = Theme.PANEL, text = Theme.TEXT, muted = Theme.MUTED, accent = Theme.LAVENDER;
    private final ArrayList<String> ideaList = new ArrayList<>();
    private final ArrayList<String> queueList = new ArrayList<>();
    private LinearLayout root;
    private BmoSharedBrainClient bmo;
    private VideoCapsuleStore capsule;
    private SupabaseStudioClient cloud;
    private PersistentProductionJournal productionJournal;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        bmo = new BmoSharedBrainClient(this);
        capsule = new VideoCapsuleStore(this);
        cloud = new SupabaseStudioClient(this);
        productionJournal = new PersistentProductionJournal(this);
        loadIdeas();
        loadQueue();
        buildDashboard();
        Autopilot.schedule(this);
        PostWorker.schedule(this, androidx.work.ExistingWorkPolicy.KEEP);
    }

    private TextView label(String value, int size, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(value); v.setTextSize(size); v.setTextColor(color); v.setPadding(0,6,0,6);
        if (bold) v.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return v;
    }

    private Button button(String value, Runnable action) {
        return styled(value, action, Theme.PANEL, Theme.PANEL_EDGE);
    }

    private Button styled(String value, Runnable action, int fill, int edge) {
        Button b = new Button(this); b.setText(value); b.setTextColor(text); b.setAllCaps(false); b.setTextSize(15);
        b.setBackground(Theme.pressable(this, fill, edge));
        b.setStateListAnimator(null);
        b.setMinHeight(Theme.dp(this,52));
        b.setPadding(Theme.dp(this,12),Theme.dp(this,8),Theme.dp(this,12),Theme.dp(this,8));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
        p.setMargins(0,Theme.dp(this,8),0,0); b.setLayoutParams(p);
        b.setOnClickListener(v -> action.run()); return b;
    }

    /** Two buttons side by side; they share the height of the taller one. */
    private void tiles(Button left, Button right) {
        LinearLayout row = new LinearLayout(this);
        for (Button b : new Button[]{left, right}) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1);
            p.setMargins(b==left?0:Theme.dp(this,4), Theme.dp(this,8), b==left?Theme.dp(this,4):0, 0);
            b.setMinHeight(Theme.dp(this,68));
            row.addView(b, p);
        }
        root.addView(row);
    }

    private void section(String name) {
        TextView v = label(name,12,Theme.CANDLE,true); v.setLetterSpacing(.2f);
        v.setPadding(Theme.dp(this,4),Theme.dp(this,18),0,0); root.addView(v);
    }

    private ScrollView screen() {
        ScrollView scroll = new ScrollView(this); scroll.setBackgroundColor(bg); scroll.setClipToPadding(false);
        root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        int side = Theme.dp(this,16); root.setPadding(side,side,side,side*2); scroll.addView(root);
        keepClearOfSystemBars(scroll);
        return scroll;
    }

    private void buildDashboard() {
        ScrollView scroll = screen();
        root.addView(new HeroView(this));
        Button create = styled("▶ Make a video",this::makeVideo,Theme.WINE,Theme.CRIMSON);
        create.setTextSize(19); create.setMinHeight(Theme.dp(this,64)); root.addView(create);
        int ready = 0; for (String[] step : setupSteps()) if (step[2].equals("yes")) ready++;
        int total = setupSteps().length;
        if (ready < total) root.addView(styled("Finish setup: "+ready+" of "+total+" ready",this::showSetup,Theme.PANEL,Theme.CANDLE));
        root.addView(card("TONIGHT IN THE STUDIO", queueLine()
            +"\nAutopilot: "+(Autopilot.enabled(this)?"on, up to "+Autopilot.perDay(this)+" a day per lane":"off")
            +"\nPosting: "+postingLine()
            +"\nLast: "+Autopilot.lastNote(this)));
        section("CREATE");
        tiles(button("+ Add an idea", this::addIdea), button("View idea desk", this::showIdeas));
        tiles(button("Autopilot", this::autopilotSettings), button("Creator assist", this::creatorAssist));
        section("LIBRARY");
        tiles(button("Video library", this::showCapsule), button("Production jobs", this::showProductionJournal));
        section("CHANNELS");
        tiles(button("Channel performance", this::channelPerformance), button("40-video tracker", this::launchTracker));
        root.addView(channelSummaryCard());
        section("MORE");
        tiles(button("Setup", this::showSetup), button("Simple task list", this::showQueue));
        tiles(button("Research", this::showResearch), button("Cloud studio account", this::cloudStudio));
        root.addView(label("Android build "+versionName(),12,muted,false));
        setContentView(scroll);
    }

    private String queueLine() {
        try {
            int waiting = productionJournal.count(PersistentProductionJournal.JobState.QUEUED)
                + productionJournal.count(PersistentProductionJournal.JobState.RETRY_WAIT);
            int running = productionJournal.count(PersistentProductionJournal.JobState.RUNNING);
            return "Queue: "+running+" being made, "+waiting+" waiting • "+capsule.listVideos().size()+" videos saved";
        } catch (Exception e) { return "Queue could not be read."; }
    }

    private String postingLine() {
        String where = Autopilot.autoUpload(this) ? (Autopilot.autoFacebook(this) ? "YouTube and Facebook" : "YouTube")
            : Autopilot.autoFacebook(this) ? "Facebook" : "";
        if (where.isEmpty() || !Autopilot.enabled(this)) return "only when you tap";
        return where + (Autopilot.batches(this) ? " at 9:00 AM and 2:30 PM Eastern" : " as videos are made");
    }

    private LinearLayout channelSummaryCard() {
        android.content.SharedPreferences p=getSharedPreferences("studio",MODE_PRIVATE);
        long synced=p.getLong("youtube_synced",0);
        return card("CHANNEL NUMBERS", "YouTube: "+p.getInt("youtube_views",0)+" views • "+p.getInt("youtube_subscribers",0)+" subscribers"
            +"\nFacebook: "+p.getInt("facebook_views",0)+" views • "+p.getInt("facebook_followers",0)+" followers"
            +"\n"+(synced==0?"Typed in by you until YouTube numbers are connected.":"YouTube synced "+new java.text.SimpleDateFormat("MMM d h:mm a",java.util.Locale.US).format(new java.util.Date(synced))));
    }

    /** name, explanation, "yes" when done */
    private String[][] setupSteps() {
        Facebook facebook = new Facebook(this);
        AiWriter writer = new AiWriter(this);
        boolean signed = AppSignature.OWNER_SHA1.equals(AppSignature.sha1(this));
        return new String[][]{
            {"Permanent signing key", signed?"This build is signed with your key.":"Add the two secrets on GitHub, build again, then install that build. YouTube sign-in needs it.", signed?"yes":"no"},
            {"YouTube", YouTube.connected(this)?"Connected. Uploads are "+YouTube.privacy(this)+".":"Sign in and choose who can see uploads.", YouTube.connected(this)?"yes":"no"},
            {"AI pictures (Cloudflare, free daily allowance)", new Cloudflare(this).verified()?"Working. Each scene gets its own AI picture.":"Without this, videos use plain drawn backgrounds.", new Cloudflare(this).verified()?"yes":"no"},
            {"AI writer", writer.isConfigured()?writer.describe():"Cloudflare covers this too. Or paste a key, or connect BMO. Without it your own words are read aloud.", writer.isConfigured()?"yes":"no"},
            {"Facebook Page", facebook.isConnected()?"Saved: "+(facebook.pageName().isEmpty()?facebook.pageId():facebook.pageName()):"Paste your Page ID and Page access token.", facebook.isConnected()?"yes":"no"},
        };
    }

    private void showSetup() {
        setContentView(screen());
        root.addView(label("SETUP",22,accent,true));
        root.addView(button("← Back to studio",this::buildDashboard));
        String[][] steps = setupSteps();
        for (int i=0;i<steps.length;i++) {
            root.addView(card((steps[i][2].equals("yes")?"✓ ":"○ ")+steps[i][0], steps[i][1]));
            if (i==0) root.addView(button("Copy this build's SHA-1",()->{
                android.content.ClipboardManager board=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
                board.setPrimaryClip(android.content.ClipData.newPlainText("SHA-1",AppSignature.sha1(this)));
                toast("Copied "+AppSignature.sha1(this));
            }));
            if (i==1) root.addView(button("Connect YouTube",this::connectYouTube));
            if (i==2) {
                root.addView(button("Cloudflare setup",this::cloudflareSettings));
                CogVideo free=new CogVideo(this);
                root.addView(card("FREE SOURCES (switch by themselves)","Pictures: Cloudflare, then AI Horde (no account), then drawn art."
                    +"\nMoving opening: "+(free.isConnected()?"CogVideo, free.":"add a free CogVideo key to turn on.")));
                root.addView(button("Free video key",this::cogSettings));
                Fal fal=new Fal(this);
                root.addView(card("ANIMATION (optional, paid)",fal.isConnected()?"On. "+dollars(fal.spentCents())+" of "+dollars(fal.limitCents())+" used this month."
                    :"fal.ai moves the opening picture of each video. About $0.25 a video; you set a monthly limit."));
                root.addView(button("Animation setup",this::falSettings));
            }
            if (i==3) { root.addView(button("AI writer setup",this::aiSettings)); root.addView(button("Connect to BMO",this::bmoSettings)); }
            if (i==4) root.addView(button("Facebook Page setup",this::facebookSettings));
        }
        root.addView(card("VOICE","Videos are read by your phone's text-to-speech voice. Pick the one you like in its settings."));
        root.addView(button("Voice settings",()->{
            try { startActivity(new Intent("com.android.settings.TTS_SETTINGS")); }
            catch(Exception e) { toast("Open Settings and search for Text-to-speech."); }
        }));
        root.addView(card("BACKGROUND WORK","If Autopilot runs late, set this app's battery use to Unrestricted."));
        root.addView(button("App settings",()->startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package",getPackageName(),null)))));
    }

    private void cloudflareSettings() {
        Cloudflare cloudflare = new Cloudflare(this);
        EditText account=field("Account ID",cloudflare.accountId(),false);
        EditText token=field("Workers AI API token (blank keeps the saved one)","",true);
        AlertDialog.Builder dialog=new AlertDialog.Builder(this).setTitle("Cloudflare AI")
            .setView(form("From dash.cloudflare.com: Workers AI > Use REST API. Both are encrypted or kept only on this phone.",account,token))
            .setNegativeButton("Cancel",null)
            .setPositiveButton("Save & test",(d,w)->{
                try { cloudflare.save(account.getText().toString(),token.getText().toString()); } catch(Exception e) { toast(e.getMessage()); return; }
                toast("Testing…");
                new Thread(()->{
                    File test=new File(getCacheDir(),"cloudflare_test.png");
                    try { cloudflare.picture("a purple bat flying past a full moon",test); cloudflare.markVerified(); Rest.wake(this,"cloudflare"); Rest.wake(this,"cloudflare_text"); runOnUiThread(()->{message("Cloudflare works","A test picture was made.");showSetup();}); }
                    catch(Exception e) { runOnUiThread(()->message("Cloudflare did not accept that",Cloudflare.explain(e.getMessage()))); }
                    finally { test.delete(); }
                }).start();
            });
        if(cloudflare.isConnected()) dialog.setNeutralButton("Disconnect",(d,w)->{
            try { cloudflare.disconnect(); } catch(Exception e) { toast(e.getMessage()); }
            showSetup();
        });
        dialog.show();
    }

    private static String dollars(int cents) { return String.format(java.util.Locale.US,"$%.2f",cents/100.0); }

    private void cogSettings() {
        CogVideo free=new CogVideo(this);
        EditText key=field("bigmodel.cn API key (blank removes it)","",true);
        new AlertDialog.Builder(this).setTitle("Free video (CogVideoX-Flash)")
            .setView(form("A free model from Zhipu, on its China-side site open.bigmodel.cn. Your picture and its description are sent there.",key))
            .setNegativeButton("Cancel",null)
            .setPositiveButton("Save",(d,w)->{
                try { free.save(key.getText().toString()); Rest.wake(this,"cogvideo"); showSetup(); }
                catch(Exception e) { toast(e.getMessage()); }
            }).show();
    }

    private void falSettings() {
        Fal fal=new Fal(this);
        EditText key=field("fal.ai API key (blank keeps the saved one)","",true);
        EditText limit=field("Monthly limit in dollars",String.format(java.util.Locale.US,"%.2f",fal.limitCents()/100.0),false);
        limit.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        AlertDialog.Builder dialog=new AlertDialog.Builder(this).setTitle("AI animation")
            .setView(form("This spends your fal.ai credit: $0.25 to $0.40 per video. The app stops at your monthly limit. Needs Cloudflare working too.",key,limit))
            .setNegativeButton("Cancel",null)
            .setPositiveButton("Save",(d,w)->{
                try { fal.save(key.getText().toString(),(int)Math.round(Double.parseDouble(limit.getText().toString().trim())*100)); showSetup(); }
                catch(NumberFormatException e) { toast("Type the limit as a number, like 6.50"); }
                catch(Exception e) { toast(e.getMessage()); }
            });
        if(fal.isConnected()) dialog.setNeutralButton("Turn off",(d,w)->{
            try { fal.disconnect(); } catch(Exception e) { toast(e.getMessage()); }
            showSetup();
        });
        dialog.show();
    }

    private void facebookSettings() {
        Facebook facebook = new Facebook(this);
        EditText id=field("Page ID (numbers)",facebook.pageId(),false);
        EditText token=field("Page access token (blank keeps the saved one)","",true);
        AlertDialog.Builder dialog=new AlertDialog.Builder(this).setTitle("Facebook Page")
            .setView(form("Videos you post go public on this Page. The token is encrypted on this phone. Steps are in docs/SETUP.md.",id,token))
            .setNegativeButton("Cancel",null)
            .setPositiveButton("Save & test",(d,w)->{
                try { facebook.save(id.getText().toString(),token.getText().toString()); } catch(Exception e) { toast(e.getMessage()); return; }
                new Thread(()->{
                    try {
                        org.json.JSONObject page=facebook.check();
                        if(page.has("followers_count")) getSharedPreferences("studio",MODE_PRIVATE).edit().putInt("facebook_followers",page.optInt("followers_count")).apply();
                        runOnUiThread(()->{message("Facebook Page found",page.optString("name")+"\nPosting permission is checked on the first upload.");showSetup();});
                    } catch(Exception e) { runOnUiThread(()->message("Facebook did not accept that",String.valueOf(e.getMessage()))); }
                }).start();
            });
        if(facebook.isConnected()) dialog.setNeutralButton("Disconnect",(d,w)->{
            try { facebook.disconnect(); } catch(Exception e) { toast(e.getMessage()); }
            showSetup();
        });
        dialog.show();
    }

    private void cloudStudio() {
        new Thread(()->{
            try {
                String summary=cloud.getSession()==null?null:cloud.sessionSummary();
                runOnUiThread(()->{
                    if(isFinishing()||isDestroyed()) return;
                    if(summary==null) { showCloudAuth(); return; }
                    new AlertDialog.Builder(this).setTitle("Marceline cloud studio")
                        .setMessage(summary+"\nCloud job queue endpoint is ready. Text-generation/render workers are not yet connected.")
                        .setPositiveButton("Queue a cloud job",(d,w)->queueCloudJob())
                        .setNeutralButton("Sign out",(d,w)->{cloud.signOut();Toast.makeText(this,"Cloud session cleared.",Toast.LENGTH_SHORT).show();})
                        .setNegativeButton("Close",null).show();
                });
            } catch(Exception error) {
                String message=error.getMessage()==null?"Could not open the cloud session.":error.getMessage();
                runOnUiThread(()->{
                    if(isFinishing()||isDestroyed()) return;
                    new AlertDialog.Builder(this).setTitle("Cloud studio unavailable").setMessage(message)
                        .setPositiveButton("Sign in again",(d,w)->showCloudAuth())
                        .setNegativeButton("Close",null).show();
                });
            }
        }).start();
    }

    private void showCloudAuth() {
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(20,8,20,0);
        EditText email=new EditText(this);email.setSingleLine(true);email.setInputType(android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);email.setHint("Email");email.setTextColor(text);email.setHintTextColor(muted);
        EditText password=new EditText(this);password.setSingleLine(true);password.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);password.setHint("Password");password.setTextColor(text);password.setHintTextColor(muted);
        box.addView(label("Secure cloud access uses the existing Marceline Supabase project. Session tokens are encrypted with Android Keystore; only the public publishable key is in the app.",13,muted,false));box.addView(email);box.addView(password);
        new AlertDialog.Builder(this).setTitle("Cloud studio sign-in").setView(box).setNegativeButton("Cancel",null)
            .setPositiveButton("Sign in",(d,w)->cloudAuthAction(email.getText().toString(),password.getText().toString(),false))
            .setNeutralButton("Create account",(d,w)->cloudAuthAction(email.getText().toString(),password.getText().toString(),true)).show();
    }

    private void cloudAuthAction(String email,String password,boolean signup) {
        if(email.trim().isEmpty()||password.isEmpty()){Toast.makeText(this,"Enter email and password.",Toast.LENGTH_LONG).show();return;}
        Toast.makeText(this,signup?"Creating cloud account…":"Signing in…",Toast.LENGTH_SHORT).show();
        new Thread(()->{
            try {
                if(signup) cloud.signUp(email,password); else cloud.signIn(email,password);
                runOnUiThread(()->{Toast.makeText(this,"Cloud studio session saved securely.",Toast.LENGTH_LONG).show();cloudStudio();});
            } catch(Exception error) {
                String message=error.getMessage()==null?"Cloud authentication failed.":error.getMessage();
                runOnUiThread(()->new AlertDialog.Builder(this).setTitle("Cloud sign-in").setMessage(message).setPositiveButton("OK",null).show());
            }
        }).start();
    }

    private void queueCloudJob() {
        String[] types={"Research","Script draft","Storyboard","Quality review"};
        String[] keys={"research","script","storyboard","quality_review"};
        new AlertDialog.Builder(this).setTitle("Choose cloud task").setItems(types,(dialog,which)->{
            EditText prompt=new EditText(this);prompt.setMinLines(3);prompt.setHint("Describe the idea or task…");prompt.setTextColor(text);prompt.setHintTextColor(muted);
            new AlertDialog.Builder(this).setTitle(types[which]).setView(prompt).setNegativeButton("Cancel",null).setPositiveButton("Enqueue",(d,w)->{
                String value=prompt.getText().toString().trim();if(value.isEmpty()){Toast.makeText(this,"Task description is required.",Toast.LENGTH_LONG).show();return;}
                Toast.makeText(this,"Sending job to secure cloud queue…",Toast.LENGTH_SHORT).show();
                new Thread(()->{
                    try {org.json.JSONObject result=cloud.enqueue(keys[which],value);
                        runOnUiThread(()->new AlertDialog.Builder(this).setTitle("Cloud job queued").setMessage(result.toString()).setPositiveButton("OK",null).show());
                    } catch(Exception error) {String message=error.getMessage()==null?"Job enqueue failed.":error.getMessage();
                        runOnUiThread(()->new AlertDialog.Builder(this).setTitle("Cloud queue unavailable").setMessage(message).setPositiveButton("OK",null).show());}
                }).start();
            }).show();
        }).show();
    }

    private void showProductionJournal() {
        setContentView(screen());
        root.addView(label("PERSISTENT PRODUCTION JOURNAL",22,accent,true));
        root.addView(button("← Back to studio",this::buildDashboard));
        try {
            root.addView(card("JOB COUNTS",
                "Queued: "+productionJournal.count(PersistentProductionJournal.JobState.QUEUED)+
                " • Running: "+productionJournal.count(PersistentProductionJournal.JobState.RUNNING)+
                "\nRetry waiting: "+productionJournal.count(PersistentProductionJournal.JobState.RETRY_WAIT)+
                " • Complete: "+productionJournal.count(PersistentProductionJournal.JobState.COMPLETE)+
                "\nFailed: "+productionJournal.count(PersistentProductionJournal.JobState.FAILED)+
                " • Cancelled: "+productionJournal.count(PersistentProductionJournal.JobState.CANCELLED)));
            root.addView(button("Run queued jobs now",()->{Autopilot.runNow(this);Toast.makeText(this,"Production started.",Toast.LENGTH_SHORT).show();}));
            root.addView(button("Refresh",this::showProductionJournal));
            for(PersistentProductionJournal.Job job:productionJournal.list()) {
                root.addView(card(job.type+" • "+job.state,
                    job.prompt+"\nStage: "+job.checkpoint+"\nAttempts: "+job.attempts+" / 3"+(job.error.isEmpty()?"":"\nError: "+job.error)));
                if(job.state==PersistentProductionJournal.JobState.QUEUED||job.state==PersistentProductionJournal.JobState.RETRY_WAIT)
                    root.addView(button("Cancel this job",()->{try{productionJournal.cancel(job.id);}catch(Exception e){toast(e.getMessage());}showProductionJournal();}));
            }
        } catch(Exception e) {
            root.addView(label("Journal error: "+e.getMessage(),14,muted,false));
        }
    }

    private static String where(String name, String state, String id) {
        return Library.UPLOADED.equals(state)?"On "+name+": "+id
            :Library.UPLOADING.equals(state)?name+" upload was interrupted. Check "+name+" before retrying.":"Not on "+name;
    }

    private void showCapsule() {
        setContentView(screen());
        java.util.List<File> videos=capsule.listVideos();
        root.addView(label("VIDEO LIBRARY",22,accent,true));
        root.addView(button("← Back to studio",this::buildDashboard));
        root.addView(button("Refresh",this::showCapsule));
        long free=getFilesDir().getUsableSpace();
        root.addView(card("INVENTORY",videos.size()+" / 4,000 videos\nStored size: "+formatBytes(capsule.totalBytes())
            +"\nFree on phone: "+formatBytes(free)+(free<500L*1024*1024?"\nSpace is getting low.":"")));
        root.addView(button("Import finished video from device",this::importCapsuleVideo));
        if(videos.isEmpty()) root.addView(label("No videos yet. Tap Make a video on the home screen.",15,muted,false));
        for(File file:videos) {
            org.json.JSONObject info=Library.info(file);
            String lane=info.optString("lane");
            boolean forYouTube=!Lanes.FACEBOOK.equals(lane), forFacebook=!Lanes.YOUTUBE.equals(lane);
            String state=formatBytes(file.length());
            if(info.has("pictures")) state+="\n"+info.optString("pictures");
            if(forYouTube) state+="\n"+where("YouTube",info.optString("upload"),info.optString("youtube_id"));
            if(forFacebook) state+="\n"+where("Facebook",info.optString("fb_upload"),info.optString("facebook_id"));
            root.addView(card(info.optString("title",file.getName()),state));
            tiles(button("▶ Play",()->play(file)), button("Save to phone",()->export(file)));
            if(forYouTube&&!Library.UPLOADED.equals(info.optString("upload"))) root.addView(button("Upload to YouTube",()->confirmUpload(file)));
            if(forFacebook&&!Library.UPLOADED.equals(info.optString("fb_upload"))) root.addView(button("Post to Facebook",()->confirmFacebook(file)));
            root.addView(button("Delete",()->new AlertDialog.Builder(this).setTitle("Delete this video?")
                .setPositiveButton("Delete",(d,w)->{Library.sidecar(file).delete();file.delete();showCapsule();}).setNegativeButton("Keep",null).show()));
        }
    }

    private void export(File file) {
        getSharedPreferences("studio",MODE_PRIVATE).edit().putString("export",file.getName()).apply();
        Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.setType("video/mp4");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.putExtra(Intent.EXTRA_TITLE,file.getName());
        startActivityForResult(intent,4300);
    }

    private void confirmFacebook(File file) {
        if(!new Facebook(this).isConnected()) { facebookSettings(); return; }
        new AlertDialog.Builder(this).setTitle("Post to Facebook?")
            .setMessage(Library.info(file).optString("title",file.getName())+"\n\nThis publishes publicly on your Page.")
            .setNegativeButton("Cancel",null).setPositiveButton("Post",(d,w)->{
                toast("Uploading…");
                new Thread(()->{
                    try {
                        String id=Publisher.facebook(this,file);
                        runOnUiThread(()->{message("Posted","Facebook video ID: "+id);showCapsule();});
                    } catch(Exception e) { runOnUiThread(()->message("Facebook post failed",String.valueOf(e.getMessage()))); }
                }).start();
            }).show();
    }

    private void play(File file) {
        android.widget.VideoView player=new android.widget.VideoView(this);
        android.widget.FrameLayout frame=new android.widget.FrameLayout(this);
        frame.addView(player,new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.MATCH_PARENT,android.view.Gravity.CENTER));
        android.app.Dialog dialog=new android.app.Dialog(this,android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        dialog.setContentView(frame);
        player.setVideoPath(file.getAbsolutePath());
        player.setOnCompletionListener(m->dialog.dismiss());
        player.setOnClickListener(v->dialog.dismiss());
        dialog.show();
        player.start();
    }

    private void importCapsuleVideo() {
        Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("video/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(intent,4100);
    }

    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data) {
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==4200) { finishYouTubeConnection(resultCode,data); return; }
        if(requestCode==4201) { finishStats(data); return; }
        if(requestCode==4300) { if(resultCode==RESULT_OK&&data!=null&&data.getData()!=null) writeExport(data.getData()); return; }
        if(requestCode!=4100 || resultCode!=RESULT_OK || data==null || data.getData()==null) return;
        Uri uri=data.getData();
        toast("Importing…");
        new Thread(()->{
            String result;
            try {
                String name="video_"+System.currentTimeMillis()+".mp4";
                android.database.Cursor cursor=getContentResolver().query(uri,new String[]{android.provider.OpenableColumns.DISPLAY_NAME},null,null,null);
                if(cursor!=null){try{if(cursor.moveToFirst()) name=cursor.getString(0);}finally{cursor.close();}}
                result="Added: "+capsule.importVideo(this,uri,name).getName();
            } catch(Exception error) {
                result=error.getMessage()==null?"Could not import video":error.getMessage();
            }
            String message=result;
            runOnUiThread(()->{toast(message);if(!isFinishing())showCapsule();});
        }).start();
    }

    private String formatBytes(long bytes) {
        if(bytes<1024) return bytes+" B";
        if(bytes<1024*1024) return String.format(java.util.Locale.US,"%.1f KB",bytes/1024.0);
        if(bytes<1024L*1024*1024) return String.format(java.util.Locale.US,"%.1f MB",bytes/(1024.0*1024));
        return String.format(java.util.Locale.US,"%.2f GB",bytes/(1024.0*1024*1024));
    }

    private void channelPerformance() {
        android.content.SharedPreferences p=getSharedPreferences("studio",MODE_PRIVATE);
        LinearLayout box=new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setPadding(18,8,18,0);
        box.addView(label("YouTube views and subscribers can sync from your channel. Type the other numbers yourself.",13,muted,false));
        EditText yv=metricField("YouTube total views",p.getInt("youtube_views",0));
        EditText ys=metricField("YouTube subscribers",p.getInt("youtube_subscribers",0));
        EditText yl=metricField("YouTube likes",p.getInt("youtube_likes",0));
        EditText yc=metricField("YouTube comments",p.getInt("youtube_comments",0));
        EditText fv=metricField("Facebook total video views",p.getInt("facebook_views",0));
        EditText ff=metricField("Facebook followers",p.getInt("facebook_followers",0));
        EditText fl=metricField("Facebook reactions / likes",p.getInt("facebook_likes",0));
        EditText fc=metricField("Facebook comments",p.getInt("facebook_comments",0));
        box.addView(yv);box.addView(ys);box.addView(yl);box.addView(yc);box.addView(fv);box.addView(ff);box.addView(fl);box.addView(fc);
        ScrollView holder=new ScrollView(this); holder.addView(box);
        new AlertDialog.Builder(this).setTitle("Channel performance").setView(holder).setNegativeButton("Cancel",null)
            .setNeutralButton("Sync YouTube",(d,w)->syncYouTube()).setPositiveButton("Save snapshot",(d,w)->{
            p.edit().putInt("youtube_views",parseMetric(yv)).putInt("youtube_subscribers",parseMetric(ys)).putInt("youtube_likes",parseMetric(yl)).putInt("youtube_comments",parseMetric(yc)).putInt("facebook_views",parseMetric(fv)).putInt("facebook_followers",parseMetric(ff)).putInt("facebook_likes",parseMetric(fl)).putInt("facebook_comments",parseMetric(fc)).apply();
            buildDashboard(); Toast.makeText(this,"Channel snapshot saved. Values are not live platform data.",Toast.LENGTH_LONG).show();
        }).show();
    }

    private EditText metricField(String hint,int value) {
        EditText e=new EditText(this);e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);e.setHint(hint);e.setText(String.valueOf(value));e.setTextColor(text);e.setHintTextColor(muted);return e;
    }
    private int parseMetric(EditText e) { try { return Math.max(0,Integer.parseInt(e.getText().toString().trim())); } catch(Exception ex) { return 0; } }

    private EditText field(String hint,String value,boolean secret) {
        EditText e=new EditText(this);e.setSingleLine(true);e.setHint(hint);e.setText(value);e.setTextColor(text);e.setHintTextColor(muted);
        if(secret) e.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        return e;
    }

    private LinearLayout form(String explanation,EditText... fields) {
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(36,12,36,0);
        box.addView(label(explanation,13,muted,false));
        for(EditText f:fields) box.addView(f);
        return box;
    }

    private void toast(String message) { Toast.makeText(this,String.valueOf(message),Toast.LENGTH_LONG).show(); }

    private void message(String title,String body) {
        if(isFinishing()||isDestroyed()) return;
        new AlertDialog.Builder(this).setTitle(title).setMessage(body).setPositiveButton("OK",null).show();
    }

    private void bmoSettings() {
        EditText url=field("BMO address",bmo.getBaseUrl().isEmpty()?"http://127.0.0.1:8000":bmo.getBaseUrl(),false);
        EditText token=field("BMO API token (blank keeps the saved one)","",true);
        new AlertDialog.Builder(this).setTitle("Connect to BMO")
            .setView(form("Start BMO's server first (in Termux it is http://127.0.0.1:8000). The token is BMO_AGENCY_API_TOKEN. BMO also needs a text model provider set up.",url,token))
            .setNegativeButton("Cancel",null)
            .setPositiveButton("Save & test",(d,w)->{
                String address=url.getText().toString().trim();
                if(!Http.isAllowed(address)) { toast("Use https://, or http://127.0.0.1 for this phone."); return; }
                try { bmo.save(address,token.getText().toString()); } catch(Exception e) { toast(e.getMessage()); return; }
                new Thread(()->{
                    try { String result=bmo.healthCheck(); runOnUiThread(()->message("BMO is reachable",result+"\n\nThe token is checked on the first AI request.")); }
                    catch(Exception e) { runOnUiThread(()->message("BMO did not answer",String.valueOf(e.getMessage()))); }
                }).start();
            }).show();
    }

    private void aiSettings() {
        AiWriter writer=new AiWriter(this);
        EditText url=field("API base URL",writer.baseUrl().isEmpty()?"https://api.groq.com/openai/v1":writer.baseUrl(),false);
        EditText model=field("Model name",writer.model(),false);
        EditText key=field("API key (blank keeps the saved one)","",true);
        new AlertDialog.Builder(this).setTitle("AI writer")
            .setView(form("Any OpenAI-compatible service works, for example a free Groq or Gemini key. The key is encrypted on this phone. For LiteLLM on this phone use http://127.0.0.1:4000/v1 (no key needed). Leave this empty to write through BMO.",url,model,key))
            .setNegativeButton("Cancel",null)
            .setPositiveButton("Save",(d,w)->{
                String address=url.getText().toString().trim();
                if(!Http.isAllowed(address)) { toast("The address must start with https://"); return; }
                try { writer.save(address,model.getText().toString(),key.getText().toString()); showSetup(); }
                catch(Exception e) { toast(e.getMessage()); }
            }).show();
    }

    private void makeVideo() {
        EditText idea=new EditText(this);idea.setMinLines(3);idea.setHint("What should the video be about?");idea.setTextColor(text);idea.setHintTextColor(muted);
        android.widget.CheckBox money=new android.widget.CheckBox(this);money.setText("Facebook money lesson");money.setTextColor(text);
        String note=new AiWriter(this).isConfigured()?"The AI writer turns this into a script."
            :"No AI writer yet: your own words are read aloud, one sentence per scene. Type a few sentences.";
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(36,12,36,0);
        android.widget.Spinner style=choice(Looks.STYLES,Looks.style(this)), genre=choice(Looks.GENRES,Looks.genre(this));
        box.addView(label(note,13,muted,false));box.addView(idea);
        box.addView(label("Picture style",12,muted,false));box.addView(style);
        box.addView(label("Story genre",12,muted,false));box.addView(genre);box.addView(money);
        ScrollView holder=new ScrollView(this);holder.addView(box);
        new AlertDialog.Builder(this).setTitle("Make a video").setView(holder).setNegativeButton("Cancel",null)
            .setPositiveButton("Make it",(d,w)->{
                Looks.save(this,style.getSelectedItemPosition(),genre.getSelectedItemPosition());
                String value=idea.getText().toString().trim();if(value.isEmpty()) return;
                try {
                    String key=(money.isChecked()?Lanes.FACEBOOK_KEY:"")+java.util.UUID.randomUUID();
                    productionJournal.enqueue(key,"video",value);
                    Autopilot.runNow(this);
                    showProductionJournal();
                    toast("Making your video. Tap Refresh to follow it.");
                } catch(Exception e) { toast(e.getMessage()); }
            }).show();
    }

    private android.widget.Spinner choice(String[] values,int selected) {
        android.widget.Spinner s=new android.widget.Spinner(this);
        s.setAdapter(new android.widget.ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,values));
        s.setSelection(selected);
        return s;
    }

    private void showResearch() {
        setContentView(screen());
        root.addView(label("RESEARCH",22,accent,true));
        root.addView(button("← Back to studio",this::buildDashboard));
        root.addView(button("Research now",()->{
            toast("Researching…");
            new Thread(()->{
                String problems=Research.refresh(this);
                runOnUiThread(()->{ if(isFinishing()||isDestroyed()) return; showResearch(); if(!problems.isEmpty()) message("Some sources were not reached",problems); });
            }).start();
        }));
        root.addView(card("HOW IT WORKS","Reads titles only, from BMO when connected and YouTube's most viewed recent shorts when YouTube numbers are connected (Google Trends otherwise). The AI writer turns them into hook techniques for its own stories."));
        if(!Research.notes(this).isEmpty()) root.addView(card("WHAT IT LEARNED",Research.notes(this)));
        if(!Research.titles(this).isEmpty()) root.addView(card("TITLES IT READ",Research.titles(this)));
    }

    private android.widget.CheckBox check(String value,boolean on) {
        android.widget.CheckBox c=new android.widget.CheckBox(this);c.setText(value);c.setTextColor(text);c.setChecked(on);return c;
    }

    private void autopilotSettings() {
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(36,12,36,0);
        box.addView(label("Makes videos from your unused ideas. With an AI writer it also invents them, and writes money lessons once your Facebook Page is saved. Nothing posts by itself unless Autopilot is on and you tick a box.",13,muted,false));
        android.widget.CheckBox on=check("Autopilot on",Autopilot.enabled(this));
        EditText count=field("Videos per day, per lane (1-20)",String.valueOf(Autopilot.perDay(this)),false);count.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        android.widget.CheckBox youtube=check("Post to YouTube without asking me",Autopilot.autoUpload(this));
        android.widget.CheckBox facebook=check("Post to Facebook publicly without asking me",Autopilot.autoFacebook(this));
        android.widget.CheckBox batches=check("Post only at 9:00 AM and 2:30 PM Eastern",Autopilot.batches(this));
        EditText size=field("Videos per batch, per platform (1-10)",String.valueOf(Autopilot.batchSize(this)),false);size.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        box.addView(on);box.addView(label("Videos a day per lane",12,muted,false));box.addView(count);
        box.addView(youtube);box.addView(facebook);box.addView(batches);
        box.addView(label("Videos per batch",12,muted,false));box.addView(size);
        ScrollView holder=new ScrollView(this);holder.addView(box);
        new AlertDialog.Builder(this).setTitle("Autopilot").setView(holder).setNegativeButton("Cancel",null)
            .setPositiveButton("Save",(d,w)->{
                Autopilot.save(this,on.isChecked(),parseMetric(count),youtube.isChecked(),facebook.isChecked(),batches.isChecked(),parseMetric(size));
                buildDashboard();
            }).show();
    }

    private void syncYouTube() {
        com.google.android.gms.auth.api.identity.Identity.getAuthorizationClient(this).authorize(YouTube.statsRequest())
            .addOnSuccessListener(result->{
                if(!result.hasResolution()) { loadStats(result.getAccessToken()); return; }
                try { startIntentSenderForResult(result.getPendingIntent().getIntentSender(),4201,null,0,0,0); }
                catch(Exception e) { message("Could not open Google sign-in",String.valueOf(e.getMessage())); }
            })
            .addOnFailureListener(e->message("Google sign-in is not set up yet",e.getMessage()+"\n\nSee docs/SETUP.md in the repository."));
    }

    private void finishStats(Intent data) {
        try {
            loadStats(com.google.android.gms.auth.api.identity.Identity.getAuthorizationClient(this)
                .getAuthorizationResultFromIntent(data).getAccessToken());
        } catch(Exception e) { message("YouTube numbers were not connected",String.valueOf(e.getMessage())); }
    }

    private void loadStats(String token) {
        new Thread(()->{
            try { YouTube.syncStats(this,token); runOnUiThread(()->{toast("YouTube numbers updated.");buildDashboard();}); }
            catch(Exception e) { runOnUiThread(()->message("Could not read YouTube numbers",String.valueOf(e.getMessage()))); }
        }).start();
    }

    private void writeExport(Uri target) {
        File source=new File(capsule.getDirectory(),getSharedPreferences("studio",MODE_PRIVATE).getString("export",""));
        new Thread(()->{
            String result="Saved to your phone.";
            try (java.io.OutputStream out=getContentResolver().openOutputStream(target)) {
                java.nio.file.Files.copy(source.toPath(),out);
            } catch(Exception e) { result="Could not save: "+e.getMessage(); }
            String done=result;
            runOnUiThread(()->toast(done));
        }).start();
    }

    private void connectYouTube() {
        String[] choices={"private","unlisted","public"};
        int current=java.util.Arrays.asList(choices).indexOf(YouTube.privacy(this));
        new AlertDialog.Builder(this).setTitle("Who can see uploads?")
            .setSingleChoiceItems(choices,Math.max(0,current),(d,which)->YouTube.savePrivacy(this,choices[which]))
            .setPositiveButton("Connect account",(d,w)->authorizeYouTube()).setNegativeButton("Close",null).show();
    }

    private void authorizeYouTube() {
        com.google.android.gms.auth.api.identity.Identity.getAuthorizationClient(this).authorize(YouTube.request())
            .addOnSuccessListener(result->{
                if(!result.hasResolution()) { YouTube.markConnected(this); message("YouTube connected","Uploads will go to the channel you approved."); return; }
                try { startIntentSenderForResult(result.getPendingIntent().getIntentSender(),4200,null,0,0,0); }
                catch(Exception e) { message("Could not open Google sign-in",String.valueOf(e.getMessage())); }
            })
            .addOnFailureListener(e->message("Google sign-in is not set up yet",e.getMessage()+"\n\nSee docs/SETUP.md in the repository."));
    }

    private void finishYouTubeConnection(int resultCode,Intent data) {
        try {
            com.google.android.gms.auth.api.identity.AuthorizationResult result=
                com.google.android.gms.auth.api.identity.Identity.getAuthorizationClient(this).getAuthorizationResultFromIntent(data);
            if(result.getAccessToken()==null) throw new Exception("No access was granted.");
            YouTube.markConnected(this);
            message("YouTube connected","Uploads will go to the channel you approved.");
        } catch(Exception e) {
            message("YouTube was not connected",e.getMessage()+"\n\nSee docs/SETUP.md in the repository.");
        }
    }

    private void confirmUpload(File file) {
        new AlertDialog.Builder(this).setTitle("Upload to YouTube?")
            .setMessage(Library.info(file).optString("title",file.getName())+"\n\nVisibility: "+YouTube.privacy(this)+"\nMarked as made with synthetic media.")
            .setNegativeButton("Cancel",null).setPositiveButton("Upload",(d,w)->{
                toast("Uploading…");
                new Thread(()->{
                    try {
                        String id=Publisher.youtube(this,file);
                        runOnUiThread(()->{message("Uploaded","YouTube video ID: "+id);showCapsule();});
                    } catch(Exception e) { runOnUiThread(()->message("Upload failed",String.valueOf(e.getMessage()))); }
                }).start();
            }).show();
    }

    private void keepClearOfSystemBars(android.view.View view) {
        view.setOnApplyWindowInsetsListener((v,insets)->{
            v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),
                insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
            return insets;
        });
    }

    private String versionName() {
        try { return getPackageManager().getPackageInfo(getPackageName(),0).versionName; }
        catch(Exception e) { return ""; }
    }

    private void loadQueue() {
        String saved=getSharedPreferences("studio",MODE_PRIVATE).getString("queue","");
        if(!saved.isEmpty()) for(String item:saved.split("\\|~\\|")) if(!item.trim().isEmpty()) queueList.add(item);
    }

    private void saveQueue() {
        getSharedPreferences("studio",MODE_PRIVATE).edit().putString("queue",String.join("|~|",queueList)).apply();
    }

    private void addQueueTask() {
        EditText input=new EditText(this); input.setHint("Task or project title"); input.setTextColor(text); input.setHintTextColor(muted);
        new AlertDialog.Builder(this).setTitle("Queue production task").setMessage("Adds a local task for tracking. This does not start cloud generation yet.")
            .setView(input).setNegativeButton("Cancel",null).setPositiveButton("Add",(d,w)->{
                String value=input.getText().toString().trim(); if(!value.isEmpty()){queueList.add("QUEUED | "+value);saveQueue();showQueue();}
            }).show();
    }

    private void showQueue() {
        setContentView(screen()); root.addView(label("PRODUCTION QUEUE",22,accent,true));
        root.addView(button("← Back to studio",this::buildDashboard)); root.addView(button("+ Add task",this::addQueueTask));
        if(queueList.isEmpty()) root.addView(label("Queue is empty. Add a task to begin planning production.",15,muted,false));
        for(int i=0;i<queueList.size();i++){ final int index=i; root.addView(card("TASK "+(i+1),queueList.get(i)));
            root.addView(button("Mark done",()->{queueList.set(index,queueList.get(index).replaceFirst("QUEUED \\| ","DONE | ").replaceFirst("IN PROGRESS \\| ","DONE | "));saveQueue();showQueue();}));
            root.addView(button("Start / retry task",()->{queueList.set(index,queueList.get(index).replaceFirst("QUEUED \\| ","IN PROGRESS | "));saveQueue();showQueue();}));
            root.addView(button("Remove task",()->{queueList.remove(index);saveQueue();showQueue();}));
        }
    }

    private void launchTracker() {
        int yt=getSharedPreferences("studio",MODE_PRIVATE).getInt("youtube_done",0);
        int fb=getSharedPreferences("studio",MODE_PRIVATE).getInt("facebook_done",0);
        LinearLayout box=new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setPadding(18,8,18,0);
        TextView note=label("Track completed launch videos. Facebook is reserved for finance/money/banking education. Character/likeness remains locked until the 40-video view milestone and your approved 360-degree reference.",13,muted,false);
        EditText y=new EditText(this); y.setInputType(android.text.InputType.TYPE_CLASS_NUMBER); y.setHint("YouTube completed (0–20)"); y.setText(String.valueOf(yt)); y.setTextColor(text);
        EditText f=new EditText(this); f.setInputType(android.text.InputType.TYPE_CLASS_NUMBER); f.setHint("Facebook completed (0–20)"); f.setText(String.valueOf(fb)); f.setTextColor(text);
        box.addView(note); box.addView(y); box.addView(f);
        new AlertDialog.Builder(this).setTitle("40-video launch tracker").setView(box)
            .setNegativeButton("Cancel",null).setPositiveButton("Save progress",(d,w)->{
                int yc=parseCount(y.getText().toString()), fc=parseCount(f.getText().toString());
                getSharedPreferences("studio",MODE_PRIVATE).edit().putInt("youtube_done",yc).putInt("facebook_done",fc).apply();
                Toast.makeText(this,"Progress saved: "+yc+"/20 YouTube, "+fc+"/20 Facebook",Toast.LENGTH_LONG).show(); buildDashboard();
            }).show();
    }

    private int parseCount(String value) { try { return Math.max(0,Math.min(20,Integer.parseInt(value.trim()))); } catch(Exception e) { return 0; } }

    private void creatorAssist() {
        AiWriter writer=new AiWriter(this);
        if(!writer.isConfigured()) {
            new AlertDialog.Builder(this).setTitle("Creator assist needs an AI")
                .setMessage("Set up the AI writer, or connect BMO.")
                .setPositiveButton("AI writer",(d,w)->aiSettings()).setNeutralButton("BMO",(d,w)->bmoSettings()).setNegativeButton("Close",null).show();
            return;
        }
        EditText prompt=new EditText(this);prompt.setMinLines(4);prompt.setGravity(android.view.Gravity.TOP);
        prompt.setHint("Ask for a concept, hook, outline or script…");prompt.setTextColor(text);prompt.setHintTextColor(muted);
        new AlertDialog.Builder(this).setTitle("Creator assist").setView(prompt).setNegativeButton("Cancel",null).setPositiveButton("Ask",(d,w)->{
            String request=prompt.getText().toString().trim();if(request.isEmpty()) return;
            toast("Asking…");
            new Thread(()->{
                try { String answer=writer.complete("You help a creator make original short videos. Be brief.",request); runOnUiThread(()->message("Creator assist",answer)); }
                catch(Exception e) { runOnUiThread(()->message("Creator assist failed",String.valueOf(e.getMessage()))); }
            }).start();
        }).show();
    }

    private void loadIdeas() {
        String saved=getSharedPreferences("studio",MODE_PRIVATE).getString("ideas","");
        ideaList.addAll(IdeaCodec.decode(saved));
    }

    private void saveIdeas() {
        getSharedPreferences("studio",MODE_PRIVATE).edit().putString("ideas",IdeaCodec.encode(ideaList)).apply();
    }

    private void addIdea() {
        EditText input = new EditText(this); input.setHint("Describe an original video idea"); input.setTextColor(text); input.setHintTextColor(muted);
        new AlertDialog.Builder(this).setTitle("New creator idea").setView(input).setNegativeButton("Cancel",null).setPositiveButton("Save", (d,w) -> {
            String value=input.getText().toString().trim(); if(!value.isEmpty()){ideaList.add(value); saveIdeas(); showIdeas();}
        }).show();
    }

    private void showIdeas() {
        setContentView(screen()); root.addView(label("IDEA DESK",22,accent,true));
        root.addView(button("← Back to studio",this::buildDashboard)); root.addView(button("+ Add idea",this::addIdea));
        if(ideaList.isEmpty()) root.addView(label("No ideas saved yet. Tap Add idea to start your local draft list.",15,muted,false));
        for(int i=0;i<ideaList.size();i++) root.addView(card("IDEA "+(i+1),ideaList.get(i)));
    }

    private LinearLayout card(String title, String body) {
        LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL);
        int pad = Theme.dp(this,14); c.setBackground(Theme.panel(this,panel,Theme.PANEL_EDGE)); c.setPadding(pad,pad,pad,pad);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT); p.setMargins(0,Theme.dp(this,12),0,0); c.setLayoutParams(p);
        c.addView(label(title,15,accent,true)); c.addView(label(body,14,text,false)); return c;
    }
}
