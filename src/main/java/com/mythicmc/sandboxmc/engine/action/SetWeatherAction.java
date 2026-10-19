package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.Weather;
import net.minestom.server.item.Material;

import java.util.List;

public final class SetWeatherAction implements ActionType {

    @Override
    public String id() {
        return "set_weather";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.set-weather-action.name");
    }

    @Override
    public Material icon() {
        return Material.WATER_BUCKET;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(
                ParamSpec.enom("weather", Strings.text("engine.action.set-weather-action.param.weather"),
                        "CLEAR", List.of("CLEAR", "RAIN", "THUNDER")),
                ParamSpec.intg("transition", Strings.text("engine.action.set-weather-action.param.transition"), 0));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        Instance instance = ctx.instance();
        if (instance == null) {
            return;
        }
        Weather weather = switch (Params.str(params, "weather", "CLEAR").trim().toUpperCase()) {
            case "RAIN" -> Weather.RAIN;
            case "THUNDER" -> Weather.THUNDER;
            default -> Weather.CLEAR;
        };
        instance.setWeather(weather, Math.max(0, Params.intg(params, "transition", 0)));
    }
}
