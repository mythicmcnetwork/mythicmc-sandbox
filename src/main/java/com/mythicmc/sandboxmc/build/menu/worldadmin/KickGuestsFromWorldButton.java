package com.mythicmc.sandboxmc.build.menu.worldadmin;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.autoupdate.ButtonAutoUpdate;
import com.mythicmc.sandboxmc.core.gui.states.ButtonState;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.storage.world.WorldDef;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;


public class KickGuestsFromWorldButton implements ChestButton {
    public static final String ICON = "\uD83E\uDD7E"; // 🥾

    private final int slot;

    public KickGuestsFromWorldButton(int slot) {
        this.slot = slot;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);
        CreativeInstance instance = player.getInstance();

        ButtonState state = getState(player);
        if (state != CAN_KICK) {
            state.sendChatMessage(player.getPlayer());
            return;
        }

        player.playSound(SoundEvent.ENTITY_CAT_STRAY_AMBIENT, Pitch.base(1.4).addRand(0.2));
        instance.streamPlayers().forEach(cp -> {
            if (cp.canEditWorld()) {
                cp.broadcast().send(MsgCat.WORLD, NamedTextColor.RED, Strings.text("build.menu.worldadmin.kick-guests-from-world-button.broadcast.title"),
                        MiniText.mm(Strings.text("build.menu.worldadmin.kick-guests-from-world-button.broadcast.message", "display", player.getDisplayMM())));
                return;
            }
            cp.kick(MiniText.mm(Strings.text("build.menu.worldadmin.kick-guests-from-world-button.kick-message")));
        });
    }

    @Override
    public ItemStack renderButton(Player p) {
        BuildPlayer player = BuildPlayer.of(p);
        CreativeInstance instance = player.getInstance();

        ButtonAutoUpdate.start(player.getPlayer(), this, slot);

        Component name = MiniText.mm("<red>" + String.valueOf(ICON) + Strings.text("build.menu.worldadmin.kick-guests-from-world-button.title"));

        Lore lore = new Lore();
        lore.wrap(Strings.text("build.menu.worldadmin.kick-guests-from-world-button.lore.body"));
        lore.addEmpty();

        long onlinePlayers = instance.streamPlayers().count();
        long kickable = instance.streamPlayers().filter(cp -> !cp.canEditWorld()).count();
        lore.add(MiniText.mm(Strings.text("build.menu.worldadmin.kick-guests-from-world-button.lore.players", "count", onlinePlayers)));
        if (kickable == 0) {
            lore.add(MiniText.mm(Strings.text("build.menu.worldadmin.kick-guests-from-world-button.lore.guests-none")));
        } else {
            lore.add(MiniText.mm(Strings.text("build.menu.worldadmin.kick-guests-from-world-button.lore.guests-count", "count", kickable)));
        }
        lore.addEmpty();

        ButtonState state = getState(player);
        lore.add(state.getCallToAction(player.getPlayer()));

        return MenuStack.of(Material.LEATHER_BOOTS, name, lore);
    }

    private ButtonState getState(BuildPlayer player) {
        CreativeInstance instance = player.getInstance();
        WorldDef worldDef = instance.getWorldDef();
        if (!worldDef.ownership().isOwner(player)) {
            return NOT_WORLD_OWNER;
        }

        long kickable = instance.streamPlayers().filter(p -> !p.canEditWorld()).count();
        if (kickable == 0) {
            return NO_GUESTS;
        }

        return CAN_KICK;
    }

    private static final ButtonState CAN_KICK = new ButtonState(Strings.text("build.menu.worldadmin.kick-guests-from-world-button.state.can-kick"));
    private static final ButtonState NO_GUESTS = new ButtonState(Strings.text("build.menu.worldadmin.kick-guests-from-world-button.state.no-guests"));
    private static final ButtonState NOT_WORLD_OWNER = new ButtonState(Strings.text("build.menu.worldadmin.kick-guests-from-world-button.state.not-world-owner"));
}
