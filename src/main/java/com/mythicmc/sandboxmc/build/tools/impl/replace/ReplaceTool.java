package com.mythicmc.sandboxmc.build.tools.impl.replace;

import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.history.ChangeMeta;
import com.mythicmc.sandboxmc.build.history.OngoingChange;
import com.mythicmc.sandboxmc.build.history.audit.BuildAudit;
import com.mythicmc.sandboxmc.build.history.builtin.ApplyVolumeChange;
import com.mythicmc.sandboxmc.build.jobs.BlocksJob;
import com.mythicmc.sandboxmc.build.jobs.work.cuboid.ReplaceWork;
import com.mythicmc.sandboxmc.build.menu.masks.MasksSelectionMenu;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.PatternContext;
import com.mythicmc.sandboxmc.build.selection.TwoCuboidSelection;
import com.mythicmc.sandboxmc.core.gui.support.InputFmt;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.support.io.MinecraftInputStream;
import com.mythicmc.sandboxmc.build.support.io.MinecraftOutputStream;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.click.ToolClick;
import com.mythicmc.sandboxmc.build.tools.data.ToolDataDef;
import com.mythicmc.sandboxmc.build.tools.generics.ToolMessages;
import com.mythicmc.sandboxmc.build.tools.impl.replace.commands.ReplaceCommand;
import com.mythicmc.sandboxmc.build.tools.impl.replace.commands.ReplaceItemCommand;
import com.mythicmc.sandboxmc.build.tools.impl.replace.menu.ReplaceToolMenu;
import com.mythicmc.sandboxmc.build.tools.impl.replace.replacementconfig.ReplacementConfig;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.command.builder.Command;
import net.minestom.server.sound.SoundEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.List;

public class ReplaceTool extends CreativeTool<ReplaceTool.Settings, ReplaceTool.Preferences> {
    private static final Logger LOG = LoggerFactory.getLogger(ReplaceTool.class);

    public ReplaceTool() {
        super(CreativeToolType.REPLACE, new ToolDataDef<>(Settings::new, Settings.class, Preferences::new, Preferences.class));
    }

    @Override
    protected void handleUse(BuildPlayer player, ToolClick click) {
        Settings settings = getItemBound(click.getItem());
        if (settings.replacement == null) {
            ToolMessages.sendRequireConfiguration(player);
            return;
        }

        ReplacementConfig replacementConfig;
        try {
            replacementConfig = MinecraftInputStream.fromBytes(settings.replacement, ReplacementConfig.CODEC);
        } catch (Throwable t) {
            LOG.error("Error loading block replacements", t);
            player.sendPit(NamedTextColor.DARK_RED, Strings.text("build.tools.impl.replace.replace-tool.error-title"), MiniText.mm(Strings.text("build.tools.impl.replace.replace-tool.error.read-config")));
            return;
        }

        replaceSelection(player, replacementConfig);
    }

    public void replaceSelection(BuildPlayer player, ReplacementConfig replacementConfig) {
        if (!(player.getSelection() instanceof TwoCuboidSelection completeSelection)) {
            ToolMessages.sendRequireSelection(player);
            return;
        }

        CreativeInstance instance = player.getInstance();
        BoundingBox cuboid = completeSelection.getCuboid();

        PatternContext patternContext = PatternContext.of(cuboid);
        ReplaceWork work = new ReplaceWork(instance, cuboid, (inst, pos, existing) -> {
            if (!completeSelection.contains(pos)) return null;
            CreativePattern replacementPattern = replacementConfig.get(existing);
            return replacementPattern == null ? null : replacementPattern.computeBlock(inst, pos, patternContext);
        });
        BlocksJob blocksJob = instance.getJobQueue().trySubmit(Strings.text("build.tools.impl.replace.replace-tool.job-title"), toolType, player, work);
        if (blocksJob == null) {
            return;
        }

        ChangeMeta changeMeta = new ChangeMeta(toolType, Strings.text("build.tools.impl.replace.replace-tool.change-title"),
                MiniText.mm(Strings.text("build.tools.impl.replace.replace-tool.change-description")),
                SoundEvent.BLOCK_BUBBLE_COLUMN_UPWARDS_INSIDE, 1.2);
        player.getHistory().add(OngoingChange.fromJob(blocksJob, changeMeta));
        BuildAudit.edit(player, changeMeta);
        blocksJob.future().thenAccept(report -> {
            if (report.cancelled()) return;

            ApplyVolumeChange change = (ApplyVolumeChange) report.change();
            int changedBlocks = change.getAfter().count();
            String changedBlocksFmt = NumberFmt.NO_DECIMAL.format(changedBlocks);

            Component contents = changedBlocks == 1
                    ? MiniText.mm(Strings.text("build.tools.impl.replace.replace-tool.done.one", "count", changedBlocksFmt))
                    : MiniText.mm(Strings.text("build.tools.impl.replace.replace-tool.done.many", "count", changedBlocksFmt));

            player.broadcast().send(MsgCat.TOOL,
                    NamedTextColor.LIGHT_PURPLE, Strings.text("build.tools.impl.replace.replace-tool.done-title"), contents,
                    SoundEvent.BLOCK_BUBBLE_COLUMN_UPWARDS_INSIDE, Pitch.rng(1.2, 0.5));
        });
    }

    @Override
    public void openSettingsMenu(BuildPlayer player, ItemRef itemRef) {
        new ReplaceToolMenu(this, itemRef).display(player.getPlayer());
    }

    @Override
    public List<Command> createCommands() {
        return Arrays.asList(
                new ReplaceCommand(this),
                new ReplaceItemCommand(this)
        );
    }

    @Override
    public void writeUsage(List<Component> lore, Settings settings, Preferences preferences) {
        ReplacementConfig replacement = settings.getReplacementSafe();
        List<Component> replacementLore = replacement.lore().asList();
        lore.addAll(replacementLore);
        if (replacement.size() > 0) {
            lore.add(Component.empty());
        }

        lore.add(MiniText.mm(InputFmt.CLICK_GREEN + Strings.text("build.tools.impl.replace.replace-tool.usage.label")));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.replace.replace-tool.usage.description")));

        lore.add(Component.empty());
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.replace.replace-tool.usage.ignores-masks", "icon", MasksSelectionMenu.ICON)));

        if (settings.replacement == null) {
            lore.add(Component.empty());
            lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.replace.replace-tool.usage.requires-config")));
        }
    }

    public ReplacementConfig loadReplacementsSafe(ItemRef itemRef) {
        Settings settings = getItemBound(itemRef);
        return settings.getReplacementSafe();
    }

    public static class Settings {
        public byte[] replacement;

        public void setReplacement(ReplacementConfig replacementConfig) {
            this.replacement = MinecraftOutputStream.toBytesSneaky(replacementConfig, ReplacementConfig.CODEC);
        }

        public ReplacementConfig getReplacementSafe() {
            if (replacement == null) return ReplacementConfig.createDefault();
            try {
                return MinecraftInputStream.fromBytes(replacement, ReplacementConfig.CODEC);
            } catch (Throwable t) {
                LOG.error("Error loading block replacements", t);
                return new ReplacementConfig();
            }
        }
    }

    public static class Preferences {

    }
}
