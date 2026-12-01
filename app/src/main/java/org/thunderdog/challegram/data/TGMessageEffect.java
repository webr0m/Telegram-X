package org.thunderdog.challegram.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;

public class TGMessageEffect {
  private final long id;
  private final @NonNull String emoji;
  private final boolean isPremium;
  private final @Nullable TdApi.Sticker animation;
  private final @Nullable TdApi.Sticker premiumSticker;

  public TGMessageEffect (long id, @Nullable String emoji, boolean isPremium, @Nullable TdApi.Sticker animation, @Nullable TdApi.Sticker premiumSticker) {
    this.id = id;
    this.emoji = emoji != null ? emoji : "";
    this.isPremium = isPremium;
    this.animation = animation;
    this.premiumSticker = premiumSticker;
  }

  public static @Nullable TGMessageEffect from (@Nullable TdApi.MessageEffect effect) {
    if (effect == null) {
      return null;
    }
    return new TGMessageEffect(effect.id, effect.emoji, effect.isPremium, effectAnimation(effect.type), premiumSticker(effect.type));
  }

  /// An emoji-reaction effect is the only one whose type carries the animation itself, and TDLib fills that field
  /// only with TGS stickers.
  private static @Nullable TdApi.Sticker effectAnimation (@Nullable TdApi.MessageEffectType type) {
    if (type instanceof TdApi.MessageEffectTypeEmojiReaction) {
      return ((TdApi.MessageEffectTypeEmojiReaction) type).effectAnimation;
    }
    return null;
  }

  /// A premium-sticker effect carries no animation of its own: TDLib points at the premium sticker and puts its
  /// animation at sticker.fullType.premiumAnimation, in the very same getMessageEffect answer.
  /// StickersManager::get_sticker_object builds that full type, and the file keeps the format of its sticker.
  private static @Nullable TdApi.Sticker premiumSticker (@Nullable TdApi.MessageEffectType type) {
    if (type instanceof TdApi.MessageEffectTypePremiumSticker) {
      return ((TdApi.MessageEffectTypePremiumSticker) type).sticker;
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

  public @Nullable TdApi.Sticker premiumSticker () {
    return premiumSticker;
  }

  /// The format of this file is the format of its sticker, so the caller needs both to pick a decoder. A file with
  /// id 0 has no bytes to download, and a layer whose loop never comes is never taken off screen.
  public @Nullable TdApi.File premiumAnimationFile () {
    TdApi.Sticker sticker = premiumSticker;
    if (sticker != null && sticker.fullType instanceof TdApi.StickerFullTypeRegular) {
      TdApi.File animation = ((TdApi.StickerFullTypeRegular) sticker.fullType).premiumAnimation;
      if (animation != null && animation.id != 0) {
        return animation;
      }
    }
    return null;
  }
}
