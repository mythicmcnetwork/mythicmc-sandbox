package com.mythicmc.sandboxmc.gui;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.item.Material;

import java.util.List;

/**
 * Run Command is deliberately absent: {@code run_command_player} only runs for the house owner, so a visitor-facing
 * preset would look broken.
 */
public enum ComponentPreset {

    CLOSE("close", Material.BARRIER, Strings.text("gui.component-preset.close.label"),
            Strings.text("gui.component-preset.close.description"), Input.NONE),
    BACK("back", Material.ARROW, Strings.text("gui.component-preset.back.label"),
            Strings.text("gui.component-preset.back.description"), Input.GUI),
    LINK("link", Material.BOOK, Strings.text("gui.component-preset.link.label"),
            Strings.text("gui.component-preset.link.description"), Input.GUI),
    TELEPORT("teleport", Material.ENDER_PEARL, Strings.text("gui.component-preset.teleport.label"),
            Strings.text("gui.component-preset.teleport.description"), Input.HERE),
    MESSAGE("message", Material.PAPER, Strings.text("gui.component-preset.message.label"),
            Strings.text("gui.component-preset.message.description"), Input.TEXT),
    INFO("info", Material.OAK_SIGN, Strings.text("gui.component-preset.info.label"),
            Strings.text("gui.component-preset.info.description"), Input.NONE),
    BACKGROUND("background", Material.GRAY_STAINED_GLASS_PANE, Strings.text("gui.component-preset.background.label"),
            Strings.text("gui.component-preset.background.description"), Input.NONE);

    public enum Input { NONE, GUI, TEXT, HERE }

    private final String idBase;
    private final Material icon;
    private final String label;
    private final String description;
    private final Input input;

    ComponentPreset(String idBase, Material icon, String label, String description, Input input) {
        this.idBase = idBase;
        this.icon = icon;
        this.label = label;
        this.description = description;
        this.input = input;
    }

    public String idBase() {
        return idBase;
    }

    public Material icon() {
        return icon;
    }

    public String label() {
        return label;
    }

    public String description() {
        return description;
    }

    public Input input() {
        return input;
    }

    public GuiComponent build(String id, String value, Pos here) {
        GuiComponent c = new GuiComponent(id);
        c.materialKey = icon.key().asString();
        switch (this) {
            case CLOSE -> {
                c.name = Strings.text("gui.component-preset.close.name");
                c.onPass.add(action("close_inventory", new JsonObject()));
            }
            case BACK -> {
                c.name = Strings.text("gui.component-preset.back.name");
                c.onPass.add(openGui(value));
            }
            case LINK -> {
                c.name = "&a" + value;
                c.lore = new java.util.ArrayList<>(Strings.lines("gui.component-preset.link.lore"));
                c.onPass.add(openGui(value));
            }
            case TELEPORT -> {
                c.name = Strings.text("gui.component-preset.teleport.name");
                c.lore = new java.util.ArrayList<>(Strings.lines("gui.component-preset.teleport.lore"));
                JsonObject p = new JsonObject();
                p.addProperty("x", round(here.x()));
                p.addProperty("y", round(here.y()));
                p.addProperty("z", round(here.z()));
                p.addProperty("yaw", round(here.yaw()));
                p.addProperty("pitch", round(here.pitch()));
                c.onPass.add(action("close_inventory", new JsonObject()));
                c.onPass.add(action("teleport", p));
            }
            case MESSAGE -> {
                c.name = Strings.text("gui.component-preset.message.name");
                c.lore = new java.util.ArrayList<>(Strings.lines("gui.component-preset.message.lore"));
                JsonObject p = new JsonObject();
                p.addProperty("text", value);
                c.onPass.add(action("send_message", p));
            }
            case INFO -> {
                c.name = Strings.text("gui.component-preset.info.name");
                c.lore = new java.util.ArrayList<>(Strings.lines("gui.component-preset.info.lore"));
            }
            case BACKGROUND -> c.name = "&7"; // non-blank, else the pane shows its material name
        }
        return c;
    }

    private static ActionInstance openGui(String guiId) {
        JsonObject p = new JsonObject();
        p.addProperty("gui", guiId);
        return action("open_gui", p);
    }

    private static ActionInstance action(String typeId, JsonObject params) {
        return new ActionInstance(typeId, params);
    }

    private static double round(double v) {
        return Math.round(v * 10.0) / 10.0;
    }
}
