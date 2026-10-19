package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.item.CustomItemStore;
import com.mythicmc.sandboxmc.item.ItemDraft;
import com.mythicmc.sandboxmc.item.MaterialCatalog;
import com.mythicmc.sandboxmc.menu.ItemEditMenu;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.number.ArgumentInteger;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;

public final class ItemCommand extends Command implements Gated {

    public ItemCommand(HouseManager houses) {
        super("item");

        setDefaultExecutor((sender, ctx) -> {
            CustomItemStore store = storeFor(sender, houses);
            if (store == null) {
                return;
            }
            Player player = (Player) sender;
            int id = store.create();
            openEditor(player, store, id);
            Msg.success(player, Strings.text("command.item-command.created", "id", id));
        });

        ArgumentInteger idArg = ArgumentType.Integer("id");
        idArg.setSuggestionCallback((sender, ctx, suggestion) -> {
            CustomItemStore store = currentStore(sender, houses);
            if (store == null) {
                return;
            }
            for (int id : store.ids()) {
                suggestion.addEntry(new SuggestionEntry(String.valueOf(id), describe(store.get(id))));
            }
        });
        addSyntax((sender, ctx) -> {
            CustomItemStore store = storeFor(sender, houses);
            if (store == null) {
                return;
            }
            Player player = (Player) sender;
            int id = ctx.get(idArg);
            if (!store.exists(id)) {
                Msg.notFound(player, Strings.text("command.item-command.not-found", "id", id));
                return;
            }
            openEditor(player, store, id);
        }, idArg);
    }

    private static CustomItemStore storeFor(net.minestom.server.command.CommandSender sender, HouseManager houses) {
        if (!(sender instanceof Player player)) {
            Msg.cant(sender, Strings.text("command.item-command.player-only"));
            return null;
        }
        House house = houses.byInstance(player.getInstance());
        if (house == null || !Access.can(player, Capability.SCRIPTING)) {
            Msg.cant(player, Strings.text("command.item-command.not-own-sandbox"));
            return null;
        }
        return house.customItems();
    }

    private static CustomItemStore currentStore(net.minestom.server.command.CommandSender sender, HouseManager houses) {
        if (!(sender instanceof Player player)) {
            return null;
        }
        House house = houses.byInstance(player.getInstance());
        return house != null && Access.can(player, Capability.SCRIPTING) ? house.customItems() : null;
    }

    private static void openEditor(Player player, CustomItemStore store, int id) {
        ItemDraft draft = ItemDraft.from(store.get(id))
                .id(id)
                .saver(stack -> store.save(id, stack))
                .deleter(() -> store.delete(id));
        draft.applyTo(player);
        new ItemEditMenu(draft).open(player);
    }

    private static Component describe(ItemStack item) {
        if (item == null) {
            return Component.text(Strings.text("command.item-command.tooltip-unknown"), NamedTextColor.GRAY);
        }
        Component name = item.get(DataComponents.CUSTOM_NAME, null);
        return name != null ? name : Component.text(MaterialCatalog.prettyName(item.material()), NamedTextColor.GRAY);
    }

    @Override
    public MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
