package studio.marceline.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.UUID;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;

/** Supabase Auth + production-job queue client. No service-role key or provider secret is embedded. */
public final class SupabaseStudioClient {
    private static final String BASE = "https://ndkmevwfvwofteosogwu.supabase.co";
    private static final String PUBLISHABLE_KEY = "sb_publishable_ZOlHZ1WLbIoXO3z-BQXNng_SmHcFMFw";
    private static final String PREFS = "marceline_cloud_session";
    private static final String SESSION_KEY = "session_ciphertext";
    private static final String KEY_ALIAS = "marceline_studio_auth_aes";
    private final Context context;

    public SupabaseStudioClient(Context context) { this.context=context.getApplicationContext(); }

    public synchronized JSONObject getSession() throws Exception {
        String saved=prefs().getString(SESSION_KEY,null);
        if(saved==null || saved.isEmpty()) return null;
        byte[] packed=Base64.decode(saved,Base64.NO_WRAP);
        if(packed.length<13) throw new Exception("Saved cloud session is invalid.");
        byte[] iv=java.util.Arrays.copyOfRange(packed,0,12);
        byte[] encrypted=java.util.Arrays.copyOfRange(packed,12,packed.length);
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,iv));
        JSONObject session=new JSONObject(new String(cipher.doFinal(encrypted),StandardCharsets.UTF_8));
        long expires=session.optLong("expires_at",0);
        if(expires>0 && System.currentTimeMillis()/1000L>=expires-60L) {
            String refresh=session.optString("refresh_token","");
            if(!refresh.isEmpty()) {
                JSONObject renewed=request("/auth/v1/token?grant_type=refresh_token","POST",new JSONObject().put("refresh_token",refresh),null);
                if(renewed.has("access_token")){saveSession(renewed);return renewed;}
            }
        }
        return session;
    }

    public synchronized void signIn(String email,String password) throws Exception {
        JSONObject body=new JSONObject().put("email",email.trim()).put("password",password);
        JSONObject session=request("/auth/v1/token?grant_type=password","POST",body,null);
        if(!session.has("access_token")) throw new Exception("Sign-in response did not include a session.");
        saveSession(session);
    }

    public synchronized void signUp(String email,String password) throws Exception {
        JSONObject body=new JSONObject().put("email",email.trim()).put("password",password);
        JSONObject response=request("/auth/v1/signup","POST",body,null);
        if(response.has("access_token")) saveSession(response);
        else throw new Exception("Account request accepted. Check your email for verification, then sign in.");
    }

    public synchronized void signOut() { prefs().edit().remove(SESSION_KEY).apply(); }

    public JSONObject enqueue(String jobType,String prompt) throws Exception {
        JSONObject session=getSession();
        if(session==null) throw new Exception("Sign in to the cloud studio first.");
        JSONObject body=new JSONObject()
            .put("job_type",jobType)
            .put("idempotency_key",UUID.randomUUID().toString())
            .put("payload",new JSONObject().put("prompt",prompt).put("client","marceline-android"));
        String token=session.optString("access_token","");
        JSONObject response=request("/functions/v1/create-production-job","POST",body,token);
        if(response.has("error")) throw new Exception(response.optString("error","Job enqueue failed."));
        return response;
    }

    public String sessionSummary() throws Exception {
        JSONObject session=getSession();
        if(session==null) return "Not signed in to cloud studio.";
        JSONObject user=session.optJSONObject("user");
        return "Cloud session active\\n"+(user==null?"Signed-in user":user.optString("email","Signed-in user"))+"\\nAccess token stored encrypted with Android Keystore.";
    }

    private JSONObject request(String path,String method,JSONObject body,String bearer) throws Exception {
        HttpURLConnection connection=(HttpURLConnection)new URL(BASE+path).openConnection();
        connection.setRequestMethod(method); connection.setConnectTimeout(15000); connection.setReadTimeout(20000);
        connection.setRequestProperty("apikey",PUBLISHABLE_KEY);
        connection.setRequestProperty("Accept","application/json");
        if(bearer!=null && !bearer.isEmpty()) connection.setRequestProperty("Authorization","Bearer "+bearer);
        if(body!=null) {
            connection.setDoOutput(true); connection.setRequestProperty("Content-Type","application/json");
            try(OutputStream out=connection.getOutputStream()){out.write(body.toString().getBytes(StandardCharsets.UTF_8));}
        }
        int code=connection.getResponseCode();
        InputStream stream=code>=200 && code<300?connection.getInputStream():connection.getErrorStream();
        ByteArrayOutputStream buffer=new ByteArrayOutputStream();
        if(stream!=null){try(InputStream in=stream){byte[] bytes=new byte[8192];int n;while((n=in.read(bytes))!=-1)buffer.write(bytes,0,n);}}
        String text=new String(buffer.toByteArray(),StandardCharsets.UTF_8);
        connection.disconnect();
        JSONObject result;
        try{result=new JSONObject(text);}catch(Exception e){result=new JSONObject().put("message",text);}
        if(code<200 || code>=300) {
            String message=result.optString("msg",result.optString("message",result.optString("error_description",result.optString("error","Cloud request failed (HTTP "+code+")."))));
            throw new Exception(message);
        }
        return result;
    }

    private synchronized void saveSession(JSONObject session) throws Exception {
        byte[] plain=session.toString().getBytes(StandardCharsets.UTF_8);
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE,key());
        byte[] iv=cipher.getIV(), encrypted=cipher.doFinal(plain);
        byte[] packed=new byte[iv.length+encrypted.length];
        System.arraycopy(iv,0,packed,0,iv.length);System.arraycopy(encrypted,0,packed,iv.length,encrypted.length);
        prefs().edit().putString(SESSION_KEY,Base64.encodeToString(packed,Base64.NO_WRAP)).apply();
    }

    private SecretKey key() throws Exception {
        KeyStore store=KeyStore.getInstance("AndroidKeyStore");store.load(null);
        if(!store.containsAlias(KEY_ALIAS)) {
            KeyGenerator generator=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
            generator.init(new KeyGenParameterSpec.Builder(KEY_ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true).build());
            generator.generateKey();
        }
        return (SecretKey)store.getKey(KEY_ALIAS,null);
    }

    private SharedPreferences prefs(){return context.getSharedPreferences(PREFS,Context.MODE_PRIVATE);}
}
