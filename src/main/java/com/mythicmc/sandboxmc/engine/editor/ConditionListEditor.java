package com.mythicmc.sandboxmc.engine.editor;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.engine.ConditionInstance;
import com.mythicmc.sandboxmc.engine.ConditionType;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.engine.MatchMode;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.text.Msg;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Right-click toggles NOT. The match mode lives on the parent and is read and written through accessors. */
public final class ConditionListEditor extends ListEditor<ConditionInstance, ConditionType> {

    private final Supplier<MatchMode> mode;
    private final Consumer<MatchMode> setMode;

    public ConditionListEditor(Engine engine, House house, String title, List<ConditionInstance> list,
                               Supplier<MatchMode> mode, Consumer<MatchMode> setMode, int page,
                               Consumer<Player> back) {
        this(engine, house, title, list, mode, setMode, page, back, null);
    }

    public ConditionListEditor(Engine engine, House house, String title, List<ConditionInstance> list,
                               Supplier<MatchMode> mode, Consumer<MatchMode> setMode, int page,
                               Consumer<Player> back, Runnable onChange) {
        super("engine.editor.condition-list-editor", "picker", "click-toggle", engine, house, title, list, back, onChange);
        this.mode = mode;
        this.setMode = setMode;
    }

    @Override String typeId(ConditionInstance instance) { return instance.typeId; }
    @Override JsonObject params(ConditionInstance instance) { return instance.params; }
    @Override ConditionType type(String typeId) { return engine.condition(typeId); }
    @Override Collection<ConditionType> types() { return engine.conditions(); }
    @Override ConditionInstance create(ConditionType type) { return new ConditionInstance(type.id(), new JsonObject(), false); }

    @Override
    void rightClick(Player player, ConditionInstance instance) {
        instance.invert = !instance.invert;
        announce(player, instance.invert ? Msg.WARN : Msg.SUCCESS, instance.invert ? "inverted" : "uninverted",
                "name", MiniText.escape(nameOf(instance)));
        reopen(player);
    }

    @Override
    void decorate(ConditionInstance instance, Lore lore) {
        lore.add(text(instance.invert ? "lore.invert.on" : "lore.invert.off"));
        lore.addEmpty();
    }

    @Override
    String namePrefix(ConditionInstance instance) {
        return instance.invert ? text("name-prefix.not") : "<white>";
    }

    @Override
    void registerExtras() {
        reg(51, new MenuButton(this::renderMode, (p, c) -> {
            MatchMode next = mode.get() == MatchMode.ALL ? MatchMode.ANY : MatchMode.ALL;
            setMode.accept(next);
            announce(p, Msg.SUCCESS, next == MatchMode.ALL ? "mode-all" : "mode-any");
            reopen(p);
        }));
    }

    private net.minestom.server.item.ItemStack renderMode() {
        String current = mode.get() == MatchMode.ALL ? "all" : "any";
        Lore lore = new Lore();
        lore.add(text("render-mode.description." + current));
        lore.addEmpty();
        lore.add(text("render-mode.click"));
        return MenuStack.of(Material.COMPARATOR,
                MiniText.mm(text("render-mode.name", "mode", text("match-mode." + current))), lore);
    }
}
