package com.mythicmc.sandboxmc.build.storage.playerdata;

import com.mythicmc.sandboxmc.build.ux.messaging.MessagingState;

public final class MessagingStorage {
    private MessagingState self = MessagingState.CHAT;
    private MessagingState others = MessagingState.CHAT;
    private boolean actionBarQueuingEnabled = true;

    public MessagingState getSelf() {
        return self;
    }

    public void setSelf(MessagingState self) {
        this.self = self;
    }

    public MessagingState getOthers() {
        return others;
    }

    public void setOthers(MessagingState others) {
        this.others = others;
    }

    public boolean isActionBarQueueEnabled() {
        return actionBarQueuingEnabled;
    }

    public void setActionBarQueuingEnabled(boolean enabled) {
        this.actionBarQueuingEnabled = enabled;
    }
}
