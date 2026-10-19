package com.mythicmc.sandboxmc.build.tools.impl.erosion;

import com.mythicmc.sandboxmc.build.history.Change;
import com.mythicmc.sandboxmc.build.history.ChangeMeta;
import com.mythicmc.sandboxmc.build.jobs.BlocksWork;
import com.mythicmc.sandboxmc.build.masks.lookup.MaskLookup;
import com.mythicmc.sandboxmc.build.menu.preferences.common.snipeshape.SnipeShapePref;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.InputFmt;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.click.ToolClick;
import com.mythicmc.sandboxmc.build.tools.data.ToolDataDef;
import com.mythicmc.sandboxmc.build.tools.generics.snipe.SnipeWorkHandler;
import com.mythicmc.sandboxmc.build.tools.generics.snipe.SnipeWorkTool;
import com.mythicmc.sandboxmc.build.tools.impl.erosion.commands.ErosionItemCommand;
import com.mythicmc.sandboxmc.build.tools.impl.erosion.menu.ErosionToolMenu;
import com.mythicmc.sandboxmc.build.tools.impl.erosion.params.ErosionPreset;
import com.mythicmc.sandboxmc.build.tools.impl.erosion.work.ErosionGen;
import com.mythicmc.sandboxmc.build.tools.impl.erosion.work.ErosionWork;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.tools.snipe.ToolSnipe;
import com.mythicmc.sandboxmc.build.tools.snipe.prebuilt.BasicShapeSnipe;
import com.mythicmc.sandboxmc.build.tools.snipe.shape.SnipeShape;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.color.Color;
import net.minestom.server.command.builder.Command;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class ErosionTool extends CreativeTool<ErosionToolSettings, ErosionTool.Preferences> implements SnipeWorkTool<ErosionToolSettings> {
    private final SnipeWorkHandler<ErosionToolSettings, ErosionTool> snipeHandler;

    public ErosionTool() {
        super(CreativeToolType.EROSION, new ToolDataDef<>(ErosionToolSettings::new, ErosionToolSettings.class, Preferences::new, Preferences.class));
        this.snipeHandler = new SnipeWorkHandler<>(Strings.text("build.tools.impl.erosion.erosion-tool.job-title"), this);
    }

    @Override
    protected void handleUse(BuildPlayer player, ToolClick click) {
        snipeHandler.handleUse(player, click);
    }

    @Override
    public BlocksWork createWork(BuildPlayer player, ToolClick click, BlockVec targetPos, ErosionToolSettings settings) {
        boolean sphere = getPlayerBound(player).getSnipeShape() == SnipeShape.SPHERE;
        MaskLookup mask = player.computeMaskLookup();
        ErosionGen genSettings = settings.createGenSettings(targetPos, sphere, click.isLeftClick(), mask);
        return new ErosionWork(player.getInstance(), genSettings);
    }

    @Override
    public ChangeMeta createChangeMeta(BuildPlayer player, ToolClick click, ErosionToolSettings settings) {
        ErosionPreset preset = settings.getParams().getPreset();
        int radius = settings.getRadius();
        Component description;
        if (preset == null) {
            description = MiniText.mm(Strings.text("build.tools.impl.erosion.erosion-tool.change-meta.custom", "radius", radius));
        } else {
            description = MiniText.mm(Strings.text("build.tools.impl.erosion.erosion-tool.change-meta.preset", "preset", preset.getName(), "radius", radius));
        }

        String titleMm = click.isRightClick()
                ? Strings.text("build.tools.impl.erosion.erosion-tool.change-meta.title.erode")
                : Strings.text("build.tools.impl.erosion.erosion-tool.change-meta.title.anti-erode");

        return new ChangeMeta(toolType, titleMm, description,
                SoundEvent.ENTITY_ARMADILLO_BRUSH, 1.4);
    }

    @Override
    public void onJobComplete(BuildPlayer player, ToolClick click, ErosionToolSettings settings, Change change) {
        SnipeShape shape = getPlayerBound(player).getSnipeShape();
        int radius = settings.getRadius();
        ErosionPreset preset = settings.getParams().getPreset();
        if (preset == null) {
            player.broadcast().send(MsgCat.TOOL, NamedTextColor.WHITE, Strings.text("build.tools.impl.erosion.erosion-tool.complete.title"),
                    MiniText.mm(Strings.text("build.tools.impl.erosion.erosion-tool.complete.custom", "radius", radius, "shape", shape.label())));
        } else {
            player.broadcast().send(MsgCat.TOOL, NamedTextColor.WHITE, Strings.text("build.tools.impl.erosion.erosion-tool.complete.title"),
                    MiniText.mm(Strings.text("build.tools.impl.erosion.erosion-tool.complete.preset", "preset", preset.getName(), "radius", radius, "shape", shape.label())));
        }
        player.playSound(SoundEvent.ENTITY_ARMADILLO_BRUSH, Pitch.rng(1.1, 0.9));
    }

    @Override
    public @Nullable ToolSnipe<ErosionToolSettings> createSnipe(BuildPlayer player) {
        return new BasicShapeSnipe<>(player, this, Material.WHITE_STAINED_GLASS, new Color(246, 246, 246));
    }

    @Override
    public void openSettingsMenu(BuildPlayer player, ItemRef itemRef) {
        new ErosionToolMenu(player, this, itemRef).display(player.getPlayer());
    }

    @Override
    public Component renderName(ErosionToolSettings settings) {
        ErosionPreset preset = settings.getParams().getPreset();
        String presetName = preset == null ? Strings.text("build.tools.impl.erosion.erosion-tool.custom-label") : preset.getName();
        return MiniText.mm("<white>" + toolType.getDisplayName() + " (<aqua>" + presetName + "<white>)");
    }

    @Override
    public List<Command> createCommands() {
        return List.of(new ErosionItemCommand(this));
    }

    @Override
    public void writeUsage(List<Component> lore, ErosionToolSettings settings, Preferences preferences) {
        lore.add(MiniText.mm(Strings.text("build.tools.impl.erosion.erosion-tool.usage.erode.header", "icon", InputFmt.RIGHT_CLICK_GREEN)));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.erosion.erosion-tool.usage.erode.body")));
        lore.add(Component.empty());
        lore.add(MiniText.mm(Strings.text("build.tools.impl.erosion.erosion-tool.usage.reverse.header", "icon", InputFmt.LEFT_CLICK_GREEN)));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.erosion.erosion-tool.usage.reverse.body")));
    }

    public static class Preferences implements SnipeShapePref {
        private String snipeShape;

        @Override
        public SnipeShape getSnipeShape() {
            return SnipeShape.BY_DB_KEY.get(snipeShape, SnipeShape.SPHERE);
        }

        @Override
        public void setSnipeShape(SnipeShape shape) {
            this.snipeShape = shape.getDbKey();
        }
    }
}
