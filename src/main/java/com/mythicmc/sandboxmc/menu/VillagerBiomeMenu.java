package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.npc.Npc;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.VillagerType;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.List;

public final class VillagerBiomeMenu extends ChestMenu {

    private record Biome(VillagerType type, String material, String color) {
    }

    private static final List<Biome> BIOMES = List.of(
            new Biome(VillagerType.DESERT, "minecraft:sand", "#e6d8a8"),
            new Biome(VillagerType.JUNGLE, "minecraft:jungle_sapling", "#3fa34d"),
            new Biome(VillagerType.PLAINS, "minecraft:grass_block", "#9ccc65"),
            new Biome(VillagerType.SAVANNA, "minecraft:acacia_sapling", "#c98a3a"),
            new Biome(VillagerType.SNOW, "minecraft:snow_block", "#bfe6ff"),
            new Biome(VillagerType.SWAMP, "minecraft:lily_pad", "#6b8e23"),
            new Biome(VillagerType.TAIGA, "minecraft:spruce_sapling", "#5a7d63"));

    private final Npc npc;

    public VillagerBiomeMenu(Npc npc) {
        super(Strings.text("menu.villager-biome-menu.title"), ChestSize.FOUR);
        this.npc = npc;
    }

    public void open(Player player) {
        display(player);
    }

    @Override
    protected void registerButtons() {
        int start = 9 + (9 - BIOMES.size()) / 2;
        for (int i = 0; i < BIOMES.size(); i++) {
            Biome biome = BIOMES.get(i);
            boolean current = npc.villagerType() == biome.type();
            reg(start + i, new TileButton(tile(biome, current), player -> {
                npc.villagerType(biome.type());
                Sounds.success(player);
                Msg.changed(player, Msg.SUCCESS, "menu.villager-biome-menu.feedback.subject",
                        "menu.villager-biome-menu.feedback.set", "biome", biome.type().key().value());
                new NpcEditMenu(npc).open(player);
            }));
        }

        reg(size.bottomCenter() - 1, new TileButton(backTile(), player -> new NpcEditMenu(npc).open(player)));
        reg(size.bottomCenter(), new TileButton(closeTile(), Player::closeInventory));
    }

    private ItemStack tile(Biome biome, boolean current) {
        Component name = MiniText.mm(biome.color() + biome.type().key().value());
        Lore lore = new Lore();
        lore.add(current ? Strings.text("menu.villager-biome-menu.tile.selected") : Strings.text("menu.villager-biome-menu.tile.click"));
        return MenuStack.of(Material.fromKey(biome.material()), name, lore);
    }

    private ItemStack backTile() {
        return MenuStack.of(Material.ARROW, MiniText.mm(Strings.text("menu.villager-biome-menu.back")), new Lore());
    }

    private ItemStack closeTile() {
        return MenuStack.of(Material.BARRIER, MiniText.mm(Strings.text("menu.villager-biome-menu.close")), new Lore());
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.NPCS);
    }
}
