package org.thunderdog.challegram.data;

import org.json.JSONArray;
import org.json.JSONObject;
import org.thunderdog.challegram.unsorted.NewsSources;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import me.vkryl.annotation.MadeByLLM;

/** Official, authenticated read APIs. Does not scrape profiles or convert login pages into feeds. */
@MadeByLLM(value = "gpt-6", id = "social-news-sources")
public final class NewsSocialReader {
  public enum Failure { CONNECTION, AUTHORIZATION, ACCESS, NOT_FOUND, RATE_LIMIT, RESPONSE, NETWORK, SESSION, CURSOR }
  public static final class FeedException extends IOException {
    public final Failure reason;
    public FeedException (Failure reason) { super(reason.name()); this.reason = reason; }
  }
  public static final class Page {
    public final List<NewsRssReader.Article> articles;
    public final String cursor, owner;
    Page (List<NewsRssReader.Article> articles, String cursor, String owner) { this.articles = articles; this.cursor = cursor; this.owner = owner; }
  }
  interface Transport { JSONObject get (String url, String token) throws Exception; }
  private final Transport transport;
  public NewsSocialReader () { this(new HttpTransport()); }
  NewsSocialReader (Transport transport) { this.transport = transport; }
  private static final String GRAPH = "https://graph.facebook.com/v27.0/";

  public Page fetch (NewsSources.Source source, String token, String instagramId, Page previous) throws FeedException {
    if (!source.social() || NewsSources.username(source.type, source.value) == null) { throw new FeedException(Failure.RESPONSE); }
    if (token == null || !token.matches("[!-~]{1,8192}") || NewsSources.INSTAGRAM.equals(source.type) && (instagramId == null || !instagramId.matches("[0-9]{1,32}"))) { throw new FeedException(Failure.CONNECTION); }
    String cursor = previous == null ? "" : previous.cursor;
    try {
      if (NewsSources.X.equals(source.type)) {
        String owner = previous == null ? "" : previous.owner;
        if (owner.isEmpty()) {
          JSONObject profile = transport.get("https://api.x.com/2/users/by/username/" + source.value + "?user.fields=protected", token).optJSONObject("data");
          if (profile == null) { throw new FeedException(Failure.NOT_FOUND); }
          if (profile.optBoolean("protected")) { throw new FeedException(Failure.ACCESS); }
          owner = profile.getString("id");
        }
        if (!owner.matches("[0-9]{1,32}")) { throw new FeedException(Failure.RESPONSE); }
        String url = "https://api.x.com/2/users/" + owner + "/tweets?max_results=25&exclude=retweets,replies&tweet.fields=created_at";
        JSONObject result = transport.get(url + (cursor.isEmpty() ? "" : "&pagination_token=" + encode(cursor)), token);
        return parse(source, result, owner);
      }
      if (NewsSources.FACEBOOK.equals(source.type)) {
        String owner = previous == null ? "" : previous.owner;
        if (owner.isEmpty()) { owner = transport.get(GRAPH + source.value + "?fields=id,name", token).getString("id"); }
        if (!owner.matches("[0-9]{1,32}")) { throw new FeedException(Failure.RESPONSE); }
        JSONObject result = transport.get(GRAPH + owner + "/published_posts?limit=25&fields=id,message,created_time,permalink_url" + (cursor.isEmpty() ? "" : "&after=" + encode(cursor)), token);
        return parse(source, result, owner);
      }
      String media = "media.limit(25)" + (cursor.isEmpty() ? "" : ".after(" + cursor + ")") + "{id,caption,permalink,timestamp}";
      // Cursor is interpolated into Graph's field expression, so it must be an opaque identifier, not syntax.
      if (!cursor.matches("[A-Za-z0-9_+/=-]*")) { throw new FeedException(Failure.RESPONSE); }
      String fields = "business_discovery.username(" + source.value + "){username," + media + "}";
      JSONObject result = transport.get(GRAPH + instagramId + "?fields=" + encode(fields), token);
      return parse(source, result, instagramId);
    } catch (FeedException e) { throw e; }
    catch (IOException ignored) { throw new FeedException(Failure.NETWORK); }
    catch (Exception ignored) { throw new FeedException(Thread.currentThread().isInterrupted() ? Failure.NETWORK : Failure.RESPONSE); }
  }

  static Page parse (NewsSources.Source source, JSONObject response, String owner) throws Exception {
    if (response.has("error") || response.has("errors")) { throw new FeedException(Failure.ACCESS); }
    JSONObject container = response;
    boolean x = NewsSources.X.equals(source.type), instagram = NewsSources.INSTAGRAM.equals(source.type);
    if (instagram) {
      JSONObject profile = response.optJSONObject("business_discovery");
      if (profile == null || !source.value.equalsIgnoreCase(profile.optString("username"))) { throw new FeedException(Failure.ACCESS); }
      container = profile.getJSONObject("media");
    }
    JSONArray data = container.optJSONArray("data");
    if (data == null && !(x && container.optJSONObject("meta") != null && container.getJSONObject("meta").optInt("result_count", -1) == 0)) { throw new FeedException(Failure.RESPONSE); }
    List<NewsRssReader.Article> articles = new ArrayList<>();
    if (data != null && data.length() > 100) { throw new FeedException(Failure.RESPONSE); }
    for (int i = 0; data != null && i < data.length(); i++) {
      JSONObject item = data.getJSONObject(i);
      String id = item.getString("id");
      if (!id.matches(x ? "[0-9]{1,32}" : "[0-9_]{1,80}")) { throw new FeedException(Failure.RESPONSE); }
      String link = x ? "https://x.com/" + source.value + "/status/" + id : item.optString(instagram ? "permalink" : "permalink_url");
      if (!validPostLink(source.type, link)) { throw new FeedException(Failure.RESPONSE); }
      long date = NewsRssReader.date(item.optString(instagram ? "timestamp" : x ? "created_at" : "created_time"));
      if (date == 0) { throw new FeedException(Failure.RESPONSE); }
      String text = item.optString(instagram ? "caption" : x ? "text" : "message").trim();
      if (text.length() > 16000) { text = text.substring(0, 16000); }
      NewsRssReader.Article article = new NewsRssReader.Article();
      article.source = NewsSources.platform(source.type) + " · @" + source.value;
      article.title = text.isEmpty() ? article.source : text.substring(0, Math.min(160, text.length()));
      article.summary = text; article.date = date; article.link = link;
      articles.add(article);
    }
    String cursor = "";
    if (x) {
      JSONObject meta = container.optJSONObject("meta");
      if (meta != null) { cursor = meta.optString("next_token"); }
    } else {
      JSONObject paging = container.optJSONObject("paging");
      if (paging != null && !paging.optString("next").isEmpty()) {
        JSONObject cursors = paging.optJSONObject("cursors");
        if (cursors == null || cursors.optString("after").isEmpty()) { throw new FeedException(Failure.RESPONSE); }
        cursor = cursors.getString("after");
      }
    }
    if (cursor.length() > 4096 || !cursor.matches("[A-Za-z0-9_+/=-]*")) { throw new FeedException(Failure.RESPONSE); }
    return new Page(articles, cursor, owner);
  }

  static boolean validPostLink (String type, String address) {
    try {
      java.net.URI uri = new java.net.URI(address);
      String host = uri.getHost(); String path = uri.getPath();
      if (!"https".equals(uri.getScheme()) || host == null || uri.getUserInfo() != null || uri.getPort() != -1 || path == null) { return false; }
      if (NewsSources.INSTAGRAM.equals(type)) { return (host.equals("www.instagram.com") || host.equals("instagram.com")) && path.matches("/(p|reel|tv)/[A-Za-z0-9_-]+/?"); }
      if (NewsSources.X.equals(type)) { return (host.equals("x.com") || host.equals("twitter.com")) && path.matches("/[A-Za-z0-9_]+/status/[0-9]+/?"); }
      String query = uri.getRawQuery() == null ? "" : uri.getRawQuery();
      boolean permalink = path.equals("/permalink.php") && query.matches(".*(^|&)story_fbid=[A-Za-z0-9_]+(&.*|$)") && query.matches(".*(^|&)id=[0-9]+(&.*|$)");
      boolean photo = path.equals("/photo.php") && query.matches(".*(^|&)fbid=[0-9]+(&.*|$)");
      return (host.equals("www.facebook.com") || host.equals("facebook.com") || host.equals("m.facebook.com")) && (path.contains("/posts/") || permalink || photo || path.contains("/videos/") || path.startsWith("/reel/"));
    } catch (Exception ignored) { return false; }
  }

  private static String encode (String value) throws Exception { return URLEncoder.encode(value, "UTF-8"); }

  private static final class HttpTransport implements Transport {
    @Override public JSONObject get (String url, String token) throws Exception {
      URL target = new URL(url);
      if (!"https".equals(target.getProtocol()) || !("api.x.com".equals(target.getHost()) || "graph.facebook.com".equals(target.getHost()))) { throw new FeedException(Failure.RESPONSE); }
      HttpURLConnection connection = (HttpURLConnection) target.openConnection();
      connection.setInstanceFollowRedirects(false);
      connection.setConnectTimeout(10000); connection.setReadTimeout(10000);
      connection.setRequestProperty("Accept", "application/json");
      connection.setRequestProperty("Authorization", "Bearer " + token);
      try {
        int status = connection.getResponseCode();
        if (status == 429) { throw new FeedException(Failure.RATE_LIMIT); }
        if (status == 401) { throw new FeedException(Failure.AUTHORIZATION); }
        if (status == 404) { throw new FeedException(Failure.NOT_FOUND); }
        if (status == 403) { throw new FeedException(Failure.ACCESS); }
        if (status >= 500) { throw new FeedException(Failure.NETWORK); }
        // Read bounded API errors as well: Graph reports expired tokens and throttling with HTTP 400.
        if (status >= 300 && status < 400) { throw new FeedException(Failure.RESPONSE); }
        try (InputStream input = status >= 400 ? connection.getErrorStream() : connection.getInputStream()) {
          if (input == null) { throw new FeedException(Failure.RESPONSE); }
          ByteArrayOutputStream bytes = new ByteArrayOutputStream(); byte[] buffer = new byte[8192];
          for (int count; (count = input.read(buffer)) != -1;) {
            if (Thread.currentThread().isInterrupted()) { throw new FeedException(Failure.NETWORK); }
            if (bytes.size() + count > 2 * 1024 * 1024) { throw new FeedException(Failure.RESPONSE); }
            bytes.write(buffer, 0, count);
          }
          JSONObject result = new JSONObject(bytes.toString("UTF-8"));
          JSONObject error = result.optJSONObject("error");
          if (error != null) {
            int code = error.optInt("code");
            throw new FeedException(code == 190 ? Failure.AUTHORIZATION : code == 4 || code == 17 || code == 32 || code == 613 || code == 80001 || code == 80002 ? Failure.RATE_LIMIT : error.optInt("error_subcode") == 803 ? Failure.NOT_FOUND : Failure.ACCESS);
          }
          if (status >= 400 || result.has("errors")) { throw new FeedException(Failure.ACCESS); }
          return result;
        }
      } catch (FeedException e) { throw e; }
      catch (IOException ignored) { throw new FeedException(Failure.NETWORK); }
      finally { connection.disconnect(); }
    }
  }
}
