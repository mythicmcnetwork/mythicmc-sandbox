package com.mythicmc.sandboxmc.build.menu.blueprints;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.worldedit.BlueprintMeta;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class BlueprintsMenu extends ChestMenu {
    public static final String ICON = "📐";

    private final ChestMenu parent;
    private final BuildPlayer player;
    private final House house;

    private final MenuList<BlueprintMeta> menuList;

    public BlueprintsMenu(ChestMenu parent, BuildPlayer player, House house) {
        super(Strings.text("build.menu.blueprints.blueprints-menu.title"));
        this.parent = parent;
        this.player = player;
        this.house = house;

        this.menuList = new MenuList<BlueprintMeta>(this, ChestLayouts.INSIDE,
                meta -> new BlueprintItemMenu(this, meta))
                .withSearch(BlueprintMeta::name);
    }

    public BuildPlayer getPlayer() {
        return player;
    }

    public House getHouse() {
        return house;
    }

    @Override
    protected void registerButtons() {
        List<BlueprintMeta> blueprints = new ArrayList<>(SandboxServices.blueprints().list(player.getUuid()));
        blueprints.sort(Comparator.comparingLong(BlueprintMeta::createdMillis).reversed());
        menuList.distribute(blueprints, this::reg);

        reg(47, new SaveSelectionButton(this));
        reg(51, new ImportBlueprintButton(this));
        reg().goBack(parent);
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.menu.blueprints.blueprints-menu.button.title", "icon", ICON));

        Lore lore = new Lore();
        lore.add(MiniText.mm("<cmd>" + BlueprintsCommand.LABEL));
        lore.addEmpty();
        lore.wrap(Strings.text("build.menu.blueprints.blueprints-menu.lore.description"));
        lore.addEmpty();
        lore.add(Strings.text("build.menu.blueprints.blueprints-menu.lore.cta"));

        return MenuStack.of(Material.CARTOGRAPHY_TABLE, name, lore);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
