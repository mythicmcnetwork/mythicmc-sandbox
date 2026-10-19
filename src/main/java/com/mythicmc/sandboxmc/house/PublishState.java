package com.mythicmc.sandboxmc.house;

/**
 * Only PUBLISHED admits strangers; in every other state a sandbox is reachable by its owner, members and live
 * invites.
 */
public enum PublishState {

    UNPUBLISHED,

    PENDING,

    PUBLISHED,

    REJECTED;

    public boolean isPublic() {
        return this == PUBLISHED;
    }

    public boolean canSubmit() {
        return this != PENDING;
    }
}
