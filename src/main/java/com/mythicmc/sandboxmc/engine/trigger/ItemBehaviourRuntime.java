package com.mythicmc.sandboxmc.engine.trigger;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.Behaviour;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.item.CustomItemStore;
import com.mythicmc.sandboxmc.item.ItemBehaviourStore;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.event.player.PlayerHandAnimationEvent;
import net.minestom.server.event.player.PlayerUseItemEvent;
import net.minestom.server.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Both event sources are gated to the main hand so a packet never fires twice. Items are recognised by the
 * CustomItemStore id tag and looked up in the ItemBehaviourStore for the house the player stands in (custom items
 * are house-scoped); the held stack rides the context under "item".
 */
public final class ItemBehaviourRuntime {

    private ItemBehaviourRuntime() {
    }

    public static void register() {
        var events = MinecraftServer.getGlobalEventHandler();
        events.addListener(PlayerUseItemEvent.class, event -> {
            if (event.getHand() == PlayerHand.MAIN) {
                fire(event.getPlayer(), event.getItemStack(), ItemUseTrigger.ID);
            }
        });
        events.addListener(PlayerHandAnimationEvent.class, event -> {
            if (event.getHand() == PlayerHand.MAIN) {
                fire(event.getPlayer(), event.getPlayer().getItemInMainHand(), ItemLeftClickTrigger.ID);
            }
        });
    }

    private static void fire(Player player, ItemStack stack, String triggerId) {
        int id = CustomItemStore.idOf(stack);
        if (id < 0) {
            return; // not a custom item (or the pinned menu star)
        }
        Engine engine = SandboxServices.engine();
        ItemBehaviourStore store = SandboxServices.itemBehaviours();
        House house = SandboxServices.houses() == null ? null : SandboxServices.houses().byInstance(player.getInstance());
        List<Behaviour> behaviours = engine == null || store == null || house == null ? null : store.get(house, id);
        if (behaviours == null || behaviours.isEmpty()) {
            return;
        }
        ActionContext ctx = engine.context(player, player.getInstance()).withData("item", stack);
        for (Behaviour behaviour : new ArrayList<>(behaviours)) {
            if (behaviour != null && behaviour.trigger != null && triggerId.equals(behaviour.trigger.typeId)) {
                engine.fire(behaviour, ctx);
            }
        }
    }
}
