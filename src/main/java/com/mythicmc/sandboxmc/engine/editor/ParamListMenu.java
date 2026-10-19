package com.mythicmc.sandboxmc.engine.editor;

import com.mythicmc.sandboxmc.permission.Gates;
import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.builtin.StaticButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ConditionType;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.engine.EngineType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.engine.ParamType;
import com.mythicmc.sandboxmc.build.mode.BuildMode;
import com.mythicmc.sandboxmc.region.RegionBox;
import com.mythicmc.sandboxmc.sound.Sounds;
import net.minestom.server.coordinate.BlockVec;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Edits mutate the shared params object in place and every callback re-opens this menu. The delete control
 * is supplied by the owning list editor (null hides it).
 */
public final class ParamListMenu extends ChestMenu {

    private static final int[] CONTENT = contentSlots();

    private final Engine engine;
    private final House house;
    private final EngineType type;
    private final JsonObject params;
    private final String title;
    private final Runnable onDelete;
    private final Consumer<Player> back;
    private final Runnable onEdited;

    private ParamListMenu(Engine engine, House house, EngineType type, JsonObject params, String title,
                          Runnable onDelete, Consumer<Player> back, Runnable onEdited) {
        super(title);
        this.engine = engine;
        this.house = house;
        this.type = type;
        this.params = params;
        this.title = title;
        this.onDelete = onDelete;
        this.back = back;
        this.onEdited = onEdited;
    }

    @Override
    protected void registerButtons() {
        List<ParamSpec> specs = type.params();

        if (specs.isEmpty()) {
            Lore lore = new Lore();
            lore.wrap(Strings.text("engine.editor.param-list-menu.no-settings.description"));
            reg(22, new StaticButton(MenuStack.of(Material.GRAY_DYE, MiniText.mm(Strings.text(
                    "engine.editor.param-list-menu.no-settings.name")), lore)));
        }
        for (int i = 0; i < specs.size() && i < CONTENT.length; i++) {
            ParamSpec spec = specs.get(i);
            reg(CONTENT[i], new MenuButton(() -> renderSpec(spec), (p, c) -> {
                if (spec.coord() != null && c.isSneakClick()) {
                    fillFromSelection(p);
                } else {
                    editSpec(p, spec);
                }
            }));
        }

        if (onDelete != null) {
            reg(size.bottomCenter() - 2, new MenuButton(this::renderDelete, (p, c) -> onDelete.run()));
        }
        reg(size.bottomCenter() - 1, new MenuButton(this::renderBack, (p, c) -> {
            back.accept(p);
        }));
        reg(size.bottomCenter(), new MenuButton(this::renderClose, (p, c) -> p.closeInventory()));
    }

    private ItemStack renderSpec(ParamSpec spec) {
        Component name = MiniText.mm("<title>" + spec.label());
        Lore lore = new Lore();
        lore.add(ParamEditor.display(spec, params));
        lore.addEmpty();
        lore.add(Strings.text("engine.editor.param-list-menu.click-edit"));
        if (spec.coord() != null) {
            lore.add(Strings.text("engine.editor.param-list-menu.selection.hint"));
        }
        return MenuStack.of(iconFor(spec), name, lore);
    }

    /** Fills every coordinate param of this type from the Build Mode selection at once (see ParamSpec.Coord). */
    private void fillFromSelection(Player p) {
        boolean needsBox = false, needsCorner = false;
        for (ParamSpec spec : type.params()) {
            if (spec.coord() == ParamSpec.Coord.MIN_Y || spec.coord() == ParamSpec.Coord.MAX_Y) {
                needsBox = true;
            } else if (spec.coord() != null) {
                needsCorner = true;
            }
        }
        RegionBox box = BuildMode.selectionBox(p, p.getInstance());
        BlockVec corner = BuildMode.selectionPos1(p, p.getInstance());
        if (needsBox && box == null || needsCorner && corner == null) {
            p.sendMessage(MiniText.mm(Strings.text(p, needsBox
                    ? "engine.editor.param-list-menu.selection.need-both"
                    : "engine.editor.param-list-menu.selection.need-corner")));
            Sounds.fail(p);
            return;
        }
        List<String> parts = new ArrayList<>();
        for (ParamSpec spec : type.params()) {
            if (spec.coord() == null) {
                continue;
            }
            double v = switch (spec.coord()) {
                case BLOCK_X -> corner.blockX();
                case BLOCK_Y -> corner.blockY();
                case BLOCK_Z -> corner.blockZ();
                case STAND_X -> corner.blockX() + 0.5;
                case STAND_Y -> corner.blockY() + 1;
                case STAND_Z -> corner.blockZ() + 0.5;
                case MIN_Y -> box.minY();
                case MAX_Y -> box.maxY();
            };
            if (spec.type() == ParamType.INT) {
                params.addProperty(spec.key(), (long) Math.floor(v));
            } else {
                params.addProperty(spec.key(), v);
            }
            parts.add(part(p, spec.label(), v == Math.rint(v) ? Long.toString((long) v) : Double.toString(v)));
        }
        if (onEdited != null) {
            onEdited.run();
        }
        Sounds.success(p);
        announce(p, Msg.SUCCESS, "set", "parts", joinParts(p, parts));
        open0(p, engine, house, type, params, title, onDelete, back, onEdited);
    }

    private void editSpec(Player p, ParamSpec spec) {
        JsonObject before = params.deepCopy();
        ParamEditor.edit(p, engine, house, spec, params, () -> {
            // Flush before re-rendering: a nested list's params object is a deserialised copy, so its owner
            // must re-serialise after every edit or Esc drops it.
            if (onEdited != null) {
                onEdited.run();
            }
            // A cancelled or invalid input leaves params equal to the snapshot, so it says nothing. Nested
            // lists report their own adds and removes.
            if (!before.equals(params) && spec.type() != ParamType.ACTION_LIST
                    && spec.type() != ParamType.CONDITION_LIST) {
                announceEdit(p, spec);
            }
            open0(p, engine, house, type, params, title, onDelete, back, onEdited);
        }, onEdited);
    }

    private void announceEdit(Player p, ParamSpec spec) {
        String label = MiniText.escape(spec.label());
        switch (spec.type()) {
            case BOOLEAN -> {
                boolean on = Boolean.parseBoolean(ParamEditor.raw(spec, params));
                announce(p, on ? Msg.SUCCESS : Msg.WARN, on ? "turned-on" : "turned-off", "label", label);
            }
            case PARTICLE, SOUND -> announce(p, Msg.SUCCESS, "updated", "label", label);
            default -> {
                String value = String.valueOf(ParamEditor.raw(spec, params));
                if (spec.type() == ParamType.MATERIAL) {
                    value = value.substring(value.indexOf(':') + 1).replace('_', ' ');
                }
                if (value.length() > 40) {
                    value = value.substring(0, 40) + "...";
                }
                announce(p, Msg.SUCCESS, "set", "parts", part(p, spec.label(), value));
            }
        }
    }

    private static String part(Player p, String label, String value) {
        return Strings.text(p, "engine.editor.param-list-menu.feedback.part",
                "label", MiniText.escape(label), "value", MiniText.escape(value));
    }

    private static String joinParts(Player p, List<String> parts) {
        if (parts.size() < 2) {
            return String.join("", parts);
        }
        String and = Strings.text(p, "engine.editor.param-list-menu.feedback.and");
        return String.join(", ", parts.subList(0, parts.size() - 1)) + " " + and + " "
                + parts.get(parts.size() - 1);
    }

    /** The chat record of a saved edit, in the subject of the thing being edited (action, condition, trigger). */
    private void announce(Player p, TextColor color, String key, Object... fills) {
        String subject = type instanceof ActionType ? "subject-action"
                : type instanceof ConditionType ? "subject-condition" : "subject-trigger";
        Object[] all = java.util.Arrays.copyOf(fills, fills.length + 2);
        all[fills.length] = "type";
        all[fills.length + 1] = MiniText.escape(type.displayName());
        Msg.changed(p, color, "engine.editor.param-list-menu.feedback." + subject,
                "engine.editor.param-list-menu.feedback." + key, all);
    }

    private ItemStack renderDelete() {
        Lore lore = new Lore();
        lore.add(Strings.text("engine.editor.param-list-menu.delete.description"));
        return MenuStack.of(Material.TNT, MiniText.mm(Strings.text(
                "engine.editor.param-list-menu.delete.name")), lore);
    }

    private ItemStack renderBack() {
        return MenuStack.of(Material.ARROW, MiniText.mm(Strings.text(
                "engine.editor.param-list-menu.back.name")), new Lore());
    }

    private ItemStack renderClose() {
        return MenuStack.of(Material.BARRIER, MiniText.mm(Strings.text(
                "engine.editor.param-list-menu.close.name")), new Lore());
    }

    public static void open(Player player, Engine engine, House house, EngineType type, JsonObject params,
                            String title, Runnable onDelete, Consumer<Player> back) {
        open0(player, engine, house, type, params, title, onDelete, back, null);
    }

    public static void open(Player player, Engine engine, House house, EngineType type, JsonObject params,
                            String title, Runnable onDelete, Consumer<Player> back, Runnable onEdited) {
        open0(player, engine, house, type, params, title, onDelete, back, onEdited);
    }

    private static void open0(Player player, Engine engine, House house, EngineType type, JsonObject params,
                              String title, Runnable onDelete, Consumer<Player> back, Runnable onEdited) {
        new ParamListMenu(engine, house, type, params, title, onDelete, back, onEdited).display(player);
    }

    private static Material iconFor(ParamSpec spec) {
        return switch (spec.type()) {
            case BOOLEAN -> Material.LEVER;
            case MATERIAL -> Material.ITEM_FRAME;
            case INT, DOUBLE -> Material.COMPARATOR;
            case EXPRESSION -> Material.REDSTONE;
            case DIALOGUE -> Material.WRITABLE_BOOK;
            case FUNCTION -> Material.COMMAND_BLOCK;
            case STAT_KEY -> Material.EXPERIENCE_BOTTLE;
            case PARTICLE -> Material.FIREWORK_STAR;
            case SOUND -> Material.NOTE_BLOCK;
            case ACTION_LIST -> Material.CHEST;
            case CONDITION_LIST -> Material.COMPARATOR;
            default -> Material.NAME_TAG;
        };
    }

    private static int[] contentSlots() {
        int[] slots = new int[21];
        int k = 0;
        for (int row = 1; row <= 3; row++) {
            for (int col = 1; col <= 7; col++) {
                slots[k++] = row * 9 + col;
            }
        }
        return slots;
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
