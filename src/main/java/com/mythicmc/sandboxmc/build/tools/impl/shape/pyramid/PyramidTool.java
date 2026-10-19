package com.mythicmc.sandboxmc.build.tools.impl.shape.pyramid;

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
import com.mythicmc.sandboxmc.build.tools.generics.snipe.SnipeWorkHandler;
import com.mythicmc.sandboxmc.build.tools.generics.snipe.SnipeWorkTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.pyramid.commands.PyramidItemCommand;
import com.mythicmc.sandboxmc.build.tools.impl.shape.pyramid.menu.PyramidToolMenu;
import com.mythicmc.sandboxmc.build.tools.impl.shape.pyramid.snipe.PyramidSnipe;
import com.mythicmc.sandboxmc.build.tools.impl.shape.pyramid.work.PyramidGenSettings;
import com.mythicmc.sandboxmc.build.tools.impl.shape.pyramid.work.PyramidWork;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.tools.snipe.ToolSnipe;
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
import java.util.concurrent.ThreadLocalRandom;

public class PyramidTool extends CreativeTool<PyramidToolSettings, PyramidTool.Preferences> implements SnipeWorkTool<PyramidToolSettings> {
    public static final String ICON = "⃤";

    private final SnipeWorkHandler<PyramidToolSettings, PyramidTool> snipeHandler;

    public PyramidTool() {
        super(CreativeToolType.PYRAMID, new ToolDataDef<>(PyramidToolSettings::new, PyramidToolSettings.class, Preferences::new, Preferences.class));
        this.snipeHandler = new SnipeWorkHandler<>(Strings.text("build.tools.impl.shape.pyramid.pyramid-tool.job-title"), this);
    }

    @Override
    protected void handleUse(BuildPlayer player, ToolClick click) {
        snipeHandler.handleUse(player, click);
    }

    @Override
    public BlocksWork createWork(BuildPlayer player, ToolClick click, BlockVec targetPos, PyramidToolSettings settings) {
        PyramidGenSettings genSettings = settings.createGenSettings(targetPos, player.computeMaskLookup());
        return new PyramidWork(player.getInstance(), genSettings);
    }

    @Override
    public ChangeMeta createChangeMeta(BuildPlayer player, ToolClick click, PyramidToolSettings settings) {
        return new ChangeMeta(toolType, Strings.text("build.tools.impl.shape.pyramid.pyramid-tool.change-meta.title"),
                MiniText.mm(Strings.text("build.tools.impl.shape.pyramid.pyramid-tool.change-meta.desc")),
                SoundEvent.ENTITY_LLAMA_SWAG, 1.9);
    }

    @Override
    public void onJobComplete(BuildPlayer player, ToolClick click, PyramidToolSettings settings, Change change) {
        if (ThreadLocalRandom.current().nextInt(9) == 0) {
            player.msg().send(MsgCat.TOOL,
                    NamedTextColor.YELLOW, Strings.text("build.tools.impl.shape.pyramid.pyramid-tool.subject"), MiniText.mm(Strings.text("build.tools.impl.shape.pyramid.pyramid-tool.details.joke")),
                    SoundEvent.ENTITY_LLAMA_SWAG, 1.9);
        } else {
            player.msg().send(MsgCat.TOOL,
                    NamedTextColor.YELLOW, Strings.text("build.tools.impl.shape.pyramid.pyramid-tool.subject"), MiniText.mm(Strings.text("build.tools.impl.shape.pyramid.pyramid-tool.details.steps", "steps", settings.getSteps())),
                    SoundEvent.ENTITY_LLAMA_SWAG, 1.9);
        }
    }

    @Override
    public @Nullable ToolSidebar<PyramidToolSettings, Preferences> createSidebar() {
        return (player, settings, preferences) -> {
            Lore lore = new Lore();
            lore.add(MiniText.mm("<white>" + ICON + " " + toolType.getDisplayName()));
            int ln = settings.getStepLength();
            int height = settings.getStepHeight();
            lore.add(MiniText.mm(Strings.text("build.tools.impl.shape.pyramid.pyramid-tool.sidebar.steps", "steps", settings.getSteps(), "length", ln, "height", height)));
            List<String> properties = new ArrayList<>();
            if (settings.isHollow()) {
                properties.add(Strings.text("build.tools.impl.shape.pyramid.pyramid-tool.sidebar.hollow"));
            }
            if (settings.isUpsideDown()) {
                properties.add(Strings.text("build.tools.impl.shape.pyramid.pyramid-tool.sidebar.upside-down"));
            }
            if (!properties.isEmpty()) {
                lore.add(MiniText.mm("<dark_gray>" + String.join(", ", properties)));
            }
            return lore;
        };
    }

    @Override
    public List<Command> createCommands() {
        return List.of(new PyramidItemCommand(this));
    }

    @Override
    public void writeUsage(List<Component> lore, PyramidToolSettings settings, Preferences preferences) {
        lore.add(MiniText.mm(InputFmt.LEFT_CLICK_GREEN + Strings.text("build.tools.impl.shape.pyramid.pyramid-tool.usage.create")));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.shape.pyramid.pyramid-tool.usage.create-desc")));
    }

    @Override
    public void openSettingsMenu(BuildPlayer player, ItemRef itemRef) {
        new PyramidToolMenu(this, itemRef).display(player.getPlayer());
    }

    @Override
    public @Nullable ToolSnipe<PyramidToolSettings> createSnipe(BuildPlayer player) {
        return new PyramidSnipe(player, this);
    }

    public static class Preferences {

    }
}
