package com.mythicmc.sandboxmc.build.tools.impl.layer.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.listing.cycle.Cycle;
import com.mythicmc.sandboxmc.core.gui.listing.cycle.CycleButton;
import com.mythicmc.sandboxmc.build.menu.preferences.common.snipevisibility.SnipeVisibilityButton;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.ItemBoundNumberButton;
import com.mythicmc.sandboxmc.build.menu.preferences.numberinput.NumberInput;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.tools.impl.layer.LayerTool;
import com.mythicmc.sandboxmc.build.tools.impl.layer.params.LayerAxis;
import com.mythicmc.sandboxmc.build.tools.impl.layer.params.LayerShape;
import com.mythicmc.sandboxmc.build.tools.menus.CreativeToolMenu;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.build.tools.menus.ToolPatternSelectionButton;
import com.mythicmc.sandboxmc.build.tools.snipe.settings.menu.SnipeSettingsMenu;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;


public class LayerToolMenu extends CreativeToolMenu<LayerTool> {
    public static final NumberInput<LayerTool.Settings> RADIUS =  NumberInput.consumerInt(
            Material.NAUTILUS_SHELL, NamedTextColor.AQUA,
            Strings.text("build.tools.impl.layer.menu.layer-tool-menu.radius.title"),
            MiniText.wrap(Strings.text("build.tools.impl.layer.menu.layer-tool-menu.radius.description")),
            LayerTool.Settings.DEFAULT_RADIUS, 1, 384,
            LayerTool.Settings::getRadius, LayerTool.Settings::setRadius);

    public LayerToolMenu(LayerTool tool, ItemRef itemRef) {
        super(tool, itemRef);
    }

    @Override
    protected void registerButtons() {
        reg(10, (Integer slot) -> new ToolPatternSelectionButton(this, slot));
        reg(12, (Integer slot) -> new ItemBoundNumberButton<>(slot, this, RADIUS));

        LayerTool.Settings settings = tool.getItemBound(itemRef);

        Cycle<LayerAxis> axisCycle = new Cycle<>(LayerAxis.values());
        axisCycle.select(settings.getAxis());
        reg(14, (Integer slot) -> new CycleButton<>(axisCycle, slot)
                .withIcon(() -> axisCycle.getSelected().getIcon())
                .withTitle(MiniText.mm(Strings.text("build.tools.impl.layer.menu.layer-tool-menu.axis.title")))
                .withDescription(MiniText.wrap(Strings.text("build.tools.impl.layer.menu.layer-tool-menu.axis.description")))
                .withOnClick((p, axis) -> {
                    BuildPlayer player = BuildPlayer.of(p);
                    tool.editItemBound(player, itemRef, s -> s.setAxis(axis));

                    ToolDataType.ITEM_BOUND.sendMsg(player, MiniText.mm(Strings.text("build.tools.impl.layer.menu.layer-tool-menu.axis.set", "axis", String.valueOf(axis.label()))),
                            SoundEvent.BLOCK_BAMBOO_WOOD_TRAPDOOR_CLOSE, 0.65 + axis.ordinal() * 0.05);
                }));

        Cycle<LayerShape> shapeCycle = new Cycle<>(LayerShape.values());
        shapeCycle.select(settings.getShape());
        reg(16, (Integer slot) -> new CycleButton<>(shapeCycle, slot)
                .withIcon(Material.WARPED_FUNGUS)
                .withTitle(MiniText.mm(Strings.text("build.tools.impl.layer.menu.layer-tool-menu.shape.title")))
                .withDescription(MiniText.wrap(Strings.text("build.tools.impl.layer.menu.layer-tool-menu.shape.description")))
                .withOnClick((p, shape) -> {
                    BuildPlayer player = BuildPlayer.of(p);
                    tool.editItemBound(player, itemRef, s -> s.setShape(shape));

                    ToolDataType.ITEM_BOUND.sendMsg(player, MiniText.mm(Strings.text("build.tools.impl.layer.menu.layer-tool-menu.shape.set", "shape", String.valueOf(shape.label()))),
                            SoundEvent.ENTITY_MOOSHROOM_CONVERT, 1.8 + shape.ordinal() * 0.1, 0.5);
                }));

        reg(30, SnipeVisibilityButton::new);
        reg(32, new SnipeSettingsMenu(this));

    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
