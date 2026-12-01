package org.thunderdog.challegram.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;

public class TGMessageEffect {
  private final long id;
  private final @NonNull String emoji;
  private final boolean isPremium;
  private final @Nullable TdApi.Sticker animation;

  public TGMessageEffect (long id, @Nullable String emoji, boolean isPremium, @Nullable TdApi.Sticker animation) {
    this.id = id;
    this.emoji = emoji != null ? emoji : "";
    this.isPremium = isPremium;
    this.animation = animation;
  }

  public static @Nullable TGMessageEffect from (@Nullable TdApi.MessageEffect effect) {
    if (effect == null) {
      return null;
    }
    return new TGMessageEffect(effect.id, effect.emoji, effect.isPremium, effectAnimation(effect.type));
  }

  /// A premium-sticker effect keeps its animation at sticker.full_type.premium_animation, which is a different
  /// GifFile source than the one an overlay plays from a sticker, so only emoji-reaction effects are playable.
  private static @Nullable TdApi.Sticker effectAnimation (@Nullable TdApi.MessageEffectType type) {
    if (type instanceof TdApi.MessageEffectTypeEmojiReaction) {
      return ((TdApi.MessageEffectTypeEmojiReaction) type).effectAnimation;
    }
    return null;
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

  public @Nullable TdApi.Sticker animationSticker () {
    return animation;
  }
}
