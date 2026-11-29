/*
 * This file is a part of Telegram X
 * Copyright © 2014 (tgx-android@pm.me)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * File created on 11/02/2017
 */
package org.thunderdog.challegram.data;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.component.chat.MessageView;
import org.thunderdog.challegram.component.chat.MessagesManager;
import org.thunderdog.challegram.ui.MessagesController;
import org.thunderdog.challegram.ui.MiniAppPaymentController;

public class TGMessageInvoice extends TGMessageText {
  public TGMessageInvoice (MessagesManager context, TdApi.Message msg, TdApi.MessageInvoice invoice) {
    super(context, msg, MessageContentSupport.create(context.controller().tdlib(), msg, invoice,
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
