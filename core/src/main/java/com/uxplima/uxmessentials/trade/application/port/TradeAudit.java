package com.uxplima.uxmessentials.trade.application.port;

import com.uxplima.uxmessentials.trade.application.TradeReceipt;

public interface TradeAudit {

    void completed(TradeReceipt receipt);
}
