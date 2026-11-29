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
 */
package org.thunderdog.challegram.ui;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Toast;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.user.UserView;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.TGUser;
import org.thunderdog.challegram.navigation.HeaderView;
import org.thunderdog.challegram.navigation.Menu;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibCache;
import org.thunderdog.challegram.telegram.TdlibOptionListener;
import org.thunderdog.challegram.telegram.TdlibUi;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.v.CustomRecyclerView;

import java.util.ArrayList;

import tgx.td.ChatId;

public class SettingsCloseBirthdaysController extends RecyclerViewController<Void> implements View.OnClickListener, Menu, TdlibCache.UserDataChangeListener, TdlibCache.UserStatusChangeListener, TdlibOptionListener {
  private SettingsAdapter adapter;
  private TdApi.CloseBirthdayUser[] birthdayUsers;
  private final ArrayList<TGUser> users = new ArrayList<>();
  private boolean busy;

  public SettingsCloseBirthdaysController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  @Override
  public int getId () {
    return R.id.controller_closeBirthdays;
  }

  @Override
  public CharSequence getName () {
    return Lang.getString(R.string.TgxCloseBirthdays);
  }

  @Override
  protected int getMenuId () {
    return R.id.menu_contacts;
  }

  @Override
  public void fillMenuItems (int id, HeaderView header, LinearLayout menu) {
    if (id == R.id.menu_contacts) {
      header.addButton(menu, R.id.menu_btn_hideCloseBirthdays, R.drawable.baseline_schedule_24, getHeaderIconColorId(), this, Screen.dp(49f))
        .setContentDescriptionRes(R.string.TgxHideCloseBirthdays);
      updateHideButton(header);
    }
  }

  private void updateHideButton (HeaderView header) {
    if (header != null) {
      header.updateButton(R.id.menu_contacts, R.id.menu_btn_hideCloseBirthdays,
        birthdayUsers != null && birthdayUsers.length > 0 ? View.VISIBLE : View.GONE, 0);
    }
  }

  @Override
  public void onMenuItemPressed (int id, View view) {
    if (id == R.id.menu_btn_hideCloseBirthdays) {
      hideBirthdays();
    }
  }

  @Override
  protected void onCreateView (Context context, CustomRecyclerView recyclerView) {
    adapter = new SettingsAdapter(this) {
      @Override
      protected void setUser (ListItem item, int position, UserView userView, boolean isUpdate) {
        userView.setUser(users.get(position));
      }
    };
    recyclerView.setAdapter(adapter);
    tdlib.cache().addGlobalUsersListener(this);
    tdlib.listeners().addOptionsListener(this);
    setBirthdayUsers(tdlib.closeBirthdayUsers());
  }

  @Override
  public void destroy () {
    tdlib.listeners().removeOptionListener(this);
    tdlib.cache().removeGlobalUsersListener(this);
    super.destroy();
  }

  private void setBirthdayUsers (TdApi.CloseBirthdayUser[] updated) {
    birthdayUsers = updated != null ? updated.clone() : null;
    render();
  }

  private void render () {
    ArrayList<ListItem> items = new ArrayList<>();
    users.clear();
    if (birthdayUsers == null) {
      items.add(new ListItem(ListItem.TYPE_PROGRESS));
    } else if (birthdayUsers.length == 0) {
      items.add(new ListItem(ListItem.TYPE_EMPTY, 0, 0, R.string.TgxCloseBirthdaysEmpty));
    } else {
      for (TdApi.CloseBirthdayUser birthdayUser : birthdayUsers) {
        TdApi.User user = tdlib.cache().user(birthdayUser.userId);
        if (user != null) {
          TGUser parsedUser = new TGUser(tdlib, user);
          parsedUser.setCustomStatus(Lang.getBirthdate(birthdayUser.birthdate, true, false).toString());
          parsedUser.setBoundList(users);
          users.add(parsedUser);
        }
      }
      if (users.isEmpty()) {
        items.add(new ListItem(ListItem.TYPE_PROGRESS));
      } else {
        for (TGUser user : users) {
          items.add(new ListItem(ListItem.TYPE_USER, R.id.user, 0, 0).setLongId(user.getUserId()).setData(user));
        }
      }
    }
    adapter.setItems(items, false);
    updateHideButton(headerView);
  }

  private void hideBirthdays () {
    if (busy || birthdayUsers == null || birthdayUsers.length == 0) {
      return;
    }
    showConfirm(Lang.getString(R.string.TgxHideCloseBirthdaysConfirm), Lang.getString(R.string.TgxHideCloseBirthdays), () -> {
      if (busy) {
        return;
      }
      busy = true;
      tdlib.client().send(new TdApi.HideContactCloseBirthdays(), result -> runOnUiThreadOptional(() -> {
        busy = false;
        if (isDestroyed()) {
          return;
        }
        if (result.getConstructor() == TdApi.Ok.CONSTRUCTOR) {
          UI.showToast(Lang.getString(R.string.TgxCloseBirthdaysHidden), Toast.LENGTH_SHORT);
        } else {
          UI.showError(result);
        }
      }));
    });
  }

  @Override
  public void onContactCloseBirthdayUsersChanged (TdApi.CloseBirthdayUser[] updated) {
    runOnUiThreadOptional(() -> {
      if (!isDestroyed()) {
        setBirthdayUsers(updated);
      }
    });
  }

  @Override
  public void onUserUpdated (TdApi.User user) {
    runOnUiThreadOptional(() -> {
      if (isDestroyed() || birthdayUsers == null) {
        return;
      }
      for (TdApi.CloseBirthdayUser birthdayUser : birthdayUsers) {
        if (birthdayUser.userId == user.id) {
          render();
          return;
        }
      }
    });
  }

  @Override
  public void onUserStatusChanged (long userId, TdApi.UserStatus status, boolean uiOnly) {
    runOnUiThreadOptional(() -> {
      if (!isDestroyed() && indexOfUser(userId) != -1) {
        adapter.updateUserViewByLongId(ChatId.fromUserId(userId), true);
      }
    });
  }

  private int indexOfUser (long userId) {
    for (int i = 0; i < users.size(); i++) {
      if (users.get(i).getUserId() == userId) {
        return i;
      }
    }
    return -1;
  }

  @Override
  public void onClick (View view) {
    if (view.getId() == R.id.user) {
      TGUser user = ((UserView) view).getUser();
      if (user != null) {
        tdlib.ui().openPrivateChat(this, user.getUserId(), new TdlibUi.ChatOpenParameters().keepStack()
          .urlOpenParameters(new TdlibUi.UrlOpenParameters().tooltip(context.tooltipManager().builder(view))));
      }
    }
  }
}
