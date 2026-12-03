package org.thunderdog.challegram.unsorted;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

import me.vkryl.annotation.MadeByLLM;

@MadeByLLM(value = "gpt-6", id = "configurable-news-sources")
public final class NewsSources {
  public static final int MAX_SOURCES = 20;
  public static final String TELEGRAM = "telegram", TELEGRAM_GROUP = "telegram_group", TELEGRAM_TOPIC = "telegram_topic", RSS = "rss", X = "x", FACEBOOK = "facebook", INSTAGRAM = "instagram";
  public static final class Source {
    public final String value, title, type;
    public final boolean channel, enabled;
    public final int topicId;
    public Source (String value, String title, boolean channel, boolean enabled) {
      this(value, title, channel ? TELEGRAM : RSS, enabled, 0);
    }
    public Source (String value, String title, String type, boolean enabled) {
      this(value, title, type, enabled, 0);
    }
    public Source (String value, String title, String type, boolean enabled, int topicId) {
      this.value = value;
      this.title = title;
      this.type = type;
      this.channel = TELEGRAM.equals(type);
      this.enabled = enabled;
      this.topicId = TELEGRAM_TOPIC.equals(type) && topicId > 0 ? topicId : 0;
    }
    public boolean social () { return isSocial(type); }
    public String key () {
      String canonical = social() ? value.toLowerCase(java.util.Locale.US) : value;
      if (FACEBOOK.equals(type)) { canonical = canonical.replace(".", ""); }
      if (TELEGRAM_TOPIC.equals(type)) { return "telegram_topic:" + canonical + ":" + topicId; }
      return (channel || TELEGRAM_GROUP.equals(type) ? "channel" : type) + ":" + canonical;
    }
  }

  private NewsSources () { }
  private static String key (long account) { return "news_sources_" + account; }
  public static boolean following (long account) { return Settings.instance().getBoolean(key(account) + "_following", true); }
  public static void setFollowing (long account, boolean enabled) { Settings.instance().putBoolean(key(account) + "_following", enabled); }
  public static String fingerprint (long account) { return following(account) + Settings.instance().getString(key(account), "[]") + ":" + NewsSocialCredentials.revision(account); }

  public static List<Source> get (long account) {
    List<Source> sources = new ArrayList<>();
    try {
      JSONArray array = new JSONArray(Settings.instance().getString(key(account), "[]"));
      for (int i = 0; i < Math.min(array.length(), MAX_SOURCES); i++) {
        try {
        JSONObject object = array.getJSONObject(i);
        String type = object.optString("type", object.optBoolean("channel") ? TELEGRAM : RSS);
        if (!isTelegram(type) && !RSS.equals(type) && !isSocial(type)) { continue; }
        String value = object.getString("value");
        if (isSocial(type)) {
          value = username(type, value);
          if (value == null) { continue; }
        }
        Source source = new Source(value, object.getString("title"), type, object.optBoolean("enabled", true), object.optInt("topicId", 0));
        boolean duplicate = false;
        for (Source previous : sources) { if (previous.key().equals(source.key())) { duplicate = true; break; } }
        if (!duplicate) { sources.add(source); }
        } catch (Exception ignored) { /* One invalid record must not hide the remaining sources. */ }
      }
    } catch (Exception ignored) {
      // A damaged preference must not prevent opening the source editor.
    }
    return sources;
  }

  public static void save (long account, List<Source> sources) {
    JSONArray array = new JSONArray();
    try {
      for (int i = 0; i < Math.min(sources.size(), MAX_SOURCES); i++) {
        Source source = sources.get(i);
        JSONObject object = new JSONObject();
        object.put("value", source.value);
        object.put("title", source.title);
        object.put("channel", source.channel);
        object.put("type", source.type);
        object.put("enabled", source.enabled);
        if (source.topicId > 0) { object.put("topicId", source.topicId); }
        array.put(object);
      }
    } catch (Exception e) {
      throw new IllegalArgumentException(e);
    }
    Settings.instance().putString(key(account), array.toString());
  }

  public static boolean add (long account, Source source) {
    if (source.social()) {
      String user = username(source.type, source.value);
      if (user == null) { return false; }
      source = new Source(user, source.title, source.type, source.enabled);
    }
    List<Source> sources = get(account);
    for (Source existing : sources) {
      if (existing.key().equals(source.key())) {
        return false;
      }
    }
    if (sources.size() >= MAX_SOURCES) {
      return false;
    }
    sources.add(source);
    save(account, sources);
    return true;
  }

  public static boolean isSocial (String type) { return X.equals(type) || FACEBOOK.equals(type) || INSTAGRAM.equals(type); }
  public static boolean isTelegram (String type) { return TELEGRAM.equals(type) || TELEGRAM_GROUP.equals(type) || TELEGRAM_TOPIC.equals(type); }

  public static String platform (String type) {
    return X.equals(type) ? "X" : FACEBOOK.equals(type) ? "Facebook" : INSTAGRAM.equals(type) ? "Instagram" : TELEGRAM_GROUP.equals(type) ? "Telegram group" : TELEGRAM_TOPIC.equals(type) ? "Telegram topic" : TELEGRAM.equals(type) ? "Telegram" : "RSS";
  }

  public static String username (String type, String input) {
    if (!isSocial(type) || input == null) { return null; }
    String value = input.trim();
    if (value.startsWith("@")) { value = value.substring(1); }
    String pattern = X.equals(type) ? "[A-Za-z0-9_]{1,15}" : INSTAGRAM.equals(type) ? "[A-Za-z0-9_](?:[A-Za-z0-9_.]{0,28}[A-Za-z0-9_])?" : "[A-Za-z0-9][A-Za-z0-9.]{0,49}";
    return value.matches(pattern) && !value.contains("..") ? value.toLowerCase(java.util.Locale.US) : null;
  }

  public static String feedUrl (String input) {
    try {
      URI uri = new URI(input.trim()).normalize();
      String scheme = uri.getScheme();
      if (("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme)) && uri.getHost() != null && uri.getUserInfo() == null) {
        String path = uri.getRawPath();
        return new URI(scheme.toLowerCase(java.util.Locale.US) + "://" + uri.getRawAuthority().toLowerCase(java.util.Locale.US) + (path == null || path.isEmpty() ? "/" : path) + (uri.getRawQuery() == null ? "" : "?" + uri.getRawQuery())).toASCIIString();
      }
    } catch (Exception ignored) { }
    return null;
  }
}
