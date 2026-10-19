package com.mythicmc.sandboxmc.build.commands;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.inventory.PlayerInventory;
import net.minestom.server.item.ItemStack;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.NotNull;


public class DropCommand extends Command {
    public static final String LABEL = "drop";

    public DropCommand() {
        super(LABEL, "yeet");
        setDefaultExecutor(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                byte heldSlot = player.getHeldSlot();
                PlayerInventory inventory = player.getInventory();
                ItemStack item = inventory.getItemStack(heldSlot);
                if (item.isAir()) {
                    player.msg().send(MsgCat.INVENTORY,
                            NamedTextColor.RED, Strings.text("build.commands.drop-command.air-title"),
                            MiniText.mm(Strings.text("build.commands.drop-command.air-message")),
                            SoundEvent.BLOCK_TRIPWIRE_CLICK_OFF, 1.3);
                } else {
                    player.msg().send(MsgCat.INVENTORY,
                            NamedTextColor.GREEN, Strings.text("build.commands.drop-command.dropped-title"),
                            MiniText.mm(Strings.text("build.commands.drop-command.dropped-message")),
                            SoundEvent.ITEM_BUNDLE_DROP_CONTENTS, 1.1);
                    inventory.setItemStack(heldSlot, ItemStack.AIR);
                }
            }

            @Override
            public boolean canRunWithoutBuildPermissions(BuildPlayer player) {
                return true;
            }
        });
    }
}
