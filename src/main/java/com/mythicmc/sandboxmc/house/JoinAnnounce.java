package com.mythicmc.sandboxmc.house;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.engine.function.FunctionStore;
import com.mythicmc.sandboxmc.permission.VisitorMode;
import com.mythicmc.sandboxmc.session.Vanish;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Editable engine function seeded once per house (FunctionStore#seedDefault); runs with the joiner as the acting
 * player.
 */
public final class JoinAnnounce {

    public static final String FUNCTION = "on_join";

    private JoinAnnounce() {
    }

    /**
     * Mutable: the seeded body is the list the owner edits until the first save round-trips it through Gson; an
     * immutable one threw on the first "add action" click.
     */
    public static List<ActionInstance> defaultBody() {
        JsonObject params = new JsonObject();
        params.addProperty("text", Strings.text("house.join-announce.default-message"));
        List<ActionInstance> body = new ArrayList<>(1);
        body.add(new ActionInstance("broadcast_house", params));
        return body;
    }

    public static void onEnter(House house, Player joiner) {
        if (house == null || joiner == null) {
            return;
        }
        FunctionStore functions = SandboxServices.functionStore();
        Engine engine = SandboxServices.engine();
        if (functions == null || engine == null) {
            return;
        }
        functions.seedDefault(house, FUNCTION, JoinAnnounce::defaultBody);
        // The owner is not a join, unless previewing as a visitor.
        boolean ownerAtHome = house.owner().equals(joiner.getUuid())
                && !VisitorMode.isActive(joiner.getUuid());
        if (ownerAtHome || Vanish.isVanished(joiner.getUuid())) {
            return;
        }
        ActionContext ctx = engine.context(joiner, house.instance());
        ctx.functions().run(house, FUNCTION, ctx);
    }
}
