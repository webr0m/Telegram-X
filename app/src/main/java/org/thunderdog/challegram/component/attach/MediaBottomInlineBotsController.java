/*
 * This file is a part of Telegram X
 * Copyright © 2014 (tgx-android@pm.me)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 *
 * File created on 19/10/2016
 */
package org.thunderdog.challegram.component.attach;

import android.content.Context;
import android.view.View;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.user.SimpleUsersAdapter;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.data.TGUser;
import org.thunderdog.challegram.util.CancellableResultHandler;

import java.util.ArrayList;
import java.util.List;

public class MediaBottomInlineBotsController extends MediaBottomBaseController<Void> implements SimpleUsersAdapter.Callback {
  public MediaBottomInlineBotsController (MediaLayout context) {
    super(context, R.string.InlineBot);
  }

  @Override
  public int getId () {
    return R.id.controller_media_inlineBots;
  }

  @Override
  protected View onCreateView (Context context) {
    buildContentView(true);
    setLayoutManager(new LinearLayoutManager(context(), RecyclerView.VERTICAL, false));
    setAdapter(adapter = new SimpleUsersAdapter(this, this, SimpleUsersAdapter.OPTION_CLICKABLE, this));
    topChatsHandler = new CancellableResultHandler() {
      @Override
      public void processResult (TdApi.Object object) {
        handleTopChatsResult(object);
      }
    };
    tdlib.client().send(new TdApi.GetTopChats(new TdApi.TopChatCategoryInlineBots(), 50), topChatsHandler);
    return contentView;
  }

  private SimpleUsersAdapter adapter;
  private CancellableResultHandler topChatsHandler, defaultBotHandler;
  private final ArrayList<TGUser> defaultBots = new ArrayList<>();
  private int defaultBotSearchIndex;
  private volatile boolean destroyed;

  @Override
  public void destroy () {
    destroyed = true;
    if (topChatsHandler != null) {
      topChatsHandler.cancel();
      topChatsHandler = null;
    }
    if (defaultBotHandler != null) {
      defaultBotHandler.cancel();
      defaultBotHandler = null;
    }
    super.destroy();
  }

  protected void displayBots (final List<TGUser> users) {
    if (destroyed) {
      return;
    }
    if (users.isEmpty()) {
      showError(R.string.NothingFound, 0, null, true);
    } else {
      hideProgress(() -> {
        if (!destroyed) {
          adapter.setUsers(users);
          expandStartHeight(adapter);
        }
      });
    }
  }

  /*@Override
  protected int getInitialContentHeight () {
    return asdfScreen.dp(64);
  }*/

  @Override
  public void onUserPicked (TGUser user) {
    mediaLayout.chooseInlineBot(user);
  }

  @Override
  public void onUserSelected (int selectedCount, TGUser user, boolean isSelected) { }

  private static final String[] DEFAULT_BOTS = { "bing", "wiki", "gif", "nephobot", "vid" };

  private void loadNextBot () {
    if (destroyed) {
      return;
    }
    if (defaultBotSearchIndex == DEFAULT_BOTS.length) {
      final ArrayList<TGUser> bots = new ArrayList<>(defaultBots);
      runOnUiThread(() -> displayBots(bots));
      return;
    }

    final String username = DEFAULT_BOTS[defaultBotSearchIndex++];
    defaultBotHandler = new CancellableResultHandler() {
      @Override
      public void processResult (TdApi.Object object) {
        if (destroyed || isCancelled()) {
          return;
        }
        switch (object.getConstructor()) {
          case TdApi.Chat.CONSTRUCTOR: {
            TdApi.User user = tdlib.chatUser((TdApi.Chat) object);
            if (user != null) {
              defaultBots.add(TGUser.createWithUsername(tdlib, user));
            }
            break;
          }
          case TdApi.Error.CONSTRUCTOR: {
            Log.w("Cannot load inline bot %s: %s", username, TD.toErrorString(object));
            break;
          }
        }
        loadNextBot();
      }
    };
    tdlib.client().send(new TdApi.SearchPublicChat(username), defaultBotHandler);
  }

  private void handleTopChatsResult (TdApi.Object object) {
    if (destroyed) {
      return;
    }
    switch (object.getConstructor()) {
      case TdApi.Error.CONSTRUCTOR: {
        Log.w("Cannot load top inline bots: %s", TD.toErrorString(object));
        loadNextBot();
        break;
      }
      case TdApi.Chat.CONSTRUCTOR:
      case TdApi.Chats.CONSTRUCTOR: {
        long[] chatIds = object.getConstructor() == TdApi.Chats.CONSTRUCTOR
          ? ((TdApi.Chats) object).chatIds
          : new long[] {TD.getChatId(object)};
        if (chatIds.length == 0) {
          loadNextBot();
          return;
        }

        final List<TGUser> users = new ArrayList<>(chatIds.length);
        final List<TdApi.Chat> chats = tdlib.chats(chatIds);
        for (TdApi.Chat chat : chats) {
          TdApi.User user = tdlib.chatUser(chat);
          if (user != null) {
            users.add(TGUser.createWithUsername(tdlib, user));
          }
        }

        if (users.isEmpty()) {
          tdlib.client().send(new TdApi.GetRecentInlineBots(), topChatsHandler);
        } else {
          runOnUiThread(() -> displayBots(users));
        }
        break;
      }
      case TdApi.Users.CONSTRUCTOR: {
        long[] userIds = ((TdApi.Users) object).userIds;
        if (userIds.length == 0) {
          loadNextBot();
          return;
        }
        final ArrayList<TdApi.User> users = tdlib.cache().users(userIds);
        final ArrayList<TGUser> parsedUsers = new ArrayList<>(userIds.length);
        for (TdApi.User user : users) {
          parsedUsers.add(TGUser.createWithUsername(tdlib, user));
        }
        if (parsedUsers.isEmpty()) {
          loadNextBot();
        } else {
          runOnUiThread(() -> displayBots(parsedUsers));
        }
        break;
      }
      default: {
        loadNextBot();
        break;
      }
    }
  }
}
