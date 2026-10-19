package com.mythicmc.sandboxmc.build.tools.impl.shape.spike;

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
import com.mythicmc.sandboxmc.build.tools.impl.shape.spike.commands.SpikeItemCommand;
import com.mythicmc.sandboxmc.build.tools.impl.shape.spike.menu.SpikeToolMenu;
import com.mythicmc.sandboxmc.build.tools.impl.shape.spike.snipe.SpikeSnipe;
import com.mythicmc.sandboxmc.build.tools.impl.shape.spike.work.SpikeGenSettings;
import com.mythicmc.sandboxmc.build.tools.impl.shape.spike.work.SpikeWork;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.tools.snipe.ToolSnipe;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.minestom.server.command.builder.Command;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import static com.mythicmc.sandboxmc.build.tools.impl.shape.spike.SpikeTool.Preferences;

public class SpikeTool extends CreativeTool<SpikeToolSettings, Preferences> implements SnipeWorkTool<SpikeToolSettings> {
    public static final String ICON = "▲";
    public static final TextColor TEXT_COLOR = NamedTextColor.GOLD;

    private final SnipeWorkHandler<SpikeToolSettings, SpikeTool> snipeHandler;
    private final ToolSoundCd soundCd = new ToolSoundCd();

    public SpikeTool() {
        super(CreativeToolType.SPIKE, new ToolDataDef<>(SpikeToolSettings::new, SpikeToolSettings.class, Preferences::new, Preferences.class));
        this.snipeHandler = new SnipeWorkHandler<>(Strings.text("build.tools.impl.shape.spike.spike-tool.job-title"), this);
    }

    @Override
    protected void handleUse(BuildPlayer player, ToolClick click) {
        snipeHandler.handleUse(player, click);
    }

    @Override
    public BlocksWork createWork(BuildPlayer player, ToolClick click, BlockVec targetPos, SpikeToolSettings settings) {
        MaskLookup maskLookup = player.computeMaskLookup();
        SpikeGenSettings genSettings = settings.createGenSettings(targetPos, maskLookup, resolveAxis(settings, player));
        return new SpikeWork(player.getInstance(), genSettings);
    }

    public static Vec resolveAxis(SpikeToolSettings settings, BuildPlayer player) {
        return settings.getRotationMode().axis(player, settings.getCustomAngle());
    }

    @Override
    public ChangeMeta createChangeMeta(BuildPlayer player, ToolClick click, SpikeToolSettings settings) {
        return new ChangeMeta(toolType, Strings.text("build.tools.impl.shape.spike.spike-tool.change-meta.title"),
                MiniText.mm(Strings.text("build.tools.impl.shape.spike.spike-tool.change-meta.desc", "radius", NumberFmt.NO_DECIMAL.format(settings.getRadius()))),
                SoundEvent.BLOCK_POINTED_DRIPSTONE_LAND, 1.4);
    }

    @Override
    public void onJobComplete(BuildPlayer player, ToolClick click, SpikeToolSettings settings, Change change) {
        player.msg().send(MsgCat.TOOL,
                NamedTextColor.GOLD, Strings.text("build.tools.impl.shape.spike.spike-tool.subject"),
                MiniText.mm(Strings.text("build.tools.impl.shape.spike.spike-tool.details", "radius", NumberFmt.NO_DECIMAL.format(settings.getRadius()), "height", NumberFmt.NO_DECIMAL.format(settings.getHeight()))));
        soundCd.play(player, click, SoundEvent.BLOCK_POINTED_DRIPSTONE_LAND, 1.4);
    }

    @Override
    public void writeUsage(List<Component> lore, SpikeToolSettings settings, Preferences preferences) {
        lore.add(MiniText.mm(InputFmt.LEFT_CLICK_GREEN + Strings.text("build.tools.impl.shape.spike.spike-tool.usage.create")));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.shape.spike.spike-tool.usage.create-desc")));
    }

    @Override
    public @Nullable ToolSidebar<SpikeToolSettings, Preferences> createSidebar() {
        return (player, settings, preferences) -> {
            Lore lore = new Lore();
            lore.add(MiniText.mm("<white>" + ICON + " " + toolType.getDisplayName()));
            lore.add(MiniText.mm(Strings.text("build.tools.impl.shape.spike.spike-tool.sidebar.stats",
                    "radius", (int) settings.getRadius(), "height", (int) settings.getHeight(), "chunkiness", (int) settings.getChunkiness())));
            List<String> properties = new ArrayList<>();
            if (settings.isHollow()) {
                properties.add(Strings.text("build.tools.impl.shape.spike.spike-tool.sidebar.hollow"));
            }
            if (!properties.isEmpty()) {
                lore.add(MiniText.mm("<dark_gray>" + String.join(", ", properties)));
            }
            return lore;
        };
    }

    @Override
    public List<Command> createCommands() {
        return List.of(new SpikeItemCommand(this));
    }

    @Override
    public void openSettingsMenu(BuildPlayer player, ItemRef itemRef) {
        new SpikeToolMenu(this, itemRef).display(player.getPlayer());
    }

    @Override
    public @Nullable ToolSnipe<SpikeToolSettings> createSnipe(BuildPlayer player) {
        return new SpikeSnipe(player, this);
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
