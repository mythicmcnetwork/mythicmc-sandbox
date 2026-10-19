package com.mythicmc.sandboxmc.build.tools.impl.laser;

import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.history.ChangeMeta;
import com.mythicmc.sandboxmc.build.history.OngoingChange;
import com.mythicmc.sandboxmc.build.history.audit.BuildAudit;
import com.mythicmc.sandboxmc.build.jobs.BlocksJob;
import com.mythicmc.sandboxmc.build.masks.lookup.MaskLookup;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.impl.SingleBlockPattern;
import com.mythicmc.sandboxmc.core.gui.support.InputFmt;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.ToolSidebar;
import com.mythicmc.sandboxmc.build.tools.click.ToolClick;
import com.mythicmc.sandboxmc.build.tools.data.ToolDataDef;
import com.mythicmc.sandboxmc.build.tools.impl.laser.commands.LaserItemCommand;
import com.mythicmc.sandboxmc.build.tools.impl.laser.menu.LaserToolMenu;
import com.mythicmc.sandboxmc.build.tools.impl.laser.mode.LaserModeType;
import com.mythicmc.sandboxmc.build.tools.impl.laser.snipe.LaserSnipe;
import com.mythicmc.sandboxmc.build.tools.impl.laser.work.LaserGenSettings;
import com.mythicmc.sandboxmc.build.tools.impl.laser.work.LaserWork;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.tools.snipe.ToolSnipe;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.color.Color;
import net.minestom.server.command.builder.Command;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.item.ItemStack;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class LaserTool extends CreativeTool<LaserToolSettings, LaserTool.Preferences> {
    public static final String ICON = "/";
    public static final Color COLOR = new Color(255, 0, 0);

    public LaserTool() {
        super(CreativeToolType.LASER, new ToolDataDef<>(LaserToolSettings::new, LaserToolSettings.class, Preferences::new, Preferences.class));
    }

    @Override
    protected void handleUse(BuildPlayer player, ToolClick click) {
        CreativeInstance instance = player.getInstance();

        Vec start = player.getEyePosition().asVec();
        Vec end = player.getPointInFront(player.getSnipe().getRange());

        if (instance.isOutOfBounds(start) || instance.isOutOfBounds(end)) {
            player.sendOutOfBoundsMessage();
            return;
        }

        ItemStack inHand = player.getItemInMainHand();
        LaserToolSettings toolSettings = getItemBound(inHand);

        CreativePattern pattern = toolSettings.getPattern();
        boolean airPattern = pattern instanceof SingleBlockPattern single && single.getBlock().isAir();

        boolean ignoreBlocks = player.getCreativeStorage().getSnipe().isIgnoreBlocks()
                               || airPattern;

        MaskLookup mask = player.computeMaskLookup();
        LaserGenSettings genSettings = toolSettings.createGenSettings(start, end, ignoreBlocks, mask);
        LaserModeType mode = genSettings.mode();
        int length = (int) Math.round(end.distance(start));

        LaserWork work = new LaserWork(instance, genSettings);
        BlocksJob blocksJob = instance.getJobQueue().trySubmit(Strings.text("build.tools.impl.laser.laser-tool.sniping.title", "mode", mode.label()), toolType, player, work);
        if (blocksJob == null) {
            return;
        }

        ChangeMeta changeMeta = new ChangeMeta(toolType, Strings.text("build.tools.impl.laser.laser-tool.sniping.title", "mode", mode.label()),
                MiniText.mm(Strings.text("build.tools.impl.laser.laser-tool.sniping.description", "mode", mode.label().toLowerCase(), "radius", NumberFmt.NO_DECIMAL.format(genSettings.radius()), "length", length)),
                SoundEvent.BLOCK_END_PORTAL_FRAME_FILL, 0.6);
        player.getHistory().add(OngoingChange.fromJob(blocksJob, changeMeta));
        BuildAudit.edit(player, changeMeta);
        blocksJob.future().thenAccept(report -> {
            if (report.cancelled()) return;

            player.msg().send(MsgCat.TOOL,
                    NamedTextColor.RED, Strings.text("build.tools.impl.laser.laser-tool.done-title"), MiniText.mm(Strings.text("build.tools.impl.laser.laser-tool.done.description", "mode", mode.label(), "radius", NumberFmt.NO_DECIMAL.format(toolSettings.getRadius()), "length", length)),
                    SoundEvent.BLOCK_END_PORTAL_FRAME_FILL, Pitch.rng(0.5, 0.3));

            if (report.hadOutOfBounds()) {
                player.sendPit(NamedTextColor.RED, Strings.text("build.tools.impl.laser.laser-tool.out-of-bounds.title"), MiniText.mm(Strings.text("build.tools.impl.laser.laser-tool.out-of-bounds.message")));
            }
        });
    }

    @Override
    public List<Command> createCommands() {
        return List.of(new LaserItemCommand(this));
    }

    @Override
    public void writeUsage(List<Component> lore, LaserToolSettings settings, Preferences preferences) {
        lore.add(MiniText.mm(InputFmt.LEFT_CLICK_GREEN + Strings.text("build.tools.impl.laser.laser-tool.usage.label")));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.laser.laser-tool.usage.description")));
    }

    @Override
    public @Nullable ToolSnipe<LaserToolSettings> createSnipe(BuildPlayer player) {
        return new LaserSnipe(player, this);
    }

    @Override
    public @Nullable ToolSidebar<LaserToolSettings, Preferences> createSidebar() {
        return new LaserSidebar();
    }

    @Override
    public void openSettingsMenu(BuildPlayer player, ItemRef itemRef) {
        new LaserToolMenu(this, itemRef).display(player.getPlayer());
    }

    public static class Preferences {

    }
}
