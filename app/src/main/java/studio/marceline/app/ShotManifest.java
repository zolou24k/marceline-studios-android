package studio.marceline.app;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Storyboard/shot plan data contract for provider-independent video generation. */
public final class ShotManifest {
    public static final class Shot {
        public final String id, scene, prompt, visualStyle, continuityNotes, referenceAssetId;
        public final int order, targetDurationSeconds;
        public final String aspectRatio;
        public Shot(String id,int order,String scene,String prompt,String visualStyle,
                    String continuityNotes,String referenceAssetId,int duration,String aspectRatio){
            if(id==null||id.trim().isEmpty()||order<0||duration<1||duration>180)
                throw new IllegalArgumentException("Shot ID/order/duration invalid.");
            this.id=id;this.order=order;this.scene=required(scene,"Scene");
            this.prompt=required(prompt,"Prompt");this.visualStyle=visualStyle==null?"":visualStyle;
            this.continuityNotes=continuityNotes==null?"":continuityNotes;
            this.referenceAssetId=referenceAssetId==null?"":referenceAssetId;
            this.targetDurationSeconds=duration;
            this.aspectRatio=aspectRatio==null?"9:16":aspectRatio;
        }
        private String required(String value,String name){if(value==null||value.trim().isEmpty())throw new IllegalArgumentException(name+" required.");return value.trim();}
    }
    private final String projectId,storyId,styleGuide,originalityNotes;
    private final List<Shot> shots=new ArrayList<>();
    public ShotManifest(String projectId,String storyId,String styleGuide,String originalityNotes){
        if(projectId==null||storyId==null)throw new IllegalArgumentException("Project and story IDs required.");
        this.projectId=projectId;this.storyId=storyId;this.styleGuide=styleGuide==null?"":styleGuide;
        this.originalityNotes=originalityNotes==null?"":originalityNotes;
    }
    public synchronized void add(Shot shot){
        for(Shot s:shots)if(s.id.equals(shot.id)||s.order==shot.order)throw new IllegalArgumentException("Duplicate shot ID or order.");
        shots.add(shot);Collections.sort(shots,(a,b)->Integer.compare(a.order,b.order));
    }
    public synchronized List<Shot> getShots(){return Collections.unmodifiableList(new ArrayList<>(shots));}
    public String getProjectId(){return projectId;}public String getStoryId(){return storyId;}
    public String getStyleGuide(){return styleGuide;}public String getOriginalityNotes(){return originalityNotes;}
    public synchronized int totalPlannedSeconds(){int sum=0;for(Shot s:shots)sum+=s.targetDurationSeconds;return sum;}
}
