package com.mythicmc.sandboxmc.customcommand;

import com.mythicmc.sandboxmc.menu.TileButton;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.menu.CloseButton;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.engine.Behaviour;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.engine.behaviour.BehaviourMenu;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.menu.ConfirmMenu;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;

public final class CommandsMenu extends ChestMenu {

    private static final String NAME = "#F0A868";

    private final Engine engine;
    private final CommandBehaviourStore store;
    private final House house;

    private final MenuList<String> list;

    public CommandsMenu(Engine engine, CommandBehaviourStore store, House house, int page) {
        super(Strings.text("customcommand.commands-menu.title"));
        this.engine = engine;
        this.store = store;
        this.house = house;
        this.list = new MenuList<String>(this, ChestLayouts.INSIDE,
                name -> new TileButton(render(name), p -> onEdit(p, name), p -> onRemove(p, name)))
                .withSearch(name -> name);
    }

    public void open(Player player) {
        display(player);
    }

    @Override
    protected void registerButtons() {
        List<String> names = new ArrayList<>(store.names(house));
        list.distribute(names, this::reg);

        Lore createLore = new Lore();
        for (String line : Strings.lines("customcommand.commands-menu.create.lore")) {
            createLore.add(line);
        }
        reg(size.bottomCenter() - 2, new TileButton(MenuStack.of(Material.LIME_DYE,
                MiniText.mm(Strings.text("customcommand.commands-menu.create.name")), createLore),
                this::promptCreate));

        reg(size.bottomCenter() - 1, new TileButton(MenuStack.of(Material.ARROW,
                MiniText.mm("<title>🔙 <gray>Sandbox Manager"), new Lore()),
                p -> new com.mythicmc.sandboxmc.menu.HouseManageMenu().open(p)));
        reg(size.bottomCenter(), new CloseButton());
    }

    private ItemStack render(String name) {
        Behaviour behaviour = store.get(house, name);
        int conditions = behaviour == null ? 0 : behaviour.conditions.size();
        int actions = behaviour == null ? 0 : behaviour.onPass.size();
        Lore lore = new Lore();
        for (String line : Strings.lines("customcommand.commands-menu.tile.lore",
                "name", name, "conditions", conditions, "actions", actions)) {
            lore.add(line);
        }
        return MenuStack.of(Material.COMMAND_BLOCK, MiniText.mm("<" + NAME + ">/" + name), lore);
    }

    private void onEdit(Player player, String name) {
        Behaviour behaviour = store.getOrCreate(house, name);
        new BehaviourMenu(engine, house, behaviour, this::reopen).open(player);
    }

    private void onRemove(Player player, String name) {
        Lore lore = new Lore();
        for (String line : Strings.lines("customcommand.commands-menu.remove.lore")) {
            lore.add(line);
        }
        ItemStack question = MenuStack.of(Material.TNT,
                MiniText.mm(Strings.text("customcommand.commands-menu.remove.name", "name", name)), lore);
        new ConfirmMenu(Strings.text("customcommand.commands-menu.remove.confirm-title"), question,
                p -> {
                    store.delete(house, name);
                    AuditLog.record(house, p, AuditAction.COMMAND_DELETED, "/" + name, null);
                    Sounds.success(p);
                    Msg.changed(p, Msg.WARN, "customcommand.commands-menu.feedback.subject",
                            "customcommand.commands-menu.feedback.removed", "name", MiniText.escape(name));
                    reopen(p);
                },
                this::reopen).open(player);
    }

    private void promptCreate(Player player) {
        SignUX.display(player, SignUX.inputLines(Strings.text("customcommand.commands-menu.create.prompt")), inputs -> {
            String name = CommandBehaviourStore.normalise(inputs[0]);
            if (name.isEmpty() || name.matches(".*\\s.*")) {
                Sounds.fail(player);
                Msg.oops(player, Strings.text("customcommand.commands-menu.create.invalid-name"));
                reopen(player);
                return;
            }
            if (MinecraftServer.getCommandManager().commandExists(name)) {
                Sounds.fail(player);
                Msg.cant(player, Strings.text("customcommand.commands-menu.create.reserved", "name", name));
                reopen(player);
                return;
            }
            if (store.exists(house, name)) {
                Sounds.fail(player);
                Msg.fail(player, Strings.text("customcommand.commands-menu.create.exists", "name", name));
                reopen(player);
                return;
            }
            Behaviour behaviour = store.getOrCreate(house, name);
            AuditLog.record(house, player, AuditAction.COMMAND_SAVED, "/" + name, "Created");
            Sounds.confirm(player);
            Msg.changed(player, Msg.SUCCESS, "customcommand.commands-menu.feedback.subject",
                    "customcommand.commands-menu.feedback.created", "name", MiniText.escape(name));
            new BehaviourMenu(engine, house, behaviour, this::reopen).open(player);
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
