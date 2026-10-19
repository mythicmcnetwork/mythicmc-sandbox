package com.mythicmc.sandboxmc.profile;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ProfileLoadQueueTest {
    @Test void lateLoadCannotOverwriteNewerConfigurationForSameSession() {
        var queue = new ProfileLoadQueue<String>();
        Object player = new Object();
        var old = queue.begin(player);
        var current = queue.begin(player);
        queue.complete(player, current, "new inventory");
        queue.complete(player, old, "old inventory");
        assertEquals("new inventory", queue.take(player));
        assertNull(queue.take(player));
    }

    @Test void disconnectCancelsInFlightDecodeAndCannotRemoveEqualReplacementSession() {
        record Session(String uuid) { }
        var queue = new ProfileLoadQueue<String>();
        var old = new Session("same UUID");
        var replacement = new Session("same UUID");
        var oldLoad = queue.begin(old);
        var newLoad = queue.begin(replacement);
        queue.discard(old);
        queue.complete(old, oldLoad, "late disconnected inventory");
        queue.complete(replacement, newLoad, "replacement inventory");
        queue.discard(old);
        assertNull(queue.take(old));
        assertEquals("replacement inventory", queue.take(replacement));
    }

    @Test void failedObsoleteLoadCannotClearCurrentResult() {
        var queue = new ProfileLoadQueue<String>();
        Object player = new Object();
        var old = queue.begin(player);
        var current = queue.begin(player);
        queue.complete(player, current, "ready");
        queue.complete(player, old, null);
        assertEquals("ready", queue.take(player));
    }
}
