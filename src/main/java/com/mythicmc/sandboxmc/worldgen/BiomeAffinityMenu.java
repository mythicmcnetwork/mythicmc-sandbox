package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.Menu;
import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.permission.AdminMode;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sign.SignInput;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

public final class BiomeAffinityMenu extends Menu {

    private static final int[] SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34};

    private final UUID owner;
    private final Decoration deco;
    private final Consumer<Player> back;

    public BiomeAffinityMenu(UUID owner, Decoration deco, Consumer<Player> back) {
        super(6, Style.TITLE + Style.smallCaps("biomes"));
        this.owner = owner;
        this.deco = deco;
        this.back = back;
        build();
    }

    private void reopen(Player player) {
        new BiomeAffinityMenu(owner, deco, back).open(player);
    }

    private void build() {
        Map<String, Integer> affinity = deco.manifest.placement.biomeAffinity;
        int i = 0;
        for (Map.Entry<String, Integer> entry : affinity.entrySet()) {
            if (i >= SLOTS.length) {
                break;
            }
            String biome = entry.getKey();
            setButton(SLOTS[i++], new ItemBuilder(Material.fromKey("minecraft:oak_leaves"))
                            .name("#7be05d" + Style.smallCaps(biome))
                            .lore(Style.LORE + "Weight: &f" + entry.getValue(),
                                    "",
                                    Style.LORE + Style.smallCaps("left-click") + " &7change weight",
                                    Style.LORE + Style.smallCaps("right-click") + " &7remove")
                            .build(),
                    p -> editWeight(p, biome),
                    p -> removeBiome(p, biome));
        }

        if (i < SLOTS.length) {
            setButton(SLOTS[i], new ItemBuilder(Material.fromKey("minecraft:lime_dye"))
                            .name("#7be05d" + Style.smallCaps("add biome"))
                            .lore(Style.LORE + "Type a biome id this",
                                    Style.LORE + "decoration spawns in.",
                                    "",
                                    Style.CTA + Style.smallCaps("click to add"))
                            .build(),
                    this::addBiome);
        }

        setBack(new ItemBuilder(Material.fromKey("minecraft:arrow"))
                        .name(Style.NAV + Style.smallCaps("back to placement")).build(),
                p -> { Sounds.click(p); back.accept(p); });
        setClose(new ItemBuilder(Material.fromKey("minecraft:barrier"))
                .name(Style.DESTRUCTIVE + Style.smallCaps("close")).build(), Player::closeInventory);
    }

    private void addBiome(Player player) {
        SignInput.open(player, List.of("", "↑ ↑ ↑ ↑ ↑", Style.smallCaps("biome id"), ""), id -> {
            String biome = id.trim().toLowerCase();
            if (biome.isEmpty()) {
                Sounds.fail(player);
                reopen(player);
                return;
            }
            promptWeight(player, biome);
        });
    }

    private void editWeight(Player player, String biome) {
        promptWeight(player, biome);
    }

    private void promptWeight(Player player, String biome) {
        SignInput.open(player, List.of("", "↑ ↑ ↑ ↑ ↑", Style.smallCaps("weight for " + biome), ""), in -> {
            int weight;
            try {
                weight = Integer.parseInt(in.trim());
            } catch (NumberFormatException e) {
                weight = 1;
            }
            deco.manifest.placement.biomeAffinity.put(biome, Math.max(1, weight));
            SandboxServices.decorations().save(owner, deco);
            Sounds.success(player);
            Msg.changed(player, Msg.SUCCESS, "worldgen.biome-affinity-menu.feedback.subject",
                    "worldgen.biome-affinity-menu.feedback.weight", "name", MiniText.escape(deco.manifest.name),
                    "biome", MiniText.escape(biome), "weight", Math.max(1, weight));
            reopen(player);
        });
    }

    private void removeBiome(Player player, String biome) {
        deco.manifest.placement.biomeAffinity.remove(biome);
        SandboxServices.decorations().save(owner, deco);
        Sounds.click(player);
        player.sendActionBar(Msg.plain(Msg.SUCCESS, "<green>Dropped <green>" + biome + "<green>."));
        Msg.changed(player, Msg.WARN, "worldgen.biome-affinity-menu.feedback.subject",
                "worldgen.biome-affinity-menu.feedback.removed", "name", MiniText.escape(deco.manifest.name),
                "biome", MiniText.escape(biome));
        reopen(player);
    }

    @Override
    protected MenuGate gate() {
        return MenuGate.custom("worldgen authoring is staff only, matching /worlds and /generators", AdminMode::isActive);
    }
}
