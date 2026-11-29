package org.thunderdog.challegram.data;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.component.chat.MessageView;
import org.thunderdog.challegram.component.chat.MessagesManager;
import org.thunderdog.challegram.ui.MessagesController;
import org.thunderdog.challegram.ui.MiniAppPaymentController;

public final class TGMessagePaidMedia extends TGMessageText {
  public TGMessagePaidMedia (MessagesManager context, TdApi.Message msg, TdApi.MessagePaidMedia paidMedia) {
    super(context, msg, MessageContentSupport.create(context.controller().tdlib(), msg, paidMedia,
      context.controller().tdlib().getMessagePropertiesSync(msg).canBePaid));
  }

  @Override
  public boolean onMessageClick (MessageView view, MessagesController controller) {
    if (lastMessageProperties().canBePaid) {
      MiniAppPaymentController.openMessage(controller, msg);
      return true;
    }
    return false;
  }
}
