package com.mythicmc.sandboxmc.engine.trigger;

import com.mythicmc.sandboxmc.engine.TriggerType;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

/** One on_command behaviour is stored per command name, so no params. */
public final class OnCommandTrigger implements TriggerType {

    public static final String ID = "on_command";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String displayName() {
        return Strings.text("engine.trigger.on-command-trigger.display-name");
    }

    @Override
    public Material icon() {
        return Material.fromKey("minecraft:command_block");
    }
}
