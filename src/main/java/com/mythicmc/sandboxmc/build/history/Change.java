package com.mythicmc.sandboxmc.build.history;

import com.mythicmc.sandboxmc.build.history.results.ChangeResult;

public interface Change {
    ChangeType getType();

    ChangeResult undo(ChangeContext ctx);

    ChangeResult redo(ChangeContext ctx);

    default long sizeInBytes() {
        return 0;
    }
}
