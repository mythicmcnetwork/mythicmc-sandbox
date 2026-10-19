package com.mythicmc.sandboxmc.build.storage.playerdata.clipboard;

import java.util.UUID;

public record WorldClipDetails(
        String originWorldName,
        UUID originWorldId
) {
}
