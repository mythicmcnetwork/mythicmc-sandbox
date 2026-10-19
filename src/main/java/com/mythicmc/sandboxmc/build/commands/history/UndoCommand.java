package com.mythicmc.sandboxmc.build.commands.history;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.CreativeExecutor;
import com.mythicmc.sandboxmc.build.history.ChangeMeta;
import com.mythicmc.sandboxmc.build.history.ChangeRecord;
import com.mythicmc.sandboxmc.build.history.History;
import com.mythicmc.sandboxmc.build.history.audit.BuildAudit;
import com.mythicmc.sandboxmc.build.history.results.*;
import com.mythicmc.sandboxmc.build.history.results.history.EndOfHistoryResult;
import com.mythicmc.sandboxmc.build.history.results.history.HistoryChangedResult;
import com.mythicmc.sandboxmc.build.history.results.history.HistoryEditResult;
import com.mythicmc.sandboxmc.build.jobs.BlocksJob;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public class UndoCommand extends Command {
    private static final Logger LOG = LoggerFactory.getLogger(UndoCommand.class);

    public static final String LABEL = "undo";

    public UndoCommand() {
        super(LABEL, "/undo");

        setDefaultExecutor(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                undo(player);
            }
        });
    }

    public static void undo(BuildPlayer player) {
        if (!player.canEditWorld(true)) {
            return;
        }

        try {
            History playerHistory = player.getHistory();
            if (playerHistory.hasOngoingChanges()) {
                player.msg().send(MsgCat.HISTORY,
                        NamedTextColor.WHITE, Strings.text("build.commands.history.undo-command.not-yet.title"), MiniText.mm(Strings.text("build.commands.history.undo-command.not-yet.message")),
                        SoundEvent.ITEM_SHIELD_BLOCK, 0.5);
                return;
            }

            player.getChangesByHand().flush();

            HistoryEditResult editResult = playerHistory.undo(player);
            if (editResult instanceof EndOfHistoryResult) {
                player.msg().send(MsgCat.HISTORY,
                        NamedTextColor.LIGHT_PURPLE, Strings.text("build.commands.history.undo-command.cant-undo.title"), MiniText.mm(Strings.text("build.commands.history.undo-command.end-of-history.message")),
                        SoundEvent.ITEM_SHIELD_BLOCK, 0.5);
                return;
            } if (!(editResult instanceof HistoryChangedResult changed)) {
                player.sendPit(NamedTextColor.RED, Strings.text("build.commands.history.undo-command.cant-undo.title"), MiniText.mm(Strings.text("build.commands.history.undo-command.unknown-change.message")));
                return;
            }

            ChangeRecord undone = changed.initialRecord();
            ChangeResult result = changed.changeResult();
            handleChangeResult(player, undone, result);
        } catch (Throwable t) {
            LOG.error("Error with undo", t);
            player.sendPitError(MiniText.mm(Strings.text("build.commands.history.undo-command.unwind-error")));
        }
    }

    private static void handleChangeResult(BuildPlayer player, ChangeRecord undone, ChangeResult result) {
        CreativeInstance instance = player.getInstance();

        if (result instanceof ChangeResultList list) {
            for (ChangeResult resultElem : list.get()) {
                if (resultElem instanceof ExceptionResult error) {
                    handleError(player, undone, error);
                } else if (resultElem instanceof WorkChangeResult workChange) {
                    instance.getJobQueue().trySubmit("Undo", CreativeToolType.HISTORY, player, workChange.work());
                }
            }
            BuildAudit.undo(player, undone.meta());
            sendReverseEffects(player, undone.meta());
        } else if (result instanceof ExceptionResult error) {
            handleError(player, undone, error);
        } else if (result instanceof WorkChangeResult workChange) {
            BuildAudit.undo(player, undone.meta());
            BlocksJob undoJob = instance.getJobQueue().trySubmit("Undo", CreativeToolType.HISTORY, player, workChange.work());
            if (undoJob == null) {
                player.getHistory().add(undone, false);
                player.msg().send(MsgCat.HISTORY,
                        NamedTextColor.LIGHT_PURPLE, Strings.text("build.commands.history.undo-command.requeued.title"), MiniText.mm(Strings.text("build.commands.history.undo-command.requeued.message")),
                        SoundEvent.ENTITY_VILLAGER_WORK_MASON, 0.7);
            } else {
                sendReverseEffects(player, undone.meta());
            }
        } else if (result instanceof InstantResult) {
            BuildAudit.undo(player, undone.meta());
            sendReverseEffects(player, undone.meta());
        } else {
            player.sendPitError(MiniText.mm(Strings.text("build.commands.history.undo-command.unhandled-result")));
        }
    }

    private static void handleError(BuildPlayer player, ChangeRecord undone, ExceptionResult error) {
        Throwable exception = error.throwable();
        LOG.error(("ExceptionResult from undoing " + String.valueOf(undone.change().getType())), exception);
        player.playSound(SoundEvent.ENTITY_WOLF_WHINE, 1.1);
        player.sendPitError(MiniText.mm(Strings.text("build.commands.history.undo-command.apply-error")));
    }


    private static void sendReverseEffects(BuildPlayer player, ChangeMeta meta) {
        double initialPitch = meta.soundPitch();
        double pitch = initialPitch >= 1.0 ? 0.5 : 2.0;
        player.broadcast().send(MsgCat.HISTORY,
                NamedTextColor.RED, "UNDO!", meta.chatText().decorate(TextDecoration.STRIKETHROUGH).color(NamedTextColor.GRAY),
                meta.sound(), Pitch.base(pitch), 0.8);
    }
}
