package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.region.RegionProperty;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.List;

/**
 * Changes a region property live, e.g. turn an arena's pvp on when a round starts. Lasts until the sandbox unloads
 * and is never saved; "saved" returns to the editor's value.
 */
public final class SetRegionPropertyAction implements ActionType {

    @Override
    public String id() {
        return "set_region_property";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.set-region-property-action.name");
    }

    @Override
    public Material icon() {
        return Material.COMPARATOR;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(
                ParamSpec.str("region", Strings.text("engine.action.set-region-property-action.param.region"), "arena"),
                ParamSpec.enom("property", Strings.text("engine.action.set-region-property-action.param.property"),
                        RegionProperty.PVP.id(), RegionProperty.ids()),
                ParamSpec.str("value", Strings.text("engine.action.set-region-property-action.param.value"), "on"));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        ctx.regions().setLiveProperty(ctx.house(),
                ctx.resolve(Params.str(params, "region", "arena")),
                Params.str(params, "property", RegionProperty.PVP.id()),
                ctx.resolve(Params.str(params, "value", "on")));
    }
}
