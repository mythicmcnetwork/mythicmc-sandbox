package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.npc.Npc;
import com.mythicmc.sandboxmc.npc.NpcVariants;
import com.mythicmc.sandboxmc.npc.SpawnableEntities;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;

public final class NpcVariantMenu extends ChestMenu {

    private final Npc npc;
    private final String effectiveId;
    private final MenuList<NpcVariants.Variant> menuList;

    public NpcVariantMenu(Npc npc, int page) {
        super(title(npc.getEntityType()));
        this.npc = npc;
        this.effectiveId = npc.variantId() != null
                ? npc.variantId() : NpcVariants.defaultId(npc.getEntityType());
        this.menuList = new MenuList<>(this, ChestLayouts.INSIDE, this::row);
        setTitleFunction(p -> menuList.titleWithPages(MiniText.mm(title(npc.getEntityType()))));
    }

    public void open(Player player) {
        display(player);
    }

    private static String title(EntityType type) {
        return SpawnableEntities.prettyName(type) + " " + NpcVariants.trait(type);
    }

    @Override
    protected void registerButtons() {
        menuList.distribute(new ArrayList<>(NpcVariants.forType(npc.getEntityType())), this::reg);
        reg(size.bottomCenter() - 1, new TileButton(backTile(), player -> new NpcEditMenu(npc).open(player)));
        reg(size.bottomCenter(), new TileButton(MenuBar.close(), Player::closeInventory));
    }

    private ChestButton row(NpcVariants.Variant variant) {
        boolean current = variant.id().equals(effectiveId);
        Component name = MiniText.mm(variant.color() + variant.label());
        Lore lore = new Lore();
        lore.add(current ? Strings.text("menu.npc-variant-menu.selected") : Strings.text("menu.npc-variant-menu.select-cta"));
        ItemStack item = MenuStack.of(Material.fromKey(variant.material()), name, lore);
        return new TileButton(item, player -> {
            npc.variant(variant.id());
            Sounds.success(player);
            Msg.changed(player, Msg.SUCCESS, "menu.npc-variant-menu.feedback.subject",
                    "menu.npc-variant-menu.feedback.set", "trait", NpcVariants.trait(npc.getEntityType()),
                    "variant", variant.label());
            new NpcEditMenu(npc).open(player);
        });
    }

    private ItemStack backTile() {
        return MenuStack.of(Material.ARROW, MiniText.mm(Strings.text("menu.npc-variant-menu.back.name")), new Lore());
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.NPCS);
    }
}
