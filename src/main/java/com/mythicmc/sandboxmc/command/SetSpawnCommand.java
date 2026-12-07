package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.audit.SelfAudited;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;

/** Moves the visitor spawn to the caller; the BUILD gate is the command condition. */
public final class SetSpawnCommand extends SandboxCommands.PlayerCommand implements SelfAudited {
    public SetSpawnCommand(HouseManager houses) {
        super(Gates.of(Capability.BUILD, Strings.text("command.set-spawn-command.gate.refusal")),
                "command.set-spawn-command.player-only", player -> {
                    House house = houses.byInstance(player.getInstance());
                    if (house == null) {
                        player.sendActionBar(Msg.plain(Msg.FAIL, Strings.text("command.set-spawn-command.stand-in-sandbox")));
                        Sounds.fail(player);
                        return;
                    }
                    house.settings().setVisitorSpawn(player.getPosition());
                    house.settings().save();
                    AuditLog.record(house, player, AuditAction.SETTING_SPAWN, "Visitor spawn", "Moved here");
                    player.sendActionBar(Msg.plain(Msg.SUCCESS, Strings.text("command.set-spawn-command.set")));
                    Sounds.success(player);
                }, "setspawn");
    }
}
