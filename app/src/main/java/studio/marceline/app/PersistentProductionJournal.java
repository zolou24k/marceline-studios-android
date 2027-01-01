package studio.marceline.app;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Device-persistent resumable production queue.
 * Stores job metadata/checkpoints only; it never claims a queued job is a rendered video.
 * Android local queue is a fallback/control plane, not a cloud worker or cross-device lock.
 */
public final class PersistentProductionJournal {
    public enum JobState { QUEUED, RUNNING, RETRY_WAIT, COMPLETE, FAILED, CANCELLED }
    public static final int MAX_JOB_ATTEMPTS = 3;
    private static final long LEASE_MILLIS = 30L * 60L * 1000L;
    private static final String PREFS = "marceline_production_journal";
    private static final String KEY = "jobs_v1";
    private static final Object LOCK = new Object();
    private final SharedPreferences prefs;

    public static final class Job {
        public final String id, idempotencyKey, type, prompt, createdAt;
        public JobState state;
        public int attempts;
        public long updatedAt;
        public String checkpoint, error;
        Job(String id,String key,String type,String prompt,String createdAt,JobState state,
            int attempts,long updatedAt,String checkpoint,String error) {
            this.id=id;this.idempotencyKey=key;this.type=type;this.prompt=prompt;this.createdAt=createdAt;
            this.state=state;this.attempts=attempts;this.updatedAt=updatedAt;
            this.checkpoint=checkpoint;this.error=error;
        }
        public JSONObject toJson() throws Exception {
            return new JSONObject().put("id",id).put("idempotency_key",idempotencyKey)
                .put("type",type).put("prompt",prompt).put("created_at",createdAt)
                .put("state",state.name()).put("attempts",attempts).put("updated_at",updatedAt)
                .put("checkpoint",checkpoint).put("error",error);
        }
        static Job fromJson(JSONObject o) throws Exception {
            return new Job(o.getString("id"),o.getString("idempotency_key"),o.getString("type"),
                o.getString("prompt"),o.getString("created_at"),JobState.valueOf(o.getString("state")),
                o.optInt("attempts"),o.optLong("updated_at"),o.optString("checkpoint",""),
                o.optString("error",""));
        }
    }

    public PersistentProductionJournal(Context context) {
        prefs=context.getApplicationContext().getSharedPreferences(PREFS,Context.MODE_PRIVATE);
    }

    /** Idempotent enqueue: same key returns the original job rather than duplicating it. */
    public Job enqueue(String idempotencyKey,String type,String prompt) throws Exception {
        if(blank(idempotencyKey)||blank(type)||blank(prompt))throw new IllegalArgumentException("Key, type and prompt are required.");
        synchronized(LOCK) {
            List<Job> jobs=read();
            for(Job j:jobs)if(j.idempotencyKey.equals(idempotencyKey))return j;
            Job job=new Job(UUID.randomUUID().toString(),idempotencyKey,type,prompt,
                Long.toString(System.currentTimeMillis()),JobState.QUEUED,0,System.currentTimeMillis(),"","");jobs.add(job);
            write(jobs);return job;
        }
    }

    public boolean hasKey(String idempotencyKey) throws Exception {
        synchronized(LOCK) { for(Job j:read())if(j.idempotencyKey.equals(idempotencyKey))return true; return false; }
    }

    public Job claimNext() throws Exception { return claimNext(null); }

    /** Claim the oldest eligible job of a type (null for any); ownership is local to this device. */
    public Job claimNext(String type) throws Exception {
        synchronized(LOCK) {
            List<Job> jobs=read();
            for(Job j:jobs)if(j.state==JobState.RUNNING&&System.currentTimeMillis()-j.updatedAt>LEASE_MILLIS) {
                j.state=j.attempts<MAX_JOB_ATTEMPTS?JobState.RETRY_WAIT:JobState.FAILED;
                j.error="Interrupted before finishing";
            }
            for(Job j:jobs)if((type==null||type.equals(j.type))&&(j.state==JobState.QUEUED||j.state==JobState.RETRY_WAIT)) {
                if(j.attempts>=MAX_JOB_ATTEMPTS){j.state=JobState.FAILED;j.error="Retry limit exhausted";continue;}
                j.state=JobState.RUNNING;j.attempts++;j.updatedAt=System.currentTimeMillis();write(jobs);return j;
            }
            write(jobs);return null;
        }
    }

    public void checkpoint(String jobId,String stage) throws Exception {
        if(blank(stage))throw new IllegalArgumentException("Stage required.");
        synchronized(LOCK) {
            List<Job> jobs=read();Job j=find(jobs,jobId);if(j.state!=JobState.RUNNING)throw new IllegalStateException("Only running jobs may checkpoint.");
            j.checkpoint=stage;j.updatedAt=System.currentTimeMillis();write(jobs);
        }
    }

    public void finish(String jobId,boolean success,String error) throws Exception {
        synchronized(LOCK) {
            List<Job> jobs=read();Job j=find(jobs,jobId);
            if(j.state!=JobState.RUNNING)throw new IllegalStateException("Job must be running.");
            j.state=success?JobState.COMPLETE:(j.attempts<MAX_JOB_ATTEMPTS?JobState.RETRY_WAIT:JobState.FAILED);
            j.error=success?"":(error==null?"Unknown production failure":error);j.updatedAt=System.currentTimeMillis();write(jobs);
        }
    }

    public boolean cancel(String jobId) throws Exception {
        synchronized(LOCK) {
            List<Job> jobs=read();Job j=find(jobs,jobId);
            if(j.state==JobState.COMPLETE||j.state==JobState.FAILED)return false;
            j.state=JobState.CANCELLED;j.updatedAt=System.currentTimeMillis();write(jobs);return true;
        }
    }

    public List<Job> list() throws Exception {synchronized(LOCK){return Collections.unmodifiableList(read());}}
    public int count(JobState state) throws Exception {int n=0;for(Job j:list())if(j.state==state)n++;return n;}
    public synchronized int finishedJobCount() throws Exception {return count(JobState.COMPLETE);}
    public synchronized int capsuleEligibleCount() {return 0;} // only QC-passed media assets count, never job records

    private Job find(List<Job> jobs,String id)throws Exception{for(Job j:jobs)if(j.id.equals(id))return j;throw new IllegalArgumentException("Unknown job ID.");}
    private List<Job> read() throws Exception {
        JSONArray array=new JSONArray(prefs.getString(KEY,"[]"));List<Job> jobs=new ArrayList<>();
        for(int i=0;i<array.length();i++)jobs.add(Job.fromJson(array.getJSONObject(i)));return jobs;
    }
    private void write(List<Job> jobs)throws Exception {
        JSONArray array=new JSONArray();for(Job j:jobs)array.put(j.toJson());
        if(!prefs.edit().putString(KEY,array.toString()).commit())throw new Exception("Could not persist production journal.");
    }
    private boolean blank(String s){return s==null||s.trim().isEmpty();}
}
