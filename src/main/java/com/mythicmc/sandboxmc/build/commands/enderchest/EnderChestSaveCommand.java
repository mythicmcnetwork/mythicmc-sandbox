package com.mythicmc.sandboxmc.build.commands.enderchest;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.CreativeExecutor;
import com.mythicmc.sandboxmc.build.storage.enderchest.EnderChestItem;
import com.mythicmc.sandboxmc.build.storage.enderchest.EnderChestStorage;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.item.ItemStack;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.NotNull;


public class EnderChestSaveCommand extends Command {
    public static final String LABEL = "save";

    public EnderChestSaveCommand() {
        super(LABEL);

        setDefaultExecutor(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                ItemStack inHand = player.getItemInMainHand();
                if (inHand.isAir()) {
                    player.playSound(SoundEvent.ENTITY_ARMADILLO_HURT, Pitch.rng(1.5, 0.3));
                    player.sendPit(NamedTextColor.RED,
                            Strings.text("build.commands.enderchest.ender-chest-save-command.empty-hand-title"),
                            MiniText.mm(Strings.text("build.commands.enderchest.ender-chest-save-command.empty-hand-message")));
                    return;
                }

                saveItem(player, inHand);
            }
        });
    }

    public static boolean saveItem(BuildPlayer player, ItemStack item) {
        EnderChestStorage echest = player.getEnderChest();
        if (echest.hasItemStack(item)) {
            player.playSound(SoundEvent.ENTITY_ARMADILLO_HURT, Pitch.rng(1.5, 0.3));
            player.sendPit(NamedTextColor.RED,
                    Strings.text("build.commands.enderchest.ender-chest-save-command.duplicate-title"),
                    MiniText.mm(Strings.text("build.commands.enderchest.ender-chest-save-command.duplicate-message")));
            return false;
        }

        int limit = EnderChestStorage.ITEMS_LIMIT;
        if (echest.getItems().size() >= limit) {
            player.playSound(SoundEvent.ENTITY_ARMADILLO_HURT, Pitch.rng(1.5, 0.3));
            player.sendPit(NamedTextColor.RED,
                    Strings.text("build.commands.enderchest.ender-chest-save-command.full-title"),
                    MiniText.mm(Strings.text("build.commands.enderchest.ender-chest-save-command.full-message",
                            "limit", limit)));
            return false;
        }

        if (!echest.checkActionCooldown()) {
            return false;
        }

        EnderChestItem echestItem = new EnderChestItem(java.util.UUID.randomUUID(), player.getAccountId(), item);
        echest.save(echestItem);

        Component name = echestItem.getName();
        player.playSound(SoundEvent.ENTITY_ARMADILLO_ROLL, 1f);
        player.sendPit(NamedTextColor.GREEN,
                Strings.text("build.commands.enderchest.ender-chest-save-command.saved-title"),
                MiniText.mm(Strings.text("build.commands.enderchest.ender-chest-save-command.saved-prefix"))
                        .append(name)
                        .append(MiniText.mm(Strings.text("build.commands.enderchest.ender-chest-save-command.saved-suffix"))));
        return true;
    }
}
