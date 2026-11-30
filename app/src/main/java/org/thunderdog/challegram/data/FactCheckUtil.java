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
package org.thunderdog.challegram.data;

import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public final class FactCheckUtil {
  private static final Set<String> ISO_COUNTRIES = new HashSet<>(Arrays.asList(Locale.getISOCountries()));

  private FactCheckUtil () { }

  public static boolean isDisplayable (@Nullable TdApi.FactCheck factCheck) {
    return factCheck != null && isDisplayable(factCheck.text);
  }

  public static boolean isDisplayable (@Nullable TdApi.FormattedText text) {
    return text != null && text.text != null && !text.text.trim().isEmpty();
  }

  /// TDLib describes `country_code` as a two-letter ISO 3166-1 alpha-2 code of the
  /// country the fact check is shown for. Anything else is dropped instead of guessed.
  @Nullable
  public static String normalizeCountryCode (@Nullable String countryCode) {
    if (countryCode == null) {
      return null;
    }
    String value = countryCode.trim().toUpperCase(Locale.ROOT);
    if (value.length() != 2) {
      return null;
    }
    for (int i = 0; i < 2; i++) {
      char c = value.charAt(i);
      if (c < 'A' || c > 'Z') {
        return null;
      }
    }
    return value;
  }

  @Nullable
  public static Locale regionLocale (@Nullable String countryCode) {
    String value = normalizeCountryCode(countryCode);
    if (value == null) {
      return null;
    }
    try {
      return new Locale.Builder().setRegion(value).build();
    } catch (IllegalArgumentException e) {
      return null;
    }
  }

  /// @return the code only when the platform can actually name it for the user
  @Nullable
  public static String assignedCountryCode (@Nullable String countryCode) {
    String value = normalizeCountryCode(countryCode);
    return value != null && ISO_COUNTRIES.contains(value) ? value : null;
  }

  /// @return a localized country name, or null when the locale has no name for the region
  @Nullable
  public static String countryDisplayName (@Nullable String countryCode, @Nullable Locale displayLocale) {
    String value = assignedCountryCode(countryCode);
    if (value == null) {
      return null;
    }
    Locale region = regionLocale(value);
    if (region == null) {
      return null;
    }
    Locale target = displayLocale != null ? displayLocale : Locale.getDefault();
    String name = region.getDisplayCountry(target);
    if (name == null) {
      return null;
    }
    name = name.trim();
    if (name.isEmpty() || name.equalsIgnoreCase(value)) {
      return null;
    }
    return name;
  }

  public static String buildTitle (String baseTitle, @Nullable String countryName) {
    String value = countryName == null ? "" : countryName.trim();
    if (value.isEmpty()) {
      return baseTitle;
    }
    return baseTitle + " · " + value;
  }

  public static String contentDescription (String title, @Nullable String text) {
    String value = text == null ? "" : text.trim();
    return title + ": " + value;
  }

  public static boolean equalsTo (@Nullable TdApi.FactCheck a, @Nullable TdApi.FactCheck b) {
    if (a == b) {
      return true;
    }
    if (a == null || b == null) {
      return false;
    }
    return textEqualsTo(a.text, b.text) &&
      // Only a code the user can see a name for may trigger a rebuild
      stringEqualsTo(assignedCountryCode(a.countryCode), assignedCountryCode(b.countryCode));
  }

  private static boolean textEqualsTo (@Nullable TdApi.FormattedText a, @Nullable TdApi.FormattedText b) {
    if (a == b) {
      return true;
    }
    if (a == null || b == null) {
      return false;
    }
    if (!stringEqualsTo(a.text, b.text)) {
      return false;
    }
    return (a.entities == null ? 0 : a.entities.length) == (b.entities == null ? 0 : b.entities.length);
  }

  private static boolean stringEqualsTo (@Nullable String a, @Nullable String b) {
    return a == null ? b == null : a.equals(b);
  }
}
