package com.mythicmc.sandboxmc.build.menu.preferences.toggles;

import com.mythicmc.sandboxmc.build.storage.playerdata.CreativePlayerStorage;
import net.kyori.adventure.text.Component;
import net.minestom.server.item.Material;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

public record PlayerStorageToggle(
        Material iconMat, @Nullable String iconText, String name,
        List<Component> lore, @Nullable String commandLabel,
        Function<CreativePlayerStorage, Boolean> isEnabled,
        BiConsumer<CreativePlayerStorage, Boolean> setEnabled
) {
}
