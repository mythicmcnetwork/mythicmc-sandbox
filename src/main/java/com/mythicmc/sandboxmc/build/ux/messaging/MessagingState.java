package com.mythicmc.sandboxmc.build.ux.messaging;

import com.mythicmc.sandboxmc.core.gui.listing.cycle.CycleLabelable;
import com.mythicmc.sandboxmc.build.support.EnumQuery;
import com.mythicmc.sandboxmc.text.Strings;

public enum MessagingState implements CycleLabelable {
    CHAT("chat", Strings.text("build.ux.messaging.messaging-state.chat")),
    ACTION_BAR("action_bar", Strings.text("build.ux.messaging.messaging-state.action-bar")),
    MUTED("muted", Strings.text("build.ux.messaging.messaging-state.muted")),
    ;

    private final String dbKey;
    private final String label;

    MessagingState(String dbKey, String label) {
        this.dbKey = dbKey;
        this.label = label;
    }

    public String getDbKey() {
        return dbKey;
    }

    @Override
    public String label() {
        return label;
    }

    public static final EnumQuery<String, MessagingState> BY_DB_KEY = new EnumQuery<>(values(), v -> v.dbKey);
}