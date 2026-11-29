package org.thunderdog.challegram.data;

import androidx.annotation.Nullable;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.ui.StarsCollectibleController;
import org.thunderdog.challegram.ui.TonWalletController;
import org.drinkless.tdlib.TdApi;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import me.vkryl.core.CurrencyUtils;
import tgx.td.Td;

final class MessageContentSupport {
  private MessageContentSupport () {
  }

  static boolean isServiceContent (TdApi.MessageContent content) {
    int constructor = content.getConstructor();
    return constructor == TdApi.MessagePassportDataSent.CONSTRUCTOR ||
      constructor == TdApi.MessageStory.CONSTRUCTOR ||
      constructor == TdApi.MessageChatSetBackground.CONSTRUCTOR ||
      constructor == TdApi.MessageUsersShared.CONSTRUCTOR ||
      constructor == TdApi.MessageChatShared.CONSTRUCTOR ||
      constructor == TdApi.MessageGiveawayPrizeStars.CONSTRUCTOR ||
      constructor == TdApi.MessageGift.CONSTRUCTOR ||
      constructor == TdApi.MessageRefundedUpgradedGift.CONSTRUCTOR ||
      constructor == TdApi.MessageGroupCall.CONSTRUCTOR ||
      constructor == TdApi.MessageSuggestedPostApprovalFailed.CONSTRUCTOR ||
      constructor == TdApi.MessageSuggestedPostApproved.CONSTRUCTOR ||
      constructor == TdApi.MessageSuggestedPostDeclined.CONSTRUCTOR ||
      constructor == TdApi.MessageSuggestedPostPaid.CONSTRUCTOR ||
      constructor == TdApi.MessageSuggestedPostRefunded.CONSTRUCTOR ||
      constructor == TdApi.MessageGiftedGrams.CONSTRUCTOR ||
      constructor == TdApi.MessagePaymentSuccessfulBot.CONSTRUCTOR ||
      constructor == TdApi.MessageTonConnectRequest.CONSTRUCTOR ||
      constructor == TdApi.MessageUnpaidMessagesAllowedByLink.CONSTRUCTOR ||
      constructor == TdApi.MessageChecklistTasksDone.CONSTRUCTOR ||
      constructor == TdApi.MessageChecklistTasksAdded.CONSTRUCTOR ||
      constructor == TdApi.MessagePaidMessagesRefunded.CONSTRUCTOR ||
      constructor == TdApi.MessagePaidMessagePriceChanged.CONSTRUCTOR ||
      constructor == TdApi.MessageChatHasProtectedContentDisableRequested.CONSTRUCTOR ||
      constructor == TdApi.MessageChatHasProtectedContentToggled.CONSTRUCTOR ||
      constructor == TdApi.MessageChatOwnerChanged.CONSTRUCTOR ||
      constructor == TdApi.MessageChatOwnerLeft.CONSTRUCTOR ||
      constructor == TdApi.MessageManagedBotCreated.CONSTRUCTOR ||
      constructor == TdApi.MessagePollOptionAdded.CONSTRUCTOR ||
      constructor == TdApi.MessagePollOptionDeleted.CONSTRUCTOR ||
      constructor == TdApi.MessageChatAddedToCommunity.CONSTRUCTOR ||
      constructor == TdApi.MessageChatRemovedFromCommunity.CONSTRUCTOR ||
      constructor == TdApi.MessageTonWalletTransfer.CONSTRUCTOR;
  }

  static boolean supportsPreview (TdApi.MessageContent content) {
    int constructor = content.getConstructor();
    return isServiceContent(content) ||
      constructor == TdApi.MessageRichMessage.CONSTRUCTOR ||
      constructor == TdApi.MessageStakeDice.CONSTRUCTOR ||
      constructor == TdApi.MessageChecklist.CONSTRUCTOR ||
      constructor == TdApi.MessageUpgradedGift.CONSTRUCTOR ||
      constructor == TdApi.MessageUpgradedGiftPurchaseOffer.CONSTRUCTOR ||
      constructor == TdApi.MessageUpgradedGiftPurchaseOfferRejected.CONSTRUCTOR;
  }

  static boolean supportsText (TdApi.MessageContent content) {
    int constructor = content.getConstructor();
    return supportsPreview(content) ||
      constructor == TdApi.MessageInvoice.CONSTRUCTOR ||
      constructor == TdApi.MessagePaidMedia.CONSTRUCTOR ||
      constructor == TdApi.MessageWidget.CONSTRUCTOR;
  }

  static TdApi.FormattedText getText (Tdlib tdlib, TdApi.Message message) {
    TdApi.FormattedText text = Td.textOrCaption(message.content);
    if (!Td.isEmpty(Td.trim(text)) || !supportsText(message.content)) {
      return text;
    }
    return create(tdlib, message, message.content);
  }

  static TdApi.FormattedText create (Tdlib tdlib, TdApi.Message message, TdApi.MessageContent content) {
    return create(tdlib, message, content, false);
  }

  static TdApi.FormattedText create (Tdlib tdlib, TdApi.Message message, TdApi.MessageContent content, boolean canBePaid) {
    Builder builder = new Builder();
    if (content instanceof TdApi.MessageRichMessage richMessage) {
      richMessage(tdlib, richMessage, builder);
    } else if (content instanceof TdApi.MessageInvoice invoice) {
      invoice(invoice, builder, canBePaid);
    } else if (content instanceof TdApi.MessagePaidMedia paidMedia) {
      paidMedia(paidMedia, builder, canBePaid);
    } else if (content instanceof TdApi.MessageStakeDice stakeDice) {
      stakeDice(stakeDice, builder);
    } else if (content instanceof TdApi.MessageChecklist checklist) {
      checklist(checklist.list, builder);
    } else if (content instanceof TdApi.MessageWidget widget) {
      builder.append(Lang.getString(R.string.ChatContentWidget));
      caption(widget.caption, builder);
    } else if (content instanceof TdApi.MessagePassportDataSent) {
      builder.append(Lang.getString(R.string.TgxMessagePassportDataSentGeneric));
    } else if (content instanceof TdApi.MessageStory story) {
      builder.append(Lang.getString(R.string.TgxMessageStory, tdlib.chatTitle(story.storyPosterChatId)));
    } else if (content instanceof TdApi.MessageChatSetBackground background) {
      builder.append(Lang.getString(background.onlyForSelf ? R.string.TgxMessageChatBackgroundSetForSelf : R.string.TgxMessageChatBackgroundSet, sender(tdlib, message)));
    } else if (content instanceof TdApi.MessageUsersShared users) {
      String sender = sender(tdlib, message);
      if (users.users.length == 1) {
        builder.append(Lang.plural(R.string.TgxMessageUsersShared, 1, sender));
      } else {
        builder.append(Lang.plural(R.string.TgxMessageUsersShared, users.users.length, sender, Lang.formatNumber(users.users.length)));
      }
      for (int i = 0; i < Math.min(users.users.length, 5); i++) {
        builder.newLine().append(sharedUserName(users.users[i]));
      }
    } else if (content instanceof TdApi.MessageChatShared chat) {
      builder.append(Lang.getString(R.string.TgxMessageChatShared, sender(tdlib, message), chat.chat.title));
    } else if (content instanceof TdApi.MessageGiveawayPrizeStars prize) {
      builder.append(Lang.getString(R.string.TgxMessageGiveawayPrizeStars, Lang.formatNumber(prize.starCount)));
      if (prize.isUnclaimed) {
        builder.newLine().append(Lang.getString(R.string.TgxMessageGiveawayPrizeStarsUnclaimed));
      }
    } else if (content instanceof TdApi.MessageGift gift) {
      builder.append(giftSummary(tdlib, gift.senderId, gift.receiverId, false));
      caption(gift.text, builder);
    } else if (content instanceof TdApi.MessageRefundedUpgradedGift gift) {
      builder.append(giftSummary(tdlib, gift.senderId, gift.receiverId, true));
    } else if (content instanceof TdApi.MessageGroupCall call) {
      builder.append(Lang.getString(call.isActive ? R.string.TgxMessageGroupCallActive : call.wasMissed ? R.string.TgxMessageGroupCallMissed : R.string.TgxMessageGroupCall));
      if (call.duration > 0) {
        builder.newLine().append(Lang.getDuration(call.duration));
      }
      if (call.isVideo) {
        builder.newLine().append(Lang.getString(R.string.TgxMessageGroupCallVideo));
      }
      for (int i = 0; i < Math.min(call.otherParticipantIds.length, 5); i++) {
        builder.newLine().append(sender(tdlib, call.otherParticipantIds[i]));
      }
    } else if (content instanceof TdApi.MessageSuggestedPostApprovalFailed result) {
      builder.append(Lang.getString(R.string.TgxMessageSuggestedPostApprovalFailed));
      suggestedPostPrice(result.price, builder);
    } else if (content instanceof TdApi.MessageSuggestedPostApproved result) {
      builder.append(Lang.getString(R.string.TgxMessageSuggestedPostApproved));
      suggestedPostPrice(result.price, builder);
      if (result.sendDate != 0) {
        builder.newLine().append(Lang.getString(R.string.TgxMessageSuggestedPostScheduled, Lang.getTimestamp(result.sendDate, TimeUnit.SECONDS)));
      }
    } else if (content instanceof TdApi.MessageSuggestedPostDeclined result) {
      builder.append(Lang.getString(R.string.TgxMessageSuggestedPostDeclined));
      if (result.comment != null && !result.comment.isEmpty()) {
        builder.newLine().append(result.comment);
      }
    } else if (content instanceof TdApi.MessageSuggestedPostPaid result) {
      builder.append(Lang.getString(R.string.TgxMessageSuggestedPostPaid));
      if (result.starAmount != null) {
        builder.newLine().append(Lang.getString(R.string.TgxMessageStarsAmount, Lang.formatNumber(result.starAmount.starCount)));
      }
      if (result.gramAmount != 0) {
        builder.newLine().append(Lang.getString(R.string.TgxMessageSuggestedPostAmount, TonWalletController.unsignedAmount(result.gramAmount)));
      }
    } else if (content instanceof TdApi.MessageSuggestedPostRefunded result) {
      builder.append(Lang.getString(R.string.TgxMessageSuggestedPostRefunded));
      if (result.reason != null) {
        builder.newLine().append(Lang.getString(refundReason(result.reason)));
      }
    } else if (content instanceof TdApi.MessageGiftedGrams grams) {
      builder.append(Lang.getString(R.string.TgxMessageGiftedGrams,
        sender(tdlib, new TdApi.MessageSenderUser(grams.gifterUserId)),
        TonWalletController.unsignedAmount(grams.gramAmount),
        sender(tdlib, new TdApi.MessageSenderUser(grams.receiverUserId))));
    } else if (content instanceof TdApi.MessagePaymentSuccessfulBot payment) {
      builder.append(Lang.getString(R.string.TgxMessagePaymentSuccessfulBot, CurrencyUtils.buildAmount(payment.currency, payment.totalAmount)));
      if (payment.isRecurring) {
        builder.newLine().append(Lang.getString(R.string.TgxMessagePaymentRecurring));
      }
      if (payment.subscriptionUntilDate != 0) {
        builder.newLine().append(Lang.getString(R.string.TgxMessagePaymentSubscriptionUntil, Lang.getTimestamp(payment.subscriptionUntilDate, TimeUnit.SECONDS)));
      }
    } else if (content instanceof TdApi.MessageTonConnectRequest request) {
      builder.append(Lang.getString(R.string.TgxMessageTonConnectRequest, request.dappName));
      builder.newLine().append(Lang.getString(tonConnectState(request.state)));
      if (request.state instanceof TdApi.TonConnectRequestStatePending pending) {
        builder.newLine().append(Lang.getString(R.string.TgxMessageTonConnectExpires, Lang.getTimestamp(pending.expirationDate, TimeUnit.SECONDS)));
      }
    } else if (content instanceof TdApi.MessageUnpaidMessagesAllowedByLink) {
      builder.append(Lang.getString(R.string.TgxMessageUnpaidMessagesAllowed));
    } else if (content instanceof TdApi.MessageUpgradedGift gift) {
      builder.append(upgradedGiftTitle(gift.gift));
    } else if (content instanceof TdApi.MessageUpgradedGiftPurchaseOffer offer) {
      int label = offer.state instanceof TdApi.GiftPurchaseOfferStateAccepted ? R.string.TgxStarsOfferAccepted :
        offer.state instanceof TdApi.GiftPurchaseOfferStateRejected ? R.string.TgxStarsOfferRejected : R.string.TgxStarsOfferMessage;
      builder.append(Lang.getString(label, StarsCollectibleController.formatPrice(offer.price)));
      builder.newLine().append(upgradedGiftTitle(offer.gift));
    } else if (content instanceof TdApi.MessageUpgradedGiftPurchaseOfferRejected offer) {
      builder.append(Lang.getString(offer.wasExpired ? R.string.TgxStarsOfferExpired : R.string.TgxStarsOfferRejected,
        StarsCollectibleController.formatPrice(offer.price)));
      builder.newLine().append(upgradedGiftTitle(offer.gift));
    } else if (content instanceof TdApi.MessageChecklistTasksDone tasks) {
      builder.append(Lang.getString(R.string.TgxMessageChecklistTasksDone));
      builder.newLine().append(Lang.plural(R.string.TgxMessageChecklistTaskCount,
        tasks.markedAsDoneTaskIds.length + tasks.markedAsNotDoneTaskIds.length));
    } else if (content instanceof TdApi.MessageChecklistTasksAdded tasks) {
      builder.append(Lang.getString(R.string.TgxMessageChecklistTasksAdded));
      builder.newLine().append(Lang.plural(R.string.TgxMessageChecklistTaskCount, tasks.tasks.length));
    } else if (content instanceof TdApi.MessagePaidMessagesRefunded refund) {
      builder.append(Lang.getString(R.string.TgxMessagePaidMessagesRefundedCount,
        Lang.formatNumber(refund.messageCount),
        Lang.getString(R.string.TgxMessageStarsAmount, Lang.formatNumber(refund.starCount))));
    } else if (content instanceof TdApi.MessagePaidMessagePriceChanged price) {
      if (price.paidMessageStarCount == 0) {
        builder.append(Lang.getString(R.string.TgxMessagePaidMessagePriceChanged));
      } else {
        builder.append(Lang.getString(R.string.TgxMessagePaidMessagePrice,
          Lang.getString(R.string.TgxMessageStarsAmount, Lang.formatNumber(price.paidMessageStarCount))));
      }
    } else if (content instanceof TdApi.MessageChatHasProtectedContentDisableRequested request) {
      builder.append(Lang.getString(request.isExpired ? R.string.ActionSharingRequestExpired :
        message.isOutgoing ? R.string.ActionSharingRequestOut : R.string.ActionSharingRequest,
        sender(tdlib, message)));
    } else if (content instanceof TdApi.MessageChatHasProtectedContentToggled toggle) {
      builder.append(Lang.getString(toggle.newHasProtectedContent ?
        R.string.TgxMessageProtectedContentEnabled : R.string.TgxMessageProtectedContentDisabled));
    } else if (content instanceof TdApi.MessageChatOwnerChanged owner) {
      builder.append(Lang.getString(R.string.TgxMessageChatOwnerChanged));
      builder.newLine().append(sender(tdlib, new TdApi.MessageSenderUser(owner.newOwnerUserId)));
    } else if (content instanceof TdApi.MessageChatOwnerLeft owner) {
      builder.append(Lang.getString(R.string.TgxMessageChatOwnerLeft));
      if (owner.newOwnerUserId != 0) {
        builder.newLine().append(sender(tdlib, new TdApi.MessageSenderUser(owner.newOwnerUserId)));
      }
    } else if (content instanceof TdApi.MessageManagedBotCreated bot) {
      builder.append(Lang.getString(R.string.TgxMessageManagedBotCreated));
      builder.newLine().append(sender(tdlib, new TdApi.MessageSenderUser(bot.botUserId)));
    } else if (content instanceof TdApi.MessagePollOptionAdded option) {
      builder.append(Lang.getString(R.string.TgxMessagePollOptionAdded));
      builder.newLine().append(option.text);
    } else if (content instanceof TdApi.MessagePollOptionDeleted option) {
      builder.append(Lang.getString(R.string.TgxMessagePollOptionDeleted));
      builder.newLine().append(option.text);
    } else if (content instanceof TdApi.MessageChatAddedToCommunity) {
      builder.append(Lang.getString(R.string.TgxMessageChatAddedToCommunity));
    } else if (content instanceof TdApi.MessageChatRemovedFromCommunity) {
      builder.append(Lang.getString(R.string.TgxMessageChatRemovedFromCommunity));
    } else if (content instanceof TdApi.MessageTonWalletTransfer transfer) {
      builder.append(Lang.getString(transfer.amount < 0 ? R.string.TgxMessageTonTransferSent : R.string.TgxMessageTonTransferReceived,
        TonWalletController.unsignedAmount(transfer.amount)));
    } else {
      throw new IllegalArgumentException("Unsupported structured content: " + content);
    }
    return builder.length() == 0 ? new TdApi.FormattedText(Lang.getString(R.string.TgxMessageRichMessage), new TdApi.TextEntity[0]) : builder.build();
  }

  private static void invoice (TdApi.MessageInvoice invoice, Builder builder, boolean canBePaid) {
    builder.append(invoice.productInfo != null && invoice.productInfo.title != null && !invoice.productInfo.title.isEmpty() ? invoice.productInfo.title : Lang.getString(R.string.Invoice));
    if (invoice.productInfo != null) {
      caption(invoice.productInfo.description, builder);
    }
    builder.newLine().appendBold(CurrencyUtils.buildAmount(invoice.currency, invoice.totalAmount));
    if (invoice.needShippingAddress) {
      builder.newLine().append(Lang.getString(R.string.TgxMessageInvoiceShippingAddress));
    }
    if (canBePaid) {
      builder.newLine().append(Lang.getString(R.string.TgxMessageInvoicePaymentHint));
    }
  }

  private static void paidMedia (TdApi.MessagePaidMedia paidMedia, Builder builder, boolean canBePaid) {
    builder.append(Lang.getString(R.string.TgxMessagePaidMedia, Lang.getString(R.string.TgxMessageStarsAmount, Lang.formatNumber(paidMedia.starCount))));
    if (paidMedia.media != null && paidMedia.media.length > 1) {
      builder.newLine().append(Lang.formatNumber(paidMedia.media.length));
    }
    caption(paidMedia.caption, builder);
    if (canBePaid) {
      builder.newLine().append(Lang.getString(R.string.TgxMessagePaidMediaPaymentHint));
    }
  }

  private static void stakeDice (TdApi.MessageStakeDice dice, Builder builder) {
    builder.append(Lang.getString(R.string.TgxMessageStakeDice, dice.value));
    if (dice.stakeGramAmount != 0) {
      builder.newLine().append(Lang.getString(R.string.TgxMessageStakeDiceStake, TonWalletController.unsignedAmount(dice.stakeGramAmount)));
    }
    if (dice.prizeGramAmount >= 0) {
      builder.newLine().append(Lang.getString(R.string.TgxMessageStakeDicePrize, TonWalletController.unsignedAmount(dice.prizeGramAmount)));
    }
  }

  private static void checklist (@Nullable TdApi.Checklist checklist, Builder builder) {
    if (checklist == null) {
      builder.append(Lang.getString(R.string.TgxMessageChecklist));
      return;
    }
    if (checklist.title != null && checklist.title.text != null && !checklist.title.text.isEmpty()) {
      builder.append(checklist.title);
    } else {
      builder.append(Lang.getString(R.string.TgxMessageChecklist));
    }
    int done = 0;
    for (TdApi.ChecklistTask task : checklist.tasks) {
      if (task.completedBy != null) {
        done++;
      }
      builder.newLine().append(task.completedBy != null ? "☑ " : "☐ ").append(task.text);
    }
    if (checklist.tasks.length > 0) {
      builder.newLine().append(done + "/" + checklist.tasks.length);
    }
  }

  private static void richMessage (Tdlib tdlib, TdApi.MessageRichMessage richMessage, Builder builder) {
    if (richMessage.message != null) {
      appendBlocks(tdlib, richMessage.message.blocks, builder);
    }
    if (builder.length() == 0) {
      builder.append(Lang.getString(R.string.TgxMessageRichMessage));
    }
  }

  private static void appendBlocks (Tdlib tdlib, TdApi.PageBlock[] blocks, Builder builder) {
    if (blocks == null) {
      return;
    }
    for (TdApi.PageBlock block : blocks) {
      if (builder.length() > 0) {
        builder.newLine();
      }
      if (block instanceof TdApi.PageBlockTitle title) {
        appendRich(title.title, builder);
      } else if (block instanceof TdApi.PageBlockSubtitle subtitle) {
        appendRich(subtitle.subtitle, builder);
      } else if (block instanceof TdApi.PageBlockAuthorDate author) {
        appendRich(author.author, builder);
        if (author.publishDate != 0) {
          builder.newLine().append(Lang.getTimestamp(author.publishDate, TimeUnit.SECONDS));
        }
      } else if (block instanceof TdApi.PageBlockKicker kicker) {
        appendRich(kicker.kicker, builder);
      } else if (block instanceof TdApi.PageBlockHeader header) {
        appendRich(header.header, builder);
      } else if (block instanceof TdApi.PageBlockSubheader subheader) {
        appendRich(subheader.subheader, builder);
      } else if (block instanceof TdApi.PageBlockSectionHeading heading) {
        appendRich(heading.text, builder);
      } else if (block instanceof TdApi.PageBlockParagraph paragraph) {
        appendRich(paragraph.text, builder);
      } else if (block instanceof TdApi.PageBlockPreformatted preformatted) {
        appendRich(preformatted.text, builder);
      } else if (block instanceof TdApi.PageBlockFooter footer) {
        appendRich(footer.footer, builder);
      } else if (block instanceof TdApi.PageBlockBlockQuote quote) {
        appendBlocks(tdlib, quote.blocks, builder);
        if (quote.credit != null) {
          builder.newLine().appendRich(quote.credit);
        }
      } else if (block instanceof TdApi.PageBlockPullQuote quote) {
        appendRich(quote.text, builder);
        if (quote.credit != null) {
          builder.newLine().appendRich(quote.credit);
        }
      } else if (block instanceof TdApi.PageBlockExpandableBlockQuote quote) {
        appendRich(quote.text, builder);
        if (quote.credit != null) {
          builder.newLine().appendRich(quote.credit);
        }
      } else if (block instanceof TdApi.PageBlockThinking thinking) {
        appendRich(thinking.text, builder);
      } else if (block instanceof TdApi.PageBlockMathematicalExpression expression) {
        builder.append(expression.expression);
      } else if (block instanceof TdApi.PageBlockList list) {
        boolean first = true;
        for (TdApi.PageBlockListItem item : list.items) {
          if (!first) {
            builder.newLine();
          }
          first = false;
          if (item.hasCheckbox) {
            builder.append(item.isChecked ? "☑ " : "☐ ");
          } else if (item.label != null && !item.label.isEmpty()) {
            builder.append(item.label).append(". ");
          } else {
            builder.append("• ");
          }
          appendBlocks(tdlib, item.blocks, builder);
        }
      } else if (block instanceof TdApi.PageBlockDetails details) {
        appendRich(details.header, builder);
        appendBlocks(tdlib, details.blocks, builder);
      } else if (block instanceof TdApi.PageBlockTable table) {
        if (table.caption != null) {
          appendRich(table.caption, builder);
          builder.newLine();
        }
        for (TdApi.PageBlockTableCell[] row : table.cells) {
          for (TdApi.PageBlockTableCell cell : row) {
            builder.appendRich(cell.text).append("  ");
          }
          builder.newLine();
        }
      } else if (block instanceof TdApi.PageBlockRelatedArticles articles) {
        if (articles.header != null) {
          appendRich(articles.header, builder);
          builder.newLine();
        }
        boolean first = true;
        for (TdApi.PageBlockRelatedArticle article : articles.articles) {
          if (!first) {
            builder.newLine();
          }
          first = false;
          builder.append(article.title);
          if (article.description != null && !article.description.isEmpty()) {
            builder.newLine().append(article.description);
          }
        }
      } else if (block instanceof TdApi.PageBlockButtonRow row) {
        boolean first = true;
        for (TdApi.InlineButton button : row.buttons) {
          String label = buttonText(button);
          if (label.isEmpty()) {
            continue;
          }
          if (!first) {
            builder.append(" · ");
          }
          first = false;
          builder.append(label);
        }
      } else if (block instanceof TdApi.PageBlockCover cover) {
        appendBlocks(tdlib, new TdApi.PageBlock[] {cover.cover}, builder);
      } else if (block instanceof TdApi.PageBlockDocument document) {
        if (document.document != null) {
          builder.append(document.document.fileName);
        }
        blockCaption(document.caption, builder);
      } else if (block instanceof TdApi.PageBlockPhoto photo) {
        blockCaption(photo.caption, builder);
      } else if (block instanceof TdApi.PageBlockVideo video) {
        blockCaption(video.caption, builder);
      } else if (block instanceof TdApi.PageBlockAnimation animation) {
        blockCaption(animation.caption, builder);
      } else if (block instanceof TdApi.PageBlockAudio audio) {
        blockCaption(audio.caption, builder);
      } else if (block instanceof TdApi.PageBlockVoiceNote voiceNote) {
        blockCaption(voiceNote.caption, builder);
      } else if (block instanceof TdApi.PageBlockEmbeddedPost post) {
        builder.append(post.author);
        appendBlocks(tdlib, post.blocks, builder);
        blockCaption(post.caption, builder);
      } else if (block instanceof TdApi.PageBlockEmbedded embedded) {
        blockCaption(embedded.caption, builder);
      } else if (block instanceof TdApi.PageBlockChatLink chatLink) {
        builder.append(chatLink.title);
      } else if (block instanceof TdApi.PageBlockMap map) {
        blockCaption(map.caption, builder);
      } else if (block instanceof TdApi.PageBlockCollage collage) {
        appendBlocks(tdlib, collage.blocks, builder);
        blockCaption(collage.caption, builder);
      } else if (block instanceof TdApi.PageBlockSlideshow slideshow) {
        appendBlocks(tdlib, slideshow.blocks, builder);
        blockCaption(slideshow.caption, builder);
      }
    }
  }

  private static void blockCaption (@Nullable TdApi.PageBlockCaption caption, Builder builder) {
    if (caption != null) {
      builder.newLine().appendRich(caption.text);
      if (caption.credit != null) {
        builder.newLine().appendRich(caption.credit);
      }
    }
  }

  private static void appendRich (TdApi.RichText richText, Builder builder) {
    if (richText == null) {
      return;
    }
    if (richText instanceof TdApi.RichTextPlain plain) {
      builder.append(plain.text);
    } else if (richText instanceof TdApi.RichTextBold bold) {
      builder.appendRich(bold.text, new TdApi.TextEntityTypeBold());
    } else if (richText instanceof TdApi.RichTextItalic italic) {
      builder.appendRich(italic.text, new TdApi.TextEntityTypeItalic());
    } else if (richText instanceof TdApi.RichTextUnderline underline) {
      builder.appendRich(underline.text, new TdApi.TextEntityTypeUnderline());
    } else if (richText instanceof TdApi.RichTextStrikethrough strike) {
      builder.appendRich(strike.text, new TdApi.TextEntityTypeStrikethrough());
    } else if (richText instanceof TdApi.RichTextSpoiler spoiler) {
      builder.appendRich(spoiler.text, new TdApi.TextEntityTypeSpoiler());
    } else if (richText instanceof TdApi.RichTextSubscript subscript) {
      builder.appendRich(subscript.text, null);
    } else if (richText instanceof TdApi.RichTextSuperscript superscript) {
      builder.appendRich(superscript.text, null);
    } else if (richText instanceof TdApi.RichTextMarked marked) {
      builder.appendRich(marked.text, null);
    } else if (richText instanceof TdApi.RichTexts texts) {
      for (TdApi.RichText text : texts.texts) {
        appendRich(text, builder);
      }
    } else if (richText instanceof TdApi.RichTextDateTime dateTime) {
      appendRich(dateTime.text, builder);
    } else if (richText instanceof TdApi.RichTextMention mention) {
      appendRich(mention.text, builder);
    } else if (richText instanceof TdApi.RichTextHashtag hashtag) {
      appendRich(hashtag.text, builder);
    } else if (richText instanceof TdApi.RichTextCashtag cashtag) {
      appendRich(cashtag.text, builder);
    } else if (richText instanceof TdApi.RichTextBankCardNumber card) {
      builder.appendRich(card.text);
    } else if (richText instanceof TdApi.RichTextTonAddress address) {
      builder.appendRich(address.text);
    } else if (richText instanceof TdApi.RichTextBotCommand command) {
      appendRich(command.text, builder);
    } else if (richText instanceof TdApi.RichTextFixed fixed) {
      builder.appendRich(fixed.text, new TdApi.TextEntityTypeCode());
    } else if (richText instanceof TdApi.RichTextMentionName mention) {
      appendRich(mention.text, builder);
    } else if (richText instanceof TdApi.RichTextUrl url) {
      appendRich(url.text, builder);
    } else if (richText instanceof TdApi.RichTextAnchorLink anchor) {
      appendRich(anchor.text, builder);
    } else if (richText instanceof TdApi.RichTextReferenceLink reference) {
      appendRich(reference.text, builder);
    } else if (richText instanceof TdApi.RichTextEmailAddress email) {
      builder.appendRich(email.text);
    } else if (richText instanceof TdApi.RichTextPhoneNumber phone) {
      builder.appendRich(phone.text);
    } else if (richText instanceof TdApi.RichTextCustomEmoji emoji) {
      builder.append(emoji.alternativeText);
    } else if (richText instanceof TdApi.RichTextIcon) {
      builder.append("▦");
    } else if (richText instanceof TdApi.RichTextMathematicalExpression expression) {
      builder.append(expression.expression);
    } else if (richText instanceof TdApi.RichTextButton button) {
      builder.append(buttonText(button.button));
    } else if (richText instanceof TdApi.RichTextDiff diff) {
      builder.appendRich(diff.oldText, new TdApi.TextEntityTypeStrikethrough());
      appendRich(diff.text, builder);
    } else if (richText instanceof TdApi.RichTextReference reference) {
      appendRich(reference.text, builder);
    }
  }

  private static String buttonText (TdApi.InlineButton button) {
    if (button == null) {
      return "";
    }
    Builder builder = new Builder();
    appendRich(button.text, builder);
    return builder.text.toString();
  }

  private static void caption (@Nullable TdApi.FormattedText caption, Builder builder) {
    if (caption != null && caption.text != null && !caption.text.isEmpty()) {
      builder.newLine().append(caption);
    }
  }

  private static String upgradedGiftTitle (TdApi.UpgradedGift gift) {
    return Lang.getString(R.string.TgxStarsCollectibleNumber, gift.title, Lang.formatNumber(gift.number));
  }

  private static String giftSummary (Tdlib tdlib, @Nullable TdApi.MessageSender senderId, @Nullable TdApi.MessageSender receiverId, boolean refunded) {
    String receiver = receiverId != null ? sender(tdlib, receiverId) : sender(tdlib, senderId);
    return Lang.getString(refunded ? R.string.TgxMessageGiftRefunded : R.string.TgxMessageGift, receiver);
  }

  private static void suggestedPostPrice (@Nullable TdApi.SuggestedPostPrice price, Builder builder) {
    if (price instanceof TdApi.SuggestedPostPriceStar stars) {
      builder.newLine().append(Lang.getString(R.string.TgxMessageStarsAmount, Lang.formatNumber(stars.starCount)));
    } else if (price instanceof TdApi.SuggestedPostPriceGram grams) {
      builder.newLine().append(TonWalletController.unsignedAmount(grams.gramCentCount * 10_000_000L));
    }
  }

  private static int refundReason (TdApi.SuggestedPostRefundReason reason) {
    return reason.getConstructor() == TdApi.SuggestedPostRefundReasonPostDeleted.CONSTRUCTOR ? R.string.TgxMessageSuggestedPostRefundPostDeleted : R.string.TgxMessageSuggestedPostRefundPaymentRefunded;
  }

  private static int tonConnectState (TdApi.TonConnectRequestState state) {
    return switch (state.getConstructor()) {
      case TdApi.TonConnectRequestStatePending.CONSTRUCTOR -> R.string.TgxMessageTonConnectPending;
      case TdApi.TonConnectRequestStateAccepted.CONSTRUCTOR -> R.string.TgxMessageTonConnectAccepted;
      default -> R.string.TgxMessageTonConnectRejected;
    };
  }

  private static String sender (Tdlib tdlib, @Nullable TdApi.Message message) {
    String name = tdlib.messageAuthor(message, false, true);
    return name != null && !name.isEmpty() ? name : Lang.getString(R.string.HiddenName);
  }

  private static String sender (Tdlib tdlib, @Nullable TdApi.MessageSender sender) {
    String name = sender != null ? tdlib.senderName(sender) : null;
    return name != null && !name.isEmpty() ? name : Lang.getString(R.string.HiddenName);
  }

  private static String sharedUserName (TdApi.SharedUser user) {
    String name = user.firstName != null ? user.firstName : "";
    if (user.lastName != null && !user.lastName.isEmpty()) {
      name += (name.isEmpty() ? "" : " ") + user.lastName;
    }
    if (user.username != null && !user.username.isEmpty()) {
      name += (name.isEmpty() ? "" : " (@" + user.username + ")");
    }
    return name.isEmpty() ? Lang.getString(R.string.HiddenName) : name;
  }

  private static final class Builder {
    private final StringBuilder text = new StringBuilder();
    private final List<TdApi.TextEntity> entities = new ArrayList<>();

    private int length () {
      return text.length();
    }

    private Builder append (@Nullable String value) {
      if (value != null) {
        text.append(value);
      }
      return this;
    }

    private Builder appendBold (String value) {
      int start = text.length();
      append(value);
      if (text.length() > start) {
        entities.add(new TdApi.TextEntity(start, text.length() - start, new TdApi.TextEntityTypeBold()));
      }
      return this;
    }

    private Builder appendRich (TdApi.RichText richText) {
      MessageContentSupport.appendRich(richText, this);
      return this;
    }

    private Builder appendRich (TdApi.RichText richText, @Nullable TdApi.TextEntityType style) {
      int start = text.length();
      int entityIndex = entities.size();
      MessageContentSupport.appendRich(richText, this);
      int length = text.length() - start;
      if (style != null && length > 0) {
        entities.add(entityIndex, new TdApi.TextEntity(start, length, style));
      }
      return this;
    }

    private Builder append (@Nullable TdApi.FormattedText value) {
      if (value == null || value.text == null || value.text.isEmpty()) {
        return this;
      }
      int start = text.length();
      text.append(value.text);
      if (value.entities != null) {
        for (TdApi.TextEntity entity : value.entities) {
          entities.add(new TdApi.TextEntity(start + entity.offset, entity.length, entity.type));
        }
      }
      return this;
    }

    private Builder newLine () {
      if (text.length() > 0) {
        text.append('\n');
      }
      return this;
    }

    private TdApi.FormattedText build () {
      return new TdApi.FormattedText(text.toString(), entities.toArray(new TdApi.TextEntity[0]));
    }
  }
}
