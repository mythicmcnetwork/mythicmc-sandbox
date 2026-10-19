package com.mythicmc.sandboxmc.build.tools.impl.stack;

import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.blockvolume.BlockVolume;
import com.mythicmc.sandboxmc.build.history.Change;
import com.mythicmc.sandboxmc.build.history.ChangeMeta;
import com.mythicmc.sandboxmc.build.history.OngoingChange;
import com.mythicmc.sandboxmc.build.history.audit.BuildAudit;
import com.mythicmc.sandboxmc.build.history.builtin.ReadVolumeChange;
import com.mythicmc.sandboxmc.build.history.builtin.SelectionChange;
import com.mythicmc.sandboxmc.build.jobs.BlocksJob;
import com.mythicmc.sandboxmc.build.jobs.JobCompletion;
import com.mythicmc.sandboxmc.build.jobs.work.cuboid.ReadVolumeWork;
import com.mythicmc.sandboxmc.build.jobs.work.pasting.Pasting;
import com.mythicmc.sandboxmc.build.jobs.work.pasting.PastingWork;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.selection.TwoCuboidSelection;
import com.mythicmc.sandboxmc.build.support.BoundingBoxUtils;
import com.mythicmc.sandboxmc.build.support.CardinalDirection;
import com.mythicmc.sandboxmc.core.gui.support.InputFmt;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.support.SelectionCuboidStorage;
import com.mythicmc.sandboxmc.build.support.physics.Collisions;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.click.ToolClick;
import com.mythicmc.sandboxmc.build.tools.click.ToolClickSide;
import com.mythicmc.sandboxmc.build.tools.data.ToolDataDef;
import com.mythicmc.sandboxmc.build.tools.generics.ToolMessages;
import com.mythicmc.sandboxmc.build.tools.generics.selectionface.SelectionFaceHandler;
import com.mythicmc.sandboxmc.build.tools.generics.selectionface.SelectionFaceTool;
import com.mythicmc.sandboxmc.build.tools.impl.stack.commands.StackCommand;
import com.mythicmc.sandboxmc.build.tools.impl.stack.commands.StackItemCommand;
import com.mythicmc.sandboxmc.build.tools.impl.stack.menu.StackToolMenu;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.color.Color;
import net.minestom.server.command.builder.Command;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class StackTool extends CreativeTool<StackTool.Settings, StackTool.Preferences>
        implements TwoCuboidSelection.SelectionHighlighter, SelectionFaceTool<StackTool.Settings> {
    private static final Logger LOG = LoggerFactory.getLogger(StackTool.class);
    private final SelectionFaceHandler<Settings, StackTool> selectionFaceHandler;

    public StackTool() {
        super(CreativeToolType.STACK, new ToolDataDef<>(Settings::new, Settings.class, Preferences::new, Preferences.class));
        this.selectionFaceHandler = new SelectionFaceHandler<>(this);
    }

    @Override
    protected void handleUse(BuildPlayer player, ToolClick click) {
        selectionFaceHandler.handleUse(player, click);
    }

    @Override
    public void handleClickFace(BuildPlayer player, ToolClick click, Settings settings, TwoCuboidSelection selection, CardinalDirection faceDir) {
        boolean pushing = click.side() == ToolClickSide.LEFT;
        int stacks = settings.getStacks();
        int offset = settings.getOffset();
        stackSelection(player, faceDir, pushing, stacks, offset);
    }

    public void stackSelection(BuildPlayer player, CardinalDirection faceNormal, boolean pushing, int stacks, int offset) {
        if (!(player.getSelection() instanceof TwoCuboidSelection selection)) {
            ToolMessages.sendRequireSelection(player);
            return;
        }

        CreativeInstance instance = player.getInstance();

        ReadVolumeWork readWork = new ReadVolumeWork(instance, selection.getCuboid(), selection::contains);
        BlocksJob readJob = instance.getJobQueue().trySubmit(Strings.text("build.tools.impl.stack.stack-tool.job.copy"), toolType, player, readWork);
        if (readJob == null) {
            return;
        }

        Vec oldPos1 = selection.getPos1();
        Vec oldPos2 = selection.getPos2();
        Vec push = faceNormal.mul(pushing ? -1 : 1);

        BoundingBox originalCuboid = selection.getCuboid();
        SelectionCuboidStorage oldSelectionStorage = selection.toStorage();

        int sizeAlongAxis = (int) BoundingBoxUtils.dimension(originalCuboid, faceNormal.axis());

        CardinalDirection actualDir = pushing ? faceNormal : faceNormal.reverse();
        String dirFmt = actualDir.name().toLowerCase();

        Preferences preferences = getPlayerBound(player);

        int maxStacks = 0;
        for (int i = 1; i <= stacks; ++i) {
            int moving = (i + 1) * (sizeAlongAxis + offset);
            Vec newPos1 = oldPos1.add(push.mul(moving));
            Vec newPos2 = oldPos2.add(push.mul(moving));
            if (instance.isOutOfBounds(newPos1) || instance.isOutOfBounds(newPos2)) {
                continue;
            }
            maxStacks = i;
        }

        if (maxStacks < stacks) {
            int stacksBefore = stacks;
            stacks = maxStacks;
            if (stacks > 0) {
                player.sendPit(NamedTextColor.RED, Strings.text("build.tools.impl.stack.stack-tool.msg.title.stackn"),
                        MiniText.mm(Strings.text("build.tools.impl.stack.stack-tool.msg.adjusted", "before", stacksBefore, "after", stacks)));
            }
        }
        if (stacks <= 0) {
            player.sendPit(NamedTextColor.RED, Strings.text("build.tools.impl.stack.stack-tool.msg.title.stackn"),
                    MiniText.mm(Strings.text("build.tools.impl.stack.stack-tool.msg.no-room", "dir", dirFmt)));
            player.playSound(SoundEvent.ENTITY_VILLAGER_NO, 0.9);
            return;
        }

        final int fStacks = stacks;
        readJob.future().whenComplete((completion, t) -> {
            if (completion.cancelled()) return;
            if (t != null) {
                LOG.error("Error copying blocks in stack tool", t);
                player.sendPit(NamedTextColor.DARK_RED, Strings.text("build.tools.impl.stack.stack-tool.msg.title.error"),
                        MiniText.mm(Strings.text("build.tools.impl.stack.stack-tool.msg.error.copy")));
                return;
            }

            if (!(completion.change() instanceof ReadVolumeChange read)) {
                player.sendPit(NamedTextColor.DARK_RED, Strings.text("build.tools.impl.stack.stack-tool.msg.title.error"),
                        MiniText.mm(Strings.text("build.tools.impl.stack.stack-tool.msg.error.unexpected")));
                return;
            }

            BlockVolume volume = read.getVolume();

            List<BlocksJob> stackJobs = new ArrayList<>();
            List<Change> instantChanges = new ArrayList<>();

            for (int i = 1; i <= fStacks; ++i) {
                int moving = i * (sizeAlongAxis + offset);
                Vec newPos1 = oldPos1.add(push.mul(moving));
                Vec newPos2 = oldPos2.add(push.mul(moving));
                Vec pasteStart = newPos1.min(newPos2);

                Pasting pasting = new Pasting(volume, player.computeMaskLookup(), pasteStart, newPos1,
                        com.mythicmc.sandboxmc.build.tools.impl.copypaste.settings.ClipRotation.ZERO,
                        new com.mythicmc.sandboxmc.build.tools.impl.copypaste.settings.ClipFlip(false, false, false),
                        false, false, false);

                PastingWork writeWork = new PastingWork(instance, pasting);
                BlocksJob writeJob = instance.getJobQueue().trySubmit(Strings.text("build.tools.impl.stack.stack-tool.job.paste", "n", i + 1), toolType, player, writeWork);
                if (writeJob != null) {
                    stackJobs.add(writeJob);
                }
            }

            if (preferences.isAdjustSelection() && selection.mask() != null) {
                player.sendMessage(MiniText.mm(Strings.text("build.tools.impl.stack.stack-tool.irregular-selection")));
            }
            if (preferences.isAdjustSelection() && selection.mask() == null) {
                int lastMoving = fStacks * (sizeAlongAxis + offset);
                Vec lastPos1 = oldPos1.add(push.mul(lastMoving));
                Vec lastPos2 = oldPos2.add(push.mul(lastMoving));
                Vec overall1 = oldPos1.min(oldPos2).min(lastPos1).min(lastPos2);
                Vec overall2 = oldPos1.max(oldPos2).max(lastPos1).max(lastPos2);
                SelectionCuboidStorage newSelectionStorage = SelectionCuboidStorage.fromVec(overall1, overall2);

                player.setSelection(selection.adjust(overall1, overall2));
                SelectionChange selectionChange = new SelectionChange(oldSelectionStorage, newSelectionStorage);
                instantChanges.add(selectionChange);
            }

            ChangeMeta changeMeta = new ChangeMeta(toolType, Strings.text("build.tools.impl.stack.stack-tool.change.title"),
                    MiniText.mm(Strings.text("build.tools.impl.stack.stack-tool.change.description", "count", fStacks, "dir", dirFmt)),
                    SoundEvent.ENTITY_MULE_EAT, 0.6);

            OngoingChange historyChange = OngoingChange.fromJobsAndChanges(player.getUuid(), changeMeta, stackJobs, instantChanges);
            player.getHistory().add(historyChange);
            BuildAudit.edit(player, changeMeta);

            List<CompletableFuture<JobCompletion>> futures = stackJobs.stream()
                    .map(BlocksJob::future)
                    .toList();
            CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new)).whenComplete((v, t2) -> {
                if (t2 != null) {
                    player.sendPitError(MiniText.mm(Strings.text("build.tools.impl.stack.stack-tool.msg.error.awkward")));
                    LOG.error("error with stack tool", t2);
                    return;
                }

                List<JobCompletion> reports = futures.stream().map(CompletableFuture::join).toList();

                boolean anyCancel = reports.stream().anyMatch(JobCompletion::cancelled);
                if (anyCancel) {
                    player.msg().send(MsgCat.NEGATIVE, NamedTextColor.RED, Strings.text("build.tools.impl.stack.stack-tool.msg.title.cancelled"),
                            MiniText.mm(Strings.text("build.tools.impl.stack.stack-tool.msg.cancelled")));
                }
                boolean anyOutOfBounds = reports.stream().anyMatch(JobCompletion::hadOutOfBounds);
                if (anyOutOfBounds) {
                    player.msg().send(MsgCat.NEGATIVE, NamedTextColor.RED, Strings.text("build.tools.impl.stack.stack-tool.msg.title.out-of-bounds"),
                            MiniText.mm(Strings.text("build.tools.impl.stack.stack-tool.msg.out-of-bounds")));
                }

                Component details;
                if (fStacks == 1) {
                    details = MiniText.mm(Strings.text("build.tools.impl.stack.stack-tool.details.once", "dims", BoundingBoxUtils.fmtDimensions(originalCuboid), "dir", dirFmt));
                } else {
                    details = MiniText.mm(Strings.text("build.tools.impl.stack.stack-tool.details.many", "dims", BoundingBoxUtils.fmtDimensions(originalCuboid), "dir", dirFmt, "count", fStacks));
                }
                player.broadcast().send(MsgCat.TOOL,
                        NamedTextColor.GREEN, Strings.text("build.tools.impl.stack.stack-tool.msg.title.stacked"), details,
                        changeMeta.coolSound());
            });
        });
    }

    @Override
    public Color getSelectionHighlightColor() {
        return new Color(255, 80, 110);
    }

    @Override
    public SoundEvent getHighlightSound() {
        return SoundEvent.BLOCK_ANCIENT_DEBRIS_FALL;
    }

    @Override
    public @Nullable Vec raycastFaceToHighlight(BuildPlayer player, BoundingBox boundingBox) {
        return Collisions.raycastBoxGetFaceNormal(player.getEyeRay(), boundingBox);
    }

    @Override
    public List<Command> createCommands() {
        return Arrays.asList(
                new StackCommand(this),
                new StackItemCommand(this)
        );
    }

    @Override
    public void openSettingsMenu(BuildPlayer player, ItemRef itemRef) {
        new StackToolMenu(this, itemRef).display(player.getPlayer());
    }

    @Override
    public void writeUsage(List<Component> lore, Settings settings, Preferences preferences) {
        lore.add(MiniText.mm(InputFmt.LEFT_CLICK_GREEN + Strings.text("build.tools.impl.stack.stack-tool.usage.stack.label")));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.stack.stack-tool.usage.stack.description")));
        lore.add(Component.empty());
        lore.add(MiniText.mm(InputFmt.RIGHT_CLICK_GREEN + Strings.text("build.tools.impl.stack.stack-tool.usage.stack-other.label")));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.stack.stack-tool.usage.stack-other.description")));
    }

    public static final class Settings {
        private int stacks = 1;
        private int offset = 0;

        public int getStacks() {
            return stacks;
        }

        public void setStacks(int stacks) {
            this.stacks = stacks;
        }

        public int getOffset() {
            return offset;
        }

        public void setOffset(int offset) {
            this.offset = offset;
        }
    }

    public static final class Preferences {
        private boolean adjustSelection;

        public boolean isAdjustSelection() {
            return adjustSelection;
        }

        public void setAdjustSelection(boolean adjustSelection) {
            this.adjustSelection = adjustSelection;
        }
    }
}
