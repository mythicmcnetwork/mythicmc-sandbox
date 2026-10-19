package com.mythicmc.sandboxmc.engine.trigger;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.Behaviour;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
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
 * CustomItemStore id tag and looked up in the ItemBehaviourStore for the house the player stands in; the
 * held stack rides the context under "item".
 */
public final class ItemBehaviourRuntime {

    public static void register() {
        var events = MinecraftServer.getGlobalEventHandler();

        events.addListener(PlayerUseItemEvent.class, event -> {
            if (event.getHand() != PlayerHand.MAIN) {
                return;
            }
            fire(event.getPlayer(), event.getItemStack(), ItemUseTrigger.ID);
        });

        events.addListener(PlayerHandAnimationEvent.class, event -> {
            if (event.getHand() != PlayerHand.MAIN) {
                return;
            }
            Player player = event.getPlayer();
            fire(player, player.getItemInMainHand(), ItemLeftClickTrigger.ID);
        });
    }

    private static void fire(Player player, ItemStack stack, String triggerId) {
        int id = CustomItemStore.idOf(stack);
        if (id < 0) {
            return; // not a custom item (or the pinned menu star) - nothing to fire
        }
        Engine engine = SandboxServices.engine();
        HouseManager houses = SandboxServices.houses();
        ItemBehaviourStore store = SandboxServices.itemBehaviours();
        if (engine == null || houses == null || store == null || player == null) {
            return;
        }
        House house = houses.byInstance(player.getInstance());
        if (house == null) {
            return; // outside a house (a shared world) - custom items are house-scoped
        }
        List<Behaviour> behaviours = store.get(house, id);
        if (behaviours == null || behaviours.isEmpty()) {
            return;
        }
        ActionContext ctx = engine.context(player, player.getInstance()).withData("item", stack);
        for (Behaviour behaviour : new ArrayList<>(behaviours)) {
            if (behaviour != null && behaviour.trigger != null && triggerId.equals(behaviour.trigger.typeId)) {
                if (engine.testAll(behaviour.conditions, ctx, behaviour.match)) {
                    engine.run(behaviour.onPass, ctx);
                } else {
                    engine.run(behaviour.onFail, ctx);
                }
            }
        }
    }

    private ItemBehaviourRuntime() {
    }
}
