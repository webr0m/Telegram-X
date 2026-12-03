package org.thunderdog.challegram.ui;

import android.content.Context;
import android.view.View;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.base.SettingView;
import org.thunderdog.challegram.component.chat.MessagePreviewView;
import org.thunderdog.challegram.component.chat.MessagesManager;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.NewsRssReader;
import org.thunderdog.challegram.data.NewsSocialReader;
import org.thunderdog.challegram.data.NewsOwnedSocialReader;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.navigation.ViewPagerController;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.unsorted.NewsSources;
import org.thunderdog.challegram.unsorted.NewsSocialCredentials;
import org.thunderdog.challegram.v.CustomRecyclerView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import me.vkryl.annotation.MadeByLLM;
import tgx.td.MessageId;

/** Channel posts and user-provided RSS/Atom, with account-scoped source settings. */
@MadeByLLM(value = "gpt-6", id = "configurable-news-sources")
public class NewsController extends RecyclerViewController<Void> implements View.OnClickListener, ViewPagerController.ScrollToTopDelegate {
  private static final ExecutorService feeds = Executors.newFixedThreadPool(3);
  private static final class Entry {
    final TdApi.Message message;
    final NewsRssReader.Article article;
    Entry (TdApi.Message message, NewsRssReader.Article article) { this.message = message; this.article = article; }
    long date () { return message != null ? message.date : article.date; }
    String key () { return message != null ? "tg:" + message.chatId + ":" + message.id : "rss:" + article.link; }
  }
  private final ArrayList<Entry> entries = new ArrayList<>();
  private final Set<String> known = new HashSet<>(), finishedChannels = new HashSet<>();
  private final Set<String> excludedChannels = new HashSet<>();
  private final Map<String, Long> channelOffsets = new HashMap<>();
  private final Map<String, NewsSources.Source> channels = new LinkedHashMap<>();
  private final Map<String, NewsSocialReader.Page> socialPages = new HashMap<>();
  private final Map<String, String> socialErrors = new LinkedHashMap<>();
  private final Set<String> finishedSocial = new HashSet<>(), failedSocial = new HashSet<>();
  private final ArrayList<String> errors = new ArrayList<>();
  private final ArrayList<Future<?>> requests = new ArrayList<>();
  private SettingsAdapter adapter;
  private String fingerprint;
  private boolean loading, refreshing, sourcesReady, fetchRss;
  private long account;
  private int generation, pending, channelCursor;

  public NewsController (Context context, Tdlib tdlib) { super(context, tdlib); }
  @Override public int getId () { return R.id.controller_tgxNews; }
  @Override public CharSequence getName () { return Lang.getString(R.string.TgxNews); }

  @Override
  protected void onCreateView (Context context, CustomRecyclerView recyclerView) {
    account = tdlib.myUserId();
    fingerprint = NewsSources.fingerprint(account);
    adapter = new SettingsAdapter(this) {
      @Override
      protected void setMessagePreview (ListItem item, int position, MessagePreviewView preview) {
        Entry entry = (Entry) item.getData();
        preview.setId(R.id.btn_tgxNewsPost);
        preview.setTag(item);
        preview.setOnClickListener(NewsController.this);
        preview.setMessage(entry.message, null, tdlib.chatTitle(entry.message.chatId) + " · " + Lang.getDate(entry.message.date, TimeUnit.SECONDS), 0);
      }
      @Override
      protected void setValuedSetting (ListItem item, SettingView view, boolean isUpdate) {
        if (item.getData() instanceof Entry) {
          NewsRssReader.Article article = ((Entry) item.getData()).article;
          String date = article.date == 0 ? "" : " · " + Lang.getDate(article.date, TimeUnit.SECONDS);
          view.setData(article.source + date + " · " + article.summary);
          view.setContentDescription(article.title + "\n" + article.source + date + "\n" + article.summary);
        }
      }
    };
    recyclerView.setAdapter(adapter);
    recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
      @Override
      public void onScrolled (RecyclerView view, int dx, int dy) {
        if (dy > 0 && errors.isEmpty() && ((LinearLayoutManager) view.getLayoutManager()).findLastVisibleItemPosition() >= adapter.getItemCount() - 4) { load(false); }
      }
    });
    load(true);
  }

  @Override
  public void onFocus () {
    super.onFocus();
    if (adapter != null && !NewsSources.fingerprint(account).equals(fingerprint)) { cancelRequests(); load(true); }
  }

  private boolean current (int requestGeneration) {
    return !isDestroyed() && account != 0 && account == tdlib.myUserId() && generation == requestGeneration;
  }

  private void add (Entry entry) { if (known.add(entry.key())) { entries.add(entry); } }

  private void complete (int requestGeneration) {
    if (!current(requestGeneration)) { return; }
    loading = --pending > 0;
    Collections.sort(entries, (left, right) -> {
      int comparison = Long.compare(right.date(), left.date());
      return comparison != 0 ? comparison : left.key().compareTo(right.key());
    });
    if (!loading && refreshing) { getRecyclerView().scrollToPosition(0); refreshing = false; }
    render();
  }

  private void load (boolean refresh) {
    if (refresh) { cancelRequests(); }
    if (loading || isDestroyed() || account == 0 || (!refresh && sourcesReady && !fetchRss && finishedAllSources())) { return; }
    fingerprint = NewsSources.fingerprint(account);
    if (refresh) {
      generation++;
      entries.clear(); known.clear(); channelOffsets.clear(); finishedChannels.clear(); channels.clear(); excludedChannels.clear();
      socialPages.clear(); socialErrors.clear(); finishedSocial.clear(); failedSocial.clear();
      channelCursor = 0;
      sourcesReady = !NewsSources.following(account);
      fetchRss = true;
      requests.clear();
      for (NewsSources.Source source : NewsSources.get(account)) {
        if (source.channel) {
          if (source.enabled) {
            channels.put(source.value, source);
          } else {
            excludedChannels.add(source.value);
          }
        }
      }
      refreshing = true;
    }
    final int requestGeneration = generation;
    errors.clear(); pending = 0;
    if (!sourcesReady) {
      pending = 2;
      loading = true;
      render();
      for (TdApi.ChatList list : new TdApi.ChatList[]{new TdApi.ChatListMain(), new TdApi.ChatListArchive()}) {
        tdlib.getAllChats(list, chat -> {
          if (chat.type instanceof TdApi.ChatTypeSupergroup && ((TdApi.ChatTypeSupergroup) chat.type).isChannel && TD.isMember(tdlib.chatStatus(chat.id))) {
            runOnUiThreadOptional(() -> {
              if (current(requestGeneration) && !sourcesReady && !excludedChannels.contains(Long.toString(chat.id)) && !channels.containsKey(Long.toString(chat.id))) {
                channels.put(Long.toString(chat.id), new NewsSources.Source(Long.toString(chat.id), chat.title, true, true));
              }
            });
          }
        }, finished -> {
          if (finished) {
            runOnUiThreadOptional(() -> {
              if (current(requestGeneration) && !sourcesReady && --pending == 0) {
                sourcesReady = true;
                loading = false;
                load(false);
              }
            });
          }
        }, false);
      }
      return;
    }
    ArrayList<Runnable> work = new ArrayList<>();
    ArrayList<NewsSources.Source> batch = new ArrayList<>();
    ArrayList<NewsSources.Source> channelList = new ArrayList<>(channels.values());
    for (int visited = 0; visited < channelList.size() && batch.size() < 20; visited++) {
      NewsSources.Source source = channelList.get(channelCursor++ % channelList.size());
      if (!finishedChannels.contains(source.value)) { batch.add(source); }
    }
    if (fetchRss) {
      for (NewsSources.Source source : NewsSources.get(account)) {
        if (source.enabled && NewsSources.RSS.equals(source.type)) { batch.add(source); }
      }
      fetchRss = false;
    }
    for (NewsSources.Source source : NewsSources.get(account)) {
      if (source.enabled && source.social() && !finishedSocial.contains(source.key()) && !failedSocial.contains(source.key())) { batch.add(source); }
    }
    for (NewsSources.Source source : batch) {
      if (source.channel) {
        long chatId;
        try { chatId = Long.parseLong(source.value); } catch (NumberFormatException ignored) { continue; }
        long from = channelOffsets.containsKey(source.value) ? channelOffsets.get(source.value) : 0;
        work.add(() -> tdlib.send(new TdApi.GetChatHistory(chatId, from > 0 ? from - 1 : 0, 0, 30, false), (result, error) -> runOnUiThreadOptional(() -> {
          if (!current(requestGeneration)) { return; }
          if (error != null) { errors.add(source.title); }
          else {
            long last = from;
            if (result.messages != null) {
              for (TdApi.Message message : result.messages) {
                if (message != null) {
                  if (message.isChannelPost) { add(new Entry(message, null)); }
                  last = message.id;
                }
              }
            }
            if (last == from || last == 0) { finishedChannels.add(source.value); }
            else { channelOffsets.put(source.value, last); }
          }
          complete(requestGeneration);
        })));
      } else if (source.social()) {
        final NewsSocialReader.Page previous = socialPages.get(source.key());
        final String token = NewsSocialCredentials.get(account, source.type);
        final String serviceUrl = NewsSocialCredentials.get(account, "service_url"), serviceToken = NewsSocialCredentials.get(account, "service_token");
        final String instagramId = NewsSources.INSTAGRAM.equals(source.type) ? NewsSocialCredentials.get(account, "instagram_id") : "";
        work.add(() -> requests.add(feeds.submit(() -> {
          NewsSocialReader.Page page = null;
          NewsSocialReader.Failure failure = null;
          try { page = !serviceUrl.isEmpty() || token.isEmpty() ? NewsOwnedSocialReader.fetch(source, serviceUrl, serviceToken, previous) : new NewsSocialReader().fetch(source, token, instagramId, previous); }
          catch (NewsSocialReader.FeedException e) { failure = e.reason; }
          final NewsSocialReader.Page result = page;
          final NewsSocialReader.Failure error = failure;
          runOnUiThreadOptional(() -> {
            if (!current(requestGeneration)) { return; }
            if (result == null) {
              failedSocial.add(source.key());
              socialErrors.put(source.key(), source.title + " · " + socialFailure(error));
            } else {
              for (NewsRssReader.Article article : result.articles) { add(new Entry(null, article)); }
              socialPages.put(source.key(), result);
              if (result.cursor.isEmpty() || previous != null && previous.cursor.equals(result.cursor)) { finishedSocial.add(source.key()); }
            }
            complete(requestGeneration);
          });
        })));
      } else {
        work.add(() -> requests.add(feeds.submit(() -> {
          java.util.List<NewsRssReader.Article> articles = null;
          try { articles = NewsRssReader.fetch(source.value); } catch (Exception ignored) { }
          final java.util.List<NewsRssReader.Article> result = articles;
          runOnUiThreadOptional(() -> {
            if (!current(requestGeneration)) { return; }
            if (result == null) { errors.add(source.title); }
            else { for (NewsRssReader.Article article : result) { add(new Entry(null, article)); } }
            complete(requestGeneration);
          });
        })));
      }
    }
    pending = work.size(); loading = pending > 0; render();
    for (Runnable request : work) { request.run(); }
  }

  private boolean finishedAllChannels () {
    for (NewsSources.Source source : channels.values()) {
      if (!finishedChannels.contains(source.value)) { return false; }
    }
    return true;
  }

  private boolean finishedAllSources () {
    if (!finishedAllChannels()) { return false; }
    for (NewsSources.Source source : NewsSources.get(account)) {
      if (source.enabled && source.social() && !finishedSocial.contains(source.key()) && !failedSocial.contains(source.key())) { return false; }
    }
    return true;
  }

  private String socialFailure (NewsSocialReader.Failure failure) {
    int text = failure == NewsSocialReader.Failure.SESSION ? R.string.TgxNewsSessionRequired : failure == NewsSocialReader.Failure.CURSOR ? R.string.TgxNewsCursorExpired : failure == NewsSocialReader.Failure.CONNECTION ? R.string.TgxNewsConnectRequired : failure == NewsSocialReader.Failure.AUTHORIZATION ? R.string.TgxNewsAccessExpired : failure == NewsSocialReader.Failure.ACCESS ? R.string.TgxNewsAccessDenied : failure == NewsSocialReader.Failure.NOT_FOUND ? R.string.TgxNewsAccountNotFound : failure == NewsSocialReader.Failure.RATE_LIMIT ? R.string.TgxNewsRateLimited : failure == NewsSocialReader.Failure.NETWORK ? R.string.TgxNewsNetworkError : R.string.TgxNewsInvalidResponse;
    return Lang.getString(text);
  }

  private void render () {
    ArrayList<ListItem> rows = new ArrayList<>();
    rows.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.TgxNewsHint));
    rows.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_tgxNewsSources, R.drawable.baseline_settings_24, R.string.TgxNewsSources));
    rows.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_tgxNewsRefresh, R.drawable.baseline_sync_24, R.string.TgxNewsRefresh));
    for (Entry entry : entries) {
      rows.add(entry.message != null ? new ListItem(ListItem.TYPE_MESSAGE_PREVIEW, R.id.btn_tgxNewsPost).setData(entry) : new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_tgxNewsArticle, R.drawable.baseline_public_24, entry.article.title).setData(entry));
    }
    if (loading) { rows.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.LoadingInformation)); }
    else if (!errors.isEmpty() || !socialErrors.isEmpty()) {
      ArrayList<String> failures = new ArrayList<>(errors);
      failures.addAll(socialErrors.values());
      rows.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, Lang.getString(R.string.TgxNewsSourceErrors, android.text.TextUtils.join(", ", failures))));
      rows.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_tgxNewsRetry, 0, R.string.RetryChatList));
      if (!failedSocial.isEmpty()) { rows.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_tgxNewsSocialAccess, R.drawable.baseline_settings_24, R.string.TgxNewsSocialAccess)); }
    } else if (entries.isEmpty()) { rows.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.TgxNewsEmpty)); }
    if (!loading && !finishedAllSources()) { rows.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_tgxNewsMore, 0, R.string.TgxNewsMore)); }
    adapter.setItems(rows, false);
  }

  @Override
  public void onClick (View view) {
    int id = view.getId();
    if (id == R.id.btn_tgxNewsSources) { navigateTo(new SettingsNewsSourcesController(context(), tdlib)); }
    else if (id == R.id.btn_tgxNewsSocialAccess) { navigateTo(new SettingsNewsSocialAccessController(context(), tdlib)); }
    else if (id == R.id.btn_tgxNewsRefresh || id == R.id.btn_tgxNewsRetry) { load(true); }
    else if (id == R.id.btn_tgxNewsMore) { load(false); }
    else if (view.getTag() instanceof ListItem && ((ListItem) view.getTag()).getData() instanceof Entry) {
      Entry entry = (Entry) ((ListItem) view.getTag()).getData();
      if (entry.article != null) { tdlib.ui().openUrl(this, entry.article.link, null); }
      else {
        TdApi.Chat chat = tdlib.chat(entry.message.chatId);
        if (chat != null) {
          MessagesController controller = new MessagesController(context(), tdlib);
          controller.setArguments(new MessagesController.Arguments(null, chat, null, null, new MessageId(entry.message.chatId, entry.message.id), MessagesManager.HIGHLIGHT_MODE_NORMAL, null));
          navigateTo(controller);
        }
      }
    }
  }

  private void cancelRequests () {
    generation++; loading = false;
    for (Future<?> request : requests) { request.cancel(true); }
    requests.clear();
  }
  @Override public void destroy () { cancelRequests(); super.destroy(); }
  @Override public void onScrollToTopRequested () { getRecyclerView().smoothScrollToPosition(0); }
}
