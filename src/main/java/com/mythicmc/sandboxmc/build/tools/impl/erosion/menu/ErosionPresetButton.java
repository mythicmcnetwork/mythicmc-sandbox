package com.mythicmc.sandboxmc.build.tools.impl.erosion.menu;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.tools.impl.erosion.ErosionTool;
import com.mythicmc.sandboxmc.build.tools.impl.erosion.params.ErosionParams;
import com.mythicmc.sandboxmc.build.tools.impl.erosion.params.ErosionPreset;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.sound.SoundEvent;


public class ErosionPresetButton implements ChestButton {
    private final ErosionToolMenu menu;
    private final ErosionPreset preset;

    public ErosionPresetButton(ErosionToolMenu menu, ErosionPreset preset) {
        this.menu = menu;
        this.preset = preset;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);

        ErosionTool tool = menu.getTool();
        ItemRef itemRef = menu.getItemRef();
        tool.editItemBound(player, itemRef, settings -> settings.setParams(preset.getErosionParams()));

        player.msg().send(MsgCat.TOOL,
                NamedTextColor.WHITE, Strings.text("build.tools.impl.erosion.menu.erosion-preset-button.preset.title"),
                MiniText.mm(Strings.text("build.tools.impl.erosion.menu.erosion-preset-button.preset.set", "preset", preset.getName())),
                SoundEvent.ENTITY_ILLUSIONER_MIRROR_MOVE, 1.3 + 0.1 * preset.ordinal());
        player.closeInventory();
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm("<title>" + String.valueOf(preset.getName()));

        ErosionParams params = preset.getErosionParams();
        boolean selected = preset.matches(menu.getSettings().getParams());

        Lore lore = new Lore();
        lore.add(Strings.text("build.tools.impl.erosion.menu.erosion-preset-button.preset.header"));
        lore.addEmpty();
        lore.wrap("<gray>" + String.valueOf(preset.getDescription()));
        lore.addEmpty();
        lore.add(MiniText.mm(Strings.text("build.tools.impl.erosion.menu.erosion-preset-button.preset.faces", "count", params.erosionFaces())));
        lore.add(MiniText.mm(Strings.text("build.tools.impl.erosion.menu.erosion-preset-button.preset.iterations", "count", params.erosionIterations())));
        lore.add(MiniText.mm(Strings.text("build.tools.impl.erosion.menu.erosion-preset-button.preset.fill-faces", "count", params.fillFaces())));
        lore.add(MiniText.mm(Strings.text("build.tools.impl.erosion.menu.erosion-preset-button.preset.fill-iterations", "count", params.fillIterations())));
        lore.addEmpty();
        if (selected) {
            lore.add(Strings.text("build.tools.impl.erosion.menu.erosion-preset-button.preset.selected"));
        } else {
            lore.add(Strings.text("build.tools.impl.erosion.menu.erosion-preset-button.preset.select"));
        }

        ItemBuilder2 builder = MenuStack.of(preset.getIcon()).name(name).lore(lore);
        if (selected) {
            builder.glowing();
        }
        return builder.build();
    }
}
