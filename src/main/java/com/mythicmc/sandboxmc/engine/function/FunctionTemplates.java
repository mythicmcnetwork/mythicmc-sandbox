package com.mythicmc.sandboxmc.engine.function;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.List;

/** Templates are built fresh on every call so two functions never share state. */
public enum FunctionTemplates {

    WELCOME(Strings.text("engine.function.function-templates.welcome.display-name"),
            Material.fromKey("minecraft:oak_sign")) {
        @Override
        public List<ActionInstance> body() {
            return List.of(
                    action("send_title", params -> {
                        params.addProperty("title", Strings.text("engine.function.function-templates.welcome.title"));
                        params.addProperty("subtitle", Strings.text("engine.function.function-templates.welcome.subtitle"));
                        params.addProperty("fadeIn", 10);
                        params.addProperty("stay", 40);
                        params.addProperty("fadeOut", 10);
                    }),
                    action("send_actionbar", params ->
                            params.addProperty("text", Strings.text("engine.function.function-templates.welcome.actionbar"))));
        }
    },

    ANNOUNCE(Strings.text("engine.function.function-templates.announce.display-name"),
            Material.fromKey("minecraft:bell")) {
        @Override
        public List<ActionInstance> body() {
            return List.of(action("broadcast_house", params ->
                    params.addProperty("text", Strings.text("engine.function.function-templates.announce.text"))));
        }
    };

    private final String displayName;
    private final Material icon;

    FunctionTemplates(String displayName, Material icon) {
        this.displayName = displayName;
        this.icon = icon;
    }

    public String displayName() {
        return displayName;
    }

    public Material icon() {
        return icon;
    }

    public abstract List<ActionInstance> body();

    private static ActionInstance action(String typeId, java.util.function.Consumer<JsonObject> fill) {
        JsonObject params = new JsonObject();
        fill.accept(params);
        return new ActionInstance(typeId, params);
    }
}
