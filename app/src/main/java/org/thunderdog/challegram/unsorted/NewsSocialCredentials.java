package org.thunderdog.challegram.unsorted;

import android.os.Build;
import android.util.Base64;
import androidx.annotation.RequiresApi;
import org.json.JSONObject;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.HashMap;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import me.vkryl.annotation.MadeByLLM;

/** Account-scoped API access. Tokens never enter source JSON, URLs, logs or backups in plaintext. */
@MadeByLLM(value = "gpt-6", id = "social-news-sources")
public final class NewsSocialCredentials {
  private static final HashMap<Long, String> sessions = new HashMap<>();
  private static final HashMap<Long, Long> revisions = new HashMap<>();
  private NewsSocialCredentials () { }
  private static String key (long account) { return "news_social_access_" + account; }
  public static synchronized long revision (long account) { Long value = revisions.get(account); return value == null ? 0 : value; }

  public static synchronized String get (long account, String field) {
    try {
      String data = Build.VERSION.SDK_INT >= 23 ? Secure.read(key(account)) : sessions.get(account);
      return data == null ? "" : new JSONObject(data).optString(field);
    } catch (Exception ignored) { return ""; }
  }

  public static synchronized void set (long account, String field, String value) throws Exception {
    if (account == 0 || !(NewsSources.isSocial(field) || "instagram_id".equals(field) || "service_url".equals(field) || "service_token".equals(field))) { throw new IllegalArgumentException(); }
    value = value.trim();
    if ("service_token".equals(field) && !value.isEmpty() && value.length() < 32) { throw new IllegalArgumentException(); }
    if ("service_url".equals(field) && !value.isEmpty()) {
      value = org.thunderdog.challegram.data.NewsOwnedSocialReader.endpoint(value);
      if (value == null) { throw new IllegalArgumentException(); }
    }
    if (value.length() > 8192 || !value.isEmpty() && !("instagram_id".equals(field) ? value.matches("[0-9]{1,32}") : value.matches("[!-~]+"))) { throw new IllegalArgumentException(); }
    String raw = Build.VERSION.SDK_INT >= 23 ? Secure.read(key(account)) : sessions.get(account);
    JSONObject data = raw == null ? new JSONObject() : new JSONObject(raw);
    if (value.isEmpty()) { data.remove(field); } else { data.put(field, value); }
    if (Build.VERSION.SDK_INT >= 23) { Secure.write(key(account), data.toString()); }
    else { sessions.put(account, data.toString()); }
    revisions.put(account, revision(account) + 1);
  }

  public static synchronized void clear (long account) throws Exception {
    Settings.instance().remove(key(account));
    sessions.remove(account);
    try { if (Build.VERSION.SDK_INT >= 23) { Secure.clear(key(account)); } }
    finally { revisions.put(account, revision(account) + 1); }
  }

  @RequiresApi(23)
  private static final class Secure {
    private static SecretKey secret (String alias, boolean create) throws Exception {
      KeyStore store = KeyStore.getInstance("AndroidKeyStore"); store.load(null);
      if (store.containsAlias(alias)) { return (SecretKey) store.getKey(alias, null); }
      if (!create) { return null; }
      KeyGenerator generator = KeyGenerator.getInstance("AES", "AndroidKeyStore");
      generator.init(new KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
      return generator.generateKey();
    }
    static String read (String alias) throws Exception {
      String encoded = Settings.instance().getString(alias, null);
      if (encoded == null) { return null; }
      SecretKey key = secret(alias, false);
      if (key == null) { return null; } // A restored preference cannot restore a device's keystore key.
      String[] parts = encoded.split(":", -1);
      if (parts.length != 2) { throw new IllegalArgumentException(); }
      Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
      cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, Base64.decode(parts[0], Base64.NO_WRAP)));
      cipher.updateAAD(alias.getBytes(StandardCharsets.UTF_8));
      return new String(cipher.doFinal(Base64.decode(parts[1], Base64.NO_WRAP)), StandardCharsets.UTF_8);
    }
    static void write (String alias, String value) throws Exception {
      Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
      cipher.init(Cipher.ENCRYPT_MODE, secret(alias, true));
      cipher.updateAAD(alias.getBytes(StandardCharsets.UTF_8));
      String data = Base64.encodeToString(cipher.getIV(), Base64.NO_WRAP) + ":" + Base64.encodeToString(cipher.doFinal(value.getBytes(StandardCharsets.UTF_8)), Base64.NO_WRAP);
      Settings.instance().putString(alias, data);
    }
    static void clear (String alias) throws Exception {
      KeyStore store = KeyStore.getInstance("AndroidKeyStore"); store.load(null); store.deleteEntry(alias);
    }
  }
}
