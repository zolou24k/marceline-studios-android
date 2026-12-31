package studio.marceline.app;

import java.io.File;
import java.security.MessageDigest;
import java.util.Locale;

/**
 * Deterministic media acceptance gate. Basic file checks are local; a backend
 * should add ffprobe, sampled-frame, audio, subtitle, and semantic continuity checks.
 */
public final class VideoQualityGate {
    public static final class Report {
        public final boolean exists, nonEmpty, supportedExtension, checksumReady;
        public final long bytes;
        public final String sha256, reason;
        public Report(boolean exists,boolean nonEmpty,boolean supportedExtension,boolean checksumReady,
                      long bytes,String sha256,String reason){
            this.exists=exists;this.nonEmpty=nonEmpty;this.supportedExtension=supportedExtension;
            this.checksumReady=checksumReady;this.bytes=bytes;this.sha256=sha256;this.reason=reason;
        }
        public boolean accepted(){return exists&&nonEmpty&&supportedExtension&&checksumReady&&reason.isEmpty();}
    }

    public Report inspect(File file) {
        if(file==null) return new Report(false,false,false,false,0,"","No file provided.");
        boolean exists=file.exists()&&file.isFile();
        long bytes=exists?file.length():0;
        boolean nonEmpty=bytes>0;
        String name=file.getName().toLowerCase(Locale.ROOT);
        boolean extension=name.endsWith(".mp4")||name.endsWith(".mov")||name.endsWith(".webm")||name.endsWith(".m4v");
        String digest="";
        String reason="";
        try {
            if(exists&&nonEmpty) digest=sha256(file);
            else reason="Missing or empty media file.";
        } catch(Exception error){reason="Checksum could not be computed.";}
        if(!extension) reason=reason.isEmpty()?"Unsupported media extension.":reason+" Unsupported media extension.";
        if(digest.isEmpty()) reason=reason.isEmpty()?"Missing checksum.":reason+" Missing checksum.";
        return new Report(exists,nonEmpty,extension,!digest.isEmpty(),bytes,digest,reason);
    }

    public boolean mayEnterFinishedCapsule(Report report,boolean fullBackendQcPassed,
                                           boolean rightsMetadataPresent,boolean duplicateDetected){
        return report!=null&&report.accepted()&&fullBackendQcPassed
            &&rightsMetadataPresent&&!duplicateDetected;
    }

    private String sha256(File file)throws Exception{
        MessageDigest digest=MessageDigest.getInstance("SHA-256");
        try(java.io.InputStream in=new java.io.FileInputStream(file)){
            byte[] buffer=new byte[64*1024];int n;
            while((n=in.read(buffer))!=-1)digest.update(buffer,0,n);
        }
        StringBuilder out=new StringBuilder();
        for(byte b:digest.digest())out.append(String.format(Locale.ROOT,"%02x",b));
        return out.toString();
    }
}
