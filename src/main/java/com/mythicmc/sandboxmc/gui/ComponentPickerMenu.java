package com.mythicmc.sandboxmc.gui;

import com.mythicmc.sandboxmc.menu.TileButton;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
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

public final class ComponentPickerMenu extends ChestMenu {

    private final Engine engine;
    private final House house;
    private final ComponentStore store;
    private final BiConsumer<Player, GuiComponent> onPick;
    private final Consumer<Player> back;

    private final MenuList<GuiComponent> menuList;

    public ComponentPickerMenu(Engine engine, House house, ComponentStore store, int page,
                               BiConsumer<Player, GuiComponent> onPick, Consumer<Player> back) {
        super(Strings.text("gui.component-picker-menu.title"));
        this.engine = engine;
        this.house = house;
        this.store = store;
        this.onPick = onPick;
        this.back = back;
        this.menuList = new MenuList<GuiComponent>(this, ChestLayouts.INSIDE, this::row)
                .withSearch(component -> component.id);
        setTitleFunction(p -> menuList.titleWithPages(MiniText.mm(Strings.text("gui.component-picker-menu.title"))));
    }

    @Override
    protected void registerButtons() {
        List<GuiComponent> list = new ArrayList<>(store.components(house).values());
        menuList.distribute(list, this::reg);

        reg(47, new TileButton(createTile(), this::create));
        reg(48, new TileButton(presetsTile(), this::openPresets));
        reg(49, new TileButton(backTile(), p -> {
            back.accept(p);
        }));
    }

    private ChestButton row(GuiComponent component) {
        return new TileButton(component.toItem(), p -> pick(p, component));
    }

    private ItemStack createTile() {
        Component name = MiniText.mm(Strings.text("gui.component-picker-menu.create.name"));
        Lore lore = new Lore();
        lore.wrap(Strings.text("gui.component-picker-menu.create.hint"));
        lore.addEmpty();
        lore.add(Strings.text("gui.component-picker-menu.create.cta"));
        return MenuStack.of(Material.LIME_DYE, name, lore);
    }

    private ItemStack presetsTile() {
        Component name = MiniText.mm(Strings.text("gui.component-picker-menu.presets.name"));
        Lore lore = new Lore();
        lore.wrap(Strings.text("gui.component-picker-menu.presets.hint"));
        lore.addEmpty();
        lore.add(Strings.text("gui.component-picker-menu.presets.cta"));
        return MenuStack.of(Material.NETHER_STAR, name, lore);
    }

    private void openPresets(Player player) {
        new ComponentPresetMenu(engine, house, store, onPick, this::reopen, Strings.text("gui.component-picker-menu.title")).display(player);
    }

    private ItemStack backTile() {
        Lore lore = new Lore();
        lore.add(Strings.text("gui.component-picker-menu.back.hint"));
        return MenuStack.of(Material.ARROW, MiniText.mm(Strings.text("gui.component-picker-menu.back.name")), lore);
    }

    private void pick(Player player, GuiComponent component) {
        onPick.accept(player, component);
    }

    private void create(Player player) {
        SignUX.display(player, SignUX.inputLines(Strings.text("gui.component-picker-menu.create.prompt")), inputs -> {
            String id = HouseIdListMenu.sanitizeId(inputs[0]);
            if (id.isEmpty()) {
                Sounds.fail(player);
                reopen(player);
                return;
            }
            if (store.components(house).containsKey(id)) {
                Msg.fail(player, Strings.text("gui.component-picker-menu.create.name-taken", "id", id));
                Sounds.fail(player);
                reopen(player);
                return;
            }
            GuiComponent component = store.create(house, id);
            Sounds.success(player);
            Msg.changed(player, Msg.SUCCESS, "gui.component-picker-menu.feedback.subject",
                    "gui.component-picker-menu.feedback.created", "id", MiniText.escape(id));
            new ComponentEditMenu(engine, house, store, component, this::reopen).display(player);
        });
    }

    private void reopen(Player player) {
        reload().display(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
