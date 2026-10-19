package com.mythicmc.sandboxmc.build.tools.impl.erosion.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.menu.preferences.common.snipeshape.SnipeShapeButton;
import com.mythicmc.sandboxmc.build.menu.preferences.common.snipevisibility.SnipeVisibilityButton;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.ItemBoundNumberButton;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.NumberInput;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.tools.impl.erosion.ErosionTool;
import com.mythicmc.sandboxmc.build.tools.impl.erosion.ErosionToolSettings;
import com.mythicmc.sandboxmc.build.tools.impl.erosion.params.ErosionPreset;
import com.mythicmc.sandboxmc.build.tools.impl.erosion.work.ErosionGen;
import com.mythicmc.sandboxmc.build.tools.menus.CreativeToolMenu;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.tools.snipe.settings.menu.SnipeSettingsMenu;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.item.Material;


public class ErosionToolMenu extends CreativeToolMenu<ErosionTool> {
    private final BuildPlayer player;

    public static final NumberInput<ErosionToolSettings> RADIUS = NumberInput.consumerInt(
            Material.NAUTILUS_SHELL, NamedTextColor.AQUA,
            Strings.text("build.tools.impl.erosion.menu.erosion-tool-menu.radius.title"),
            MiniText.wrap(Strings.text("build.tools.impl.erosion.menu.erosion-tool-menu.radius.description")),
            ErosionGen.DEFAULT_RADIUS, 1, ErosionGen.MAX_RADIUS,
            ErosionToolSettings::getRadius, ErosionToolSettings::setRadius);

    public ErosionToolMenu(BuildPlayer player, ErosionTool tool, ItemRef itemRef) {
        super(tool, itemRef);
        this.player = player;
    }

    public ErosionToolSettings getSettings() {
        return tool.getItemBound(itemRef);
    }

    @Override
    protected void registerButtons() {
        ErosionPreset[] presets = ErosionPreset.values();
        int[] layout = { 10, 11, 12, 19, 20, 21 };
        for (int i = 0; i < Math.min(layout.length, presets.length); ++i) {
            int slot = layout[i];
            ErosionPreset preset = presets[i];
            reg(slot, new ErosionPresetButton(this, preset));
        }

        reg(15, (Integer slot) -> new ErosionParamButton(slot, this,
                Strings.text("build.tools.impl.erosion.menu.erosion-tool-menu.erosion-faces.title"), Material.CHISELED_SANDSTONE, 6,
                new Lore().wrap(Strings.text("build.tools.impl.erosion.menu.erosion-tool-menu.erosion-faces.description")),
                s -> (double) s.erosionFaces(),
                (s, value) -> s.withErosionFaces(value.intValue())));

        reg(16, (Integer slot) -> new ErosionParamButton(slot, this,
        Strings.text("build.tools.impl.erosion.menu.erosion-tool-menu.erosion-iterations.title"), Material.SANDSTONE_WALL, 4,
                new Lore().wrap(Strings.text("build.tools.impl.erosion.menu.erosion-tool-menu.erosion-iterations.description")),
                s -> (double) s.erosionIterations(),
                (s, value) -> s.withErosionIterations(value.intValue())));

        reg(24, (Integer slot) -> new ErosionParamButton(slot, this,
                Strings.text("build.tools.impl.erosion.menu.erosion-tool-menu.fill-faces.title"), Material.JUNGLE_LOG, 6,
                new Lore().wrap(Strings.text("build.tools.impl.erosion.menu.erosion-tool-menu.fill-faces.description")),
                s -> (double) s.fillFaces(),
                (s, value) -> s.withFillFaces(value.intValue())));

        reg(25, (Integer slot) -> new ErosionParamButton(slot, this,
                Strings.text("build.tools.impl.erosion.menu.erosion-tool-menu.fill-iterations.title"), Material.JUNGLE_FENCE, 4,
                new Lore().wrap(Strings.text("build.tools.impl.erosion.menu.erosion-tool-menu.fill-iterations.description")),
                s -> (double) s.fillIterations(),
                (s, value) -> s.withFillIterations(value.intValue())));

        reg(37, (Integer slot) -> new ItemBoundNumberButton<>(slot, this, RADIUS).withShortHand(Strings.text("build.tools.impl.erosion.menu.erosion-tool-menu.radius.short-hand")));

        reg(39, (Integer slot) -> new SnipeShapeButton(slot, tool, player));
        reg(41, SnipeVisibilityButton::new);

        reg(43, new SnipeSettingsMenu(this));

    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
