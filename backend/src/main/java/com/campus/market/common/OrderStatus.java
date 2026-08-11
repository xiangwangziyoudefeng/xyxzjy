package com.campus.market.common;

/**
 * Explicit order lifecycle. Terminal states cannot transition further.
 */
public enum OrderStatus {
    WAIT_CONFIRM,
    TRADING,
    FINISHED,
    CANCEL
}

