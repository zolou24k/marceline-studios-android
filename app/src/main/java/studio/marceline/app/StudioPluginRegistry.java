package studio.marceline.app;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Marceline's safe capability registry. This is a control-plane catalog only:
 * it does not download or execute third-party code. Provider execution belongs
 * on a separately approved backend and must validate plugin permissions there.
 */
public final class StudioPluginRegistry {
    public enum Category {
        RESEARCH, TEXT_MODEL, IMAGE_GENERATION, VIDEO_GENERATION, AUDIO,
        EDITING_RENDER, ANALYSIS_QC, STORAGE, ANALYTICS, RELEASE
    }
    public enum CostMode { FREE, QUOTA, PAID, UNKNOWN }

    public static final class Plugin {
        public final String id, name, version, license, runtime, description;
        public final Category category;
        public final CostMode costMode;
        public final boolean enabled, sandboxed, needsUserApproval;
        public final List<String> capabilities, permissions;

        public Plugin(String id, String name, String version, Category category,
                      String license, String runtime, CostMode costMode,
                      boolean enabled, boolean sandboxed, boolean needsUserApproval,
                      String description, List<String> capabilities, List<String> permissions) {
            this.id=id; this.name=name; this.version=version; this.category=category;
            this.license=license; this.runtime=runtime; this.costMode=costMode;
            this.enabled=enabled; this.sandboxed=sandboxed; this.needsUserApproval=needsUserApproval;
            this.description=description;
            this.capabilities=Collections.unmodifiableList(new ArrayList<>(capabilities));
            this.permissions=Collections.unmodifiableList(new ArrayList<>(permissions));
        }
    }

    private final Map<String,Plugin> plugins = new LinkedHashMap<>();
    private boolean zeroCostMode = true;

    public StudioPluginRegistry() {
        // Built-in, non-executing integration slots. Real providers remain unconfigured.
        register(slot("research.public-web","Public research adapter",Category.RESEARCH,
                CostMode.UNKNOWN,"source discovery; trend summaries"));
        register(slot("creative.text-model","Creative text model adapter",Category.TEXT_MODEL,
                CostMode.UNKNOWN,"original ideas; scripts; storyboards"));
        register(slot("media.image","Image generation adapter",Category.IMAGE_GENERATION,
                CostMode.UNKNOWN,"reference frames; thumbnails"));
        register(slot("media.video","Video generation adapter",Category.VIDEO_GENERATION,
                CostMode.UNKNOWN,"text/image/reference to video; async jobs"));
        register(slot("media.audio","Audio adapter",Category.AUDIO,
                CostMode.UNKNOWN,"narration; sound; mix"));
        register(slot("render.composition","Render adapter",Category.EDITING_RENDER,
                CostMode.FREE,"captions; timeline; FFmpeg/Remotion backend slot"));
        register(slot("qc.media","Media QC adapter",Category.ANALYSIS_QC,
                CostMode.FREE,"metadata; blank/frozen frames; audio/subtitle checks"));
        register(slot("storage.capsule","Capsule storage adapter",Category.STORAGE,
                CostMode.UNKNOWN,"checksums; resumable upload; retention"));
        register(slot("analytics.metrics","Analytics adapter",Category.ANALYTICS,
                CostMode.UNKNOWN,"performance snapshots; format learning"));
        register(slot("release.social","Social release adapter",Category.RELEASE,
                CostMode.UNKNOWN,"later official OAuth and posting; approval required"));
    }

    private Plugin slot(String id,String name,Category category,CostMode cost,String caps) {
        return new Plugin(id,name,"0.1.0",category,"UNREVIEWED","remote-provider",
                cost,false,true,true,"Capability slot only; no provider connected.",
                split(caps),Collections.singletonList("least-privilege"));
    }

    private List<String> split(String value) {
        List<String> result=new ArrayList<>();
        for(String item:value.split(";")) result.add(item.trim());
        return result;
    }

    public synchronized void register(Plugin plugin) {
        if(plugin==null || plugin.id==null || !plugin.id.matches("[a-z0-9][a-z0-9._-]{2,63}"))
            throw new IllegalArgumentException("Invalid plugin identifier.");
        if(plugins.containsKey(plugin.id)) throw new IllegalArgumentException("Plugin already registered: "+plugin.id);
        if(zeroCostMode && plugin.costMode!=CostMode.FREE && plugin.enabled)
            throw new SecurityException("Zero-cost policy blocks paid, quota, or unknown enabled plugins.");
        if(plugin.category==Category.RELEASE && plugin.enabled)
            throw new SecurityException("Social release plugins remain locked until final account-linking phase.");
        plugins.put(plugin.id,plugin);
    }

    public synchronized List<Plugin> list() { return Collections.unmodifiableList(new ArrayList<>(plugins.values())); }
    public synchronized Plugin get(String id) { return plugins.get(id); }
    public synchronized boolean isZeroCostMode() { return zeroCostMode; }

    /** Safe default; changing this policy must be an explicit user settings action. */
    public synchronized void setZeroCostMode(boolean enabled) {
        if(!enabled) throw new SecurityException("Changing Marceline's $0 spending lock requires separate user approval.");
        zeroCostMode=true;
    }

    public synchronized boolean canExecute(Plugin plugin) {
        if(plugin==null || !plugin.enabled || !plugin.sandboxed) return false;
        if(zeroCostMode && plugin.costMode!=CostMode.FREE) return false;
        if(plugin.category==Category.RELEASE) return false;
        if("UNREVIEWED".equals(plugin.license)) return false;
        return true;
    }
}
