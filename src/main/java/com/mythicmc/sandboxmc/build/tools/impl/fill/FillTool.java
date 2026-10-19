package com.mythicmc.sandboxmc.build.tools.impl.fill;

import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.history.ChangeMeta;
import com.mythicmc.sandboxmc.build.history.ChangeType;
import com.mythicmc.sandboxmc.build.history.OngoingChange;
import com.mythicmc.sandboxmc.build.history.audit.BuildAudit;
import com.mythicmc.sandboxmc.build.history.builtin.ApplyVolumeChange;
import com.mythicmc.sandboxmc.build.jobs.BlocksJob;
import com.mythicmc.sandboxmc.build.jobs.BlocksWork;
import com.mythicmc.sandboxmc.build.jobs.work.cuboid.SetCuboidPatternWork;
import com.mythicmc.sandboxmc.build.jobs.work.cuboid.SetCuboidWork;
import com.mythicmc.sandboxmc.build.masks.lookup.MaskLookup;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.impl.SingleBlockPattern;
import com.mythicmc.sandboxmc.build.selection.TwoCuboidSelection;
import com.mythicmc.sandboxmc.build.support.BoundingBoxUtils;
import com.mythicmc.sandboxmc.core.gui.support.InputFmt;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.support.PointFmt;
import com.mythicmc.sandboxmc.build.support.io.MinecraftInputStream;
import com.mythicmc.sandboxmc.build.support.io.MinecraftOutputStream;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.click.ToolClick;
import com.mythicmc.sandboxmc.build.tools.click.impl.BlockToolClick;
import com.mythicmc.sandboxmc.build.tools.data.ItemBoundPattern;
import com.mythicmc.sandboxmc.build.tools.data.ToolDataDef;
import com.mythicmc.sandboxmc.build.tools.generics.ToolMessages;
import com.mythicmc.sandboxmc.build.tools.impl.fill.commands.FillCommand;
import com.mythicmc.sandboxmc.build.tools.impl.fill.commands.FillItemCommand;
import com.mythicmc.sandboxmc.build.tools.impl.fill.menu.FillToolMenu;
import com.mythicmc.sandboxmc.build.tools.impl.fill.work.FloodFillBlock;
import com.mythicmc.sandboxmc.build.tools.impl.tinker.TinkeredBlock;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.command.builder.Command;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class FillTool extends CreativeTool<FillTool.Settings, FillTool.Preferences> {
    public FillTool() {
        super(CreativeToolType.FILL, new ToolDataDef<>(Settings::new, Settings.class, Preferences::new, Preferences.class));
    }

    @Override
    protected void handleUse(BuildPlayer player, ToolClick click) {
        if (player.isSneaking()) {
            pickBlock(player, click);
        } else if (click.isRightClick()) {
            fillSelection(player, click);
        } else {
            floodFill(player, click);
        }
    }

    private void floodFill(BuildPlayer player, ToolClick click) {
        Point targetBlock = player.getTargetBlockPosition(50);
        if (targetBlock == null) {
            player.sendPit(NamedTextColor.RED, Strings.text("build.tools.impl.fill.fill-tool.no-target.title"), MiniText.mm(Strings.text("build.tools.impl.fill.fill-tool.no-target.message")));
            player.playSound(SoundEvent.ENTITY_BEE_HURT, Pitch.rng(0.7, 0.15));
            return;
        }

        CreativeInstance instance = player.getInstance();
        Settings settings = getItemBound(click.getItem());

        CreativePattern pattern = settings.getPattern();
        if (pattern == null) {
            ToolMessages.sendRequireConfiguration(player);
            return;
        }
        String blockName = pattern.describeMM();

        MaskLookup mask = player.computeMaskLookup();

        BlocksWork work = new FloodFillBlock(instance, targetBlock, pattern, mask);
        BlocksJob blocksJob = instance.getJobQueue().trySubmit(Strings.text("build.tools.impl.fill.fill-tool.flood-fill.job-name"), toolType, player, work);
        if (blocksJob == null) {
            return;
        }

        ChangeMeta changeMeta = new ChangeMeta(toolType, Strings.text("build.tools.impl.fill.fill-tool.flood-fill.change-title"),
                MiniText.mm(Strings.text("build.tools.impl.fill.fill-tool.flood-fill.change-description",
                        "point", PointFmt.fmt10k(targetBlock), "block", blockName)),
                SoundEvent.BLOCK_BUBBLE_COLUMN_WHIRLPOOL_AMBIENT, 1.4);
        player.getHistory().add(OngoingChange.fromJob(blocksJob, changeMeta));
        BuildAudit.edit(player, changeMeta);
        blocksJob.future().thenAccept(report -> {
            if (report.cancelled()) return;

            ApplyVolumeChange change = (ApplyVolumeChange) report.change();
            int changed = change.getAfter().count();
            String changedFmt = NumberFmt.NO_DECIMAL.format(changed);
            Component contents = changed == 1
                    ? MiniText.mm(Strings.text("build.tools.impl.fill.fill-tool.flood-fill.done.one", "count", changedFmt, "block", blockName))
                    : MiniText.mm(Strings.text("build.tools.impl.fill.fill-tool.flood-fill.done.many", "count", changedFmt, "block", blockName));

            player.msg().send(MsgCat.TOOL,
                    NamedTextColor.AQUA, Strings.text("build.tools.impl.fill.fill-tool.flood-fill.done-title"), contents,
                    SoundEvent.BLOCK_BUBBLE_COLUMN_WHIRLPOOL_AMBIENT, Pitch.rng(1.8, 0.2));
        });
    }

    private void fillSelection(BuildPlayer player, ToolClick click) {
        Settings settings = getItemBound(click.getItem());
        CreativePattern pattern = settings.getPattern();
        if (pattern == null) {
            ToolMessages.sendRequireConfiguration(player);
            return;
        }

        fillSelection(player, pattern);
    }

    public void fillSelection(BuildPlayer player, CreativePattern pattern) {
        if (!(player.getSelection() instanceof TwoCuboidSelection selection)) {
            ToolMessages.sendRequireSelection(player);
            return;
        }

        CreativeInstance instance = player.getInstance();

        String blockName = pattern.describeMM();

        BoundingBox cuboid = selection.getCuboid();
        MaskLookup mask = selection.restrict(player.computeMaskLookup());

        boolean simpleCuboid = pattern instanceof SingleBlockPattern && mask.isPassthrough();

        BlocksWork work = simpleCuboid
                ? new SetCuboidWork(instance, cuboid, ((SingleBlockPattern) pattern).getBlock())
                : new SetCuboidPatternWork(instance, cuboid, pattern, mask);
        ChangeType changeType = simpleCuboid ? ChangeType.SET_CUBOID : ChangeType.APPLY_VOLUME;

        String jobName = Strings.text("build.tools.impl.fill.fill-tool.fill-selection.job-name", "block", blockName);
        BlocksJob blocksJob = instance.getJobQueue().trySubmit(jobName, toolType, player, work);
        if (blocksJob == null) {
            return;
        }

        ChangeMeta changeMeta = new ChangeMeta(toolType, Strings.text("build.tools.impl.fill.fill-tool.fill-selection.change-title"),
                MiniText.mm(Strings.text("build.tools.impl.fill.fill-tool.fill-selection.change-description", "block", blockName)),
                SoundEvent.BLOCK_BUBBLE_COLUMN_WHIRLPOOL_INSIDE, 1.3);
        player.getHistory().add(OngoingChange.fromJob(blocksJob, changeMeta));
        BuildAudit.edit(player, changeMeta);
        blocksJob.future().thenAccept(report -> {
            if (report.cancelled()) return;

            long volume = BoundingBoxUtils.volumeRounded(cuboid);
            if (report.change() instanceof ApplyVolumeChange volumeChange) {
                volume = volumeChange.getAfter().count();
            }

            String volumeFmt = NumberFmt.NO_DECIMAL.format(volume);
            Component contents = volume == 1
                    ? MiniText.mm(Strings.text("build.tools.impl.fill.fill-tool.fill-selection.done.one", "count", volumeFmt, "block", blockName))
                    : MiniText.mm(Strings.text("build.tools.impl.fill.fill-tool.fill-selection.done.many", "count", volumeFmt, "block", blockName));
            player.broadcast().send(MsgCat.TOOL,
                    NamedTextColor.AQUA, Strings.text("build.tools.impl.fill.fill-tool.fill-selection.done-title"), contents,
                    SoundEvent.BLOCK_BUBBLE_COLUMN_WHIRLPOOL_INSIDE, Pitch.rng(1.3, 0.7));
        });
    }

    private void pickBlock(BuildPlayer player, ToolClick click) {
        Block block = null;
        if (click instanceof BlockToolClick blockClick) {
            Point blockPos = blockClick.blockPosition();
            block = player.getInstance().getBlock(blockPos);
        }
        if (block == null) {
            player.sendPit(NamedTextColor.RED, Strings.text("build.tools.impl.fill.fill-tool.pick-block.no-target.title"), MiniText.mm(Strings.text("build.tools.impl.fill.fill-tool.pick-block.no-target.message")));
            player.playSound(SoundEvent.ENTITY_BEE_HURT, 1.7);
            return;
        }

        ItemRef itemRef = ItemRef.mainHand(player);

        final Block fBlock = block;
        boolean edited = editItemBound(player, itemRef, settings -> settings.setPattern(new SingleBlockPattern(fBlock)));
        if (edited) {
            ToolDataType.ITEM_BOUND.sendMsg(player,
                    MiniText.mm(Strings.text("build.tools.impl.fill.fill-tool.pick-block.updated", "block", TinkeredBlock.getNameMM(block))),
                    SoundEvent.ENTITY_AXOLOTL_SPLASH, 2, 0.7);
        }
    }

    @Override
    public List<Command> createCommands() {
        return Arrays.asList(
                new FillCommand(this),
                new FillItemCommand(this)
        );
    }

    @Override
    public void openSettingsMenu(BuildPlayer player, ItemRef itemRef) {
        new FillToolMenu(this, itemRef).display(player.getPlayer());
    }

    @Override
    public void writeUsage(List<Component> lore, Settings settings, Preferences preferences) {
        CreativePattern fillPattern = settings.getPattern();

        lore.add(MiniText.mm(InputFmt.LEFT_CLICK_GREEN + Strings.text("build.tools.impl.fill.fill-tool.usage.flood-fill.label")));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.fill.fill-tool.usage.flood-fill.description")));
        lore.add(MiniText.mm(Strings.text("build.tools.impl.fill.fill-tool.usage.flood-fill.ignores-masks")));
        lore.add(Component.empty());

        lore.add(MiniText.mm(InputFmt.RIGHT_CLICK_GREEN + Strings.text("build.tools.impl.fill.fill-tool.usage.fill-selection.label")));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.fill.fill-tool.usage.fill-selection.description")));

        lore.add(Component.empty());
        lore.add(MiniText.mm(InputFmt.SNEAK_CLICK_GREEN + Strings.text("build.tools.impl.fill.fill-tool.usage.pick-block.label")));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.fill.fill-tool.usage.pick-block.description")));

        if (fillPattern == null) {
            lore.add(Component.empty());
            lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.fill.fill-tool.usage.requires-config")));
        }
    }

    @Override
    public @Nullable ItemStack renderOverride(Settings settings, Preferences preferences) {
        ItemBuilder2 builder = toolBuilder(settings, settings.getIcon().build().material());

        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        writeUsage(lore, settings, preferences);
        builder.lore(lore);

        CreativePattern pattern = settings.getPattern();
        if (pattern != null) {
            builder.name(MiniText.mm(Strings.text("build.tools.impl.fill.fill-tool.render-name", "pattern", pattern.labelMM())));
            builder.glowing();
        }

        return builder.build();
    }

    public static final class Settings implements ItemBoundPattern {
        private byte[] pattern;

        @Override
        public boolean hasPattern() {
            return pattern != null;
        }

        @Override
        @Nullable
        public CreativePattern getPattern() {
            if (pattern == null) return null;
            return MinecraftInputStream.fromBytesSneaky(pattern, CreativePattern.CODEC);
        }

        @Override
        public void setPattern(CreativePattern pattern) {
            this.pattern = MinecraftOutputStream.toBytesSneaky(pattern, CreativePattern.CODEC);
        }

        public ItemBuilder2 getIcon() {
            CreativePattern pattern = getPattern();
            if (pattern == null) return MenuStack.of(Material.BUCKET);
            return pattern.icon();
        }
    }

    public static final class Preferences {
    }
}
