package com.mythicmc.sandboxmc.build.history;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import net.minestom.server.instance.Instance;

public record ChangeContext(
        ChangeRecord record,
        BuildPlayer player,
        Instance instance
) {
}
