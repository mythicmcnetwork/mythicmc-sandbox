package com.mythicmc.sandboxmc.build.commands.masks;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.build.support.ArmorSlot;
import com.mythicmc.sandboxmc.build.support.CoolSound;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.CreativeExecutor;
import com.mythicmc.sandboxmc.build.history.builtin.ArmorInventoryChange;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.item.ItemStack;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.NotNull;


public class ClearMasksCommand extends Command {
    public static final String LABEL = "clearmasks";

    public ClearMasksCommand() {
        super(LABEL);

        setDefaultExecutor(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                clearMasks(player);
            }

            @Override
            public boolean canRunWithoutBuildPermissions(BuildPlayer player) {
                return true;
            }
        });
    }

    public static void clearMasks(BuildPlayer player) {
        ItemStack[] armorBefore = ArmorInventoryChange.getArmor(player);
        int cleared = 0;
        for (ArmorSlot slot : ArmorSlot.VALUES) {
            if (slot.get(player).isAir()) continue;
            slot.set(player, ItemStack.AIR);
            ++cleared;
        }
        ItemStack[] armorAfter = ArmorInventoryChange.getArmor(player);

        CoolSound sound = new CoolSound(SoundEvent.ENTITY_ZOMBIE_INFECT, Pitch.base(1.0), 1.3);
        player.playSound(sound.soundEvent(), sound.volume());
        if (cleared == 0) {
            player.msg().send(MsgCat.INVENTORY, NamedTextColor.RED, Strings.text("build.commands.masks.clear-masks-command.cleared.title"), MiniText.mm(Strings.text("build.commands.masks.clear-masks-command.super-cleared.message")));
            return;
        }

        player.msg().send(MsgCat.INVENTORY, NamedTextColor.RED, Strings.text("build.commands.masks.clear-masks-command.cleared.title"), MiniText.mm(Strings.text("build.commands.masks.clear-masks-command.cleared.message")));

        player.addToHistory(CreativeToolType.CLEAR, Strings.text("build.commands.masks.clear-masks-command.history-title"),
                MiniText.mm(Strings.text("build.commands.masks.clear-masks-command.history-message", "count", cleared)), sound,
                new ArmorInventoryChange(armorBefore, armorAfter));
    }
}
