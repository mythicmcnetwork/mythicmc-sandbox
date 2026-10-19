package com.mythicmc.sandboxmc.build.tools.impl.shape.cylinder;

import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.history.Change;
import com.mythicmc.sandboxmc.build.history.ChangeMeta;
import com.mythicmc.sandboxmc.build.jobs.BlocksWork;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.InputFmt;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.ToolSidebar;
import com.mythicmc.sandboxmc.build.tools.click.ToolClick;
import com.mythicmc.sandboxmc.build.tools.data.ToolDataDef;
import com.mythicmc.sandboxmc.build.tools.generics.snipe.SnipeWorkHandler;
import com.mythicmc.sandboxmc.build.tools.generics.snipe.SnipeWorkTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.cylinder.commands.CylinderItemCommand;
import com.mythicmc.sandboxmc.build.tools.impl.shape.cylinder.menu.CylinderToolMenu;
import com.mythicmc.sandboxmc.build.tools.impl.shape.cylinder.snipe.CylinderSnipe;
import com.mythicmc.sandboxmc.build.tools.impl.shape.cylinder.work.CylinderGenSettings;
import com.mythicmc.sandboxmc.build.tools.impl.shape.cylinder.work.CylinderWork;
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

import java.util.ArrayList;
import java.util.List;

import static com.mythicmc.sandboxmc.build.tools.impl.shape.cylinder.CylinderTool.Preferences;

public class CylinderTool extends CreativeTool<CylinderToolSettings, Preferences> implements SnipeWorkTool<CylinderToolSettings> {
    public static final String ICON = "⛁";

    public static final Color COLOR = new Color(88, 170, 134);
    public static final TextColor TEXT_COLOR = TextColor.color(88, 170, 134);

    private final SnipeWorkHandler<CylinderToolSettings, CylinderTool> snipeHandler;

    public CylinderTool() {
        super(CreativeToolType.CYLINDER, new ToolDataDef<>(CylinderToolSettings::new, CylinderToolSettings.class, Preferences::new, Preferences.class));
        this.snipeHandler = new SnipeWorkHandler<>(Strings.text("build.tools.impl.shape.cylinder.cylinder-tool.job-title"), this);
    }

    @Override
    protected void handleUse(BuildPlayer player, ToolClick click) {
        snipeHandler.handleUse(player, click);
    }

    @Override
    public BlocksWork createWork(BuildPlayer player, ToolClick click, BlockVec targetPos, CylinderToolSettings settings) {
        CylinderGenSettings genSettings = settings.createGenSettings(targetPos, player.computeMaskLookup());
        return new CylinderWork(player.getInstance(), genSettings);
    }

    @Override
    public ChangeMeta createChangeMeta(BuildPlayer player, ToolClick click, CylinderToolSettings settings) {
        return new ChangeMeta(toolType, "<" + TEXT_COLOR.asHexString() + ">" + Strings.text("build.tools.impl.shape.cylinder.cylinder-tool.change-meta.title"),
                MiniText.mm(Strings.text("build.tools.impl.shape.cylinder.cylinder-tool.change-meta.desc", "radius", settings.getRadius(), "thickness", settings.getThickness())),
                SoundEvent.ENTITY_COD_FLOP, 0.64);
    }

    @Override
    public void onJobComplete(BuildPlayer player, ToolClick click, CylinderToolSettings settings, Change change) {
        player.broadcast().send(MsgCat.TOOL,
                TEXT_COLOR, Strings.text("build.tools.impl.shape.cylinder.cylinder-tool.subject"),
                MiniText.mm(Strings.text("build.tools.impl.shape.cylinder.cylinder-tool.details", "radius", settings.getRadius(), "thickness", settings.getThickness())),
                SoundEvent.ENTITY_COD_FLOP, Pitch.rng(0.6, 0.2));
    }

    @Override
    public void writeUsage(List<Component> lore, CylinderToolSettings settings, Preferences preferences) {
        lore.add(MiniText.mm(InputFmt.LEFT_CLICK_GREEN + Strings.text("build.tools.impl.shape.cylinder.cylinder-tool.usage.create")));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.shape.cylinder.cylinder-tool.usage.create-desc")));
    }

    @Override
    public @Nullable ToolSidebar<CylinderToolSettings, Preferences> createSidebar() {
        return (player, settings, preferences) -> {
            Lore lore = new Lore();
            lore.add(MiniText.mm("<white>" + ICON + " " + toolType.getDisplayName()));
            lore.add(MiniText.mm(settings.isEven()
                    ? Strings.text("build.tools.impl.shape.cylinder.cylinder-tool.sidebar.radius.even", "radius", (int) settings.getRadius())
                    : Strings.text("build.tools.impl.shape.cylinder.cylinder-tool.sidebar.radius.odd", "radius", (int) settings.getRadius())));
            lore.add(MiniText.mm(Strings.text("build.tools.impl.shape.cylinder.cylinder-tool.sidebar.thickness", "thickness", (int) settings.getThickness())));
            List<String> properties = new ArrayList<>();
            if (settings.isHollow()) {
                properties.add(Strings.text("build.tools.impl.shape.cylinder.cylinder-tool.sidebar.hollow"));
            }
            if (!properties.isEmpty()) {
                lore.add(MiniText.mm("<dark_gray>" + String.join(", ", properties)));
            }
            return lore;
        };
    }

    @Override
    public List<Command> createCommands() {
        return List.of(new CylinderItemCommand(this));
    }

    @Override
    public void openSettingsMenu(BuildPlayer player, ItemRef itemRef) {
        new CylinderToolMenu(this, itemRef).display(player.getPlayer());
    }

    @Override
    public @Nullable ToolSnipe<CylinderToolSettings> createSnipe(BuildPlayer player) {
        return new CylinderSnipe(player, this);
    }

    public static class Preferences {
        private boolean animatePreview = true;

        public boolean isAnimatePreview() {
            return animatePreview;
        }

        public void setAnimatePreview(boolean animatePreview) {
            this.animatePreview = animatePreview;
        }
    }
}
