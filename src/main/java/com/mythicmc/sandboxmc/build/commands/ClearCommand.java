package com.mythicmc.sandboxmc.build.commands;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.history.builtin.FullInventoryChange;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.build.ux.messaging.SentMessage;
import com.mythicmc.sandboxmc.session.SandboxHotbar;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.inventory.PlayerInventory;
import net.minestom.server.item.ItemStack;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public class ClearCommand extends Command {
    private static final Logger LOG = LoggerFactory.getLogger(ClearCommand.class);

    public static final String LABEL = "clear";

    public ClearCommand() {
        super("clear", "clr");

        setDefaultExecutor(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                clearPlayerInventoryExceptMenu(player);
            }

            @Override
            public boolean canRunWithoutBuildPermissions(BuildPlayer player) {
                return true;
            }
        });
    }

    public static void clearPlayerInventoryExceptMenu(BuildPlayer player) {
        PlayerInventory inv = player.getInventory();

        ItemStack[] invBefore = inv.getItemStacks();

        int cleared = 0;
        for (int i = 0; i < inv.getSize(); ++i) {
            // Keep the pinned Sandbox Menu star.
            if (i == SandboxHotbar.slot()) {
                continue;
            }
            ItemStack item = inv.getItemStack(i);
            if (item.isAir()) {
                continue;
            }

            inv.setItemStack(i, ItemStack.AIR);
            ++cleared;
        }

        ItemStack[] invAfter = inv.getItemStacks();

        SentMessage msg = player.msg().send(MsgCat.INVENTORY,
                NamedTextColor.RED, Strings.text("build.commands.clear-command.title"),
                MiniText.mm(Strings.text("build.commands.clear-command.message")),
                SoundEvent.ENTITY_ZOMBIE_INFECT, 1.0);

        player.addToHistory(CreativeToolType.CLEAR, Strings.text("build.commands.clear-command.history-label"),
                MiniText.mm(Strings.text("build.commands.clear-command.history-detail", "count", cleared)), msg.sound(),
                new FullInventoryChange(invBefore, invAfter));
    }
}
