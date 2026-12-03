package org.thunderdog.challegram.ui;

import android.content.Context;
import android.text.InputType;
import android.view.View;
import android.widget.Toast;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.base.SettingView;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.unsorted.NewsSources;
import org.thunderdog.challegram.v.CustomRecyclerView;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

import me.vkryl.annotation.MadeByLLM;

@MadeByLLM(value = "gpt-6", id = "configurable-news-sources")
public class SettingsNewsSourcesController extends RecyclerViewController<Void> implements View.OnClickListener {
  private SettingsAdapter adapter;
  private long account;

  public SettingsNewsSourcesController (Context context, Tdlib tdlib) { super(context, tdlib); }
  @Override public int getId () { return R.id.controller_tgxNewsSources; }
  @Override public CharSequence getName () { return Lang.getString(R.string.TgxNewsSources); }

  @Override
  protected void onCreateView (Context context, CustomRecyclerView recyclerView) {
    account = tdlib.myUserId();
    adapter = new SettingsAdapter(this) {
      @Override
      protected void setValuedSetting (ListItem item, SettingView view, boolean isUpdate) {
        if (item.getId() == R.id.btn_tgxNewsFollowing) {
          view.getToggler().setRadioEnabled(NewsSources.following(account), isUpdate);
        } else if (item.getData() instanceof NewsSources.Source) {
          NewsSources.Source source = (NewsSources.Source) item.getData();
          String label = source.social() ? NewsSources.platform(source.type) + " · @" + source.value : NewsSources.isTelegram(source.type) ? NewsSources.platform(source.type) : source.value;
          view.setData(Lang.getString(source.enabled ? R.string.TgxNewsSourceEnabled : R.string.TgxNewsSourceDisabled) + " · " + label);
        }
      }
    };
    recyclerView.setAdapter(adapter);
    render();
  }

  private void render () {
    ArrayList<ListItem> rows = new ArrayList<>();
    rows.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.TgxNewsSourcesHint));
    rows.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
    rows.add(new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgxNewsFollowing, 0, R.string.TgxNewsFollowing));
    rows.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    for (NewsSources.Source source : NewsSources.get(account)) {
      int icon = source.channel ? R.drawable.baseline_bullhorn_24 : NewsSources.isTelegram(source.type) ? R.drawable.baseline_forum_24 : R.drawable.baseline_public_24;
      rows.add(new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_tgxNewsSource, icon, source.title).setData(source));
    }
    if (NewsSources.get(account).size() < NewsSources.MAX_SOURCES) {
      rows.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_tgxNewsAddChannel, R.drawable.baseline_add_24, R.string.TgxNewsAddChannel));
      rows.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_tgxNewsAddGroup, R.drawable.baseline_add_24, R.string.TgxNewsAddGroup));
      rows.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_tgxNewsAddTopic, R.drawable.baseline_add_24, R.string.TgxNewsAddTopic));
      rows.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_tgxNewsAddRss, R.drawable.baseline_add_24, R.string.TgxNewsAddRss));
      rows.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_tgxNewsAddSocial, R.drawable.baseline_add_24, R.string.TgxNewsAddSocial));
    }
    rows.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_tgxNewsSocialAccess, R.drawable.baseline_settings_24, R.string.TgxNewsSocialAccess));
    adapter.setItems(rows, false);
  }

  @Override
  public void onClick (View view) {
    int id = view.getId();
    if (id == R.id.btn_tgxNewsFollowing) {
      NewsSources.setFollowing(account, !NewsSources.following(account));
      render();
    } else if (id == R.id.btn_tgxNewsSocialAccess) {
      navigateTo(new SettingsNewsSocialAccessController(context(), tdlib));
    } else if (id == R.id.btn_tgxNewsAddSocial) {
      showOptions(Lang.getString(R.string.TgxNewsAddSocial), new int[]{1, 2, 3}, new String[]{"X", "Facebook", "Instagram"}, null, null, (v, action) -> {
        addSocial(action == 1 ? NewsSources.X : action == 2 ? NewsSources.FACEBOOK : NewsSources.INSTAGRAM, null);
        return true;
      });
    } else if (id == R.id.btn_tgxNewsAddGroup) {
      addGroup(null);
    } else if (id == R.id.btn_tgxNewsAddTopic) {
      addTopic(null);
    } else if (id == R.id.btn_tgxNewsAddChannel || id == R.id.btn_tgxNewsAddRss) {
      add(id == R.id.btn_tgxNewsAddChannel, null);
    } else if (id == R.id.btn_tgxNewsSource && view.getTag() instanceof ListItem) {
      NewsSources.Source source = (NewsSources.Source) ((ListItem) view.getTag()).getData();
      showOptions(source.title, new int[]{1, 2, 3, 4}, new String[]{Lang.getString(source.enabled ? R.string.TgxNewsDisableSource : R.string.TgxNewsEnableSource), Lang.getString(R.string.TgxNewsRenameSource), Lang.getString(R.string.TgxNewsEditSource), Lang.getString(R.string.Delete)}, null, null, (v, action) -> {
        if (action == 1) {
          change(source, new NewsSources.Source(source.value, source.title, source.type, !source.enabled));
        } else if (action == 2) {
          openInputAlert(Lang.getString(R.string.TgxNewsRenameSource), Lang.getString(R.string.TgxNewsRenameSource), R.string.Done, R.string.Cancel, source.title, (input, value) -> {
            String title = value.trim();
            if (title.isEmpty() || title.length() > 100) { return false; }
            change(source, new NewsSources.Source(source.value, title, source.type, source.enabled));
            return true;
          }, true);
        } else if (action == 3) {
          if (source.social()) { addSocial(source.type, source); }
          else if (NewsSources.TELEGRAM_TOPIC.equals(source.type)) { addTopic(source); }
          else if (NewsSources.TELEGRAM_GROUP.equals(source.type)) { addGroup(source); }
          else { add(source.channel, source); }
        } else if (action == 4) {
          change(source, null);
        }
        return true;
      });
    }
  }

  private void change (NewsSources.Source previous, NewsSources.Source replacement) {
    if (isDestroyed() || account != tdlib.myUserId()) { return; }
    List<NewsSources.Source> sources = NewsSources.get(account);
    for (int i = 0; i < sources.size(); i++) {
      if (sources.get(i).key().equals(previous.key())) {
        if (replacement == null) { sources.remove(i); }
        else { sources.set(i, replacement); }
        NewsSources.save(account, sources);
        render();
        return;
      }
    }
  }

  private void save (NewsSources.Source previous, NewsSources.Source source) {
    if (isDestroyed() || account != tdlib.myUserId()) { return; }
    if (previous == null) {
      if (!NewsSources.add(account, source)) { UI.showToast(R.string.TgxNewsDuplicateSource, Toast.LENGTH_SHORT); }
    } else {
      for (NewsSources.Source existing : NewsSources.get(account)) {
        if (!existing.key().equals(previous.key()) && existing.key().equals(source.key())) {
          UI.showToast(R.string.TgxNewsDuplicateSource, Toast.LENGTH_SHORT);
          return;
        }
      }
      change(previous, source);
    }
    render();
  }

  private void addSocial (String type, NewsSources.Source previous) {
    String platform = NewsSources.platform(type);
    var input = openInputAlert(platform, Lang.getString(R.string.TgxNewsSocialUsername), R.string.Done, R.string.Cancel, previous == null ? "" : previous.value, (view, text) -> {
      if (isDestroyed() || account != tdlib.myUserId()) { return false; }
      String user = NewsSources.username(type, text);
      if (user == null) { UI.showToast(R.string.TgxNewsInvalidUsername, Toast.LENGTH_SHORT); return false; }
      save(previous, new NewsSources.Source(user, previous == null ? platform + " · @" + user : previous.title, type, previous == null || previous.enabled));
      return true;
    }, true);
    if (input != null) { input.getEditText().setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS); }
  }

  private void addGroup (NewsSources.Source previous) {
    var input = openInputAlert(Lang.getString(R.string.TgxNewsAddGroup), Lang.getString(R.string.TgxNewsGroupUsername), R.string.Done, R.string.Cancel, previous == null ? "" : previous.value, (view, text) -> {
      if (isDestroyed() || account != tdlib.myUserId()) { return false; }
      String value = text.trim();
      if (value.startsWith("https://t.me/") || value.startsWith("http://t.me/")) {
        try { value = URI.create(value).getPath().substring(1); }
        catch (Exception e) { UI.showToast(R.string.TgxNewsInvalidGroup, Toast.LENGTH_SHORT); return false; }
      }
      if (value.startsWith("@")) { value = value.substring(1); }
      if (!value.matches("[A-Za-z0-9_]{3,64}")) { UI.showToast(R.string.TgxNewsInvalidGroup, Toast.LENGTH_SHORT); return false; }
      tdlib.send(new TdApi.SearchPublicChat(value), (chat, error) -> runOnUiThreadOptional(() -> {
        if (isDestroyed() || account != tdlib.myUserId()) { return; }
        if (error != null || !(chat.type instanceof TdApi.ChatTypeSupergroup) || ((TdApi.ChatTypeSupergroup) chat.type).isChannel) {
          UI.showToast(R.string.TgxNewsInvalidGroup, Toast.LENGTH_LONG);
          return;
        }
        save(previous, new NewsSources.Source(Long.toString(chat.id), previous != null ? previous.title : chat.title, NewsSources.TELEGRAM_GROUP, previous == null || previous.enabled, 0));
      }));
      return true;
    }, true);
    if (input != null) { input.getEditText().setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS); }
  }

  private void addTopic (NewsSources.Source previous) {
    String hint = previous == null ? "" : "https://t.me/c/" + previous.value + "/1";
    var input = openInputAlert(Lang.getString(R.string.TgxNewsAddTopic), Lang.getString(R.string.TgxNewsTopicLink), R.string.Done, R.string.Cancel, hint, (view, text) -> {
      if (isDestroyed() || account != tdlib.myUserId()) { return false; }
      String link = text.trim();
      if (!link.matches("(?i)^(https?://)?t\\.me/.+")) { UI.showToast(R.string.TgxNewsInvalidTopic, Toast.LENGTH_SHORT); return false; }
      if (!link.contains("://")) { link = "https://" + link; }
      tdlib.send(new TdApi.GetMessageLinkInfo(link), (info, error) -> runOnUiThreadOptional(() -> {
        if (isDestroyed() || account != tdlib.myUserId()) { return; }
        if (error != null || info == null || info.chatId == 0 || !(info.topicId instanceof TdApi.MessageTopicForum)) {
          UI.showToast(R.string.TgxNewsInvalidTopic, Toast.LENGTH_LONG);
          return;
        }
        int topicId = ((TdApi.MessageTopicForum) info.topicId).forumTopicId;
        long chatId = info.chatId;
        tdlib.send(new TdApi.GetForumTopic(chatId, topicId), (topic, topicError) -> runOnUiThreadOptional(() -> {
          if (isDestroyed() || account != tdlib.myUserId()) { return; }
          String title = previous != null ? previous.title : topicError == null && topic != null && topic.info != null && topic.info.name != null && !topic.info.name.isEmpty() ? topic.info.name : Lang.getString(R.string.TgxNewsAddTopic) + " #" + topicId;
          save(previous, new NewsSources.Source(Long.toString(chatId), title, NewsSources.TELEGRAM_TOPIC, previous == null || previous.enabled, topicId));
        }));
      }));
      return true;
    }, true);
    if (input != null) { input.getEditText().setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI); }
  }

  private void add (boolean channel, NewsSources.Source previous) {
    int title = channel ? R.string.TgxNewsAddChannel : R.string.TgxNewsAddRss;
    var input = openInputAlert(Lang.getString(title), channel ? "@channel / https://t.me/channel" : "https://example.org/feed.xml", R.string.Done, R.string.Cancel, previous != null && !channel ? previous.value : "", (view, text) -> {
      if (isDestroyed() || account != tdlib.myUserId()) { return false; }
      String value = text.trim();
      if (!channel) {
        String url = NewsSources.feedUrl(value);
        if (url == null) { UI.showToast(R.string.TgxNewsInvalidSource, Toast.LENGTH_SHORT); return false; }
        save(previous, new NewsSources.Source(url, previous != null ? previous.title : URI.create(url).getHost(), false, previous == null || previous.enabled));
      } else {
        if (value.startsWith("https://t.me/") || value.startsWith("http://t.me/")) {
          try { value = URI.create(value).getPath().substring(1); }
          catch (Exception e) { UI.showToast(R.string.TgxNewsInvalidSource, Toast.LENGTH_SHORT); return false; }
        }
        if (value.startsWith("@")) { value = value.substring(1); }
        if (!value.matches("[A-Za-z0-9_]{3,64}")) { UI.showToast(R.string.TgxNewsInvalidSource, Toast.LENGTH_SHORT); return false; }
        tdlib.send(new TdApi.SearchPublicChat(value), (chat, error) -> runOnUiThreadOptional(() -> {
          if (isDestroyed() || account != tdlib.myUserId()) { return; }
          if (error != null || !(chat.type instanceof TdApi.ChatTypeSupergroup) || !((TdApi.ChatTypeSupergroup) chat.type).isChannel) {
            UI.showToast(R.string.TgxNewsInvalidSource, Toast.LENGTH_LONG);
          } else {
            save(previous, new NewsSources.Source(Long.toString(chat.id), previous != null ? previous.title : chat.title, true, previous == null || previous.enabled));
          }
        }));
      }
      return true;
    }, true);
    if (input != null) { input.getEditText().setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI); }
  }
}
