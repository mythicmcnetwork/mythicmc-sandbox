package com.mythicmc.sandboxmc.build.tools.impl.move;

import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.blockvolume.BlockVolume;
import com.mythicmc.sandboxmc.build.history.ChangeMeta;
import com.mythicmc.sandboxmc.build.history.OngoingChange;
import com.mythicmc.sandboxmc.build.history.audit.BuildAudit;
import com.mythicmc.sandboxmc.build.history.builtin.ApplyVolumeChange;
import com.mythicmc.sandboxmc.build.history.builtin.ReadVolumeChange;
import com.mythicmc.sandboxmc.build.history.builtin.SelectionChange;
import com.mythicmc.sandboxmc.build.jobs.BlocksJob;
import com.mythicmc.sandboxmc.build.jobs.work.cuboid.ReadVolumeWork;
import com.mythicmc.sandboxmc.build.jobs.work.cuboid.SetCuboidWork;
import com.mythicmc.sandboxmc.build.jobs.work.pasting.Pasting;
import com.mythicmc.sandboxmc.build.jobs.work.pasting.PastingWork;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.selection.TwoCuboidSelection;
import com.mythicmc.sandboxmc.build.support.Axis;
import com.mythicmc.sandboxmc.build.support.BoundingBoxUtils;
import com.mythicmc.sandboxmc.build.support.CardinalDirection;
import com.mythicmc.sandboxmc.core.gui.support.InputFmt;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import com.mythicmc.sandboxmc.build.support.SelectionCuboidStorage;
import com.mythicmc.sandboxmc.build.support.physics.BoundingBoxFace;
import com.mythicmc.sandboxmc.build.support.physics.Collisions;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.click.ToolClick;
import com.mythicmc.sandboxmc.build.tools.click.ToolClickSide;
import com.mythicmc.sandboxmc.build.tools.data.ToolDataDef;
import com.mythicmc.sandboxmc.build.tools.generics.ToolMessages;
import com.mythicmc.sandboxmc.build.tools.generics.selectionface.SelectionFaceHandler;
import com.mythicmc.sandboxmc.build.tools.generics.selectionface.SelectionFaceTool;
import com.mythicmc.sandboxmc.build.tools.impl.move.commands.MoveCommand;
import com.mythicmc.sandboxmc.build.tools.impl.move.commands.MoveItemCommand;
import com.mythicmc.sandboxmc.build.tools.impl.move.commands.MoveXCommand;
import com.mythicmc.sandboxmc.build.tools.impl.move.menu.MoveToolMenu;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.color.Color;
import net.minestom.server.command.builder.Command;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.instance.block.Block;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class MoveTool extends CreativeTool<MoveTool.Settings, MoveTool.Preferences>
        implements TwoCuboidSelection.SelectionHighlighter, SelectionFaceTool<MoveTool.Settings> {
    private static final Logger LOG = LoggerFactory.getLogger(MoveTool.class);

    private final SelectionFaceHandler<Settings, MoveTool> selectionFaceHandler;

    public MoveTool() {
        super(CreativeToolType.MOVE, new ToolDataDef<>(Settings::new, Settings.class, Preferences::new, Preferences.class));
        this.selectionFaceHandler = new SelectionFaceHandler<>(this);
    }

    @Override
    protected void handleUse(BuildPlayer player, ToolClick click) {
        selectionFaceHandler.handleUse(player, click);
    }

    @Override
    public void handleClickFace(BuildPlayer player, ToolClick click, Settings settings, TwoCuboidSelection selection, CardinalDirection faceNormal) {
        boolean pushing = click.side() == ToolClickSide.LEFT;

        int distance;
        if (settings.moveMultiples) {
            double size = BoundingBoxUtils.dimension(selection.getCuboid(), faceNormal.axis());
            distance = (int) (settings.multiples * size);
        } else {
            distance = settings.blocks;
        }

        Vec push = faceNormal.vec().mul(-distance);
        CardinalDirection pushDir = CardinalDirection.fromVec(push);

        moveSelection(player, pushDir, distance, pushing);
    }

    public void moveSelection(BuildPlayer player, CardinalDirection pushDir, int distance, boolean pushing) {
        if (!(player.getSelection() instanceof TwoCuboidSelection selection)) {
            ToolMessages.sendRequireSelection(player);
            return;
        }

        CreativeInstance instance = player.getInstance();

        Vec oldPos1 = selection.getPos1();
        Vec oldPos2 = selection.getPos2();

        Vec push = pushDir.mul(distance).mul(pushing ? 1 : -1);

        Vec newPos1 = oldPos1.add(push);
        Vec newPos2 = oldPos2.add(push);

        SelectionCuboidStorage oldSelectionStorage = selection.toStorage();
        SelectionCuboidStorage newSelectionStorage = new SelectionCuboidStorage(
                new com.mythicmc.sandboxmc.build.support.StorageVec(newPos1),
                new com.mythicmc.sandboxmc.build.support.StorageVec(newPos2),
                selection.mask() == null ? null : selection.mask().translated(push));

        if (instance.isOutOfBounds(newPos1) || instance.isOutOfBounds(newPos2)) {
            player.sendOutOfBoundsMessage();
            return;
        }

        Vec pasteStart = newPos1.min(newPos2);

        ReadVolumeWork readWork = new ReadVolumeWork(instance, selection.getCuboid(), selection::contains);
        BlocksJob readJob = instance.getJobQueue().trySubmit(Strings.text("build.tools.impl.move.move-tool.job.copy"), toolType, player, readWork);
        if (readJob == null) {
            return;
        }

        ItemRef itemRef = ItemRef.mainHand(player);
        Settings settings = getItemBound(itemRef);

        readJob.future().whenComplete((completion, t) -> {
            if (completion.cancelled()) return;
            if (t != null) {
                LOG.error("Error copying blocks in copy/paste tool", t);
                player.sendPit(NamedTextColor.DARK_RED, Strings.text("build.tools.impl.move.move-tool.error-title"), MiniText.mm(Strings.text("build.tools.impl.move.move-tool.error.copy-failed")));
                return;
            }

            if (!(completion.change() instanceof ReadVolumeChange read)) {
                player.sendPit(NamedTextColor.DARK_RED, Strings.text("build.tools.impl.move.move-tool.error-title"), MiniText.mm(Strings.text("build.tools.impl.move.move-tool.error.unexpected")));
                return;
            }

            BlockVolume volume = read.getVolume();
            Pasting pasting = new Pasting(volume, player.computeMaskLookup(), pasteStart, newPos1,
                    com.mythicmc.sandboxmc.build.tools.impl.copypaste.settings.ClipRotation.ZERO,
                    new com.mythicmc.sandboxmc.build.tools.impl.copypaste.settings.ClipFlip(false, false, false),
                    settings.isIgnorePasteAir(), settings.isIgnoreMasks(), false);

            List<BlocksJob> moveJobs = new ArrayList<>();

            com.mythicmc.sandboxmc.build.jobs.BlocksWork writeWork = selection.mask() == null
                    ? new PastingWork(instance, pasting)
                    : new MaskedMoveWork(instance, volume, push, player.computeMaskLookup(),
                            settings.isIgnorePasteAir(), settings.isIgnoreMasks(), settings.cut);
            BlocksJob writeJob = instance.getJobQueue().trySubmit(Strings.text("build.tools.impl.move.move-tool.job.paste"), toolType, player, writeWork);
            if (writeJob == null) {
                return;
            }
            moveJobs.add(writeJob);

            player.setSelection(selection.adjust(newPos1, newPos2));
            SelectionChange selectionChange = new SelectionChange(oldSelectionStorage, newSelectionStorage);

            if (settings.cut && selection.mask() == null) {
                BoundingBox clearCuboid = computeCutCuboid(selection.getCuboid(), push);
                SetCuboidWork clearWork = new SetCuboidWork(instance, clearCuboid, Block.AIR);
                BlocksJob cutJob = instance.getJobQueue().trySubmit(Strings.text("build.tools.impl.move.move-tool.job.cut"), toolType, player, clearWork);
                if (cutJob != null) {
                    moveJobs.add(cutJob);
                }
            }

            ChangeMeta changeMeta = new ChangeMeta(toolType, Strings.text("build.tools.impl.move.move-tool.change-title"),
                    MiniText.mm(Strings.text("build.tools.impl.move.move-tool.change-description")),
                    SoundEvent.ENTITY_HUSK_CONVERTED_TO_ZOMBIE, 1.8);

            OngoingChange historyChange = OngoingChange.fromJobsAndChanges(player.getUuid(), changeMeta,
                    moveJobs,
                    Arrays.asList(selectionChange));
            player.getHistory().add(historyChange);

            BuildAudit.edit(player, changeMeta);

            writeJob.future().thenAccept(report -> {
                if (report.cancelled()) return;
                if (report.hadOutOfBounds()) {
                    player.sendPit(NamedTextColor.RED, Strings.text("build.tools.impl.move.move-tool.out-of-bounds-title"), MiniText.mm(Strings.text("build.tools.impl.move.move-tool.out-of-bounds-message")));
                    return;
                }

                ApplyVolumeChange volumeChange = (ApplyVolumeChange) report.change();

                int changedBlocks = volumeChange.getAfter().count();
                String changedBlocksFmt = NumberFmt.NO_DECIMAL.format(changedBlocks);

                CardinalDirection actualDir = pushing ? pushDir : pushDir.reverse();
                String dirFmt = actualDir.name().toLowerCase();
                Component contents;
                if (distance == 1) {
                    contents = changedBlocks == 1
                            ? MiniText.mm(Strings.text("build.tools.impl.move.move-tool.done.one-block-one-distance", "count", changedBlocksFmt, "direction", dirFmt, "distance", distance))
                            : MiniText.mm(Strings.text("build.tools.impl.move.move-tool.done.many-block-one-distance", "count", changedBlocksFmt, "direction", dirFmt, "distance", distance));
                } else {
                    contents = changedBlocks == 1
                            ? MiniText.mm(Strings.text("build.tools.impl.move.move-tool.done.one-block-many-distance", "count", changedBlocksFmt, "direction", dirFmt, "distance", distance))
                            : MiniText.mm(Strings.text("build.tools.impl.move.move-tool.done.many-block-many-distance", "count", changedBlocksFmt, "direction", dirFmt, "distance", distance));
                }

                player.broadcast().send(MsgCat.TOOL,
                        NamedTextColor.DARK_GREEN, Strings.text("build.tools.impl.move.move-tool.done-title"), contents,
                        SoundEvent.ENTITY_HUSK_CONVERTED_TO_ZOMBIE, 1.8);
            });
        });
    }

    // Exact slice of the source vacated by the move, so Cut does not erase blocks the paste wrote into the overlap.
    // Package-private so MoveCutCuboidTest can pin the overlap arithmetic.
    BoundingBox computeCutCuboid(BoundingBox boundingBox, Vec push) {
        Vec pushNorm = push.normalize();

        double pushLength = push.length();
        double lengthAlongPush = BoundingBoxUtils.dimension(boundingBox, Axis.byVec(push));

        BoundingBoxFace face = BoundingBoxUtils.computeFaceFromNormal(boundingBox, pushNorm.mul(-1));

        Vec a = face.min();
        Vec b = face.max().add(pushNorm.mul(Math.min(pushLength, lengthAlongPush)));

        return BoundingBoxUtils.fromPoints(a, b);
    }

    @Override
    public Color getSelectionHighlightColor() {
        return new Color(211, 148, 211);
    }

    @Override
    public SoundEvent getHighlightSound() {
        return SoundEvent.ENTITY_SLIME_SQUISH_SMALL;
    }

    @Override
    public @Nullable Vec raycastFaceToHighlight(BuildPlayer player, BoundingBox boundingBox) {
        return Collisions.raycastBoxGetFaceNormal(player.getEyeRay(), boundingBox);
    }

    @Override
    public List<Command> createCommands() {
        return Arrays.asList(
                new MoveCommand(this),
                new MoveXCommand(this),
                new MoveItemCommand(this)
        );
    }

    @Override
    public void openSettingsMenu(BuildPlayer player, ItemRef itemRef) {
        new MoveToolMenu(this, itemRef).display(player.getPlayer());
    }

    @Override
    public void writeUsage(List<Component> lore, Settings settings, Preferences preferences) {
        lore.add(MiniText.mm(InputFmt.LEFT_CLICK_GREEN + Strings.text("build.tools.impl.move.move-tool.usage.move.label")));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.move.move-tool.usage.move.description")));
        lore.add(Component.empty());
        lore.add(MiniText.mm(InputFmt.RIGHT_CLICK_GREEN + Strings.text("build.tools.impl.move.move-tool.usage.move-other.label")));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.move.move-tool.usage.move-other.description")));
    }

    public static final class Settings {
        public int blocks = 1;
        public int multiples = 1;
        public boolean moveMultiples = false;
        private boolean ignoreMasks = true;
        private boolean ignorePasteAir = true;
        private boolean cut = true;

        public boolean isIgnoreMasks() {
            return ignoreMasks;
        }

        public void setIgnoreMasks(boolean ignoreMasks) {
            this.ignoreMasks = ignoreMasks;
        }

        public boolean isIgnorePasteAir() {
            return ignorePasteAir;
        }

        public void setIgnorePasteAir(boolean ignorePasteAir) {
            this.ignorePasteAir = ignorePasteAir;
        }

        public boolean isCut() {
            return cut;
        }

        public void setCut(boolean cut) {
            this.cut = cut;
        }
    }

    public static final class Preferences {
    }
}
