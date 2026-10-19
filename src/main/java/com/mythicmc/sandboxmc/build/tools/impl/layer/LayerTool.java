package com.mythicmc.sandboxmc.build.tools.impl.layer;

import com.mythicmc.sandboxmc.build.history.Change;
import com.mythicmc.sandboxmc.build.history.ChangeMeta;
import com.mythicmc.sandboxmc.build.jobs.BlocksWork;
import com.mythicmc.sandboxmc.build.masks.lookup.MaskLookup;
import com.mythicmc.sandboxmc.build.menu.preferences.common.radius.RadiusSettings;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.support.Axis;
import com.mythicmc.sandboxmc.core.gui.support.InputFmt;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.click.ToolClick;
import com.mythicmc.sandboxmc.build.tools.data.ItemBoundPattern;
import com.mythicmc.sandboxmc.build.tools.data.ToolDataDef;
import com.mythicmc.sandboxmc.build.tools.generics.ToolJobs;
import com.mythicmc.sandboxmc.build.tools.generics.ToolSoundCd;
import com.mythicmc.sandboxmc.build.tools.generics.snipe.SnipeWorkHandler;
import com.mythicmc.sandboxmc.build.tools.generics.snipe.SnipeWorkTool;
import com.mythicmc.sandboxmc.build.tools.impl.layer.commands.LayerItemCommand;
import com.mythicmc.sandboxmc.build.tools.impl.layer.menu.LayerToolMenu;
import com.mythicmc.sandboxmc.build.tools.impl.layer.params.LayerAxis;
import com.mythicmc.sandboxmc.build.tools.impl.layer.params.LayerShape;
import com.mythicmc.sandboxmc.build.tools.impl.layer.work.LayerChange;
import com.mythicmc.sandboxmc.build.tools.impl.layer.work.LayerGen;
import com.mythicmc.sandboxmc.build.tools.impl.layer.work.LayerWork;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.tools.snipe.ToolSnipe;
import com.mythicmc.sandboxmc.build.tools.snipe.prebuilt.BasicCuboidSnipe;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.minestom.server.command.builder.Command;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class LayerTool extends CreativeTool<LayerTool.Settings, LayerTool.Preferences> implements SnipeWorkTool<LayerTool.Settings> {
    private final SnipeWorkHandler<Settings, LayerTool> snipeHandler;
    private final ToolSoundCd soundCd = new ToolSoundCd();

    public static final TextColor COLOR = TextColor.color(219, 166, 185);

    public LayerTool() {
        super(CreativeToolType.LAYER, new ToolDataDef<>(Settings::new, Settings.class, Preferences::new, Preferences.class));
        this.snipeHandler = new SnipeWorkHandler<>(Strings.text("build.tools.impl.layer.layer-tool.job-title"), this);
    }

    @Override
    protected void handleUse(BuildPlayer player, ToolClick click) {
        snipeHandler.handleUse(player, click);
    }

    @Override
    public BlocksWork createWork(BuildPlayer player, ToolClick click, BlockVec targetPos, Settings settings) {
        MaskLookup mask = player.computeMaskLookup();
        CreativePattern pattern = settings.getPattern();
        Axis axis = settings.getAxis().computeAxis(player);
        LayerGen layerGen = new LayerGen(targetPos, mask, pattern, settings.getRadius(), axis, settings.getShape());
        return new LayerWork(player.getInstance(), layerGen);
    }

    @Override
    public ChangeMeta createChangeMeta(BuildPlayer player, ToolClick click, Settings settings) {
        int radius = settings.getRadius();
        Axis axis = settings.getAxis().computeAxis(player);
        return new ChangeMeta(toolType, Strings.text("build.tools.impl.layer.layer-tool.change-title", "color", COLOR.asHexString()),
                MiniText.mm(Strings.text("build.tools.impl.layer.layer-tool.change-description", "axis", axis.name(), "radius", radius)),
                SoundEvent.BLOCK_BEEHIVE_EXIT, 1.5);
    }

    @Override
    public void onJobComplete(BuildPlayer player, ToolClick click, Settings settings, Change change) {
        LayerChange layerChange = (LayerChange) change;

        int modified = layerChange.getAfter().count();
        String modifiedFmt = NumberFmt.NO_DECIMAL.format(modified);

        Axis axis = layerChange.getAxis();

        if (modified == 1) {
            player.broadcast().send(MsgCat.TOOL, COLOR, Strings.text("build.tools.impl.layer.layer-tool.done-title"), MiniText.mm(Strings.text("build.tools.impl.layer.layer-tool.done.one", "radius", NumberFmt.NO_DECIMAL.format(settings.getRadius()), "axis", axis.name(), "count", modifiedFmt)));
        } else {
            player.broadcast().send(MsgCat.TOOL, COLOR, Strings.text("build.tools.impl.layer.layer-tool.done-title"), MiniText.mm(Strings.text("build.tools.impl.layer.layer-tool.done.many", "radius", NumberFmt.NO_DECIMAL.format(settings.getRadius()), "axis", axis.name(), "count", modifiedFmt)));
        }
        soundCd.play(player, click, SoundEvent.BLOCK_BEEHIVE_EXIT, Pitch.rng(1.5, 0.1));
    }

    @Override
    public @Nullable ToolSnipe<Settings> createSnipe(BuildPlayer player) {
        return new BasicCuboidSnipe<>(player, Material.GRAY_STAINED_GLASS, COLOR, settings -> {
            BlockVec target = player.getSnipe().computeTarget();
            Axis axis = settings.getAxis().computeAxis(player);
            return LayerGen.computeBoundingBox(target, settings.getRadius(), axis);
        });
    }

    @Override
    public void writeUsage(List<Component> lore, Settings settings, Preferences preferences) {
        lore.add(MiniText.mm(InputFmt.CLICK_GREEN + Strings.text("build.tools.impl.layer.layer-tool.usage.label")));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.layer.layer-tool.usage.description")));
    }

    @Override
    public List<Command> createCommands() {
        return List.of(new LayerItemCommand(this));
    }

    @Override
    public void openSettingsMenu(BuildPlayer player, ItemRef itemRef) {
        new LayerToolMenu(this, itemRef).display(player.getPlayer());
    }

    public static class Settings implements ItemBoundPattern, RadiusSettings {
        public static final int DEFAULT_RADIUS = 4;

        private CreativePattern pattern = ToolJobs.stonePattern();
        private LayerAxis axis = LayerAxis.AUTO;
        private LayerShape shape = LayerShape.SQUARE;
        private int radius = DEFAULT_RADIUS;

        @Override
        public CreativePattern getPattern() {
            return pattern;
        }

        @Override
        public void setPattern(CreativePattern pattern) {
            this.pattern = pattern == null ? ToolJobs.stonePattern() : pattern;
        }

        public LayerAxis getAxis() {
            return axis;
        }

        public void setAxis(LayerAxis axis) {
            this.axis = axis == null ? LayerAxis.AUTO : axis;
        }

        public LayerShape getShape() {
            return shape;
        }

        public void setShape(LayerShape shape) {
            this.shape = shape == null ? LayerShape.SQUARE : shape;
        }

        @Override
        public int getRadius() {
            return radius;
        }

        @Override
        public void setRadius(int radius) {
            this.radius = radius;
        }
    }

    public static class Preferences {

    }
}
