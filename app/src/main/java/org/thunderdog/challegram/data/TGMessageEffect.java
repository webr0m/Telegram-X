package org.thunderdog.challegram.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;

public class TGMessageEffect {
  private final long id;
  private final @NonNull String emoji;
  private final boolean isPremium;

  public TGMessageEffect (long id, @Nullable String emoji, boolean isPremium) {
    this.id = id;
    this.emoji = emoji != null ? emoji : "";
    this.isPremium = isPremium;
  }

  public static @Nullable TGMessageEffect from (@Nullable TdApi.MessageEffect effect) {
    if (effect == null) {
      return null;
    }
    return new TGMessageEffect(effect.id, effect.emoji, effect.isPremium);
  }

  public long id () {
    return id;
  }

  public @NonNull String emoji () {
    return emoji;
  }

  public boolean isPremium () {
    return isPremium;
  }
}
