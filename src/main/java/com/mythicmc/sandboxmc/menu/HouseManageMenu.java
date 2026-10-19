package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.listing.search.MenuSearchButton;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.sound.Sounds;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;
import java.util.function.Consumer;

public final class HouseManageMenu extends ChestMenu {

        private final FeatureSearch search = new FeatureSearch();
    private final MenuList<SandboxFeatures.Feature> results;

    public HouseManageMenu() {
        super("Sandbox Manager", ChestSize.SIX);
        this.results = new MenuList<SandboxFeatures.Feature>(this, ChestLayouts.INSIDE,
                feature -> new HouseTileButton(SandboxFeatures.result(feature), feature.opener()))
                .withSearch(search);
    }

    public void open(Player player) {
        if (!Access.can(player, Capability.OPEN_MENU)) {
            Sounds.fail(player);
            return;
        }
        display(player);
    }

    @Override
    protected void registerButtons() {
        if (search.getQuery() != null) {
            results.distribute(SandboxFeatures.all(), this::reg);
        } else {
            reg(10, feature("Build Tools"));
            reg(12, suite(SandboxFeatures.Category.CONTENT, "#54b4f0", "\uD83E\uDDF1", "content",
                    HouseManageMenu::openContent));
            reg(14, suite(SandboxFeatures.Category.LOGIC, "#EAD94C", "\u26A1", "logic",
                    HouseManageMenu::openLogic));
            reg(16, suite(SandboxFeatures.Category.STUDIO, "#FF7AC0", "\uD83C\uDFA8", "studio",
                    HouseManageMenu::openStudio));
            reg(28, feature("Settings"));
            reg(30, feature("Members"));
            reg(32, feature("Scoreboard"));
            reg(34, feature("Audit Log"));
            reg(size.bottomCenter() + 1, new MenuSearchButton<>(search));
        }

        reg(size.bottomCenter(), new HouseTileButton(
                MenuStack.of(Material.fromKey("minecraft:barrier"),
                        MiniText.mm("<red>Close"),
                        new Lore()),
                Player::closeInventory));
    }

    private static HouseTileButton feature(String label) {
        SandboxFeatures.Feature feature = SandboxFeatures.all().stream()
                .filter(f -> f.label().equals(label)).findFirst().orElseThrow();
        return new HouseTileButton(SandboxFeatures.tile(feature), feature.opener());
    }

    private static HouseTileButton suite(SandboxFeatures.Category category, String hex, String icon, String cmd,
                                         Consumer<Player> opener) {
        List<String> labels = SandboxFeatures.hub(category).stream().map(SandboxFeatures.Feature::label).toList();
        String inside = labels.size() == 1 ? labels.getFirst()
                : String.join(", ", labels.subList(0, labels.size() - 1)) + " and " + labels.getLast();
        Lore lore = new Lore()
                .add("<cmd>" + cmd)
                .addEmpty()
                .wrap("<gray>" + MiniText.escape(inside) + ".")
                .addEmpty()
                .add("<cta>Click to open!");
        return new HouseTileButton(MenuStack.of(Material.fromKey(category == SandboxFeatures.Category.CONTENT
                        ? "minecraft:player_head" : category == SandboxFeatures.Category.LOGIC
                        ? "minecraft:command_block" : "minecraft:firework_rocket"),
                SandboxFeatures.name(hex, icon, category.label), lore), opener);
    }

    public static void openContent(Player player) {
        new SuiteMenu("Content", SandboxFeatures.hub(SandboxFeatures.Category.CONTENT)).open(player);
    }

    public static void openLogic(Player player) {
        new SuiteMenu("Logic", SandboxFeatures.hub(SandboxFeatures.Category.LOGIC)).open(player);
    }

    public static void openStudio(Player player) {
        new SuiteMenu("Studio", SandboxFeatures.hub(SandboxFeatures.Category.STUDIO)).open(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.OPEN_MENU);
    }
}
