package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.pagination.MenuPagination;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.house.GameRule;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.PvpStyle;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.session.GameRuleService;
import com.mythicmc.sandboxmc.session.PvpService;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.GameMode;
import net.kyori.adventure.text.format.TextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;

public final class GameRulesMenu extends ChestMenu {

    private static final String FEEDBACK_SUBJECT = "menu.game-rules-menu.feedback.subject";

    private final House house;
    private final MenuPagination pagination = new MenuPagination(this, ChestLayouts.INSIDE);

    public static void openFor(Player player) {
        House house = SandboxServices.houses().byInstance(player.getInstance());
        if (house == null || !Access.can(player, Capability.WORLD_SETTINGS)) {
            Sounds.fail(player);
            Msg.cant(player, Strings.text("menu.game-rules-menu.no-access"));
            return;
        }
        new GameRulesMenu(house).open(player);
    }

    public GameRulesMenu(House house) {
        super(Strings.text("menu.game-rules-menu.title"), ChestSize.SIX);
        this.house = house;
        setTitleFunction(player -> pagination.titleWithPages(MiniText.mm(Strings.text("menu.game-rules-menu.title"))));
    }

    public void open(Player player) {
        display(player);
    }

    @Override
    protected void registerButtons() {
        List<ChestButton> buttons = new ArrayList<>();

        buttons.add(new HouseTileButton(() -> gamemodeTile(house), p -> {
            GameMode mode = house.gameRules().cycleGamemode();
            AuditLog.record(house, p, AuditAction.GAMERULE_CHANGED, "Guest gamemode",
                    mode.name().toLowerCase());
            commit(p, Msg.SUCCESS, "menu.game-rules-menu.feedback.gamemode",
                    "mode", mode.name().toLowerCase());
        }));
        buttons.add(new HouseTileButton(() -> pvpTile(house), p -> {
            PvpStyle style = house.gameRules().cyclePvpStyle();
            house.gameRules().save();
            AuditLog.record(house, p, AuditAction.GAMERULE_CHANGED, "PvP", style.name().toLowerCase());
            PvpService.apply(house);
            Msg.changed(p, Msg.SUCCESS, FEEDBACK_SUBJECT, "menu.game-rules-menu.feedback.pvp",
                    "style", MiniText.escape(style.label()));
            reopen(p);
        }));
        for (GameRule rule : GameRule.values()) {
            buttons.add(new HouseTileButton(() -> toggleTile(house, rule), p -> {
                boolean nowOn = house.gameRules().toggle(rule);
                AuditLog.record(house, p, AuditAction.GAMERULE_CHANGED, rule.name(),
                        nowOn ? "On" : "Off");
                commit(p, nowOn ? Msg.SUCCESS : Msg.WARN,
                        nowOn ? "menu.game-rules-menu.feedback.on" : "menu.game-rules-menu.feedback.off",
                        "rule", MiniText.escape(rule.label()));
            }));
        }

        pagination.distribute(buttons, this::reg);

        reg(size.bottomCenter() - 1, new HouseTileButton(
                MenuStack.of(Material.ARROW,
                        MiniText.mm(Strings.text("menu.game-rules-menu.back")), new Lore()),
                p -> new HouseManageMenu().open(p)));
        reg(size.bottomCenter(), new HouseTileButton(MenuBar.close(), Player::closeInventory));
    }

    private void commit(Player player, TextColor color, String detailKey, Object... fills) {
        house.gameRules().save();
        GameRuleService.applyToOnline(house);
        Msg.changed(player, color, FEEDBACK_SUBJECT, detailKey, fills);
        reopen(player);
    }

    private void reopen(Player player) {
        // reload() keeps this instance, so the pagination stays on the same page across a toggle.
        reload().display(player);
    }

    private static ItemStack gamemodeTile(House house) {
        GameMode mode = house.gameRules().defaultGamemode();
        Lore lore = new Lore();
        lore.wrap(Strings.text("menu.game-rules-menu.gamemode.desc"));
        lore.addEmpty();
        lore.add(Strings.text("menu.game-rules-menu.gamemode.current",
                "color", gamemodeColor(mode), "mode", mode.name().toLowerCase()));
        lore.addEmpty();
        lore.add(Strings.text("menu.game-rules-menu.click-to-cycle"));
        return MenuStack.of(gamemodeIcon(mode), MiniText.mm("<" + gamemodeColor(mode) + ">"
                + Strings.text("menu.game-rules-menu.gamemode.title")), lore);
    }

    private static ItemStack pvpTile(House house) {
        PvpStyle style = house.gameRules().pvpStyle();
        Lore lore = new Lore();
        lore.wrap(Strings.text("menu.game-rules-menu.pvp.desc"));
        lore.addEmpty();
        lore.wrap("<gray>" + style.description());
        lore.addEmpty();
        lore.add(Strings.text("menu.game-rules-menu.pvp.current",
                "color", style.color(), "label", style.label()));
        lore.addEmpty();
        lore.add(Strings.text("menu.game-rules-menu.click-to-cycle"));
        return MenuStack.of(style.icon(), MiniText.mm("<" + style.color() + ">"
                + Strings.text("menu.game-rules-menu.pvp.title")), lore);
    }

    private static ItemStack toggleTile(House house, GameRule rule) {
        boolean on = house.gameRules().enabled(rule);
        Lore lore = new Lore();
        lore.wrap("<gray>" + rule.description());
        lore.addEmpty();
        lore.add(on ? Strings.text("menu.game-rules-menu.toggle.current-on")
                : Strings.text("menu.game-rules-menu.toggle.current-off"));
        lore.addEmpty();
        lore.add(Strings.text("menu.game-rules-menu.toggle.click-to-toggle"));
        var builder = MenuStack.of(rule.icon()).hideFlags()
                .name(MiniText.mm("<" + stateColor(on) + ">" + rule.label())).lore(lore);
        if (on) {
            builder.glowing();
        }
        return builder.build();
    }

    private static String stateColor(boolean on) {
        return on ? "#7BE05D" : "#F55C5C";
    }

    private static Material gamemodeIcon(GameMode mode) {
        return switch (mode) {
            case SURVIVAL -> Material.IRON_SWORD;
            case CREATIVE -> Material.GRASS_BLOCK;
            case ADVENTURE -> Material.MAP;
            case SPECTATOR -> Material.ENDER_EYE;
        };
    }

    private static String gamemodeColor(GameMode mode) {
        return switch (mode) {
            case SURVIVAL -> "#7BE05D";
            case CREATIVE -> "#54b4f0";
            case ADVENTURE -> "#fcca56";
            case SPECTATOR -> "#9aa0a6";
        };
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLD_SETTINGS);
    }
}
