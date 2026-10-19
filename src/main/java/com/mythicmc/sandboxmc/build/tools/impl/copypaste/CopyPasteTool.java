package com.mythicmc.sandboxmc.build.tools.impl.copypaste;

import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.history.ChangeMeta;
import com.mythicmc.sandboxmc.build.history.OngoingChange;
import com.mythicmc.sandboxmc.build.history.audit.BuildAudit;
import com.mythicmc.sandboxmc.build.history.builtin.ApplyVolumeChange;
import com.mythicmc.sandboxmc.build.history.builtin.ReadVolumeChange;
import com.mythicmc.sandboxmc.build.jobs.BlocksJob;
import com.mythicmc.sandboxmc.build.jobs.work.cuboid.ReadVolumeWork;
import com.mythicmc.sandboxmc.build.jobs.work.pasting.PastingWork;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.selection.TwoCuboidSelection;
import com.mythicmc.sandboxmc.build.storage.playerdata.clipboard.PlayerClipboard;
import com.mythicmc.sandboxmc.build.storage.playerdata.clipboard.WorldClip;
import com.mythicmc.sandboxmc.build.storage.playerdata.clipboard.WorldClipDetails;
import com.mythicmc.sandboxmc.build.storage.world.WorldDef;
import com.mythicmc.sandboxmc.core.gui.support.InputFmt;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.TickingTool;
import com.mythicmc.sandboxmc.build.tools.click.ToolClick;
import com.mythicmc.sandboxmc.build.tools.data.ToolDataDef;
import com.mythicmc.sandboxmc.build.tools.generics.ToolMessages;
import com.mythicmc.sandboxmc.build.tools.impl.copypaste.commands.CopyCommand;
import com.mythicmc.sandboxmc.build.tools.impl.copypaste.commands.CopyPasteItemCommand;
import com.mythicmc.sandboxmc.build.tools.impl.copypaste.commands.FlipCommand;
import com.mythicmc.sandboxmc.build.tools.impl.copypaste.commands.RotateCommand;
import com.mythicmc.sandboxmc.build.tools.impl.copypaste.menu.CopyPasteToolMenu;
import com.mythicmc.sandboxmc.build.tools.impl.copypaste.selection.NoPasteSelection;
import com.mythicmc.sandboxmc.build.tools.impl.copypaste.selection.PasteSelection;
import com.mythicmc.sandboxmc.build.tools.impl.copypaste.selection.PastingSelection;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.command.builder.Command;
import net.minestom.server.item.ItemStack;
import net.minestom.server.sound.SoundEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public final class CopyPasteTool extends CreativeTool<CopyPasteSettings, CopyPasteTool.Preferences> implements TickingTool {
    private static final Logger LOG = LoggerFactory.getLogger(CopyPasteTool.class);

    public CopyPasteTool() {
        super(CreativeToolType.COPY_PASTE, new ToolDataDef<>(CopyPasteSettings::new, CopyPasteSettings.class, Preferences::new, Preferences.class));
    }

    @Override
    protected void handleUse(BuildPlayer player, ToolClick click) {
        if (click.isLeftClick()) {
            pasteSelectionFromClipboard(player);
        } else {
            copySelectionToClipboard(player);
        }
    }

    private void pasteSelectionFromClipboard(BuildPlayer player) {
        PasteSelection selection = player.getPasteSelection();
        if (!(selection instanceof PastingSelection pastingSelection)) {
            player.sendPit(NamedTextColor.RED, Strings.text("build.tools.impl.copypaste.copy-paste-tool.paste.no-clip.title"),
                    MiniText.mm(Strings.text("build.tools.impl.copypaste.copy-paste-tool.paste.no-clip.body")));
            player.playSound(SoundEvent.ENTITY_BREEZE_JUMP, 1.3f, 1.0);
            return;
        }

        WorldClip clip = pastingSelection.getClip();
        int clipIndex = player.getClipboard().getClipIndex(clip);
        if (clipIndex < 0) {
            player.sendPit(NamedTextColor.RED, Strings.text("build.tools.impl.copypaste.copy-paste-tool.paste.missing-clip.title"),
                    MiniText.mm(Strings.text("build.tools.impl.copypaste.copy-paste-tool.paste.missing-clip.body")));
            player.playSound(SoundEvent.ENTITY_BREEZE_JUMP, 1.3f, 1.0);
            return;
        }

        CreativeInstance instance = player.getInstance();

        PastingWork work = new PastingWork(instance, pastingSelection.toPasting());
        BlocksJob blocksJob = instance.getJobQueue().trySubmit(Strings.text("build.tools.impl.copypaste.copy-paste-tool.job.pasting-blocks"), toolType, player, work);
        if (blocksJob == null) {
            return;
        }

        ChangeMeta changeMeta = new ChangeMeta(toolType, Strings.text("build.tools.impl.copypaste.copy-paste-tool.change-meta.title"),
                MiniText.mm(Strings.text("build.tools.impl.copypaste.copy-paste-tool.change-meta.body", "index", clipIndex + 1)),
                SoundEvent.ENTITY_BREEZE_INHALE, 1.8);
        player.getHistory().add(OngoingChange.fromJob(blocksJob, changeMeta));
        BuildAudit.edit(player, changeMeta);
        blocksJob.future().thenAccept(report -> {
            if (report.cancelled()) return;
            if (report.hadOutOfBounds()) {
                player.sendPit(NamedTextColor.RED, Strings.text("build.tools.impl.copypaste.copy-paste-tool.paste.oob.title"),
                        MiniText.mm(Strings.text("build.tools.impl.copypaste.copy-paste-tool.paste.oob.body")));
                return;
            }

            ApplyVolumeChange change = (ApplyVolumeChange) report.change();
            int changedBlocks = change.getAfter().count();
            String changedBlocksFmt = NumberFmt.NO_DECIMAL.format(changedBlocks);

            Component contents = changedBlocks == 1
                    ? MiniText.mm(Strings.text("build.tools.impl.copypaste.copy-paste-tool.paste.done.one", "count", changedBlocksFmt, "index", clipIndex + 1))
                    : MiniText.mm(Strings.text("build.tools.impl.copypaste.copy-paste-tool.paste.done.many", "count", changedBlocksFmt, "index", clipIndex + 1));

            player.broadcast().send(MsgCat.TOOL,
                    NamedTextColor.GREEN, Strings.text("build.tools.impl.copypaste.copy-paste-tool.paste.done.title"), contents,
                    SoundEvent.ENTITY_BREEZE_INHALE, Pitch.rng(1.8, 0.2));
        });
    }

    public void copySelectionToClipboard(BuildPlayer player) {
        if (!(player.getSelection() instanceof TwoCuboidSelection selection)) {
            ToolMessages.sendRequireSelection(player);
            return;
        }

        PlayerClipboard clipboard = player.getClipboard();
        int clipboardIndex = clipboard.getFirstUnusedIndex();
        if (clipboardIndex < 0) {
            player.sendPit(NamedTextColor.RED, Strings.text("build.tools.impl.copypaste.copy-paste-tool.copy.clipboard-full.title"),
                    MiniText.mm(Strings.text("build.tools.impl.copypaste.copy-paste-tool.copy.clipboard-full.body")));
            player.playSound(SoundEvent.ENTITY_BREEZE_JUMP, 1.3f, 1.0);
            return;
        }

        if (clipboard.getCopyJob() != null) {
            player.sendPit(NamedTextColor.RED, Strings.text("build.tools.impl.copypaste.copy-paste-tool.copy.busy.title"),
                    MiniText.mm(Strings.text("build.tools.impl.copypaste.copy-paste-tool.copy.busy.body")));
            player.playSound(SoundEvent.ENTITY_BREEZE_JUMP, 1.3f, 1.0);
            return;
        }

        CreativeInstance instance = player.getInstance();
        BoundingBox cuboid = selection.getCuboid();

        ReadVolumeWork work = new ReadVolumeWork(instance, cuboid, selection::contains);
        BlocksJob blocksJob = instance.getJobQueue().trySubmit(Strings.text("build.tools.impl.copypaste.copy-paste-tool.job.copy-blocks"), toolType, player, work);
        if (blocksJob == null) {
            return;
        }

        ItemRef itemRef = ItemRef.mainHand(player);

        blocksJob.future().whenCompleteAsync((completion, t) -> {
            if (completion.cancelled()) return;
            if (t != null) {
                LOG.error("Error copying blocks in copy/paste tool", t);
                player.sendPit(NamedTextColor.DARK_RED, Strings.text("build.tools.impl.copypaste.copy-paste-tool.copy.error.title"),
                        MiniText.mm(Strings.text("build.tools.impl.copypaste.copy-paste-tool.copy.error.body-generic")));
                return;
            }

            if (!(completion.change() instanceof ReadVolumeChange read)) {
                player.sendPit(NamedTextColor.DARK_RED, Strings.text("build.tools.impl.copypaste.copy-paste-tool.copy.error.title"),
                        MiniText.mm(Strings.text("build.tools.impl.copypaste.copy-paste-tool.copy.error.body-unexpected")));
                return;
            }

            if (clipboard.getClip(clipboardIndex) != null) {
                player.sendPit(NamedTextColor.DARK_RED, Strings.text("build.tools.impl.copypaste.copy-paste-tool.copy.clipboard-busy.title"),
                        MiniText.mm(Strings.text("build.tools.impl.copypaste.copy-paste-tool.copy.clipboard-busy.body", "index", clipboardIndex)));
                return;
            }

            WorldDef worldDef = instance.getWorldDef();
            WorldClipDetails details = new WorldClipDetails(
                    worldDef.idHex(),
                    worldDef.id()
            );

            WorldClip clip = new WorldClip(java.util.UUID.randomUUID(), details, read.getVolume());
            player.getClipboard().setClip(clipboardIndex, clip);
            editItemBound(player, itemRef, s -> s.setClip(clip));

            player.msg().send(MsgCat.TOOL,
                    NamedTextColor.GREEN, Strings.text("build.tools.impl.copypaste.copy-paste-tool.copy.done.title"),
                    MiniText.mm(Strings.text("build.tools.impl.copypaste.copy-paste-tool.copy.done.body", "index", clipboardIndex + 1)),
                    SoundEvent.ENTITY_BREEZE_CHARGE, Pitch.rng(1.6, 0.2));
        }, player.scheduler());
    }

    @Override
    public void tickHolding(BuildPlayer player, ItemStack item) {
        PasteSelection selection = player.getPasteSelection();
        if (!player.canEditWorld()) {
            if (!(selection instanceof NoPasteSelection)) {
                selection.remove();
                player.setPasteSelection(new NoPasteSelection(player));
            }
            return;
        }

        CopyPasteSettings settings = getItemBound(item);
        WorldClip clip = settings.getClip(player);

        if (clip == null) {
            selection.remove();
            player.setPasteSelection(new NoPasteSelection(player));
        } else {
            boolean createNew = selection instanceof NoPasteSelection;
            boolean changeClip = selection instanceof PastingSelection pasting && clip != pasting.getClip();
            if (createNew || changeClip) {
                selection.remove();
                PastingSelection pasting = new PastingSelection(player, clip);
                player.setPasteSelection(pasting);
            }
        }

        player.getPasteSelection().tickHolding(settings);
    }

    @Override
    public List<Command> createCommands() {
        return List.of(
                new CopyCommand(this),
                new CopyPasteItemCommand(this),
                new RotateCommand(this),
                new FlipCommand(this)
        );
    }

    @Override
    public void writeUsage(List<Component> lore, CopyPasteSettings settings, Preferences preferences) {
        lore.add(MiniText.mm(Strings.text("build.tools.impl.copypaste.copy-paste-tool.usage.paste.header", "icon", InputFmt.LEFT_CLICK_GREEN)));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.copypaste.copy-paste-tool.usage.paste.body")));
        lore.add(Component.empty());
        lore.add(MiniText.mm(Strings.text("build.tools.impl.copypaste.copy-paste-tool.usage.copy.header", "icon", InputFmt.RIGHT_CLICK_GREEN)));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.copypaste.copy-paste-tool.usage.copy.body")));
    }

    @Override
    public void tickWithoutHolding(BuildPlayer player) {
        player.getPasteSelection().tickNotHolding();
    }

    @Override
    public void openSettingsMenu(BuildPlayer player, ItemRef itemRef) {
        new CopyPasteToolMenu(this, itemRef).display(player.getPlayer());
    }

    public static final class Preferences {
    }
}
