package com.mythicmc.sandboxmc.engine.condition;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ConditionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.region.Region;
import com.mythicmc.sandboxmc.region.RegionProperty;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.List;

/** Whether one region's property is in force at a value ("default" matches unset), live script values included. */
public final class RegionPropertyCondition implements ConditionType {

    @Override
    public String id() {
        return "region_property";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.condition.region-property-condition.name");
    }

    @Override
    public Material icon() {
        return Material.COMPARATOR;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(
                ParamSpec.str("region", Strings.text("engine.condition.region-property-condition.param.region"), "arena"),
                ParamSpec.enom("property", Strings.text("engine.condition.region-property-condition.param.property"),
                        RegionProperty.PVP.id(), RegionProperty.ids()),
                ParamSpec.str("value", Strings.text("engine.condition.region-property-condition.param.value"), "on"));
    }

    @Override
    public boolean test(ActionContext ctx, JsonObject params) {
        String propertyId = Params.str(params, "property", RegionProperty.PVP.id());
        String actual = ctx.regions().property(ctx.house(), ctx.resolve(Params.str(params, "region", "arena")), propertyId);
        String wanted = ctx.resolve(Params.str(params, "value", "on")).trim();
        if (wanted.equalsIgnoreCase(Region.LIVE_DEFAULT)) {
            return actual == null;
        }
        RegionProperty property = RegionProperty.byId(propertyId);
        return actual != null && property != null && actual.equals(property.normalize(wanted));
    }
}
