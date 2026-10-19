package com.mythicmc.sandboxmc.build.menu.preferences.messaging;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.listing.cycle.Cycle;
import com.mythicmc.sandboxmc.core.gui.listing.cycle.CycleButton;
import com.mythicmc.sandboxmc.build.menu.preferences.toggles.PlayerStorageToggle;
import com.mythicmc.sandboxmc.build.menu.preferences.toggles.PlayerStorageToggleButton;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.storage.playerdata.MessagingStorage;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.ux.messaging.MessagingState;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.item.Material;

import java.util.function.Function;


public class MessagingPreferencesMenu extends ChestMenu {
    private final ChestMenu parent;
    private final BuildPlayer player;

    public static final PlayerStorageToggle ACTION_BAR_QUEUING = new PlayerStorageToggle(
            Material.STRING, null, Strings.text("build.menu.preferences.messaging.messaging-preferences-menu.action-bar-queuing.name"),
            MiniText.wrap(Strings.text("build.menu.preferences.messaging.messaging-preferences-menu.action-bar-queuing.description")),
            null,
            s -> s.getMessaging().isActionBarQueueEnabled(),
            (s, value) -> s.getMessaging().setActionBarQueuingEnabled(value));

    public MessagingPreferencesMenu(ChestMenu parent, BuildPlayer player) {
        super(Strings.text("build.menu.preferences.messaging.messaging-preferences-menu.title"), ChestSize.FOUR);
        this.parent = parent;
        this.player = player;
    }

    @Override
    protected void registerButtons() {
        MessagingStorage storage = player.getCreativeStorage().getMessaging();

        Cycle<MessagingState> selfCycle = new Cycle<>(MessagingState.values());
        selfCycle.select(storage.getSelf());
        reg(11, (Function<Integer, ChestButton>) slot -> new CycleButton<>(selfCycle, slot)
                .withIcon(Material.POPPY)
                .withTitle(MiniText.mm(Strings.text("build.menu.preferences.messaging.messaging-preferences-menu.own.title")))
                .withDescription(MiniText.wrap(Strings.text("build.menu.preferences.messaging.messaging-preferences-menu.own.description")))
                .withOnClick((p, state) -> {
                    storage.setSelf(state);

                    player.sendPit(NamedTextColor.GREEN, Strings.text("build.menu.preferences.messaging.messaging-preferences-menu.pit.title"),
                            MiniText.mm(Strings.text("build.menu.preferences.messaging.messaging-preferences-menu.own.pit-message", "state", state.label())));
                }));

        Cycle<MessagingState> othersCycle = new Cycle<>(MessagingState.values());
        othersCycle.select(storage.getOthers());
        reg(13, (Function<Integer, ChestButton>) slot -> new CycleButton<>(othersCycle, slot)
                .withIcon(Material.ROSE_BUSH)
                .withTitle(MiniText.mm(Strings.text("build.menu.preferences.messaging.messaging-preferences-menu.others.title")))
                .withDescription(MiniText.wrap(Strings.text("build.menu.preferences.messaging.messaging-preferences-menu.others.description")))
                .withOnClick((p, state) -> {
                    storage.setOthers(state);

                    player.sendPit(NamedTextColor.GREEN, Strings.text("build.menu.preferences.messaging.messaging-preferences-menu.pit.title"),
                            MiniText.mm(Strings.text("build.menu.preferences.messaging.messaging-preferences-menu.others.pit-message", "state", state.label())));
                }));

        reg(15, (Function<Integer, ChestButton>) slot -> new PlayerStorageToggleButton(slot, ACTION_BAR_QUEUING));

        reg().goBack(parent);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
