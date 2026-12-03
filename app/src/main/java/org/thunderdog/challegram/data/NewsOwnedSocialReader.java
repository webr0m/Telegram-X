package org.thunderdog.challegram.data;

import org.json.JSONArray;
import org.json.JSONObject;
import org.thunderdog.challegram.unsorted.NewsSources;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import me.vkryl.annotation.MadeByLLM;

/** Client for tools/social-feeds. Browser sessions stay on the user's own server. */
@MadeByLLM(value = "gpt-6", id = "social-news-sources")
public final class NewsOwnedSocialReader {
  private NewsOwnedSocialReader () { }
  public static String endpoint (String value) {
    try {
      URI uri = new URI(value.trim());
      String host = uri.getHost();
      if (host == null || uri.getUserInfo() != null || uri.getRawQuery() != null || uri.getRawFragment() != null) { return null; }
      boolean local = org.thunderdog.challegram.BuildConfig.DEBUG && (host.equals("localhost") || host.equals("127.0.0.1") || host.equals("10.0.2.2"));
      if (!"https".equals(uri.getScheme()) && !(local && "http".equals(uri.getScheme()))) { return null; }
      String result = uri.toASCIIString();
      while (result.endsWith("/")) { result = result.substring(0, result.length() - 1); }
      return result;
    } catch (Exception ignored) { return null; }
  }
  public static NewsSocialReader.Page fetch (NewsSources.Source source, String address, String token, NewsSocialReader.Page previous) throws NewsSocialReader.FeedException {
    String base = endpoint(address);
    if (!source.social() || NewsSources.username(source.type, source.value) == null) { throw new NewsSocialReader.FeedException(NewsSocialReader.Failure.RESPONSE); }
    if (base == null || token == null || !token.matches("[!-~]{32,8192}")) { throw new NewsSocialReader.FeedException(NewsSocialReader.Failure.CONNECTION); }
    HttpURLConnection connection = null;
    try {
      String cursor = previous == null ? "" : previous.cursor;
      String url = base + "/v1/feeds/" + source.type + "/" + NewsSources.username(source.type, source.value) + (cursor.isEmpty() ? "" : "?cursor=" + URLEncoder.encode(cursor, "UTF-8"));
      connection = (HttpURLConnection) new URL(url).openConnection();
      connection.setInstanceFollowRedirects(false); connection.setConnectTimeout(10000); connection.setReadTimeout(85000);
      connection.setRequestProperty("Authorization", "Bearer " + token); connection.setRequestProperty("Accept", "application/json");
      int status = connection.getResponseCode();
      if (status == 401) { throw new NewsSocialReader.FeedException(NewsSocialReader.Failure.AUTHORIZATION); }
      if (status == 429) { throw new NewsSocialReader.FeedException(NewsSocialReader.Failure.RATE_LIMIT); }
      if (status >= 300 && status < 400) { throw new NewsSocialReader.FeedException(NewsSocialReader.Failure.RESPONSE); }
      try (InputStream input = status >= 400 ? connection.getErrorStream() : connection.getInputStream()) {
        if (input == null) { throw new NewsSocialReader.FeedException(NewsSocialReader.Failure.RESPONSE); }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream(); byte[] buffer = new byte[8192];
        for (int count; (count = input.read(buffer)) != -1;) {
          if (Thread.currentThread().isInterrupted()) { throw new NewsSocialReader.FeedException(NewsSocialReader.Failure.NETWORK); }
          if (bytes.size() + count > 2 * 1024 * 1024) { throw new NewsSocialReader.FeedException(NewsSocialReader.Failure.RESPONSE); }
          bytes.write(buffer, 0, count);
        }
        JSONObject response = new JSONObject(bytes.toString("UTF-8"));
        if (status >= 400 || response.has("error")) {
          String error = response.optString("error");
          throw new NewsSocialReader.FeedException(error.equals("session_required") ? NewsSocialReader.Failure.SESSION : error.equals("unsupported_response") ? NewsSocialReader.Failure.RESPONSE : status == 403 ? NewsSocialReader.Failure.ACCESS : status == 404 ? NewsSocialReader.Failure.NOT_FOUND : status == 410 ? NewsSocialReader.Failure.CURSOR : status >= 500 ? NewsSocialReader.Failure.NETWORK : NewsSocialReader.Failure.RESPONSE);
        }
        return parse(source, response);
      }
    } catch (NewsSocialReader.FeedException e) { throw e; }
    catch (java.io.IOException ignored) { throw new NewsSocialReader.FeedException(NewsSocialReader.Failure.NETWORK); }
    catch (Exception ignored) { throw new NewsSocialReader.FeedException(NewsSocialReader.Failure.RESPONSE); }
    finally { if (connection != null) { connection.disconnect(); } }
  }

  static NewsSocialReader.Page parse (NewsSources.Source source, JSONObject response) throws Exception {
    if (!source.type.equals(response.getString("network")) || !source.value.equalsIgnoreCase(response.getString("username"))) { throw new NewsSocialReader.FeedException(NewsSocialReader.Failure.RESPONSE); }
    JSONArray items = response.getJSONArray("items");
    if (items.length() > 100) { throw new NewsSocialReader.FeedException(NewsSocialReader.Failure.RESPONSE); }
    ArrayList<NewsRssReader.Article> articles = new ArrayList<>();
    for (int i = 0; i < items.length(); i++) {
      JSONObject item = items.getJSONObject(i);
      String url = item.getString("url"); long date = NewsRssReader.date(item.getString("published"));
      if (!NewsSocialReader.validPostLink(source.type, url) || date == 0) { throw new NewsSocialReader.FeedException(NewsSocialReader.Failure.RESPONSE); }
      NewsRssReader.Article article = new NewsRssReader.Article();
      article.source = NewsSources.platform(source.type) + " · @" + source.value;
      article.summary = item.optString("text");
      if (article.summary.length() > 16000) { article.summary = article.summary.substring(0, 16000); }
      article.title = article.summary.isEmpty() ? article.source : article.summary.substring(0, Math.min(160, article.summary.length()));
      article.link = url; article.date = date; articles.add(article);
    }
    String cursor = response.optString("next_cursor");
    if (cursor.length() > 1024 || !cursor.matches("[A-Za-z0-9_-]*")) { throw new NewsSocialReader.FeedException(NewsSocialReader.Failure.RESPONSE); }
    return new NewsSocialReader.Page(articles, cursor, "");
  }
}
