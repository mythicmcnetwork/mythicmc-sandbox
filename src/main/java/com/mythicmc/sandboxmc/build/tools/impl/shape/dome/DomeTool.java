package com.mythicmc.sandboxmc.build.tools.impl.shape.dome;

import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.history.Change;
import com.mythicmc.sandboxmc.build.history.ChangeMeta;
import com.mythicmc.sandboxmc.build.jobs.BlocksWork;
import com.mythicmc.sandboxmc.build.masks.lookup.MaskLookup;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.InputFmt;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.ToolSidebar;
import com.mythicmc.sandboxmc.build.tools.click.ToolClick;
import com.mythicmc.sandboxmc.build.tools.data.ToolDataDef;
import com.mythicmc.sandboxmc.build.tools.generics.ToolSoundCd;
import com.mythicmc.sandboxmc.build.tools.generics.snipe.SnipeWorkHandler;
import com.mythicmc.sandboxmc.build.tools.generics.snipe.SnipeWorkTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.dome.commands.DomeItemCommand;
import com.mythicmc.sandboxmc.build.tools.impl.shape.dome.menu.DomeToolMenu;
import com.mythicmc.sandboxmc.build.tools.impl.shape.dome.snipe.DomeSnipe;
import com.mythicmc.sandboxmc.build.tools.impl.shape.dome.work.DomeGenSettings;
import com.mythicmc.sandboxmc.build.tools.impl.shape.dome.work.DomeWork;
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

import static com.mythicmc.sandboxmc.build.tools.impl.shape.dome.DomeTool.Preferences;

public class DomeTool extends CreativeTool<DomeToolSettings, Preferences> implements SnipeWorkTool<DomeToolSettings> {
    public static final String ICON = "◠";
    public static final int DEFAULT_RADIUS = 5;

    private final SnipeWorkHandler<DomeToolSettings, DomeTool> snipeHandler;
    private final ToolSoundCd soundCd = new ToolSoundCd();

    public DomeTool() {
        super(CreativeToolType.DOME, new ToolDataDef<>(DomeToolSettings::new, DomeToolSettings.class, Preferences::new, Preferences.class));
        this.snipeHandler = new SnipeWorkHandler<>(Strings.text("build.tools.impl.shape.dome.dome-tool.job-title"), this);
    }

    @Override
    protected void handleUse(BuildPlayer player, ToolClick click) {
        snipeHandler.handleUse(player, click);
    }

    @Override
    public BlocksWork createWork(BuildPlayer player, ToolClick click, BlockVec targetPos, DomeToolSettings settings) {
        MaskLookup maskLookup = player.computeMaskLookup();
        DomeGenSettings genSettings = settings.createGenSettings(targetPos, maskLookup);
        return new DomeWork(player.getInstance(), genSettings);
    }

    @Override
    public ChangeMeta createChangeMeta(BuildPlayer player, ToolClick click, DomeToolSettings settings) {
        return new ChangeMeta(toolType, Strings.text("build.tools.impl.shape.dome.dome-tool.change-meta.title"),
                MiniText.mm(Strings.text("build.tools.impl.shape.dome.dome-tool.change-meta.desc", "radius", NumberFmt.NO_DECIMAL.format(settings.getRadius()))),
                SoundEvent.ENTITY_WARDEN_LISTENING, 1.4);
    }

    @Override
    public void onJobComplete(BuildPlayer player, ToolClick click, DomeToolSettings settings, Change change) {
        player.msg().send(MsgCat.TOOL,
                NamedTextColor.AQUA, Strings.text("build.tools.impl.shape.dome.dome-tool.subject"),
                MiniText.mm(Strings.text("build.tools.impl.shape.dome.dome-tool.details", "radius", NumberFmt.NO_DECIMAL.format(settings.getRadius()))));
        soundCd.play(player, click, SoundEvent.ENTITY_WARDEN_LISTENING, 1.4);
    }

    @Override
    public void writeUsage(List<Component> lore, DomeToolSettings settings, Preferences preferences) {
        lore.add(MiniText.mm(InputFmt.LEFT_CLICK_GREEN + Strings.text("build.tools.impl.shape.dome.dome-tool.usage.create")));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.shape.dome.dome-tool.usage.create-desc")));
    }

    @Override
    public @Nullable ToolSidebar<DomeToolSettings, Preferences> createSidebar() {
        return (player, settings, preferences) -> {
            Lore lore = new Lore();
            lore.add(MiniText.mm("<white>" + ICON + " " + toolType.getDisplayName()));
            lore.add(MiniText.mm(Strings.text("build.tools.impl.shape.dome.dome-tool.sidebar.radius", "radius", settings.getRadius())));
            List<String> properties = new ArrayList<>();
            if (settings.isHollow()) {
                properties.add(Strings.text("build.tools.impl.shape.dome.dome-tool.sidebar.hollow"));
            }
            if (!properties.isEmpty()) {
                lore.add(MiniText.mm("<dark_gray>" + String.join(", ", properties)));
            }
            return lore;
        };
    }

    @Override
    public List<Command> createCommands() {
        return List.of(new DomeItemCommand(this));
    }

    @Override
    public void openSettingsMenu(BuildPlayer player, ItemRef itemRef) {
        new DomeToolMenu(this, itemRef).display(player.getPlayer());
    }

    @Override
    public @Nullable ToolSnipe<DomeToolSettings> createSnipe(BuildPlayer player) {
        return new DomeSnipe(player, this);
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
