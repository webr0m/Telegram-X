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
import android.widget.ImageView;
import android.widget.RelativeLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.RelativeSessionLayout;
import org.thunderdog.challegram.component.user.RemoveHelper;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.v.CustomRecyclerView;
import org.thunderdog.challegram.widget.AvatarView;
import org.thunderdog.challegram.widget.ProgressComponentView;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import me.vkryl.core.StringUtils;

public class SettingsPasskeysController extends RecyclerViewController<Void> implements View.OnClickListener {
  public SettingsPasskeysController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  @Override
  public int getId () {
    return R.id.controller_tgxPasskeys;
  }

  @Override
  public CharSequence getName () {
    return Lang.getString(R.string.TgxPasskeys);
  }

  private long account;
  private SettingsAdapter adapter;
  private TdApi.Passkey[] passkeys;
  private boolean loading;
  private String removingId;

  @Override
  protected void onCreateView (Context context, CustomRecyclerView recyclerView) {
    account = tdlib.myUserId();
    adapter = new SettingsAdapter(this) {
      @Override
      protected void setSession (ListItem item, int position, RelativeLayout parent, boolean isUpdate, TextView timeView, TextView titleView, TextView subtextView, TextView locationView, ProgressComponentView progressView, @Nullable AvatarView avatarView, ImageView iconView, @Nullable TextView secretStateView, @Nullable TextView callsStateView) {
        TdApi.Passkey passkey = (TdApi.Passkey) item.getData();
        boolean removing = passkey != null && isRemoving(passkey);
        parent.setTag(passkey);
        parent.setEnabled(!removing);
        timeView.setText("");
        titleView.setText(passkey == null || StringUtils.isEmpty(passkey.name) ? Lang.getString(R.string.TgxPasskeyUntitled) : passkey.name);
        subtextView.setText(passkey == null ? null : Lang.getString(R.string.TgxPasskeyAddedOn, Lang.getDate(passkey.additionDate, TimeUnit.SECONDS)));
        locationView.setText(passkey == null || passkey.lastUsageDate == 0 ? Lang.getString(R.string.TgxPasskeyNeverUsed) : Lang.getString(R.string.TgxPasskeyLastUsed, Lang.getDate(passkey.lastUsageDate, TimeUnit.SECONDS)));
        iconView.setImageResource(R.drawable.baseline_vpn_key_24);
        if (secretStateView != null) {
          secretStateView.setVisibility(View.GONE);
        }
        if (callsStateView != null) {
          callsStateView.setVisibility(View.GONE);
        }
        if (isUpdate) {
          progressView.animateFactor(removing ? 1f : 0f);
        } else {
          progressView.forceFactor(removing ? 1f : 0f);
        }
        if (parent instanceof RelativeSessionLayout) {
          ((RelativeSessionLayout) parent).setAccessibilityRemoveAction(passkey != null && canRemovePasskey() ? () -> confirmRemoval(passkey) : null);
        }
      }
    };
    recyclerView.setAdapter(adapter);
    RemoveHelper.attach(recyclerView, new RemoveHelper.Callback() {
      @Override
      public boolean canRemove (RecyclerView recyclerView, RecyclerView.ViewHolder viewHolder, int position) {
        if (position < 0 || position >= adapter.getItems().size()) {
          return false;
        }
        ListItem item = adapter.getItems().get(position);
        return item.getId() == R.id.btn_tgxPasskey && item.getData() instanceof TdApi.Passkey && canRemovePasskey();
      }

      @Override
      public void onRemove (RecyclerView.ViewHolder viewHolder) {
        if (viewHolder.itemView.getTag() instanceof TdApi.Passkey passkey) {
          confirmRemoval(passkey);
        }
      }
    });
    load();
  }

  private void load () {
    if (!current()) {
      return;
    }
    if (passkeys != null) {
      render();
      return;
    }
    loading = true;
    render();
    tdlib.send(new TdApi.GetLoginPasskeys(), (result, error) -> runOnUiThreadOptional(() -> {
      loading = false;
      if (!current()) {
        return;
      }
      if (error != null) {
        UI.showError(error);
        passkeys = null;
      } else {
        passkeys = result.passkeys != null ? result.passkeys : new TdApi.Passkey[0];
      }
      render();
    }));
  }

  private boolean current () {
    return !isDestroyed() && account == tdlib.myUserId();
  }

  private boolean isRemoving (TdApi.Passkey passkey) {
    return passkey != null && removingId != null && removingId.equals(passkey.id);
  }

  private boolean canRemovePasskey () {
    return current() && removingId == null;
  }

  private void render () {
    if (adapter == null) {
      return;
    }
    ArrayList<ListItem> items = new ArrayList<>();
    items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.TgxPasskeysHint));
    if (loading) {
      items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.LoadingInformation));
    } else if (passkeys == null) {
      items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.TgxPasskeysLoadFailed));
      items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_tgxPasskeysReload, 0, R.string.RetryChatList));
    } else if (passkeys.length == 0) {
      items.add(new ListItem(ListItem.TYPE_EMPTY, 0, 0, R.string.TgxPasskeysEmpty));
    } else {
      items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
      for (int i = 0; i < passkeys.length; i++) {
        TdApi.Passkey passkey = passkeys[i];
        if (passkey == null) {
          continue;
        }
        if (items.get(items.size() - 1).getViewType() != ListItem.TYPE_SHADOW_TOP) {
          items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
        }
        items.add(new ListItem(ListItem.TYPE_SESSION, R.id.btn_tgxPasskey, 0, 0).setData(passkey));
      }
      items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
      items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.TgxPasskeysSwipeHint));
    }
    adapter.setItems(items, false);
  }

  private void confirmRemoval (TdApi.Passkey passkey) {
    if (!canRemovePasskey()) {
      return;
    }
    showConfirm(Lang.getString(R.string.TgxPasskeyDeleteConfirm), Lang.getString(R.string.Delete), R.drawable.baseline_delete_forever_24, OptionColor.RED, () -> removePasskey(passkey));
  }

  private void removePasskey (TdApi.Passkey passkey) {
    if (!canRemovePasskey() || StringUtils.isEmpty(passkey.id)) {
      return;
    }
    removingId = passkey.id;
    updatePasskeyRow(passkey);
    tdlib.send(new TdApi.RemoveLoginPasskey(passkey.id), (ok, error) -> runOnUiThreadOptional(() -> {
      removingId = null;
      if (!current()) {
        return;
      }
      if (error != null) {
        UI.showError(error);
        updatePasskeyRow(passkey);
        return;
      }
      int index = indexOfPasskey(passkey.id);
      if (index != -1) {
        TdApi.Passkey[] remaining = new TdApi.Passkey[passkeys.length - 1];
        System.arraycopy(passkeys, 0, remaining, 0, index);
        System.arraycopy(passkeys, index + 1, remaining, index, passkeys.length - index - 1);
        passkeys = remaining;
      }
      render();
    }));
  }

  private int indexOfPasskey (String id) {
    if (passkeys != null) {
      for (int i = 0; i < passkeys.length; i++) {
        if (passkeys[i] != null && id.equals(passkeys[i].id)) {
          return i;
        }
      }
    }
    return -1;
  }

  private void updatePasskeyRow (TdApi.Passkey passkey) {
    if (adapter == null) {
      return;
    }
    List<ListItem> items = adapter.getItems();
    for (int i = 0; i < items.size(); i++) {
      ListItem item = items.get(i);
      if (item.getId() == R.id.btn_tgxPasskey && item.getData() == passkey) {
        adapter.updateSessionByPosition(i);
        break;
      }
    }
  }

  @Override
  public void onClick (View view) {
    int id = view.getId();
    if (id == R.id.btn_tgxPasskeysReload) {
      if (current() && !loading) {
        passkeys = null;
        load();
      }
    } else if (id == R.id.btn_tgxPasskey && view.getTag() instanceof TdApi.Passkey passkey) {
      confirmRemoval(passkey);
    }
  }
}
