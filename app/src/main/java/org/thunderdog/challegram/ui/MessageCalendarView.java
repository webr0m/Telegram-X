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
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Views;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;
import java.util.TreeMap;

public class MessageCalendarView extends LinearLayout {
  public interface Listener {
    void onPreviousMonth ();
    void onNextMonth ();
    void onDaySelected (long dayKey);
  }

  private static final int ROWS = 6;
  private static final int COLUMNS = 7;

  private final Listener listener;
  private final ImageView previousButton;
  private final ImageView nextButton;
  private final TextView titleView;
  private final LinearLayout weekdaysView;
  private final LinearLayout gridView;
  private final ArrayList<DayView> dayViews = new ArrayList<>();

  private long monthKey;
  private long todayKey;
  private long selectedDayKey;
  private TreeMap<Long, Long> counts = new TreeMap<>();

  public MessageCalendarView (Context context, Listener listener) {
    super(context);
    this.listener = listener;
    setOrientation(LinearLayout.VERTICAL);

    LinearLayout header = new LinearLayout(context);
    header.setGravity(Gravity.CENTER_VERTICAL);
    header.setPadding(Screen.dp(8f), Screen.dp(4f), Screen.dp(8f), Screen.dp(4f));
    addView(header, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(56f)));

    previousButton = Views.newImageButton(context, R.drawable.baseline_keyboard_arrow_left_24, ColorId.icon, null);
    previousButton.setId(R.id.btn_messageCalendarPreviousMonth);
    previousButton.setContentDescription(Lang.getString(R.string.MessageCalendarPreviousMonth));
    previousButton.setOnClickListener(v -> listener.onPreviousMonth());
    header.addView(previousButton, new LinearLayout.LayoutParams(Screen.dp(48f), Screen.dp(48f)));

    titleView = new TextView(context);
    titleView.setGravity(Gravity.CENTER);
    titleView.setSingleLine(true);
    titleView.setTextSize(20f);
    titleView.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
    header.addView(titleView, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));

    nextButton = Views.newImageButton(context, R.drawable.baseline_keyboard_arrow_left_24, ColorId.icon, null);
    nextButton.setId(R.id.btn_messageCalendarNextMonth);
    nextButton.setRotation(180f);
    nextButton.setContentDescription(Lang.getString(R.string.MessageCalendarNextMonth));
    nextButton.setOnClickListener(v -> listener.onNextMonth());
    header.addView(nextButton, new LinearLayout.LayoutParams(Screen.dp(48f), Screen.dp(48f)));

    weekdaysView = new LinearLayout(context);
    weekdaysView.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
    addView(weekdaysView, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(32f)));

    gridView = new LinearLayout(context);
    gridView.setOrientation(LinearLayout.VERTICAL);
    addView(gridView, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

    refreshDirection();
    refreshTheme();
  }

  public void setData (long monthKey, long todayKey, long selectedDayKey, TreeMap<Long, Long> counts, boolean nextEnabled) {
    this.monthKey = monthKey;
    this.todayKey = todayKey;
    this.selectedDayKey = selectedDayKey;
    this.counts = new TreeMap<>(counts);
    nextButton.setEnabled(nextEnabled);
    nextButton.setAlpha(nextEnabled ? 1f : .4f);
    rebuild();
  }

  public void refreshDirection () {
    boolean rtl = Lang.rtl();
    previousButton.setRotation(rtl ? 180f : 0f);
    nextButton.setRotation(rtl ? 0f : 180f);
    if (monthKey != 0) {
      rebuild();
    } else {
      rebuildWeekdays();
    }
  }

  public void refreshTheme () {
    titleView.setTextColor(Theme.getColor(ColorId.text));
    titleView.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoMedium());
    previousButton.setColorFilter(Theme.iconColor());
    nextButton.setColorFilter(Theme.iconColor());
    for (int i = 0; i < weekdaysView.getChildCount(); i++) {
      ((TextView) weekdaysView.getChildAt(i)).setTextColor(Theme.textDecentColor());
    }
    for (DayView dayView : dayViews) {
      dayView.refreshTheme();
    }
    invalidate();
  }

  private void rebuild () {
    Calendar calendar = calendarForMonth(monthKey);
    SimpleDateFormat format = new SimpleDateFormat("LLLL yyyy", Lang.dateFormatLocale());
    format.setTimeZone(TimeZone.getTimeZone("UTC"));
    titleView.setText(format.format(calendar.getTime()));
    rebuildWeekdays();
    rebuildGrid();
  }

  private void rebuildWeekdays () {
    weekdaysView.removeAllViews();
    Calendar calendar = Calendar.getInstance(Lang.dateFormatLocale());
    int firstDay = calendar.getFirstDayOfWeek();
    for (int i = 0; i < COLUMNS; i++) {
      int dayOfWeek = (firstDay + i - 1) % COLUMNS + 1;
      calendar.set(Calendar.DAY_OF_WEEK, dayOfWeek);
      TextView view = new TextView(getContext());
      view.setGravity(Gravity.CENTER);
      view.setTextSize(12f);
      view.setText(Lang.weekShort(calendar));
      view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
      weekdaysView.addView(view, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
    }
    for (int i = 0; i < weekdaysView.getChildCount(); i++) {
      ((TextView) weekdaysView.getChildAt(i)).setTextColor(Theme.textDecentColor());
    }
  }

  private void rebuildGrid () {
    gridView.removeAllViews();
    dayViews.clear();
    if (monthKey == 0) {
      return;
    }
    Calendar calendar = Calendar.getInstance(Lang.dateFormatLocale());
    int firstDayOfWeek = calendar.getFirstDayOfWeek();
    calendar = calendarForMonth(monthKey);
    int offset = firstDayOffset(calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), firstDayOfWeek);
    int daysInMonth = daysInMonth(calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH));
    long monthStart = monthStartKey(monthKey);

    for (int row = 0; row < ROWS; row++) {
      LinearLayout rowView = new LinearLayout(getContext());
      rowView.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
      for (int column = 0; column < COLUMNS; column++) {
        int position = row * COLUMNS + column;
        int day = position - offset + 1;
        if (day < 1 || day > daysInMonth) {
          View blank = new View(getContext());
          blank.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
          rowView.addView(blank, new LinearLayout.LayoutParams(0, Screen.dp(48f), 1f));
        } else {
          long dayKey = monthStart + day - 1;
          DayView dayView = new DayView(getContext(), dayKey, day, counts.containsKey(dayKey), counts.getOrDefault(dayKey, 0L));
          dayViews.add(dayView);
          rowView.addView(dayView, new LinearLayout.LayoutParams(0, Screen.dp(48f), 1f));
        }
      }
      gridView.addView(rowView, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(48f)));
    }
  }

  private static Calendar calendarForMonth (long monthKey) {
    Calendar calendar = utcCalendar();
    int year = (int) (monthKey / 100L);
    int month = (int) (monthKey % 100L) - 1;
    calendar.set(year, month, 1);
    return calendar;
  }

  static Calendar utcCalendar () {
    Calendar calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.US);
    calendar.clear();
    calendar.setLenient(false);
    return calendar;
  }

  static long dayKey (long unixSeconds, long utcTimeOffset) {
    Calendar calendar = utcCalendar();
    calendar.setTimeInMillis((unixSeconds + utcTimeOffset) * 1000L);
    return ((long) calendar.get(Calendar.YEAR) * 10000L) +
      ((long) (calendar.get(Calendar.MONTH) + 1) * 100L) + calendar.get(Calendar.DAY_OF_MONTH);
  }

  static long todayKey (long nowMillis, long utcTimeOffset) {
    return dayKey(nowMillis / 1000L, utcTimeOffset);
  }

  static long monthKey (long dayKey) {
    return dayKey / 100L;
  }

  static long monthStartKey (long monthKey) {
    return monthKey * 100L + 1L;
  }

  static long monthEndKey (long monthKey) {
    Calendar calendar = calendarForMonth(monthKey);
    return monthKey * 100L + calendar.getActualMaximum(Calendar.DAY_OF_MONTH);
  }

  static long addMonth (long monthKey, int delta) {
    Calendar calendar = calendarForMonth(monthKey);
    calendar.add(Calendar.MONTH, delta);
    return ((long) calendar.get(Calendar.YEAR) * 100L) + (calendar.get(Calendar.MONTH) + 1);
  }

  static boolean needsOlder (long oldestDayKey, long monthKey, boolean loaded, boolean exhausted) {
    return loaded && !exhausted && oldestDayKey >= monthStartKey(monthKey);
  }

  static int firstDayOffset (int year, int month, int firstDayOfWeek) {
    Calendar calendar = utcCalendar();
    calendar.set(year, month, 1);
    return (calendar.get(Calendar.DAY_OF_WEEK) - firstDayOfWeek + COLUMNS) % COLUMNS;
  }

  static int daysInMonth (int year, int month) {
    Calendar calendar = utcCalendar();
    calendar.set(year, month, 1);
    return calendar.getActualMaximum(Calendar.DAY_OF_MONTH);
  }

  private final class DayView extends View {
    private final long dayKey;
    private final int day;
    private final boolean hasMessage;
    private final long messageCount;
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Rect textBounds = new Rect();

    DayView (Context context, long dayKey, int day, boolean hasMessage, long messageCount) {
      super(context);
      this.dayKey = dayKey;
      this.day = day;
      this.hasMessage = hasMessage;
      this.messageCount = messageCount;
      setFocusable(true);
      setClickable(hasMessage && dayKey <= todayKey);
      setEnabled(dayKey <= todayKey);
      setSelected(dayKey == selectedDayKey);
      setContentDescription(buildDescription());
      if (isClickable()) {
        setOnClickListener(v -> listener.onDaySelected(dayKey));
      }
      strokePaint.setStyle(Paint.Style.STROKE);
      strokePaint.setStrokeWidth(Screen.dp(1.5f));
      textPaint.setTextAlign(Paint.Align.CENTER);
      textPaint.setTextSize(Screen.dp(15f));
      textPaint.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoRegular());
      refreshTheme();
    }

    private String buildDescription () {
      Calendar calendar = utcCalendar();
      calendar.set((int) (dayKey / 10000L), (int) (dayKey % 10000L / 100L) - 1, (int) (dayKey % 100L));
      SimpleDateFormat format = new SimpleDateFormat("d MMMM yyyy", Lang.dateFormatLocale());
      format.setTimeZone(TimeZone.getTimeZone("UTC"));
      StringBuilder description = new StringBuilder(format.format(calendar.getTime()));
      if (dayKey == todayKey) {
        description.append(". ").append(Lang.getString(R.string.Today));
      }
      if (dayKey <= todayKey) {
        description.append(". ").append(hasMessage
          ? Lang.plural(R.string.MessageCalendarMessages, messageCount)
          : Lang.getString(R.string.MessageCalendarNoMessages));
      }
      if (isSelected()) {
        description.append(". ").append(Lang.getString(R.string.MessageCalendarSelected));
      }
      return description.toString();
    }

    void refreshTheme () {
      fillPaint.setColor(Theme.textAccentColor());
      strokePaint.setColor(Theme.textAccentColor());
      textPaint.setColor(isSelected() ? Theme.profileSelectionTextColor()
        : isEnabled() ? Theme.getColor(ColorId.text) : Theme.textDecentColor());
      invalidate();
    }

    @Override
    protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
      super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(Screen.dp(48f), MeasureSpec.EXACTLY));
    }

    @Override
    protected void onDraw (Canvas canvas) {
      float centerX = getWidth() / 2f;
      float centerY = getHeight() / 2f;
      float radius = Math.min(getWidth(), getHeight()) * .42f;
      if (isSelected()) {
        canvas.drawCircle(centerX, centerY, radius, fillPaint);
      } else if (dayKey == todayKey) {
        canvas.drawCircle(centerX, centerY, radius, strokePaint);
      }
      String text = Lang.formatNumber(day);
      textPaint.getTextBounds(text, 0, text.length(), textBounds);
      float baseline = centerY - (textBounds.top + textBounds.bottom) / 2f;
      canvas.drawText(text, centerX, baseline, textPaint);
      if (hasMessage && !isSelected()) {
        canvas.drawCircle(centerX, centerY + Screen.dp(13f), Screen.dp(2f), fillPaint);
      }
    }

    @Override
    public void onInitializeAccessibilityNodeInfo (AccessibilityNodeInfo info) {
      super.onInitializeAccessibilityNodeInfo(info);
      if (isClickable()) {
        info.setClassName(android.widget.Button.class.getName());
      }
    }
  }
}
