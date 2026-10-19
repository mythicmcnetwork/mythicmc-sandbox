package com.mythicmc.sandboxmc.build.tools.snipe.settings.menu.anchors;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.build.menu.preferences.toggles.PlayerStorageToggle;
import com.mythicmc.sandboxmc.build.menu.preferences.toggles.PlayerStorageToggleButton;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.tools.snipe.settings.SnipePlayerStorage;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.List;
import java.util.function.Function;


public class RangeAnchorsMenu extends ChestMenu {
    private final ChestMenu parent;
    private final BuildPlayer player;

    public static final PlayerStorageToggle RANGE_SHORTCUT_ENABLED = new PlayerStorageToggle(
            Material.SOUL_CAMPFIRE, null, Strings.text("build.tools.snipe.settings.menu.anchors.range-anchors-menu.toggle.name"),
            MiniText.wrap(Strings.text("build.tools.snipe.settings.menu.anchors.range-anchors-menu.toggle.description")),
            null,
            storage -> storage.getSnipe().isRangeShortcutEnabled(),
            (storage, value) -> storage.getSnipe().setRangeShortcutEnabled(value));

    public RangeAnchorsMenu(ChestMenu parent, BuildPlayer player) {
        super(Strings.text("build.tools.snipe.settings.menu.anchors.range-anchors-menu.title"), ChestSize.FOUR);
        this.parent = parent;
        this.player = player;
    }

    @Override
    protected void registerButtons() {
        List<Double> anchors = player.getCreativeStorage().getSnipe().getRangeAnchors();

        for (int i = 0; i < anchors.size(); ++i) {
            double range = anchors.get(i);
            int slot = 10 + i;
            reg(slot, new RangeAnchorButton(this, i, range));
        }
        if (anchors.size() < SnipePlayerStorage.MAX_ANCHORS) {
            int lastSlot = 10 + anchors.size();
            reg(lastSlot, new AddRangeAnchorButton(this));
        }

        reg().goBack(parent);
        reg(size.bottomCenter() + 1, (Function<Integer, ChestButton>) slot -> new PlayerStorageToggleButton(slot, RANGE_SHORTCUT_ENABLED));
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
