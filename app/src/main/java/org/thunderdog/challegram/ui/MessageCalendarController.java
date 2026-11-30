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
 * File created on 29/11/2026
 */
package org.thunderdog.challegram.ui;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibUi;
import org.thunderdog.challegram.theme.ColorState;
import org.thunderdog.challegram.v.CustomRecyclerView;

import java.util.ArrayList;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.TimeUnit;

public class MessageCalendarController extends RecyclerViewController<Void> implements View.OnClickListener {
  private static final int MAX_PAGES_PER_LOAD = 20;
  private static final int PAGE_SIZE = 100;
  private static final long REQUEST_TIMEOUT_MS = TimeUnit.SECONDS.toMillis(15);

  private final long chatId;
  private final long accountId;
  private final TreeMap<Long, DayInfo> days = new TreeMap<>();

  private SettingsAdapter adapter;
  private MessageCalendarView calendarView;
  private Tdlib.CancellableResultHandler<TdApi.Messages> calendarHandler;
  private TdApi.Error loadError;
  private int requestGeneration;
  private int pagesLoaded;
  private long nextFromMessageId;
  private long oldestDayKey = Long.MAX_VALUE;
  private long visibleMonthKey;
  private long selectedDayKey;
  private long utcTimeOffset;
  private long targetMonthKey;
  private boolean loading;
  private boolean loaded;
  private boolean exhausted;
  private boolean userChangedMonth;

  public MessageCalendarController (Context context, Tdlib tdlib, long chatId) {
    super(context, tdlib);
    this.chatId = chatId;
    this.accountId = tdlib.myUserId();
    this.utcTimeOffset = tdlib.options().utcTimeOffset;
    this.visibleMonthKey = currentMonthKey();
  }

  @Override
  public int getId () {
    return R.id.controller_messageCalendar;
  }

  @Override
  public CharSequence getName () {
    return Lang.getString(R.string.MessageCalendar);
  }

  @Override
  protected void onCreateView (Context context, CustomRecyclerView recyclerView) {
    calendarView = new MessageCalendarView(context, new MessageCalendarView.Listener() {
      @Override
      public void onPreviousMonth () {
        changeMonth(-1);
      }

      @Override
      public void onNextMonth () {
        changeMonth(1);
      }

      @Override
      public void onDaySelected (long dayKey) {
        openDay(dayKey);
      }
    });
    adapter = new SettingsAdapter(this) {
      @Override
      protected SettingHolder initCustom (ViewGroup parent) {
        return new SettingHolder(calendarView);
      }

      @Override
      protected void setCustom (ListItem item, SettingHolder holder, int position) {
      }
    };
    recyclerView.setAdapter(adapter);
    loaded = false;
    render();
    beginLoad(visibleMonthKey);
  }

  @Override
  public void onFocus () {
    super.onFocus();
    if (calendarView == null) {
      return;
    }
    long updatedOffset = tdlib.options().utcTimeOffset;
    if (updatedOffset != utcTimeOffset) {
      utcTimeOffset = updatedOffset;
      days.clear();
      nextFromMessageId = 0;
      oldestDayKey = Long.MAX_VALUE;
      exhausted = false;
      loaded = false;
      loadError = null;
      selectedDayKey = 0;
      visibleMonthKey = currentMonthKey();
      userChangedMonth = false;
      cancelRequest();
      beginLoad(visibleMonthKey);
    } else {
      render();
    }
  }

  @Override
  public void onThemeColorsChanged (boolean areTemp, ColorState state) {
    super.onThemeColorsChanged(areTemp, state);
    if (calendarView != null) {
      calendarView.refreshTheme();
    }
  }

  @Override
  public void handleLanguagePackEvent (int event, int arg1) {
    super.handleLanguagePackEvent(event, arg1);
    if (calendarView != null) {
      calendarView.refreshDirection();
    }
  }

  @Override
  public void destroy () {
    cancelRequest();
    super.destroy();
  }

  @Override
  public void onClick (View view) {
    ListItem item = view.getTag() instanceof ListItem ? (ListItem) view.getTag() : null;
    if (item != null && item.getId() == R.id.btn_reloadMessageCalendar) {
      beginLoad(visibleMonthKey);
    }
  }

  private long currentMonthKey () {
    return MessageCalendarView.monthKey(MessageCalendarView.todayKey(System.currentTimeMillis(), utcTimeOffset));
  }

  private void changeMonth (int delta) {
    long updatedMonth = MessageCalendarView.addMonth(visibleMonthKey, delta);
    long currentMonth = currentMonthKey();
    if (updatedMonth > currentMonth) {
      return;
    }
    userChangedMonth = true;
    selectedDayKey = 0;
    visibleMonthKey = updatedMonth;
    cancelRequest();
    loadError = null;
    render();
    if (!loaded || MessageCalendarView.needsOlder(oldestDayKey, visibleMonthKey, true, exhausted)) {
      beginLoad(visibleMonthKey);
    }
  }

  private void openDay (long dayKey) {
    DayInfo info = days.get(dayKey);
    long today = MessageCalendarView.todayKey(System.currentTimeMillis(), utcTimeOffset);
    if (info == null || info.message == null || dayKey > today || isDestroyed()) {
      return;
    }
    selectedDayKey = dayKey;
    render();
    tdlib.ui().openChat(this, chatId, new TdlibUi.ChatOpenParameters()
      .keepStack()
      .highlightMessage(info.message)
      .ensureHighlightAvailable());
  }

  private void beginLoad (long monthKey) {
    if (loading || exhausted || isDestroyed() || tdlib.myUserId() != accountId) {
      render();
      return;
    }
    if (loaded && !MessageCalendarView.needsOlder(oldestDayKey, monthKey, true, exhausted)) {
      render();
      return;
    }
    targetMonthKey = monthKey;
    pagesLoaded = 0;
    loadError = null;
    requestNextPage();
  }

  private void requestNextPage () {
    if (loading || exhausted || isDestroyed() || pagesLoaded >= MAX_PAGES_PER_LOAD) {
      render();
      return;
    }
    loading = true;
    pagesLoaded++;
    final int generation = ++requestGeneration;
    final long fromMessageId = nextFromMessageId;
    final TdApi.GetChatHistory request = new TdApi.GetChatHistory(
      chatId, fromMessageId, 0, PAGE_SIZE, false
    );
    final Tdlib.CancellableResultHandler<TdApi.Messages> handler = new Tdlib.CancellableResultHandler<>() {
      @Override
      public void act (TdApi.Messages result, TdApi.Error error) {
        runOnUiThreadOptional(() -> acceptResult(generation, this, fromMessageId, result, error));
      }
    };
    calendarHandler = handler;
    render();
    tdlib.send(request, handler);
    tdlib.ui().postDelayed(() -> runOnUiThreadOptional(() -> {
      if (acceptsResult(generation, handler)) {
        handler.cancel();
        calendarHandler = null;
        loading = false;
        loadError = new TdApi.Error(408, "Message calendar request timed out");
        render();
      }
    }), REQUEST_TIMEOUT_MS);
  }

  private void acceptResult (int generation, Tdlib.CancellableResultHandler<TdApi.Messages> handler,
                             long fromMessageId, TdApi.Messages result, TdApi.Error error) {
    if (!acceptsResult(generation, handler)) {
      return;
    }
    calendarHandler = null;
    loading = false;
    if (error != null) {
      loadError = error;
      render();
      return;
    }
    if (result == null || result.messages == null) {
      loadError = new TdApi.Error(500, "Invalid message history response");
      render();
      return;
    }
    loadError = null;
    if (result.messages.length == 0) {
      exhausted = true;
      loaded = true;
      render();
      return;
    }

    long pageNewest = 0;
    long pageOldest = Long.MAX_VALUE;
    long pageOldestMessageId = Long.MAX_VALUE;
    int validMessages = 0;
    for (TdApi.Message message : result.messages) {
      boolean countMessage = message != null && (fromMessageId == 0 || message.id < fromMessageId);
      long dayKey = mergeDay(days, message, chatId, utcTimeOffset, countMessage);
      if (dayKey != 0) {
        validMessages++;
        pageNewest = Math.max(pageNewest, dayKey);
        pageOldest = Math.min(pageOldest, dayKey);
        pageOldestMessageId = Math.min(pageOldestMessageId, message.id);
      }
    }
    if (validMessages == 0) {
      loadError = new TdApi.Error(500, "Invalid message history page");
      render();
      return;
    }

    if (!userChangedMonth && !loaded) {
      visibleMonthKey = MessageCalendarView.monthKey(pageNewest);
    }
    loaded = true;
    oldestDayKey = Math.min(oldestDayKey, pageOldest);
    nextFromMessageId = pageOldestMessageId;
    if (nextFromMessageId == 0 || (fromMessageId != 0 && nextFromMessageId >= fromMessageId)) {
      exhausted = true;
    }
    targetMonthKey = visibleMonthKey;
    if (MessageCalendarView.needsOlder(oldestDayKey, targetMonthKey, true, exhausted)) {
      requestNextPage();
    } else {
      render();
    }
  }

  private boolean acceptsResult (int generation, Tdlib.CancellableResultHandler<TdApi.Messages> handler) {
    return !isDestroyed() && loading && generation == requestGeneration && handler == calendarHandler &&
      tdlib.myUserId() == accountId;
  }

  private void cancelRequest () {
    requestGeneration++;
    if (calendarHandler != null) {
      calendarHandler.cancel();
      calendarHandler = null;
    }
    loading = false;
  }

  private void render () {
    if (adapter == null || calendarView == null) {
      return;
    }
    long today = MessageCalendarView.todayKey(System.currentTimeMillis(), utcTimeOffset);
    long currentMonth = MessageCalendarView.monthKey(today);
    TreeMap<Long, Long> counts = new TreeMap<>();
    long visibleCount = 0;
    Map<Long, DayInfo> visibleDays = days.subMap(
      MessageCalendarView.monthStartKey(visibleMonthKey), true,
      MessageCalendarView.monthEndKey(visibleMonthKey), true
    );
    for (DayInfo info : visibleDays.values()) {
      counts.put(MessageCalendarView.dayKey(info.message.date, utcTimeOffset), info.count);
      visibleCount += info.count;
    }
    calendarView.setData(visibleMonthKey, today, selectedDayKey, counts, visibleMonthKey < currentMonth);

    ArrayList<ListItem> items = new ArrayList<>();
    items.add(new ListItem(ListItem.TYPE_CUSTOM_SINGLE));
    if (loading) {
      items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.LoadingMessages));
    } else if (loadError != null) {
      items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_reloadMessageCalendar, 0,
        loaded && !days.isEmpty() ? R.string.MessageCalendarLoadEarlierError : R.string.MessageCalendarLoadError));
    } else if (MessageCalendarView.needsOlder(
      oldestDayKey, visibleMonthKey, true, exhausted)) {
      items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_reloadMessageCalendar, 0, R.string.MessageCalendarLoadEarlier));
    } else if (visibleCount == 0) {
      items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.MessageCalendarEmpty));
    } else {
      items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.MessageCalendarHint));
    }
    adapter.setItems(items, false);
  }

  static long mergeDay (TreeMap<Long, DayInfo> days, TdApi.Message message,
                        long chatId, long utcTimeOffset, boolean countMessage) {
    if (message == null || message.chatId != chatId || message.id == 0 || message.date <= 0) {
      return 0;
    }
    long dayKey = MessageCalendarView.dayKey(message.date, utcTimeOffset);
    if (!countMessage) {
      return dayKey;
    }
    DayInfo existing = days.get(dayKey);
    if (existing == null) {
      days.put(dayKey, new DayInfo(1, message));
    } else {
      existing.count++;
      if (message.id < existing.message.id) {
        existing.message = message;
      }
    }
    return dayKey;
  }

  static final class DayInfo {
    long count;
    TdApi.Message message;

    DayInfo (long count, TdApi.Message message) {
      this.count = count;
      this.message = message;
    }
  }
}
