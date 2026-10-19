package com.mythicmc.sandboxmc.build.commands.masks.api;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.build.support.ArmorFamily;
import com.mythicmc.sandboxmc.build.support.ArmorSlot;
import com.mythicmc.sandboxmc.build.support.Repeat;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.CreativeExecutor;
import com.mythicmc.sandboxmc.build.masks.MaskItem;
import com.mythicmc.sandboxmc.build.masks.MaskType;
import com.mythicmc.sandboxmc.build.masks.MaskWithData;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.color.Color;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;


public abstract class MaskItemExecutor<Data> extends CreativeExecutor {
    private static final Logger LOG = LoggerFactory.getLogger(MaskItemExecutor.class);

    private final MaskType<Data> maskType;

    public MaskItemExecutor(MaskType<Data> maskType) {
        this.maskType = maskType;
    }

    @Override
    public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
        if (!player.canEditWorld()) {
            player.sendPit(NamedTextColor.RED, Strings.text("build.commands.masks.api.mask-item-executor.cant.title"), MiniText.mm(Strings.text("build.commands.masks.api.mask-item-executor.cant-edit.message")));
            return;
        }

        ItemStack inHand = player.getItemInMainHand();
        MaskItem maskItem = MaskItem.get(inHand);
        if (maskItem == null) {
            give(player, context);
        } else {
            addToItem(player, maskItem, ItemRef.mainHand(player), context);
        }
    }

    public void give(BuildPlayer player, CommandContext context) {
        ArmorSlot armorSlot = player.getInventoryExtras().getFreeArmorSlot();

        ItemStack maskStack;
        try {
            MaskWithData<Data> maskWithData = maskType.createDefault();
            modifyData(player, maskWithData.data(), context);

            if (armorSlot == null) {
                maskType.giveToPlayer(player, maskWithData);
                return;
            }

            Material material = ArmorFamily.LEATHER.get(armorSlot);
            Color armorColor = MaskItem.generateRandomArmorColor();
            MaskItem maskItem = new MaskItem(material, armorColor, MaskItem.DEFAULT_UNION, Collections.singletonList(maskWithData));
            maskStack = maskItem.renderItem();
        } catch (Throwable t) {
            LOG.error("Error modifying mask data for command!", t);
            player.sendPitError(MiniText.mm(Strings.text("build.commands.masks.api.mask-item-executor.command-error")));
            return;
        }

        armorSlot.set(player, maskStack);

        ArmorFamily armorFamily = ArmorFamily.get(maskStack);
        if (armorFamily != null) {
            player.playSound(armorFamily.equipSound(), 1.0);
        }
        player.msg().send(MsgCat.INVENTORY,
                NamedTextColor.GREEN, Strings.text("build.commands.masks.api.mask-item-executor.equipped.title"), MiniText.mm(Strings.text("build.commands.masks.api.mask-item-executor.equipped.message", "mask", maskType.getNameMM(), "slot", armorSlot.getNameMM().toLowerCase())));
    }

    public void addToItem(BuildPlayer player, MaskItem maskItem, ItemRef itemRef, CommandContext context) {
        if (maskItem.getMasks().stream().anyMatch(mask -> mask.type() == maskType)) {
            player.sendPit(NamedTextColor.RED, Strings.text("build.commands.masks.api.mask-item-executor.cant.title"), MiniText.mm(Strings.text("build.commands.masks.api.mask-item-executor.already-has-type")));
            player.playSound(SoundEvent.BLOCK_BEEHIVE_EXIT, 1.4);
            return;
        }

        ItemStack maskStack;
        try {
            MaskWithData<Data> maskWithData = maskType.createDefault();
            modifyData(player, maskWithData.data(), context);
            maskItem = maskItem.withAddedMask(maskWithData);
            maskStack = maskItem.renderItem();
        } catch (Throwable t) {
            LOG.error("Error modifying mask data for command!", t);
            player.sendPitError(MiniText.mm(Strings.text("build.commands.masks.api.mask-item-executor.command-error")));
            return;
        }

        boolean changed = itemRef.setIfDidntChange(maskStack);
        if (!changed) {
            player.playSound(SoundEvent.ENTITY_ENDERMAN_TELEPORT, 0.6);
            player.sendPit(NamedTextColor.RED, Strings.text("build.commands.masks.api.mask-item-executor.oops.title"), MiniText.mm(Strings.text("build.commands.masks.api.mask-item-executor.oops.message")));
            return;
        }

        Repeat.n(player.scheduler(), 3, 3, t -> player.playSound(SoundEvent.BLOCK_NOTE_BLOCK_CHIME, Pitch.rng(0.8, 1.0)));
        player.msg().send(MsgCat.INVENTORY,
                NamedTextColor.GREEN, Strings.text("build.commands.masks.api.mask-item-executor.added.title"), MiniText.mm(Strings.text("build.commands.masks.api.mask-item-executor.added.message", "mask", maskType.getNameMM())));
    }

    public abstract void modifyData(BuildPlayer player, Data data, CommandContext context);
}
