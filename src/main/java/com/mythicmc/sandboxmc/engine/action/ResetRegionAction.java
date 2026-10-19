package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.List;

/**
 * Refills a region's rows with a build pattern and lifts everyone inside onto its top: a mine reset. One action per
 * layer, top layer first. The fill runs over the next ticks, see RegionReset.
 */
public final class ResetRegionAction implements ActionType {

    @Override
    public String id() {
        return "reset_region";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.reset-region-action.name");
    }

    @Override
    public Material icon() {
        return Material.TNT;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(
                ParamSpec.str("region", Strings.text("engine.action.reset-region-action.param.region"), "mine"),
                ParamSpec.text("pattern", Strings.text("engine.action.reset-region-action.param.pattern"),
                        "90%stone,10%coal_ore"),
                ParamSpec.intg("from_y", Strings.text("engine.action.reset-region-action.param.from-y"), -64)
                        .coord(ParamSpec.Coord.MIN_Y),
                ParamSpec.intg("to_y", Strings.text("engine.action.reset-region-action.param.to-y"), 320)
                        .coord(ParamSpec.Coord.MAX_Y));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        ctx.regions().reset(ctx.house(),
                Params.str(params, "region", "mine"),
                Params.str(params, "pattern", "stone"),
                Params.intg(params, "from_y", -64),
                Params.intg(params, "to_y", 320));
    }
}
