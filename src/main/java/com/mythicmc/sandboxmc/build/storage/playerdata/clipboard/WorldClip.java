package com.mythicmc.sandboxmc.build.storage.playerdata.clipboard;

import com.mythicmc.sandboxmc.build.blockvolume.BlockVolume;

import java.util.UUID;

public record WorldClip(
        UUID id,
        WorldClipDetails details,
        BlockVolume volume
) {
}
