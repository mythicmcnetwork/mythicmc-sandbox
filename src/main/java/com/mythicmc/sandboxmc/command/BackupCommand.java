package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.backup.BackupHooks;
import com.mythicmc.sandboxmc.backup.BackupManifest;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.rank.Staff;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.ArgumentString;
import net.minestom.server.command.builder.arguments.number.ArgumentNumber;
import net.minestom.server.command.builder.arguments.ArgumentWord;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import net.minestom.server.entity.Player;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Restore refuses while the plot is loaded: Minestom would autosave its in-memory world over the restored directory.
 */
public final class BackupCommand extends Command implements Gated {

    private final Staff staff;

    private static final long CONFIRM_WINDOW_MS = 20_000L;

    private record Pending(UUID staff, UUID owner, int slot, String id, long expiresAt) {
    }

    private volatile Pending pending;

    public BackupCommand(BackupHooks backups, HouseManager houses, Staff staff) {
        super("backup");
        this.staff = staff;

        setDefaultExecutor((sender, ctx) -> {
            if (!admin(sender, staff)) {
                return;
            }
            Msg.line(sender, Strings.text("command.backup-command.usage"));
        });

        ArgumentWord actionArg = ArgumentType.Word("action").from("take", "list", "verify", "restore");
        actionArg.setSuggestionCallback((sender, ctx, suggestion) -> {
            if (sender instanceof Player player && staff.isAdmin(player)) {
                for (String s : List.of("take", "list", "verify", "restore")) {
                    suggestion.addEntry(new SuggestionEntry(s));
                }
            }
        });
        ArgumentString playerArg = ArgumentType.String("player");
        ArgumentNumber<Integer> slotArg = ArgumentType.Integer("slot").between(1, HouseManager.MAX_SLOTS);
        ArgumentString idArg = ArgumentType.String("id");

        addSyntax((sender, ctx) -> {
            if (!admin(sender, staff)) {
                return;
            }
            UUID owner = resolve(ctx.get(playerArg));
            int slot = ctx.get(slotArg);
            switch (ctx.get(actionArg)) {
                case "take" -> take(sender, backups, owner, slot);
                case "list" -> list(sender, backups, owner, slot);
                default -> Msg.cant(sender, Strings.text("command.backup-command.need-id"));
            }
        }, actionArg, playerArg, slotArg);

        addSyntax((sender, ctx) -> {
            if (!admin(sender, staff)) {
                return;
            }
            UUID owner = resolve(ctx.get(playerArg));
            int slot = ctx.get(slotArg);
            String id = ctx.get(idArg);
            switch (ctx.get(actionArg)) {
                case "verify" -> verify(sender, backups, owner, slot, id);
                case "restore" -> restore(sender, backups, houses, owner, slot, id);
                default -> Msg.cant(sender, Strings.text("command.backup-command.unknown-action"));
            }
        }, actionArg, playerArg, slotArg, idArg);
    }

    private void take(net.minestom.server.command.CommandSender sender, BackupHooks backups, UUID owner, int slot) {
        Msg.line(sender, Strings.text("command.backup-command.snapshotting", "owner", owner, "slot", slot));
        backups.manual(owner, slot).whenComplete((manifest, error) -> {
            if (error != null || manifest == null) {
                Msg.cant(sender, Strings.text("command.backup-command.snapshot-failed", "reason",
                        error != null ? error.getMessage() : Strings.text("command.backup-command.no-directory-yet")));
                return;
            }
            Msg.line(sender, Strings.text("command.backup-command.snapshot-summary", "id", manifest.id(),
                    "count", manifest.files().size(), "size", human(manifest.totalBytes())));
        });
    }

    private void list(net.minestom.server.command.CommandSender sender, BackupHooks backups, UUID owner, int slot) {
        offTick(() -> {
            try {
                List<BackupManifest> all = backups.service().list(owner, slot);
                if (all.isEmpty()) {
                    Msg.line(sender, Strings.text("command.backup-command.no-snapshots", "owner", owner, "slot", slot));
                    return;
                }
                Msg.line(sender, Strings.text("command.backup-command.snapshots-header", "owner", owner, "slot", slot, "count", all.size()));
                all.stream().limit(15).forEach(m -> Msg.line(sender, Strings.text("command.backup-command.snapshot-row",
                        "id", m.id(), "ago", ago(m.createdAt()), "count", m.files().size(), "size", human(m.totalBytes()))));
            } catch (Exception e) {
                Msg.error(sender, Strings.text("command.backup-command.read-failed", "error", e.getMessage()));
            }
        });
    }

    private void verify(net.minestom.server.command.CommandSender sender, BackupHooks backups,
                        UUID owner, int slot, String id) {
        offTick(() -> {
            try {
                BackupManifest manifest = backups.service().find(owner, slot, id);
                if (manifest == null) {
                    Msg.cant(sender, Strings.text("command.backup-command.no-snapshot", "id", id));
                    return;
                }
                List<String> broken = backups.service().verify(manifest);
                if (broken.isEmpty()) {
                    Msg.line(sender, Strings.text("command.backup-command.restorable", "id", id, "count", manifest.files().size()));
                } else {
                    Msg.cant(sender, Strings.text("command.backup-command.not-restorable", "id", id,
                            "count", broken.size(), "first", broken.get(0)));
                }
            } catch (Exception e) {
                Msg.error(sender, Strings.text("command.backup-command.verify-failed", "error", e.getMessage()));
            }
        });
    }

    private void restore(net.minestom.server.command.CommandSender sender, BackupHooks backups,
                         HouseManager houses, UUID owner, int slot, String id) {
        if (houses.loadedHouse(owner, slot) != null) {
            Msg.cant(sender, Strings.text("command.backup-command.plot-loaded"));
            return;
        }
        UUID actor = sender instanceof Player p ? p.getUuid() : null;
        Pending armed = pending;
        boolean confirmed = armed != null
                && armed.owner.equals(owner) && armed.slot == slot && armed.id.equals(id)
                && java.util.Objects.equals(armed.staff, actor)
                && System.currentTimeMillis() < armed.expiresAt;
        if (!confirmed) {
            pending = new Pending(actor, owner, slot, id, System.currentTimeMillis() + CONFIRM_WINDOW_MS);
            Msg.line(sender, Strings.text("command.backup-command.confirm-replace", "owner", owner, "slot", slot, "id", id));
            Msg.line(sender, Strings.text("command.backup-command.confirm-again"));
            return;
        }
        pending = null;
        offTick(() -> {
            try {
                BackupManifest manifest = backups.service().find(owner, slot, id);
                if (manifest == null) {
                    Msg.cant(sender, Strings.text("command.backup-command.no-snapshot", "id", id));
                    return;
                }
                backups.service().restore(backups.plotDir(owner, slot), manifest, System.currentTimeMillis());
                Msg.success(sender, Strings.text("command.backup-command.restored", "owner", owner, "slot", slot, "id", id));
            } catch (Exception e) {
                Msg.error(sender, Strings.text("command.backup-command.restore-refused", "error", e.getMessage()));
            }
        });
    }

    private boolean admin(net.minestom.server.command.CommandSender sender, Staff staff) {
        if (sender instanceof Player player && staff.isAdmin(player)) {
            return true;
        }
        Msg.cant(sender, Strings.text("command.backup-command.no-permission"));
        if (sender instanceof Player p) {
            Sounds.fail(p);
        }
        return false;
    }

    private static UUID resolve(String name) {
        try {
            return UUID.fromString(name);
        } catch (IllegalArgumentException notAUuid) {
            return UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        }
    }

    // Disk work, never on the tick.
    private static void offTick(Runnable work) {
        Thread.ofVirtual().name("backup-command").start(work);
    }

    private static String ago(long epochMillis) {
        Duration d = Duration.between(Instant.ofEpochMilli(epochMillis), Instant.now());
        if (d.toMinutes() < 1) {
            return Strings.text("command.backup-command.ago.just-now");
        }
        if (d.toHours() < 1) {
            return Strings.text("command.backup-command.ago.minutes", "minutes", d.toMinutes());
        }
        if (d.toDays() < 1) {
            return Strings.text("command.backup-command.ago.hours", "hours", d.toHours());
        }
        return Strings.text("command.backup-command.ago.days", "days", d.toDays());
    }

    private static String human(long bytes) {
        if (bytes < 1024) {
            return Strings.text("command.backup-command.human.bytes", "bytes", bytes);
        }
        if (bytes < 1024 * 1024) {
            return Strings.text("command.backup-command.human.kb", "value", String.format("%.1f", bytes / 1024.0));
        }
        return Strings.text("command.backup-command.human.mb", "value", String.format("%.1f", bytes / (1024.0 * 1024.0)));
    }

    @Override
    public MenuGate gate() {
        return MenuGate.custom("staff.admin", staff::isAdmin);
    }
}
