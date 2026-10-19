package com.mythicmc.sandboxmc.build.masks.impl.proximity.menu;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.masks.MaskWithData;
import com.mythicmc.sandboxmc.build.masks.impl.proximity.ProximityMask;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.legacy.NumberInput;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.legacy.NumberInputButton;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.item.Material;


public class ProximityRangeButton extends NumberInputButton {
    private final ProximityMaskMenu menu;

    public ProximityRangeButton(int slot, ProximityMaskMenu menu) {
        super(slot, createInput(menu));
        this.menu = menu;
    }

    @Override
    public Component getYourLine(BuildPlayer player, double playerValue) {
        return MiniText.mm(Strings.text("build.masks.impl.proximity.menu.proximity-range-button.your-line", "value", formatValue(playerValue)));
    }

    private static NumberInput createInput(ProximityMaskMenu menu) {
        MaskWithData<ProximityMask.Data> mask = menu.getMask();

        Lore lore = new Lore();
        lore.wrap(Strings.text("build.masks.impl.proximity.menu.proximity-range-button.lore.distance"));
        lore.wrap(Strings.text("build.masks.impl.proximity.menu.proximity-range-button.lore.manhattan"));

        return new NumberInput(
                Material.NAUTILUS_SHELL, NamedTextColor.AQUA, null,
                Strings.text("build.masks.impl.proximity.menu.proximity-range-button.name"),
                lore.asList(),
                null, ToolDataType.MASK_BOUND,
                1, 1, 4,
                _ -> (double) mask.data().getRange(),
                (player, value) -> {
                    mask.data().setRange(value.intValue());
                    menu.updateMaskAndDisplay(player, mask);
                }
        );
    }
}
