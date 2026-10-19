package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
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
import net.minestom.server.entity.VillagerProfession;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.List;

public final class VillagerProfessionMenu extends ChestMenu {

    private record Job(VillagerProfession profession, String material, String color) {
    }

    private static final List<Job> JOBS = List.of(
            new Job(VillagerProfession.NONE, "minecraft:light_gray_dye", "#bdbdbd"),
            new Job(VillagerProfession.ARMORER, "minecraft:blast_furnace", "#9aa0a6"),
            new Job(VillagerProfession.BUTCHER, "minecraft:smoker", "#c0504d"),
            new Job(VillagerProfession.CARTOGRAPHER, "minecraft:cartography_table", "#e8d8a0"),
            new Job(VillagerProfession.CLERIC, "minecraft:brewing_stand", "#b07fd4"),
            new Job(VillagerProfession.FARMER, "minecraft:composter", "#7cb342"),
            new Job(VillagerProfession.FISHERMAN, "minecraft:barrel", "#4aa3df"),
            new Job(VillagerProfession.FLETCHER, "minecraft:fletching_table", "#c8a165"),
            new Job(VillagerProfession.LEATHERWORKER, "minecraft:cauldron", "#8b5a2b"),
            new Job(VillagerProfession.LIBRARIAN, "minecraft:lectern", "#e0c97f"),
            new Job(VillagerProfession.MASON, "minecraft:stonecutter", "#9e9e9e"),
            new Job(VillagerProfession.NITWIT, "minecraft:poisonous_potato", "#7a8b3a"),
            new Job(VillagerProfession.SHEPHERD, "minecraft:loom", "#e6e6e6"),
            new Job(VillagerProfession.TOOLSMITH, "minecraft:smithing_table", "#b0855b"),
            new Job(VillagerProfession.WEAPONSMITH, "minecraft:grindstone", "#8a8a8a"));

    private static final int PER_ROW = 5;

    private final Npc npc;

    public VillagerProfessionMenu(Npc npc) {
        super(Strings.text("menu.villager-profession-menu.title"));
        this.npc = npc;
    }

    public void open(Player player) {
        display(player);
    }

    @Override
    protected void registerButtons() {
        int start = (9 - PER_ROW) / 2;
        for (int i = 0; i < JOBS.size(); i++) {
            Job job = JOBS.get(i);
            int slot = (1 + i / PER_ROW) * 9 + start + i % PER_ROW;
            boolean current = npc.villagerProfession().key().equals(job.profession().key());
            reg(slot, new TileButton(tile(job, current), player -> {
                npc.villagerProfession(job.profession());
                Sounds.success(player);
                Msg.changed(player, Msg.SUCCESS, "menu.villager-profession-menu.feedback.subject",
                        "menu.villager-profession-menu.feedback.set", "profession", job.profession().key().value());
                new NpcEditMenu(npc).open(player);
            }));
        }

        reg(size.bottomCenter() - 1, new TileButton(backTile(), player -> new NpcEditMenu(npc).open(player)));
        reg(size.bottomCenter(), new TileButton(closeTile(), Player::closeInventory));
    }

    private ItemStack tile(Job job, boolean current) {
        Component name = MiniText.mm(job.color() + job.profession().key().value());
        Lore lore = new Lore();
        lore.add(current ? Strings.text("menu.villager-profession-menu.tile.selected") : Strings.text("menu.villager-profession-menu.tile.click"));
        return MenuStack.of(Material.fromKey(job.material()), name, lore);
    }

    private ItemStack backTile() {
        return MenuStack.of(Material.ARROW, MiniText.mm(Strings.text("menu.villager-profession-menu.back")), new Lore());
    }

    private ItemStack closeTile() {
        return MenuStack.of(Material.BARRIER, MiniText.mm(Strings.text("menu.villager-profession-menu.close")), new Lore());
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.NPCS);
    }
}
