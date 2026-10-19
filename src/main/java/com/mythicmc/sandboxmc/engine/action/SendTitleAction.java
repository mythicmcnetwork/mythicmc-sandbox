package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.title.Title;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.time.Duration;
import java.util.List;

public final class SendTitleAction implements ActionType {

    @Override
    public String id() {
        return "send_title";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.send-title-action.name");
    }

    @Override
    public Material icon() {
        return Material.OAK_SIGN;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(
                ParamSpec.str("title", Strings.text("engine.action.send-title-action.param.title"),
                        Strings.text("engine.action.send-title-action.param.title-default")),
                ParamSpec.str("subtitle", Strings.text("engine.action.send-title-action.param.subtitle"), ""),
                ParamSpec.intg("fadeIn", Strings.text("engine.action.send-title-action.param.fade-in"), 10),
                ParamSpec.intg("stay", Strings.text("engine.action.send-title-action.param.stay"), 40),
                ParamSpec.intg("fadeOut", Strings.text("engine.action.send-title-action.param.fade-out"), 10));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        Player player = ctx.player();
        if (player == null) {
            return;
        }
        Title.Times times = Title.Times.times(
                ticks(Params.intg(params, "fadeIn", 10)),
                ticks(Params.intg(params, "stay", 40)),
                ticks(Params.intg(params, "fadeOut", 10)));
        Component title = ctx.render(Params.str(params, "title", ""));
        Component subtitle = ctx.render(Params.str(params, "subtitle", ""));
        if (title == null || subtitle == null) {
            return;
        }
        player.showTitle(Title.title(title, subtitle, times));
    }

    private static Duration ticks(int t) {
        return Duration.ofMillis(Math.max(0, t) * 50L);
    }
}
