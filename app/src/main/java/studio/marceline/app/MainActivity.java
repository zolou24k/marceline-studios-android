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
        root.addView(label("MARCELINE  /  STUDIOS",12,accent,true));
        root.addView(label("Your creator command center",27,text,true));
        root.addView(label("Independent studio • Android 0.2.0",14,muted,false));
        root.addView(button("+ Add an idea", this::addIdea));
        root.addView(button("View idea desk", this::showIdeas));
        root.addView(button("Creator assist • BMO", this::creatorAssist));
        root.addView(button("40-video launch tracker", this::launchTracker));
        root.addView(button("Channel performance • Views & growth", this::channelPerformance));
        root.addView(button("Cloud studio • account & production jobs", this::cloudStudio));
        root.addView(button("Storage capsule • 4,000 video target", this::showCapsule));
        root.addView(button("Production queue", this::showQueue));
        root.addView(button("Persistent production journal", this::showProductionJournal));
        root.addView(button("+ Queue a production task", this::addQueueTask));
        root.addView(button("Connect to BMO shared brain", this::bmoSettings));
        root.addView(label(bmo.isConfigured() ? "BMO endpoint saved • connection not yet verified" : "BMO shared brain: not configured",13,muted,false));
        root.addView(channelSummaryCard());
        root.addView(card("RESEARCH & TRENDS","Marceline can call the future BMO shared research/creator service once its backend endpoint is deployed."));
        root.addView(card("IDEA & SCRIPT DESK","Capture and organize original ideas locally. Shared-brain script generation is ready for the agreed API, pending BMO service implementation."));
        root.addView(card("PRODUCTION QUEUE","Starter workflow only; no always-on worker is active."));
        root.addView(card("ASSET LIBRARY","Media catalog and cloud storage integration are not connected yet."));
        root.addView(card("QUALITY & APPROVAL","Review story, pacing, captions, rights, and platform fit before release."));
        root.addView(card("40-VIDEO LAUNCH TRACKER","YouTube: 20 videos • Facebook: 20 finance-education videos. Character/likeness tools remain locked until milestone and reference approval."));
        root.addView(label("Shared-brain client scaffold is present. No BMO service URL has been supplied or verified, and no secrets are bundled.",13,muted,false));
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
            root.addView(button("+ Create local production job",this::createJournalJob));
            root.addView(button("Claim next job",this::claimJournalJob));
            for(PersistentProductionJournal.Job job:productionJournal.list()) {
                root.addView(card(job.type+" • "+job.state,
                    "ID: "+job.id+"\nAttempts: "+job.attempts+" / 3\nCheckpoint: "+job.checkpoint+
                    "\nPrompt: "+job.prompt+"\nError: "+job.error));
                if(job.state==PersistentProductionJournal.JobState.RUNNING) {
                    root.addView(button("Mark task finished • "+job.id.substring(0,8),()->finishJournalJob(job.id,true)));
                    root.addView(button("Report task failure • "+job.id.substring(0,8),()->finishJournalJob(job.id,false)));
                }
            }
            root.addView(label("This is persistent task tracking only. No AI provider, renderer, or cloud worker executes these jobs yet; task completion does not add a video to the capsule.",13,muted,false));
        } catch(Exception e) {
            root.addView(label("Journal error: "+e.getMessage(),14,muted,false));
        }
        setContentView(root);
    }

    private void createJournalJob() {
        EditText prompt=new EditText(this);prompt.setMinLines(3);prompt.setHint("Describe a research, script, storyboard, or production task");prompt.setTextColor(text);prompt.setHintTextColor(muted);
        new AlertDialog.Builder(this).setTitle("New local job").setView(prompt).setNegativeButton("Cancel",null)
            .setPositiveButton("Add",(d,w)->{
                String value=prompt.getText().toString().trim();if(value.isEmpty())return;
                try {String key=java.util.UUID.randomUUID().toString();
                    productionJournal.enqueue(key,"creator_task",value);
                    Toast.makeText(this,"Saved job to persistent journal.",Toast.LENGTH_SHORT).show();showProductionJournal();
                } catch(Exception e){Toast.makeText(this,"Could not save job: "+e.getMessage(),Toast.LENGTH_LONG).show();}
            }).show();
    }

    private void claimJournalJob() {
        try {PersistentProductionJournal.Job job=productionJournal.claimNext();
            Toast.makeText(this,job==null?"No eligible jobs.":"Claimed job "+job.id.substring(0,8)+" • attempt "+job.attempts,Toast.LENGTH_LONG).show();
            showProductionJournal();
        } catch(Exception e){Toast.makeText(this,"Could not claim job: "+e.getMessage(),Toast.LENGTH_LONG).show();}
    }

    private void finishJournalJob(String id,boolean success) {
        try {productionJournal.finish(id,success,success?"":"Manually reported failure");
            showProductionJournal();
        } catch(Exception e){Toast.makeText(this,"Could not update job: "+e.getMessage(),Toast.LENGTH_LONG).show();}
    }

    private void showCapsule() {
        root.removeAllViews();
        java.util.List<File> videos=capsule.listVideos();
        long bytes=capsule.totalBytes();
        root.addView(label("STORAGE CAPSULE",22,accent,true));
        root.addView(button("← Back to studio",this::buildDashboard));
        root.addView(card("INVENTORY",videos.size()+" / 4,000 finished video assets\nStored size: "+formatBytes(bytes)+"\nPrivate app storage • no social account connected"));
        root.addView(button("Import finished video from device",this::importCapsuleVideo));
        root.addView(label("This is a local private asset catalog. It does not generate videos yet or upload them to cloud storage. The app will need a configured generation/storage backend to fill and maintain a 4,000-video cloud capsule.",13,muted,false));
        if(videos.isEmpty()) root.addView(label("No video assets stored yet.",15,muted,false));
        for(File file:videos) root.addView(card(file.getName(),formatBytes(file.length())));
        setContentView(root);
    }

    private void importCapsuleVideo() {
        Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("video/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(intent,4100);
    }

    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data) {
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode!=4100 || resultCode!=RESULT_OK || data==null || data.getData()==null) return;
        Uri uri=data.getData();
        String name="video_"+System.currentTimeMillis()+".mp4";
        try {
            android.database.Cursor cursor=getContentResolver().query(uri,new String[]{android.provider.OpenableColumns.DISPLAY_NAME},null,null,null);
            if(cursor!=null){try{if(cursor.moveToFirst()) name=cursor.getString(0);}finally{cursor.close();}}
            File imported=capsule.importVideo(this,uri,name);
            Toast.makeText(this,"Added to capsule: "+imported.getName(),Toast.LENGTH_LONG).show();
            showCapsule();
        } catch(Exception error) {
            String message=error.getMessage()==null?"Could not import video":error.getMessage();
            Toast.makeText(this,message,Toast.LENGTH_LONG).show();
            showCapsule();
        }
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

    private void bmoSettings() {
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setPadding(20,8,20,0);
        TextView info = label("Enter the HTTPS base URL for BMO's shared backend service. This app will test /health and call /v1/creator/assist when that API exists. No BMO app-to-app local scraping.",13,muted,false);
        EditText endpoint = new EditText(this); endpoint.setSingleLine(true); endpoint.setHint("https://your-bmo-service.example"); endpoint.setText(bmo.getBaseUrl()); endpoint.setTextColor(text); endpoint.setHintTextColor(muted);
        box.addView(info); box.addView(endpoint);
        new AlertDialog.Builder(this).setTitle("BMO shared brain connection").setView(box)
            .setNegativeButton("Cancel",null)
            .setNeutralButton("Test saved URL",(dialog,which)->testBmo())
            .setPositiveButton("Save HTTPS URL",(dialog,which)->{
                String value=endpoint.getText().toString().trim();
                if(!value.startsWith("https://")) { Toast.makeText(this,"HTTPS endpoint required.",Toast.LENGTH_LONG).show(); return; }
                bmo.saveBaseUrl(value.replaceAll("/+$",""));
                Toast.makeText(this,"Endpoint saved. Run the connection test when BMO service is deployed.",Toast.LENGTH_LONG).show();
                buildDashboard();
            }).show();
    }

    private void testBmo() {
        if(!bmo.isConfigured()) { Toast.makeText(this,"Save an HTTPS BMO endpoint first.",Toast.LENGTH_LONG).show(); return; }
        Toast.makeText(this,"Testing BMO service…",Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            try {
                String result=bmo.healthCheck();
                runOnUiThread(()->new AlertDialog.Builder(this).setTitle("BMO service reachable").setMessage(result).setPositiveButton("OK",null).show());
            } catch(Exception e) {
                String message=e.getMessage()==null?"Connection failed":e.getMessage();
                runOnUiThread(()->new AlertDialog.Builder(this).setTitle("BMO connection not verified").setMessage(message).setPositiveButton("OK",null).show());
            }
        }).start();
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
        setContentView(root);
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
        if(!bmo.isConfigured()) {
            new AlertDialog.Builder(this).setTitle("Creator assist unavailable")
                .setMessage("Configure the BMO shared HTTPS service first. The endpoint must implement /v1/creator/assist; no live service is currently verified.")
                .setPositiveButton("Configure", (d,w)->bmoSettings()).setNegativeButton("Close",null).show();
            return;
        }
        EditText prompt = new EditText(this); prompt.setMinLines(4); prompt.setGravity(android.view.Gravity.TOP);
        prompt.setHint("Ask for an original video concept, hook, outline, or script draft…"); prompt.setTextColor(text); prompt.setHintTextColor(muted);
        new AlertDialog.Builder(this).setTitle("Creator assist prompt").setView(prompt)
            .setNegativeButton("Cancel",null).setPositiveButton("Send to BMO", (d,w)->{
                String request=prompt.getText().toString().trim(); if(request.isEmpty()) return;
                Toast.makeText(this,"Sending creator request…",Toast.LENGTH_SHORT).show();
                new Thread(()->{
                    try { String answer=bmo.askCreatorBrain("creator_assist",request);
                        runOnUiThread(()->new AlertDialog.Builder(this).setTitle("Creator assist result").setMessage(answer).setPositiveButton("OK",null).show());
                    } catch(Exception e) { String msg=e.getMessage()==null?"Request failed":e.getMessage();
                        runOnUiThread(()->new AlertDialog.Builder(this).setTitle("Creator assist failed").setMessage(msg).setPositiveButton("OK",null).show()); }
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
        setContentView(root);
    }

    private LinearLayout card(String title, String body) {
        LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL); c.setPadding(16,14,16,14); c.setBackgroundColor(panel);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT); p.setMargins(0,14,0,0); c.setLayoutParams(p);
        c.addView(label(title,15,accent,true)); c.addView(label(body,14,text,false)); return c;
    }
}
