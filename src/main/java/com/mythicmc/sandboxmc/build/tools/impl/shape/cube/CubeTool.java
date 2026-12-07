package com.mythicmc.sandboxmc.build.tools.impl.shape.cube;

import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.history.Change;
import com.mythicmc.sandboxmc.build.history.ChangeMeta;
import com.mythicmc.sandboxmc.build.jobs.BlocksWork;
import com.mythicmc.sandboxmc.build.menu.preferences.common.snipevisibility.SnipeVisibilityPref;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.InputFmt;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.ToolSidebar;
import com.mythicmc.sandboxmc.build.tools.click.ToolClick;
import com.mythicmc.sandboxmc.build.tools.data.ToolDataDef;
import com.mythicmc.sandboxmc.build.tools.generics.snipe.SnipeWorkTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.cube.commands.CubeItemCommand;
import com.mythicmc.sandboxmc.build.tools.impl.shape.cube.menu.CubeToolMenu;
import com.mythicmc.sandboxmc.build.tools.snipe.BoxSnipe;
import net.minestom.server.item.Material;
import net.minestom.server.instance.block.Block;
import net.minestom.server.color.Color;
import net.minestom.server.collision.BoundingBox;
import com.mythicmc.sandboxmc.build.tools.impl.shape.cube.work.CubeGenSettings;
import com.mythicmc.sandboxmc.build.tools.impl.shape.cube.work.CubeWork;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.tools.snipe.ToolSnipe;
import com.mythicmc.sandboxmc.build.tools.snipe.settings.SnipeVisibility;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.command.builder.Command;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import static com.mythicmc.sandboxmc.build.tools.impl.shape.cube.CubeTool.Preferences;

public class CubeTool extends SnipeWorkTool<CubeToolSettings, Preferences> {
    public static final String ICON = "⬜";


    public CubeTool() {
        super(CreativeToolType.CUBE, new ToolDataDef<>(CubeToolSettings::new, CubeToolSettings.class, Preferences::new, Preferences.class), Strings.text("build.tools.impl.shape.cube.cube-tool.job-title"));
    }

    @Override
    public BlocksWork createWork(BuildPlayer player, ToolClick click, BlockVec targetPos, CubeToolSettings settings) {
        CubeGenSettings genSettings = settings.createGenSettings(targetPos, player.computeMaskLookup());
        return new CubeWork(player.getInstance(), genSettings);
    }

    @Override
    public ChangeMeta createChangeMeta(BuildPlayer player, ToolClick click, CubeToolSettings settings) {
        Vec dimensions = settings.getDimensions();
        boolean cube = settings.isCube();
        Component description = cube
                ? MiniText.mm(Strings.text("build.tools.impl.shape.cube.cube-tool.change-meta.cube-desc", "size", NumberFmt.NO_DECIMAL.format(dimensions.x())))
                : MiniText.mm(Strings.text("build.tools.impl.shape.cube.cube-tool.change-meta.cuboid-desc", "dims", fmtDimensions(dimensions)));
        return new ChangeMeta(toolType, Strings.text("build.tools.impl.shape.cube.cube-tool.change-meta.title"),
                description,
                SoundEvent.ITEM_ARMOR_EQUIP_TURTLE, 0.5);
    }

    @Override
    public void onJobComplete(BuildPlayer player, ToolClick click, CubeToolSettings settings, Change change) {
        Vec dimensions = settings.getDimensions();
        boolean cube = settings.isCube();
        String subject = cube ? Strings.text("build.tools.impl.shape.cube.cube-tool.subject.cube") : Strings.text("build.tools.impl.shape.cube.cube-tool.subject.cuboid");
        Component details = cube
                ? MiniText.mm(Strings.text("build.tools.impl.shape.cube.cube-tool.details.cube", "size", NumberFmt.NO_DECIMAL.format(dimensions.x())))
                : MiniText.mm(Strings.text("build.tools.impl.shape.cube.cube-tool.details.cuboid", "dims", fmtDimensions(dimensions)));

        player.broadcast().send(MsgCat.TOOL,
                NamedTextColor.GOLD, subject, details,
                SoundEvent.ITEM_ARMOR_EQUIP_TURTLE, 0.5);
    }

    @Override
    public void writeUsage(List<Component> lore, CubeToolSettings settings, Preferences preferences) {
        lore.add(MiniText.mm(InputFmt.LEFT_CLICK_GREEN + Strings.text("build.tools.impl.shape.cube.cube-tool.usage.create")));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.shape.cube.cube-tool.usage.create-desc")));
    }

    @Override
    public @Nullable ToolSidebar<CubeToolSettings, Preferences> createSidebar() {
        return (player, settings, preferences) -> {
            Lore lore = new Lore();
            lore.add(MiniText.mm("<white>" + ICON + " " + toolType.getDisplayName()));
            if (settings.hasCuboidButtons()) {
                lore.add(MiniText.mm(Strings.text("build.tools.impl.shape.cube.cube-tool.sidebar.size", "size", settings.getWidth())));
            } else {
                lore.add(MiniText.mm(Strings.text("build.tools.impl.shape.cube.cube-tool.sidebar.size", "size", fmtDimensions(settings.getDimensions()))));
            }
            List<String> properties = new ArrayList<>();
            if (settings.isHollow()) {
                properties.add(Strings.text("build.tools.impl.shape.cube.cube-tool.sidebar.hollow"));
            }
            if (!properties.isEmpty()) {
                lore.add(MiniText.mm("<dark_gray>" + String.join(", ", properties)));
            }
            return lore;
        };
    }

    private static String fmtDimensions(Vec dimensions) {
        return NumberFmt.NO_DECIMAL.format(dimensions.x())
                + "x" + NumberFmt.NO_DECIMAL.format(dimensions.y())
                + "x" + NumberFmt.NO_DECIMAL.format(dimensions.z());
    }

    @Override
    public List<Command> createCommands() {
        return List.of(new CubeItemCommand(this));
    }

    @Override
    public void openSettingsMenu(BuildPlayer player, ItemRef itemRef) {
        new CubeToolMenu(this, itemRef).display(player.getPlayer());
    }

    @Override
    public @Nullable ToolSnipe<CubeToolSettings> createSnipe(BuildPlayer player) {
        return new BoxSnipe<>(player, Material.BROWN_STAINED_GLASS, new Color(255, 170, 0), Block.ORANGE_STAINED_GLASS, new Color(247, 192, 84),
                (target, s) -> {
                    Vec dimensions = new Vec(s.getWidth(), s.getHeight(), s.getDepth());
                    return new BoundingBox(dimensions.x(), dimensions.y(), dimensions.z(),
                            target.asVec().sub(dimensions.mul(0.5).apply(Vec.Operator.FLOOR)));
                });
    }

    public static class Preferences implements SnipeVisibilityPref {
        private String snipeVisibility;

        @Override
        public SnipeVisibility getSnipeVisibility() {
            return SnipeVisibility.BY_DB_KEY.get(snipeVisibility, SnipeVisibility.GLOWING);
        }

        @Override
        public void setSnipeVisibility(SnipeVisibility visibility) {
            this.snipeVisibility = visibility.getDbKey();
        }
    }
}
