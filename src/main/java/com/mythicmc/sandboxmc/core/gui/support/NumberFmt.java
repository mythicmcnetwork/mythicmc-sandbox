package com.mythicmc.sandboxmc.core.gui.support;

import java.text.DecimalFormat;

public final class NumberFmt {
    public static final DecimalFormat NO_DECIMAL = new DecimalFormat("#,##0");
    public static final DecimalFormat ONE_DECIMAL = new DecimalFormat("#,##0.0");
    public static final DecimalFormat TWO_DECIMAL = new DecimalFormat("#,##0.00");

    private NumberFmt() {
    }
}
