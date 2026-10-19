package com.mythicmc.sandboxmc.placeholder;

import com.mythicmc.sandboxmc.core.placeholder.Placeholders;

import com.mythicmc.sandboxmc.engine.function.FunctionStore;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.npc.Npc;
import com.mythicmc.sandboxmc.npc.dialogue.DialogueStore;
import com.mythicmc.sandboxmc.util.NameCache;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Entity;
import net.minestom.server.instance.Instance;

import java.util.function.Function;

/**
 * Every token resolves for the house the viewer is currently standing in and blanks to a dash or zero
 * outside any house. %stat_*%, %gstat_*% and %particle_equipped% are registered by their own modules.
 */
public final class HousePlaceholders {

    private static final String BLANK = "-";

    private HousePlaceholders() {
    }

    public static void registerAll(HouseManager houses, FunctionStore functions, DialogueStore dialogues) {
        Placeholders.register("house_name", Strings.text("placeholder.house-placeholders.house-name.description"),
                forHouse(houses, h -> h.settings().name(), BLANK));

        Placeholders.register("house_owner", Strings.text("placeholder.house-placeholders.house-owner.description"),
                forHouse(houses, h -> NameCache.nameNow(h.owner()), BLANK));

        Placeholders.register("house_slot", Strings.text("placeholder.house-placeholders.house-slot.description"),
                forHouse(houses, h -> Integer.toString(h.slot()), BLANK));

        Placeholders.register("house_stars", Strings.text("placeholder.house-placeholders.house-stars.description"),
                forHouse(houses, h -> Integer.toString(h.settings().starBank()), "0"));

        Placeholders.register("npc_count", Strings.text("placeholder.house-placeholders.npc-count.description"),
                forHouse(houses, h -> Integer.toString(npcCount(h.instance())), "0"));

        Placeholders.register("function_count", Strings.text("placeholder.house-placeholders.function-count.description"),
                forHouse(houses, h -> Integer.toString(functions.names(h).size()), "0"));

        Placeholders.register("dialogue_count", Strings.text("placeholder.house-placeholders.dialogue-count.description"),
                forHouse(houses, h -> Integer.toString(dialogues.dialogues(h).size()), "0"));

        Placeholders.register("guestbook_count", Strings.text("placeholder.house-placeholders.guestbook-count.description"),
                forHouse(houses, h -> Integer.toString(h.guestbook().size()), "0"));
    }

    private static Placeholders.Resolver forHouse(HouseManager houses, Function<House, String> map, String blank) {
        return player -> {
            if (player == null) {
                return blank;
            }
            House house = houses.byInstance(player.getInstance());
            if (house == null) {
                return blank;
            }
            String value = map.apply(house);
            return value == null ? blank : value;
        };
    }

    private static int npcCount(Instance instance) {
        if (instance == null) {
            return 0;
        }
        int count = 0;
        for (Entity entity : instance.getEntities()) {
            if (entity instanceof Npc) {
                count++;
            }
        }
        return count;
    }
}
