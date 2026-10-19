package com.mythicmc.sandboxmc.build.commands.masks;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.build.support.ArmorFamily;
import com.mythicmc.sandboxmc.build.support.ArmorSlot;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.support.BlockFmt;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.CreativeExecutor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.item.ItemStack;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;


public class UndressCommand extends Command {
    public static final String LABEL = "undress";

    public UndressCommand() {
        super(LABEL);
        setDefaultExecutor(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                undress(player);
            }

            @Override
            public boolean canRunWithoutBuildPermissions(BuildPlayer player) {
                return true;
            }
        });
    }

    public static void undress(BuildPlayer player) {
        List<ArmorSlot> slotsToUndress = new ArrayList<>(4);

        for (ArmorSlot slot : ArmorSlot.values()) {
            ItemStack item = slot.get(player);
            if (!item.isAir()) {
                slotsToUndress.add(slot);
            }
        }

        if (slotsToUndress.isEmpty()) {
            player.sendPit(NamedTextColor.DARK_PURPLE, Strings.text("build.commands.masks.undress-command.nothing-worn.title"), MiniText.mm(Strings.text("build.commands.masks.undress-command.nothing-worn.message")));
            player.playSound(SoundEvent.ENTITY_VILLAGER_NO, Pitch.rng(0.62, 0.1));
            return;
        }

        List<SoundEvent> sounds = new ArrayList<>(slotsToUndress.size());
        for (ArmorSlot slot : slotsToUndress) {
            ItemStack armorPiece = slot.get(player);
            if (player.getInventoryExtras().isFull()) {
                player.sendPit(NamedTextColor.RED, Strings.text("build.commands.masks.undress-command.no-room.title"), MiniText.mm(Strings.text("build.commands.masks.undress-command.no-room.message", "slot", slot)));
                sounds.add(SoundEvent.ENTITY_VILLAGER_HURT);
                continue;
            }

            slot.set(player, ItemStack.AIR);
            player.getInventoryExtras().addItemReverse(armorPiece);

            Component itemName = MiniText.mm(BlockFmt.getName(armorPiece.material()));
            player.sendPit(NamedTextColor.DARK_PURPLE, (String.valueOf(slot.getName())), MiniText.mm(Strings.text("build.commands.masks.undress-command.moved.prefix")).append(itemName).append(MiniText.mm(Strings.text("build.commands.masks.undress-command.moved.suffix"))));

            ArmorFamily armorFamily = ArmorFamily.get(armorPiece);
            SoundEvent sound = armorFamily == null ? SoundEvent.ITEM_ARMOR_EQUIP_GENERIC : armorFamily.equipSound();
            sounds.add(sound);
        }

        double basePitch = 0.6 + ThreadLocalRandom.current().nextDouble(0.12);
        for (int i = 0; i < sounds.size(); ++i) {
            SoundEvent sound = sounds.get(i);
            double pitch = basePitch + 0.082 * i;
            player.scheduleTicks(() -> player.playSound(sound, pitch), i * 2);
        }
    }
}
