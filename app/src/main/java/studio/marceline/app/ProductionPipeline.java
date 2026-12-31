package studio.marceline.app;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Provider-neutral production plan and stage state machine.
 * It records work and retry decisions; it does not call a model or render video.
 */
public final class ProductionPipeline {
    public enum Stage {
        RESEARCH, IDEA, SCRIPT, DIRECTOR_PLAN, STORYBOARD, SHOT_GENERATION,
        TAKE_SELECTION, ASSEMBLY, QC, CAPSULE, READY_FOR_RELEASE
    }
    public enum State { PENDING, RUNNING, SUCCEEDED, RETRYABLE_FAILURE, PERMANENT_FAILURE, BLOCKED }
    public static final int MAX_ATTEMPTS_PER_STAGE=3;

    public static final class StageRecord {
        public final Stage stage;
        public State state=State.PENDING;
        public int attempts=0;
        public String artifactId="", errorCode="", errorMessage="";
        public long updatedAt=System.currentTimeMillis();
        StageRecord(Stage stage){this.stage=stage;}
    }

    public static final class Shot {
        public final String id, sceneDescription, prompt, continuityReference;
        public final int order;
        public String providerId="", assetId="";
        public State state=State.PENDING;
        public Shot(String id,int order,String sceneDescription,String prompt,String continuityReference) {
            if(id==null || id.trim().isEmpty()) throw new IllegalArgumentException("Shot ID required.");
            this.id=id;this.order=order;this.sceneDescription=sceneDescription;
            this.prompt=prompt;this.continuityReference=continuityReference==null?"":continuityReference;
        }
    }

    private final List<StageRecord> records=new ArrayList<>();
    private final List<Shot> shots=new ArrayList<>();
    private String jobId, ideaIdempotencyKey;
    private boolean paidFallbackAllowed=false;
    private boolean releaseApproved=false;

    public ProductionPipeline(String jobId,String idempotencyKey) {
        if(jobId==null || jobId.trim().isEmpty() || idempotencyKey==null || idempotencyKey.trim().isEmpty())
            throw new IllegalArgumentException("Job ID and idempotency key are required.");
        this.jobId=jobId;this.ideaIdempotencyKey=idempotencyKey;
        for(Stage stage:Stage.values()) records.add(new StageRecord(stage));
    }
    public synchronized String getJobId(){return jobId;}
    public synchronized String getIdempotencyKey(){return ideaIdempotencyKey;}
    public synchronized List<StageRecord> getStages(){return Collections.unmodifiableList(new ArrayList<>(records));}
    public synchronized List<Shot> getShots(){return Collections.unmodifiableList(new ArrayList<>(shots));}
    public synchronized void addShot(Shot shot){
        for(Shot existing:shots) if(existing.id.equals(shot.id)) throw new IllegalArgumentException("Duplicate shot ID.");
        shots.add(shot);
    }
    public synchronized StageRecord begin(Stage stage){
        StageRecord record=find(stage);
        if(record.state==State.SUCCEEDED) return record; // idempotent replay
        if(record.state==State.PERMANENT_FAILURE || record.state==State.BLOCKED)
            throw new IllegalStateException("Stage is terminal or blocked: "+stage);
        if(record.attempts>=MAX_ATTEMPTS_PER_STAGE)
            throw new IllegalStateException("Retry limit reached: "+stage);
        record.state=State.RUNNING;record.attempts++;record.updatedAt=System.currentTimeMillis();return record;
    }
    public synchronized void succeed(Stage stage,String artifactId){
        if(artifactId==null || artifactId.trim().isEmpty()) throw new IllegalArgumentException("Verified artifact ID required.");
        StageRecord record=find(stage);
        if(record.state!=State.RUNNING) throw new IllegalStateException("Stage must be running.");
        record.state=State.SUCCEEDED;record.artifactId=artifactId;record.errorCode="";record.errorMessage="";record.updatedAt=System.currentTimeMillis();
    }
    public synchronized void fail(Stage stage,String code,String message,boolean retryable){
        StageRecord record=find(stage);
        record.errorCode=code==null?"UNKNOWN":code;record.errorMessage=message==null?"":message;
        record.state=retryable && record.attempts<MAX_ATTEMPTS_PER_STAGE?State.RETRYABLE_FAILURE:State.PERMANENT_FAILURE;
        record.updatedAt=System.currentTimeMillis();
    }
    public synchronized void block(Stage stage,String reason){
        StageRecord record=find(stage);record.state=State.BLOCKED;record.errorMessage=reason==null?"Approval or dependency missing":reason;record.updatedAt=System.currentTimeMillis();
    }
    public synchronized boolean isCapsuleEligible(boolean qcPassed,boolean mediaVerified,boolean uniqueAsset){
        return find(Stage.ASSEMBLY).state==State.SUCCEEDED
            && find(Stage.QC).state==State.SUCCEEDED && qcPassed && mediaVerified && uniqueAsset;
    }
    public synchronized boolean canRelease(){
        return find(Stage.CAPSULE).state==State.SUCCEEDED && releaseApproved;
    }
    public synchronized void approveRelease(boolean approved){releaseApproved=approved;}
    public synchronized void allowPaidFallback(boolean allowed){
        if(allowed) throw new SecurityException("Paid fallback requires separate spending-policy approval.");
        paidFallbackAllowed=false;
    }
    public synchronized boolean isPaidFallbackAllowed(){return paidFallbackAllowed;}
    private StageRecord find(Stage stage){for(StageRecord r:records)if(r.stage==stage)return r;throw new IllegalArgumentException("Unknown stage.");}
}
