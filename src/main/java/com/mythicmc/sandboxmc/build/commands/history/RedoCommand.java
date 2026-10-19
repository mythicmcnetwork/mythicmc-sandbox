package com.mythicmc.sandboxmc.build.commands.history;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.CreativeExecutor;
import com.mythicmc.sandboxmc.build.history.*;
import com.mythicmc.sandboxmc.build.history.audit.BuildAudit;
import com.mythicmc.sandboxmc.build.history.results.*;
import com.mythicmc.sandboxmc.build.history.results.history.EndOfHistoryResult;
import com.mythicmc.sandboxmc.build.history.results.history.HistoryChangedResult;
import com.mythicmc.sandboxmc.build.history.results.history.HistoryEditResult;
import com.mythicmc.sandboxmc.build.jobs.BlocksJob;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public class RedoCommand extends Command {
    private static final Logger LOG = LoggerFactory.getLogger(RedoCommand.class);

    private static final String LABEL = "redo";

    public RedoCommand() {
        super(LABEL, "/redo");
        setDefaultExecutor(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                redo(player);
            }
        });
    }

    public static void redo(BuildPlayer player) {
        if (!player.canEditWorld(true)) {
            return;
        }

        try {
            History history = player.getHistory();
            if (history.hasOngoingChanges()) {
                player.msg().send(MsgCat.HISTORY,
                        NamedTextColor.WHITE, Strings.text("build.commands.history.redo-command.not-yet-title"),
                        MiniText.mm(Strings.text("build.commands.history.redo-command.not-yet-message")),
                        SoundEvent.ITEM_SHIELD_BLOCK, 0.5);
                return;
            }

            player.getChangesByHand().flush();

            HistoryEditResult editResult = history.redo(player);
            if (editResult instanceof EndOfHistoryResult) {
                player.msg().send(MsgCat.HISTORY,
                        NamedTextColor.DARK_PURPLE, Strings.text("build.commands.history.redo-command.cant-redo-title"),
                        MiniText.mm(Strings.text("build.commands.history.redo-command.cant-redo-message")),
                        SoundEvent.ITEM_SHIELD_BLOCK, 1.1);
                return;
            } if (!(editResult instanceof HistoryChangedResult changed)) {
                player.msg().send(MsgCat.HISTORY, NamedTextColor.RED,
                        Strings.text("build.commands.history.redo-command.cant-undo-title"),
                        MiniText.mm(Strings.text("build.commands.history.redo-command.cant-undo-message")));
                return;
            }

            ChangeRecord undone = changed.initialRecord();
            ChangeResult result = changed.changeResult();
            handleChangeResult(player, undone, result);
        } catch (Throwable t) {
            LOG.error("Error with redo", t);
            player.sendPit(NamedTextColor.DARK_RED, Strings.text("build.commands.history.redo-command.error-title"),
                    MiniText.mm(Strings.text("build.commands.history.redo-command.error-message")));
        }
    }

    private static void handleChangeResult(BuildPlayer player, ChangeRecord undone, ChangeResult result) {
        CreativeInstance instance = player.getInstance();

        if (result instanceof ChangeResultList listed) {
            for (ChangeResult resultElem : listed.get()) {
                if (resultElem instanceof ExceptionResult error) {
                    handleError(player, undone, error);
                } else if (resultElem instanceof WorkChangeResult workChange) {
                    instance.getJobQueue().trySubmit(Strings.text("build.commands.history.redo-command.job-name"),
                            CreativeToolType.HISTORY, player, workChange.work());
                }
            }
            player.getHistory().add(undone, false);
            BuildAudit.redo(player, undone.meta());
            sendReverseEffects(player, undone.meta());
        } else if (result instanceof ExceptionResult error) {
            handleError(player, undone, error);
        } else if (result instanceof WorkChangeResult workChange) {
            BlocksJob redoJob = instance.getJobQueue().trySubmit(
                    Strings.text("build.commands.history.redo-command.job-name"),
                    CreativeToolType.HISTORY, player, workChange.work());
            if (redoJob == null) {
                player.getHistory().addFuture(undone);
                player.msg().send(MsgCat.HISTORY,
                        NamedTextColor.LIGHT_PURPLE, Strings.text("build.commands.history.redo-command.queue-fail-title"),
                        MiniText.mm(Strings.text("build.commands.history.redo-command.queue-fail-message")),
                        SoundEvent.ENTITY_VILLAGER_WORK_MASON, 0.7);
            } else {
                player.getHistory().add(OngoingChange.fromJob(redoJob, undone.meta()), false);
                BuildAudit.redo(player, undone.meta());
                sendReverseEffects(player, undone.meta());
            }
        } else if (result instanceof InstantResult) {
            player.getHistory().add(undone, false);
            BuildAudit.redo(player, undone.meta());
            sendReverseEffects(player, undone.meta());
        } else {
            player.sendPitError(MiniText.mm(Strings.text("build.commands.history.redo-command.unhandled-message")));
        }
    }

    private static void handleError(BuildPlayer player, ChangeRecord undone, ExceptionResult error) {
        Throwable exception = error.throwable();
        LOG.error(("ExceptionResult from redoing " + String.valueOf(undone.change().getType())), exception);
        player.msg().send(MsgCat.HISTORY,
                NamedTextColor.DARK_RED, Strings.text("build.commands.history.redo-command.apply-error-title"),
                MiniText.mm(Strings.text("build.commands.history.redo-command.apply-error-message")),
                SoundEvent.ENTITY_WOLF_WHINE, 1.1);
    }


    private static void sendReverseEffects(BuildPlayer player, ChangeMeta meta) {
        double initialPitch = meta.soundPitch();
        player.broadcast().send(MsgCat.HISTORY,
                NamedTextColor.YELLOW, Strings.text("build.commands.history.redo-command.redo-broadcast-title"),
                meta.chatText().color(NamedTextColor.GRAY),
                meta.sound(), Pitch.base(initialPitch), 0.8);
    }
}
