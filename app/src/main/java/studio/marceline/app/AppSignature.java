package studio.marceline.app;

import android.content.Context;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.os.Build;
import java.security.MessageDigest;

/** The fingerprint of the key this build was signed with. It is public information. */
final class AppSignature {
    static final String OWNER_SHA1 = "45:58:02:8C:14:1C:46:75:14:AD:6A:71:E1:02:7E:ED:F1:AD:D9:C2";

    private AppSignature() {}

    @SuppressWarnings("deprecation")
    static String sha1(Context context) {
        try {
            PackageManager pm = context.getPackageManager();
            Signature[] signatures = Build.VERSION.SDK_INT >= 28
                    ? pm.getPackageInfo(context.getPackageName(), PackageManager.GET_SIGNING_CERTIFICATES).signingInfo.getApkContentsSigners()
                    : pm.getPackageInfo(context.getPackageName(), PackageManager.GET_SIGNATURES).signatures;
            StringBuilder out = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-1").digest(signatures[0].toByteArray())) {
                if (out.length() > 0) out.append(':');
                out.append(String.format(java.util.Locale.ROOT, "%02X", b & 0xff));
            }
            return out.toString();
        } catch (Exception unknown) {
            return "";
        }
    }
}
