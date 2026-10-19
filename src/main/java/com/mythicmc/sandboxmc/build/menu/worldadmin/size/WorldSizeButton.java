package com.mythicmc.sandboxmc.build.menu.worldadmin.size;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.states.ButtonState;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.WorldBorderCommand;
import com.mythicmc.sandboxmc.build.storage.datainworld.CreativeWorldSize;
import com.mythicmc.sandboxmc.build.storage.datainworld.CreativeWorldStorage;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.sound.SoundEvent;

public class WorldSizeButton implements ChestButton {
    private final ChestMenu parent;
    private final CreativeWorldSize size;

    public WorldSizeButton(ChestMenu parent, CreativeWorldSize size) {
        this.parent = parent;
        this.size = size;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);

        ButtonState state = getState(player);
        if (state != CAN_SELECT) {
            state.sendChatMessage(player.getPlayer());
            return;
        }

        CreativeWorldStorage storage = player.getInstance().getWorldStorage();
        storage.setWorldSize(size);

        WorldBorderCommand.applyWorldBorder(player);

        player.broadcast().send(MsgCat.WORLD,
                NamedTextColor.GREEN, Strings.text("build.menu.worldadmin.size.world-size-button.broadcast.title"),
                MiniText.mm(Strings.text("build.menu.worldadmin.size.world-size-button.broadcast.message", "size", size.getCuteName())),
                SoundEvent.ENTITY_EVOKER_PREPARE_SUMMON, 0.7 + size.ordinal() * 0.1);

        parent.display(player.getPlayer());
    }

    @Override
    public ItemStack renderButton(Player p) {
        BuildPlayer player = BuildPlayer.of(p);

        Component name = MiniText.mm("<title>" + String.valueOf(size.getCuteName()));

        Lore lore = new Lore();

        int diameter = size.getChunksDiameter();
        lore.add(MiniText.mm(Strings.text("build.menu.worldadmin.size.world-size-button.lore.size", "diameter", diameter)));

        int blocksDiameter = diameter * 16;
        int blocks = blocksDiameter * blocksDiameter;
        lore.add(MiniText.mm(Strings.text("build.menu.worldadmin.size.world-size-button.lore.blocks", "blocks", NumberFmt.NO_DECIMAL.format(blocks))));
        lore.addEmpty();

        ButtonState state = getState(player);
        lore.add(state.getCallToAction(player.getPlayer()));

        ItemBuilder2 builder = MenuStack.of(size.getIcon()).name(name).lore(lore);
        if (state == IS_SELECTED) {
            builder.glowing();
        }
        return builder.build();
    }

    public ButtonState getState(BuildPlayer player) {
        CreativeInstance instance = player.getInstance();
        if (!instance.getWorldDef().ownership().isOwner(player)) {
            return NOT_WORLD_OWNER;
        }

        CreativeWorldSize currentSize = instance.getWorldStorage().getWorldSize();
        if (currentSize == size) {
            return IS_SELECTED;
        }

        if (size.ordinal() < currentSize.ordinal()) {
            return CANNOT_SHRINK;
        }

        return CAN_SELECT;
    }

    private static final ButtonState CAN_SELECT = new ButtonState(Strings.text("build.menu.worldadmin.size.world-size-button.state.can-select"));
    private static final ButtonState NOT_WORLD_OWNER = new ButtonState(Strings.text("build.menu.worldadmin.size.world-size-button.state.not-world-owner"));
    private static final ButtonState IS_SELECTED = new ButtonState(Strings.text("build.menu.worldadmin.size.world-size-button.state.is-selected"));
    private static final ButtonState CANNOT_SHRINK = new ButtonState(Strings.text("build.menu.worldadmin.size.world-size-button.state.cannot-shrink"))
            .withChat(Strings.text("build.menu.worldadmin.size.world-size-button.state.cannot-shrink-chat"));
}
