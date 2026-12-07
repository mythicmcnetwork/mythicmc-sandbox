package com.mythicmc.sandboxmc.build.tools.impl.shape.walls;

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
import com.mythicmc.sandboxmc.build.tools.impl.shape.walls.commands.WallsItemCommand;
import com.mythicmc.sandboxmc.build.tools.impl.shape.walls.menu.WallsToolMenu;
import com.mythicmc.sandboxmc.build.tools.snipe.BoxSnipe;
import net.minestom.server.item.Material;
import net.minestom.server.instance.block.Block;
import net.minestom.server.color.Color;
import net.minestom.server.collision.BoundingBox;
import com.mythicmc.sandboxmc.build.tools.impl.shape.walls.work.WallsGenSettings;
import com.mythicmc.sandboxmc.build.tools.impl.shape.walls.work.WallsWork;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.tools.snipe.ToolSnipe;
import com.mythicmc.sandboxmc.build.tools.snipe.settings.SnipeVisibility;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.command.builder.Command;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import static com.mythicmc.sandboxmc.build.tools.impl.shape.walls.WallsTool.Preferences;

public class WallsTool extends SnipeWorkTool<WallsToolSettings, Preferences> {
    public static final String ICON = "▤";


    public WallsTool() {
        super(CreativeToolType.WALLS, new ToolDataDef<>(WallsToolSettings::new, WallsToolSettings.class, Preferences::new, Preferences.class), Strings.text("build.tools.impl.shape.walls.walls-tool.job-name"));
    }

    @Override
    public BlocksWork createWork(BuildPlayer player, ToolClick click, BlockVec targetPos, WallsToolSettings settings) {
        WallsGenSettings genSettings = settings.createGenSettings(targetPos, player.computeMaskLookup());
        return new WallsWork(player.getInstance(), genSettings);
    }

    @Override
    public ChangeMeta createChangeMeta(BuildPlayer player, ToolClick click, WallsToolSettings settings) {
        return new ChangeMeta(toolType, Strings.text("build.tools.impl.shape.walls.walls-tool.change.title"),
                MiniText.mm(Strings.text("build.tools.impl.shape.walls.walls-tool.change.description",
                        "footprint", fmtFootprint(settings),
                        "height", NumberFmt.NO_DECIMAL.format(settings.getHeight()))),
                SoundEvent.BLOCK_STONE_PLACE, 0.6);
    }

    @Override
    public void onJobComplete(BuildPlayer player, ToolClick click, WallsToolSettings settings, Change change) {
        player.broadcast().send(MsgCat.TOOL,
                NamedTextColor.GOLD, Strings.text("build.tools.impl.shape.walls.walls-tool.msg.title"),
                MiniText.mm(Strings.text("build.tools.impl.shape.walls.walls-tool.msg.description",
                        "footprint", fmtFootprint(settings),
                        "height", NumberFmt.NO_DECIMAL.format(settings.getHeight()))),
                SoundEvent.BLOCK_STONE_PLACE, 0.6);
    }

    private static String fmtFootprint(WallsToolSettings settings) {
        return NumberFmt.NO_DECIMAL.format(settings.getWidth())
                + "x" + NumberFmt.NO_DECIMAL.format(settings.getDepth());
    }

    @Override
    public void writeUsage(List<Component> lore, WallsToolSettings settings, Preferences preferences) {
        lore.add(MiniText.mm(InputFmt.LEFT_CLICK_GREEN + Strings.text("build.tools.impl.shape.walls.walls-tool.usage.build.label")));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.shape.walls.walls-tool.usage.build.description")));
    }

    @Override
    public @Nullable ToolSidebar<WallsToolSettings, Preferences> createSidebar() {
        return (player, settings, preferences) -> {
            Lore lore = new Lore();
            lore.add(MiniText.mm("<white>" + ICON + " " + toolType.getDisplayName()));
            lore.add(MiniText.mm(Strings.text("build.tools.impl.shape.walls.walls-tool.sidebar.stats",
                    "footprint", fmtFootprint(settings), "height", settings.getHeight())));
            List<String> properties = new ArrayList<>();
            if (settings.isFloor()) {
                properties.add(Strings.text("build.tools.impl.shape.walls.walls-tool.sidebar.property.floor"));
            }
            if (settings.isRoof()) {
                properties.add(Strings.text("build.tools.impl.shape.walls.walls-tool.sidebar.property.roof"));
            }
            if (!properties.isEmpty()) {
                lore.add(MiniText.mm("<dark_gray>" + String.join(", ", properties)));
            }
            return lore;
        };
    }

    @Override
    public List<Command> createCommands() {
        return List.of(new WallsItemCommand(this));
    }

    @Override
    public void openSettingsMenu(BuildPlayer player, ItemRef itemRef) {
        new WallsToolMenu(this, itemRef).display(player.getPlayer());
    }

    @Override
    public @Nullable ToolSnipe<WallsToolSettings> createSnipe(BuildPlayer player) {
        return new BoxSnipe<>(player, Material.BROWN_STAINED_GLASS, new Color(255, 170, 0), Block.ORANGE_STAINED_GLASS, new Color(247, 192, 84),
                (target, s) -> new BoundingBox(s.getWidth(), s.getHeight(), s.getDepth(),
                        target.asVec().sub(Math.floor(s.getWidth() / 2.0), 0, Math.floor(s.getDepth() / 2.0))));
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
