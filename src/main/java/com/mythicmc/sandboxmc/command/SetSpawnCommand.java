package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.audit.SelfAudited;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

public final class SetSpawnCommand extends Command implements Gated, SelfAudited {

    public SetSpawnCommand(HouseManager houses) {
        super("setspawn");

        setDefaultExecutor((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                Msg.cant(sender, Strings.text("command.set-spawn-command.player-only"));
                return;
            }
            if (!Access.can(player, Capability.BUILD)) {
                player.sendActionBar(Msg.plain(Msg.FAIL,
                        Strings.text("command.set-spawn-command.not-own-sandbox")));
                Sounds.fail(player);
                return;
            }
            House house = houses.byInstance(player.getInstance());
            if (house == null) {
                player.sendActionBar(Msg.plain(Msg.FAIL,
                        Strings.text("command.set-spawn-command.stand-in-sandbox")));
                Sounds.fail(player);
                return;
            }
            house.settings().setVisitorSpawn(player.getPosition());
            house.settings().save();
            AuditLog.record(house, player, AuditAction.SETTING_SPAWN, "Visitor spawn", "Moved here");
            player.sendActionBar(Msg.plain(Msg.SUCCESS, Strings.text("command.set-spawn-command.set")));
            Sounds.success(player);
        });
    }

    @Override
    public MenuGate gate() {
        return Gates.of(Capability.BUILD, Strings.text("command.set-spawn-command.gate.refusal"));
    }
}
