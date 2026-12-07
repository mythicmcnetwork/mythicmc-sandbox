package com.mythicmc.sandboxmc.gui;

import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.chat.ChatInput;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.menu.TileButton;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public final class ComponentPresetMenu extends ChestMenu {

    private final Engine engine;
    private final House house;
    private final ComponentStore store;
    private final BiConsumer<Player, GuiComponent> onPick;
    private final Consumer<Player> back;
    private final String backTitle;

    private final MenuList<ComponentPreset> menuList;

    public ComponentPresetMenu(Engine engine, House house, ComponentStore store,
                               BiConsumer<Player, GuiComponent> onPick, Consumer<Player> back, String backTitle) {
        super(Strings.text("gui.component-preset-menu.title"));
        this.engine = engine;
        this.house = house;
        this.store = store;
        this.onPick = onPick;
        this.back = back;
        this.backTitle = backTitle;
        this.menuList = new MenuList<ComponentPreset>(this, ChestLayouts.INSIDE, this::row);
    }

    @Override
    protected void registerButtons() {
        menuList.distribute(List.of(ComponentPreset.values()), this::reg);
        reg(size.bottomCenter(), new TileButton(backTile(), back));
    }

    private ChestButton row(ComponentPreset preset) {
        Lore lore = new Lore();
        lore.wrap("<gray>" + MiniText.escape(preset.description()));
        switch (preset.input()) {
            case GUI -> lore.add(Strings.text("gui.component-preset-menu.hint.gui"));
            case TEXT -> lore.add(Strings.text("gui.component-preset-menu.hint.text"));
            case HERE -> lore.add(Strings.text("gui.component-preset-menu.hint.here"));
            case NONE -> { }
        }
        lore.addEmpty();
        lore.add(Strings.text("gui.component-preset-menu.cta"));
        ItemStack item = MenuStack.of(preset.icon(), MiniText.mm("<title>" + preset.label()), lore);
        return new TileButton(item, p -> choose(p, preset));
    }

    private ItemStack backTile() {
        Component name = MiniText.mm("<title>🔙 <gray>" + MiniText.escape(backTitle));
        return MenuStack.of(Material.ARROW, name, new Lore());
    }

    private void choose(Player player, ComponentPreset preset) {
        switch (preset.input()) {
            case NONE -> finish(player, preset, null);
            case HERE -> finish(player, preset, null);
            case TEXT -> ChatInput.open(player, Strings.text("gui.component-preset-menu.message.prompt"), raw -> {
                if (raw == null || raw.isBlank()) {
                    reopen(player);
                    return;
                }
                finish(player, preset, raw);
            });
            case GUI -> chooseGui(player, preset);
        }
    }

    private void chooseGui(Player player, ComponentPreset preset) {
        List<String> ids = new ArrayList<>(engine.gui().ids(house));
        if (ids.isEmpty()) {
            SignUX.display(player, SignUX.inputLines(Strings.text("gui.component-preset-menu.gui.prompt")), inputs -> {
                String id = HouseIdListMenu.sanitizeId(inputs[0]);
                if (id.isEmpty()) {
                    Sounds.fail(player);
                    reopen(player);
                    return;
                }
                finish(player, preset, id);
            });
            return;
        }
        new GuiIdPickerMenu(ids, (p, id) -> finish(p, preset, id), this::reopen, Strings.text("gui.component-preset-menu.title")).display(player);
    }

    private void finish(Player player, ComponentPreset preset, String value) {
        String base = preset.input() == ComponentPreset.Input.GUI
                ? preset.idBase() + "_" + value : preset.idBase();
        GuiComponent component = preset.build(store.uniqueId(house, base), value, player.getPosition());
        store.put(house, component);
        Sounds.success(player);
        Msg.changed(player, Msg.SUCCESS, "gui.component-preset-menu.feedback.subject",
                "gui.component-preset-menu.feedback.created", "id", MiniText.escape(component.id));
        onPick.accept(player, component);
    }

    private void reopen(Player player) {
        reload().display(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
