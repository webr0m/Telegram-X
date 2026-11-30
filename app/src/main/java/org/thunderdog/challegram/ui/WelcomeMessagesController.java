/*
 * This file is a part of Telegram X
 * Copyright © 2014 (tgx-android@pm.me)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
package org.thunderdog.challegram.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.text.InputFilter;
import android.text.InputType;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.chat.MediaPreview;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.ContentPreview;
import org.thunderdog.challegram.loader.ComplexReceiver;
import org.thunderdog.challegram.telegram.ChatListener;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.v.CustomRecyclerView;
import org.thunderdog.challegram.widget.SparseDrawableView;

import java.util.ArrayList;

import me.vkryl.android.text.CodePointCountFilter;

final class WelcomeMessagesController extends RecyclerViewController<Void> implements View.OnClickListener, ChatListener {
  private final long chatId;
  private final long account;
  private SettingsAdapter adapter;
  private TdApi.WelcomeMessage[] messages;
  private int selectedId = -1;
  private boolean loading, sending;

  WelcomeMessagesController (Context context, Tdlib tdlib, long chatId) {
    super(context, tdlib);
    this.chatId = chatId;
    this.account = tdlib.myUserId();
  }

  @Override
  public int getId () {
    return R.id.controller_tgxWelcomeMessages;
  }

  @Override
  public CharSequence getName () {
    return Lang.getString(R.string.TgxWelcomeMessages);
  }

  @Override
  protected void onCreateView (Context context, CustomRecyclerView recycler) {
    adapter = new SettingsAdapter(this) {
      @Override
      protected SettingHolder initCustom (ViewGroup parent) {
        return new SettingHolder(new Thumbnail(context));
      }

      @Override
      protected void setCustom (ListItem item, SettingHolder holder, int position) {
        ((Thumbnail) holder.itemView).bind((MediaPreview) item.getData());
      }

      @Override
      public void onViewRecycled (SettingHolder holder) {
        if (holder.itemView instanceof Thumbnail thumbnail) {
          thumbnail.bind(null);
        }
        super.onViewRecycled(holder);
      }
    };
    recycler.setAdapter(adapter);
    tdlib.listeners().subscribeForGlobalUpdates(this);
    messages = tdlib.welcomeMessages(chatId);
    load();
  }

  @Override
  public void destroy () {
    super.destroy();
    tdlib.listeners().unsubscribeFromGlobalUpdates(this);
  }

  private void load () {
    if (account != tdlib.myUserId()) {
      return;
    }
    if (messages != null) {
      loading = false;
      pruneSelection();
      render();
      return;
    }
    loading = true;
    render();
    tdlib.send(new TdApi.LoadChatWelcomeMessages(chatId), (ok, error) -> runOnUiThreadOptional(() -> {
      if (account != tdlib.myUserId()) {
        return;
      }
      loading = false;
      if (error != null) {
        UI.showError(error);
      } else {
        // TDLib emits updateChatWelcomeMessages carrying the loaded list before it resolves this request
        messages = tdlib.welcomeMessages(chatId);
      }
      pruneSelection();
      render();
    }));
  }

  private void pruneSelection () {
    if (selectedId == -1) {
      return;
    }
    if (messages == null) {
      selectedId = -1;
      return;
    }
    for (TdApi.WelcomeMessage message : messages) {
      if (message != null && message.id == selectedId) {
        return;
      }
    }
    selectedId = -1;
  }

  private void render () {
    if (adapter == null) {
      return;
    }
    ArrayList<ListItem> rows = new ArrayList<>();
    rows.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.TgxWelcomeMessagesHint));
    if (loading) {
      rows.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.LoadingInformation));
      adapter.setItems(rows, false);
      return;
    }
    if (messages == null) {
      rows.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.TgxWelcomeMessagesLoadFailed));
      rows.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_tgxWelcomeReload, 0, R.string.RetryChatList));
      adapter.setItems(rows, false);
      return;
    }
    boolean manageable = manageable();
    if (messages.length == 0) {
      rows.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.TgxWelcomeMessagesEmpty));
    } else {
      for (TdApi.WelcomeMessage message : messages) {
        if (message == null) {
          continue;
        }
        TdApi.Message preview = previewMessage(message);
        ContentPreview summary = ContentPreview.getChatListPreview(tdlib, chatId, preview, false);
        CharSequence title = summary != null ? summary.toString() : Lang.getString(R.string.TgxWelcomeMessageUntitled);
        rows.add(manageable ?
          new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_tgxWelcomeSelect, 0, title,
            R.id.btn_tgxWelcomeSelect, message.id == selectedId).setLongId(message.id) :
          new ListItem(ListItem.TYPE_INFO_MULTILINE, 0, 0, title));
        MediaPreview media = mediaPreview(preview);
        if (media != null) {
          rows.add(new ListItem(ListItem.TYPE_CUSTOM_SINGLE).setData(media));
        }
      }
    }
    if (manageable) {
      if (sending) {
        rows.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.LoadingInformation));
      } else {
        if (editableMessage() != null) {
          rows.add(new ListItem(ListItem.TYPE_BUTTON, R.id.btn_tgxWelcomeEdit, 0, R.string.TgxWelcomeMessageEdit));
        }
        if (selectedId != -1) {
          rows.add(new ListItem(ListItem.TYPE_BUTTON, R.id.btn_tgxWelcomeDelete, 0, R.string.TgxWelcomeMessageDelete));
        }
        if (messages.length > 0) {
          rows.add(new ListItem(ListItem.TYPE_BUTTON, R.id.btn_tgxWelcomeDeleteAll, 0, R.string.TgxWelcomeMessageDeleteAll));
        }
        int max = tdlib.welcomeMessageCountMax();
        if (messages.length >= max) {
          rows.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0,
            Lang.getString(R.string.TgxWelcomeMessageLimit, Lang.formatNumber(max))));
        } else {
          rows.add(new ListItem(ListItem.TYPE_BUTTON, R.id.btn_tgxWelcomeAdd, 0, R.string.TgxWelcomeMessageAdd));
        }
      }
    }
    adapter.setItems(rows, false);
  }

  private TdApi.Message previewMessage (TdApi.WelcomeMessage message) {
    TdApi.Message preview = new TdApi.Message();
    preview.chatId = chatId;
    preview.isOutgoing = true;
    preview.senderId = new TdApi.MessageSenderUser(account);
    preview.content = message.content;
    return preview;
  }

  private MediaPreview mediaPreview (TdApi.Message message) {
    return switch (message.content.getConstructor()) {
      case TdApi.MessagePhoto.CONSTRUCTOR, TdApi.MessageVideo.CONSTRUCTOR, TdApi.MessageAnimation.CONSTRUCTOR,
           TdApi.MessageSticker.CONSTRUCTOR, TdApi.MessageDocument.CONSTRUCTOR, TdApi.MessageAudio.CONSTRUCTOR,
           TdApi.MessageVideoNote.CONSTRUCTOR, TdApi.MessageText.CONSTRUCTOR ->
        MediaPreview.valueOf(tdlib, message, null, Screen.dp(68), Screen.dp(5));
      default -> null;
    };
  }

  private boolean manageable () {
    return account == tdlib.myUserId() && tdlib.canSendWelcomeMessages(chatId);
  }

  private boolean current () {
    return isFocused() && !isDestroyed() && account == tdlib.myUserId();
  }

  private TdApi.WelcomeMessage selectedMessage () {
    if (messages == null || selectedId == -1) {
      return null;
    }
    for (TdApi.WelcomeMessage message : messages) {
      if (message != null && message.id == selectedId) {
        return message;
      }
    }
    return null;
  }

  private TdApi.WelcomeMessage editableMessage () {
    TdApi.WelcomeMessage message = selectedMessage();
    if (message == null) {
      return null;
    }
    // The input of this screen is plain text, so formatted or media messages stay untouched
    return message.content instanceof TdApi.MessageText text && text.text.entities.length == 0 ? message : null;
  }

  @Override
  public void onClick (View view) {
    if (!current()) {
      return;
    }
    int id = view.getId();
    if (id == R.id.btn_tgxWelcomeReload) {
      load();
      return;
    }
    if (sending || !manageable()) {
      return;
    }
    if (id == R.id.btn_tgxWelcomeSelect && view.getTag() instanceof ListItem item) {
      int welcomeId = (int) item.getLongId();
      selectedId = selectedId == welcomeId ? -1 : welcomeId;
      render();
    } else if (id == R.id.btn_tgxWelcomeEdit) {
      TdApi.WelcomeMessage message = editableMessage();
      if (message != null) {
        openTextEditor(message);
      }
    } else if (id == R.id.btn_tgxWelcomeAdd) {
      openTextEditor(null);
    } else if (id == R.id.btn_tgxWelcomeDelete) {
      TdApi.WelcomeMessage message = selectedMessage();
      if (message != null) {
        showConfirm(Lang.getString(R.string.TgxWelcomeMessageDeleteConfirm),
          Lang.getString(R.string.Delete), () -> mutate(new TdApi.DeleteChatWelcomeMessage(chatId, message.id)));
      }
    } else if (id == R.id.btn_tgxWelcomeDeleteAll && messages != null && messages.length > 0) {
      showConfirm(Lang.getString(R.string.TgxWelcomeMessageDeleteAllConfirm),
        Lang.getString(R.string.Delete), this::deleteAllMessages);
    }
  }

  private void openTextEditor (TdApi.WelcomeMessage existing) {
    int max = tdlib.welcomeMessageCountMax();
    if (existing == null && messages != null && messages.length >= max) {
      UI.showToast(Lang.getString(R.string.TgxWelcomeMessageLimit, Lang.formatNumber(max)), Toast.LENGTH_SHORT);
      return;
    }
    String value = existing != null ? ((TdApi.MessageText) existing.content).text.text : null;
    var input = openInputAlert(Lang.getString(R.string.TgxWelcomeMessages), Lang.getString(R.string.TgxWelcomeMessageDraft),
      R.string.Done, R.string.Cancel, value, (view, text) -> {
        if (text == null || text.trim().isEmpty()) {
          UI.showToast(R.string.TgxWelcomeMessageEmpty, Toast.LENGTH_SHORT);
          return false;
        }
        TdApi.InputMessageText content = new TdApi.InputMessageText(
          new TdApi.FormattedText(text, new TdApi.TextEntity[0]), null, false);
        if (existing == null) {
          mutate(new TdApi.AddChatWelcomeMessage(chatId, content));
        } else {
          mutate(new TdApi.EditChatWelcomeMessage(chatId, existing.id, content));
        }
        return true;
      }, true);
    input.getEditText().setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
    input.getEditText().setFilters(new InputFilter[] {
      new CodePointCountFilter(tdlib.maxMessageTextLength())
    });
    input.getEditText().setMaxLines(8);
  }

  private void deleteAllMessages () {
    mutate(new TdApi.DeleteAllChatWelcomeMessages(chatId));
  }

  private void mutate (TdApi.Function<TdApi.Ok> request) {
    if (!current() || sending || !manageable()) {
      return;
    }
    sending = true;
    render();
    tdlib.send(request, (ok, error) -> runOnUiThreadOptional(() -> {
      sending = false;
      if (!current()) {
        return;
      }
      if (error != null) {
        UI.showError(error);
      }
      render();
    }));
  }

  @Override
  public void onChatWelcomeMessagesChanged (long chatId, TdApi.WelcomeMessage[] messages) {
    if (this.chatId != chatId) {
      return;
    }
    runOnUiThreadOptional(() -> {
      if (account != tdlib.myUserId()) {
        return;
      }
      this.messages = tdlib.welcomeMessages(chatId);
      loading = false;
      pruneSelection();
      render();
    });
  }

  private static final class Thumbnail extends SparseDrawableView {
    private final ComplexReceiver receiver = new ComplexReceiver(this);
    private MediaPreview media;

    Thumbnail (Context context) {
      super(context);
    }

    void bind (MediaPreview media) {
      this.media = media;
      if (media != null) {
        media.requestFiles(receiver, false);
      } else {
        receiver.clear();
      }
      invalidate();
    }

    @Override
    protected void onAttachedToWindow () {
      super.onAttachedToWindow();
      receiver.attach();
    }

    @Override
    protected void onDetachedFromWindow () {
      receiver.detach();
      super.onDetachedFromWindow();
    }

    @Override
    protected void onMeasure (int widthSpec, int heightSpec) {
      setMeasuredDimension(View.MeasureSpec.getSize(widthSpec), Screen.dp(78));
    }

    @Override
    protected void onDraw (Canvas canvas) {
      if (media != null) {
        float x = Lang.rtl() ? getWidth() - Screen.dp(56) - media.getWidth() : Screen.dp(56);
        media.draw(this, canvas, receiver, x, Screen.dp(3), 1f);
      }
    }
  }
}
