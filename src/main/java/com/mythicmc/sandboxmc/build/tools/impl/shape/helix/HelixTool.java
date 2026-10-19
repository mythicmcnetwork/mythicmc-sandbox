package com.mythicmc.sandboxmc.build.tools.impl.shape.helix;

import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.history.Change;
import com.mythicmc.sandboxmc.build.history.ChangeMeta;
import com.mythicmc.sandboxmc.build.jobs.BlocksWork;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.InputFmt;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.ToolSidebar;
import com.mythicmc.sandboxmc.build.tools.click.ToolClick;
import com.mythicmc.sandboxmc.build.tools.data.ToolDataDef;
import com.mythicmc.sandboxmc.build.tools.generics.ToolSoundCd;
import com.mythicmc.sandboxmc.build.tools.generics.snipe.SnipeWorkHandler;
import com.mythicmc.sandboxmc.build.tools.generics.snipe.SnipeWorkTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.helix.commands.HelixItemCommand;
import com.mythicmc.sandboxmc.build.tools.impl.shape.helix.menu.HelixToolMenu;
import com.mythicmc.sandboxmc.build.tools.impl.shape.helix.snipe.HelixSnipe;
import com.mythicmc.sandboxmc.build.tools.impl.shape.helix.work.HelixWork;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.tools.snipe.ToolSnipe;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.minestom.server.color.Color;
import net.minestom.server.command.builder.Command;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.Nullable;

import java.util.List;

import static com.mythicmc.sandboxmc.build.tools.impl.shape.helix.HelixTool.Preferences;

public class HelixTool extends CreativeTool<HelixToolSettings, Preferences> implements SnipeWorkTool<HelixToolSettings> {
    public static final String ICON = "🌀";

    public static final Color COLOR = new Color(120, 220, 90);
    public static final TextColor TEXT_COLOR = TextColor.color(120, 220, 90);

    public static final int DEFAULT_RADIUS = 5;
    public static final int DEFAULT_STRETCH = 10;
    public static final int DEFAULT_HEIGHT = 20;
    public static final int DEFAULT_THICKNESS = 1;

    public static final int MAX_RADIUS = 64;
    public static final int MAX_STRETCH = 128;
    public static final int MAX_HEIGHT = 128;
    public static final int MAX_THICKNESS = 16;

    private final SnipeWorkHandler<HelixToolSettings, HelixTool> snipeHandler;
    private final ToolSoundCd soundCd = new ToolSoundCd();

    public HelixTool() {
        super(CreativeToolType.HELIX, new ToolDataDef<>(HelixToolSettings::new, HelixToolSettings.class, Preferences::new, Preferences.class));
        this.snipeHandler = new SnipeWorkHandler<>(Strings.text("build.tools.impl.shape.helix.helix-tool.job-name"), this);
    }

    @Override
    protected void handleUse(BuildPlayer player, ToolClick click) {
        snipeHandler.handleUse(player, click);
    }

    @Override
    public BlocksWork createWork(BuildPlayer player, ToolClick click, BlockVec targetPos, HelixToolSettings settings) {
        return new HelixWork(player.getInstance(), settings.createGenSettings(targetPos, player.computeMaskLookup(),
                settings.getRotationMode().axis(player, settings.getCustomAngle())));
    }

    @Override
    public ChangeMeta createChangeMeta(BuildPlayer player, ToolClick click, HelixToolSettings settings) {
        return new ChangeMeta(toolType, "<" + TEXT_COLOR.asHexString() + ">" + Strings.text("build.tools.impl.shape.helix.helix-tool.change.title"),
                MiniText.mm(Strings.text("build.tools.impl.shape.helix.helix-tool.change.description",
                        "radius", settings.getRadius(), "stretch", settings.getStretch(), "height", settings.getHeight())),
                SoundEvent.ITEM_TRIDENT_RIPTIDE_1, 1.4);
    }

    @Override
    public void onJobComplete(BuildPlayer player, ToolClick click, HelixToolSettings settings, Change change) {
        player.msg().send(MsgCat.TOOL,
                TEXT_COLOR, Strings.text("build.tools.impl.shape.helix.helix-tool.msg.title"),
                MiniText.mm(Strings.text("build.tools.impl.shape.helix.helix-tool.msg.description",
                        "radius", settings.getRadius(), "stretch", settings.getStretch(), "height", settings.getHeight())));
        soundCd.play(player, click, SoundEvent.ITEM_TRIDENT_RIPTIDE_1, 1.4);
    }

    @Override
    public void writeUsage(List<Component> lore, HelixToolSettings settings, Preferences preferences) {
        lore.add(MiniText.mm(InputFmt.LEFT_CLICK_GREEN + Strings.text("build.tools.impl.shape.helix.helix-tool.usage.create.label")));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.shape.helix.helix-tool.usage.create.description")));
    }

    @Override
    public @Nullable ToolSidebar<HelixToolSettings, Preferences> createSidebar() {
        return (player, settings, preferences) -> {
            Lore lore = new Lore();
            lore.add(MiniText.mm("<white>" + ICON + " " + toolType.getDisplayName()));
            lore.add(MiniText.mm(Strings.text("build.tools.impl.shape.helix.helix-tool.sidebar.shape",
                    "radius", settings.getRadius(), "stretch", settings.getStretch())));
            lore.add(MiniText.mm(Strings.text("build.tools.impl.shape.helix.helix-tool.sidebar.size",
                    "height", settings.getHeight(), "thickness", settings.getThickness())));
            return lore;
        };
    }

    @Override
    public List<Command> createCommands() {
        return List.of(new HelixItemCommand(this));
    }

    @Override
    public void openSettingsMenu(BuildPlayer player, ItemRef itemRef) {
        new HelixToolMenu(this, itemRef).display(player.getPlayer());
    }

    @Override
    public @Nullable ToolSnipe<HelixToolSettings> createSnipe(BuildPlayer player) {
        return new HelixSnipe(player);
    }

    public static class Preferences {}
}
