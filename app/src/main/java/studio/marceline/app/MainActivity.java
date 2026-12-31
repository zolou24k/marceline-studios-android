package studio.marceline.app;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import java.io.File;
import android.app.AlertDialog;
import android.os.Bundle;
import android.graphics.Color;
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
    private final int bg = Color.rgb(16,16,24), panel = Color.rgb(29,27,40), text = Color.rgb(244,240,250), muted = Color.rgb(174,165,190), accent = Color.rgb(183,140,255);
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
    }

    private TextView label(String value, int size, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(value); v.setTextSize(size); v.setTextColor(color); v.setPadding(0,6,0,6);
        if (bold) v.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return v;
    }

    private Button button(String value, Runnable action) {
        Button b = new Button(this); b.setText(value); b.setTextColor(text);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(accent));
        b.setOnClickListener(v -> action.run()); return b;
    }

    private void buildDashboard() {
        ScrollView scroll = new ScrollView(this); scroll.setBackgroundColor(bg);
        root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(22,28,22,28); scroll.addView(root);
        keepClearOfSystemBars(scroll);
        root.addView(label("MARCELINE  /  STUDIOS",12,accent,true));
        root.addView(label("Your creator command center",27,text,true));
        root.addView(label("Independent studio • Android "+versionName(),14,muted,false));
        root.addView(button("▶ Make a video",this::makeVideo));
        root.addView(button("Video library & YouTube upload", this::showCapsule));
        root.addView(button("Autopilot", this::autopilotSettings));
        root.addView(button("+ Add an idea", this::addIdea));
        root.addView(button("View idea desk", this::showIdeas));
        root.addView(button("Production jobs", this::showProductionJournal));
        root.addView(button("Connect YouTube", this::connectYouTube));
        root.addView(button("AI writer setup", this::aiSettings));
        root.addView(button("Connect to BMO", this::bmoSettings));
        root.addView(button("Creator assist", this::creatorAssist));
        root.addView(button("40-video launch tracker", this::launchTracker));
        root.addView(button("Channel performance • Views & growth", this::channelPerformance));
        root.addView(button("Cloud studio account", this::cloudStudio));
        root.addView(button("Simple task list", this::showQueue));
        root.addView(card("STUDIO STATUS", new AiWriter(this).describe()
            +"\nAutopilot: "+(Autopilot.enabled(this)?"on, up to "+Autopilot.perDay(this)+" a day":"off")
            +"\nAutomatic upload: "+(Autopilot.autoUpload(this)?"on":"off")
            +"\nLast run: "+Autopilot.lastNote(this)));
        root.addView(channelSummaryCard());
        setContentView(scroll);
    }


    private LinearLayout channelSummaryCard() {
        int ytViews=getSharedPreferences("studio",MODE_PRIVATE).getInt("youtube_views",0);
        int fbViews=getSharedPreferences("studio",MODE_PRIVATE).getInt("facebook_views",0);
        int ytSubs=getSharedPreferences("studio",MODE_PRIVATE).getInt("youtube_subscribers",0);
        int fbFollowers=getSharedPreferences("studio",MODE_PRIVATE).getInt("facebook_followers",0);
        return card("CHANNEL PERFORMANCE • LOCAL SNAPSHOT", "YouTube: "+ytViews+" views • "+ytSubs+" subscribers\nFacebook: "+fbViews+" views • "+fbFollowers+" followers\nEnter/update metrics in Channel Performance. Live platform sync is not connected yet.");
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
        root.removeAllViews();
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
        setContentView((android.view.View)root.getParent());
    }

    private void showCapsule() {
        root.removeAllViews();
        java.util.List<File> videos=capsule.listVideos();
        root.addView(label("VIDEO LIBRARY",22,accent,true));
        root.addView(button("← Back to studio",this::buildDashboard));
        root.addView(button("Refresh",this::showCapsule));
        root.addView(card("INVENTORY",videos.size()+" / 4,000 videos\nStored size: "+formatBytes(capsule.totalBytes())+"\nKept privately on this phone"));
        root.addView(button("Import finished video from device",this::importCapsuleVideo));
        if(videos.isEmpty()) root.addView(label("No videos yet. Tap Make a video on the home screen.",15,muted,false));
        for(File file:videos) {
            org.json.JSONObject info=Library.info(file);
            String upload=info.optString("upload");
            String state=Library.UPLOADED.equals(upload)?"On YouTube: "+info.optString("youtube_id")
                :Library.UPLOADING.equals(upload)?"Upload interrupted. Check YouTube before retrying.":"Not uploaded";
            root.addView(card(info.optString("title",file.getName()),formatBytes(file.length())+"\n"+state));
            root.addView(button("▶ Play",()->play(file)));
            if(!Library.UPLOADED.equals(upload)) root.addView(button("Upload to YouTube",()->confirmUpload(file)));
            root.addView(button("Delete",()->new AlertDialog.Builder(this).setTitle("Delete this video?")
                .setPositiveButton("Delete",(d,w)->{Library.sidecar(file).delete();file.delete();showCapsule();}).setNegativeButton("Keep",null).show()));
        }
        setContentView((android.view.View)root.getParent());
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
        box.addView(label("Channel growth snapshot • manually entered until official platform analytics are connected",13,muted,false));
        EditText yv=metricField("YouTube total views",p.getInt("youtube_views",0));
        EditText ys=metricField("YouTube subscribers",p.getInt("youtube_subscribers",0));
        EditText yl=metricField("YouTube likes",p.getInt("youtube_likes",0));
        EditText yc=metricField("YouTube comments",p.getInt("youtube_comments",0));
        EditText fv=metricField("Facebook total video views",p.getInt("facebook_views",0));
        EditText ff=metricField("Facebook followers",p.getInt("facebook_followers",0));
        EditText fl=metricField("Facebook reactions / likes",p.getInt("facebook_likes",0));
        EditText fc=metricField("Facebook comments",p.getInt("facebook_comments",0));
        box.addView(yv);box.addView(ys);box.addView(yl);box.addView(yc);box.addView(fv);box.addView(ff);box.addView(fl);box.addView(fc);
        new AlertDialog.Builder(this).setTitle("Channel performance").setView(box).setNegativeButton("Cancel",null).setPositiveButton("Save snapshot",(d,w)->{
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
            .setView(form("Any OpenAI-compatible service works, for example a free Groq or Gemini key. The key is encrypted on this phone. Leave this empty to write through BMO.",url,model,key))
            .setNegativeButton("Cancel",null)
            .setPositiveButton("Save",(d,w)->{
                String address=url.getText().toString().trim();
                if(!Http.isAllowed(address)) { toast("The address must start with https://"); return; }
                try { writer.save(address,model.getText().toString(),key.getText().toString()); buildDashboard(); }
                catch(Exception e) { toast(e.getMessage()); }
            }).show();
    }

    private void makeVideo() {
        EditText idea=new EditText(this);idea.setMinLines(3);idea.setHint("What should the video be about?");idea.setTextColor(text);idea.setHintTextColor(muted);
        String note=new AiWriter(this).isConfigured()?"The AI writer turns this into a script."
            :"No AI writer yet: your own words will be read aloud, one sentence per scene.";
        new AlertDialog.Builder(this).setTitle("Make a video").setMessage(note).setView(idea).setNegativeButton("Cancel",null)
            .setPositiveButton("Make it",(d,w)->{
                String value=idea.getText().toString().trim();if(value.isEmpty()) return;
                try {
                    productionJournal.enqueue(java.util.UUID.randomUUID().toString(),"video",value);
                    Autopilot.runNow(this);
                    showProductionJournal();
                    toast("Making your video. Tap Refresh to follow it.");
                } catch(Exception e) { toast(e.getMessage()); }
            }).show();
    }

    private void autopilotSettings() {
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(36,12,36,0);
        box.addView(label("Checks about every 2 hours and makes videos from your unused ideas. With an AI writer it also invents ideas from public trends.",13,muted,false));
        android.widget.CheckBox on=new android.widget.CheckBox(this);on.setText("Autopilot on");on.setTextColor(text);on.setChecked(Autopilot.enabled(this));
        EditText count=field("Videos per day (1-10)",String.valueOf(Autopilot.perDay(this)),false);count.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        android.widget.CheckBox upload=new android.widget.CheckBox(this);upload.setText("Upload to YouTube without asking me");upload.setTextColor(text);upload.setChecked(Autopilot.autoUpload(this));
        box.addView(on);box.addView(count);box.addView(upload);
        new AlertDialog.Builder(this).setTitle("Autopilot").setView(box).setNegativeButton("Cancel",null)
            .setPositiveButton("Save",(d,w)->{
                Autopilot.save(this,on.isChecked(),parseMetric(count),upload.isChecked());
                buildDashboard();
            }).show();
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
                if(!result.hasResolution()) { message("YouTube connected","Uploads will go to the channel you approved."); return; }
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
                        String id=YouTube.upload(file,YouTube.silentToken(this),YouTube.privacy(this));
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
        root.removeAllViews(); root.addView(label("PRODUCTION QUEUE",22,accent,true));
        root.addView(button("← Back to studio",this::buildDashboard)); root.addView(button("+ Add task",this::addQueueTask));
        if(queueList.isEmpty()) root.addView(label("Queue is empty. Add a task to begin planning production.",15,muted,false));
        for(int i=0;i<queueList.size();i++){ final int index=i; root.addView(card("TASK "+(i+1),queueList.get(i)));
            root.addView(button("Mark done",()->{queueList.set(index,queueList.get(index).replaceFirst("QUEUED \\| ","DONE | ").replaceFirst("IN PROGRESS \\| ","DONE | "));saveQueue();showQueue();}));
            root.addView(button("Start / retry task",()->{queueList.set(index,queueList.get(index).replaceFirst("QUEUED \\| ","IN PROGRESS | "));saveQueue();showQueue();}));
            root.addView(button("Remove task",()->{queueList.remove(index);saveQueue();showQueue();}));
        }
        setContentView((android.view.View)root.getParent());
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
        root.removeAllViews(); root.addView(label("IDEA DESK",22,accent,true));
        root.addView(button("← Back to studio",this::buildDashboard)); root.addView(button("+ Add idea",this::addIdea));
        if(ideaList.isEmpty()) root.addView(label("No ideas saved yet. Tap Add idea to start your local draft list.",15,muted,false));
        for(int i=0;i<ideaList.size();i++) root.addView(card("IDEA "+(i+1),ideaList.get(i)));
        setContentView((android.view.View)root.getParent());
    }

    private LinearLayout card(String title, String body) {
        LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL); c.setPadding(16,14,16,14); c.setBackgroundColor(panel);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT); p.setMargins(0,14,0,0); c.setLayoutParams(p);
        c.addView(label(title,15,accent,true)); c.addView(label(body,14,text,false)); return c;
    }
}
