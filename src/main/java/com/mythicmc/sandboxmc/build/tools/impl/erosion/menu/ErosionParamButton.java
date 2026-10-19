package com.mythicmc.sandboxmc.build.tools.impl.erosion.menu;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.legacy.NumberInput;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.legacy.NumberInputButton;
import com.mythicmc.sandboxmc.build.tools.impl.erosion.ErosionTool;
import com.mythicmc.sandboxmc.build.tools.impl.erosion.params.ErosionParams;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.item.Material;

import java.util.function.BiFunction;
import java.util.function.Function;


public class ErosionParamButton extends NumberInputButton {
    public ErosionParamButton(int slot, ErosionToolMenu menu, String label, Material icon, int max, Lore lore,
                              Function<ErosionParams, Double> get,
                              BiFunction<ErosionParams, Double, ErosionParams> edit) {
        super(slot, createInput(menu, label, icon, max, lore, get, edit));
    }

    @Override
    public Component getYourLine(BuildPlayer player, double playerValue) {
        return MiniText.mm(Strings.text("build.tools.impl.erosion.menu.erosion-param-button.setting-line", "value", formatValue(playerValue)));
    }

    private static NumberInput createInput(ErosionToolMenu menu, String label, Material icon, int max, Lore lore,
                                           Function<ErosionParams, Double> get,
                                           BiFunction<ErosionParams, Double, ErosionParams> edit) {
        ErosionTool tool = menu.getTool();
        ItemRef itemRef = menu.getItemRef();

        return new NumberInput(icon, NamedTextColor.AQUA, null,
                label, lore.asList(),
                null, ToolDataType.ITEM_BOUND,
                1, 1, max,
                _ -> get.apply(tool.getItemBound(itemRef).getParams()),
                (p, value) -> tool.editItemBound(p, itemRef, s -> {
                    ErosionParams params = s.getParams();
                    ErosionParams edited = edit.apply(params, value);
                    s.setParams(edited);
                }));
    }
}
