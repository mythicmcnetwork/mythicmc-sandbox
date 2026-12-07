package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.pagination.MenuPagination;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.house.GameRule;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.PvpStyle;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.session.GameRuleService;
import com.mythicmc.sandboxmc.session.PvpService;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.format.TextColor;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;

public final class GameRulesMenu extends ChestMenu {

    private static final String FEEDBACK_SUBJECT = "menu.game-rules-menu.feedback.subject";

    private final House house;
    private final MenuPagination pagination = new MenuPagination(this, ChestLayouts.INSIDE);

    private GameRulesMenu(House house) {
        super(Strings.text("menu.game-rules-menu.title"), ChestSize.SIX);
        this.house = house;
        setTitleFunction(player -> pagination.titleWithPages(MiniText.mm(Strings.text("menu.game-rules-menu.title"))));
    }

    public static void openFor(Player player) {
        House house = SandboxServices.houses().byInstance(player.getInstance());
        if (house == null || !Access.can(player, Capability.WORLD_SETTINGS)) {
            Sounds.fail(player);
            Msg.cant(player, Strings.text("menu.game-rules-menu.no-access"));
            return;
        }
        new GameRulesMenu(house).display(player);
    }

    @Override
    protected void registerButtons() {
        List<ChestButton> buttons = new ArrayList<>();
        buttons.add(TileButton.any(this::gamemodeTile, p -> {
            String mode = house.gameRules().cycleGamemode().name().toLowerCase();
            AuditLog.record(house, p, AuditAction.GAMERULE_CHANGED, "Guest gamemode", mode);
            commit(p, Msg.SUCCESS, "menu.game-rules-menu.feedback.gamemode", "mode", mode);
        }));
        buttons.add(TileButton.any(this::pvpTile, p -> {
            PvpStyle style = house.gameRules().cyclePvpStyle();
            house.gameRules().save();
            AuditLog.record(house, p, AuditAction.GAMERULE_CHANGED, "PvP", style.name().toLowerCase());
            PvpService.apply(house);
            Msg.changed(p, Msg.SUCCESS, FEEDBACK_SUBJECT, "menu.game-rules-menu.feedback.pvp",
                    "style", MiniText.escape(style.label()));
            reopen(p);
        }));
        for (GameRule rule : GameRule.values()) {
            buttons.add(TileButton.any(() -> toggleTile(rule), p -> {
                boolean on = house.gameRules().toggle(rule);
                AuditLog.record(house, p, AuditAction.GAMERULE_CHANGED, rule.name(), on ? "On" : "Off");
                commit(p, on ? Msg.SUCCESS : Msg.WARN,
                        on ? "menu.game-rules-menu.feedback.on" : "menu.game-rules-menu.feedback.off",
                        "rule", MiniText.escape(rule.label()));
            }));
        }
        pagination.distribute(buttons, this::reg);

        reg(size.bottomCenter() - 1, TileButton.any(MenuBar.arrow(Strings.text("menu.game-rules-menu.back")),
                p -> new HouseManageMenu().open(p)));
        reg(size.bottomCenter(), TileButton.any(MenuBar.close(), Player::closeInventory));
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

    private ItemStack gamemodeTile() {
        GameMode mode = house.gameRules().defaultGamemode();
        String color = switch (mode) {
            case SURVIVAL -> "#7BE05D";
            case CREATIVE -> "#54b4f0";
            case ADVENTURE -> "#fcca56";
            case SPECTATOR -> "#9aa0a6";
        };
        Material icon = switch (mode) {
            case SURVIVAL -> Material.IRON_SWORD;
            case CREATIVE -> Material.GRASS_BLOCK;
            case ADVENTURE -> Material.MAP;
            case SPECTATOR -> Material.ENDER_EYE;
        };
        return MenuBar.tile(icon, "<" + color + ">" + Strings.text("menu.game-rules-menu.gamemode.title"),
                MenuBar.wrapped(Strings.text("menu.game-rules-menu.gamemode.desc"), "",
                        Strings.text("menu.game-rules-menu.gamemode.current", "color", color, "mode", mode.name().toLowerCase()),
                        "", Strings.text("menu.game-rules-menu.click-to-cycle")));
    }

    private ItemStack pvpTile() {
        PvpStyle style = house.gameRules().pvpStyle();
        return MenuBar.tile(style.icon(), "<" + style.color() + ">" + Strings.text("menu.game-rules-menu.pvp.title"),
                MenuBar.wrapped(Strings.text("menu.game-rules-menu.pvp.desc"), "")
                        .wrap("<gray>" + style.description())
                        .addEmpty()
                        .add(Strings.text("menu.game-rules-menu.pvp.current", "color", style.color(), "label", style.label()))
                        .addEmpty()
                        .add(Strings.text("menu.game-rules-menu.click-to-cycle")));
    }

    private ItemStack toggleTile(GameRule rule) {
        boolean on = house.gameRules().enabled(rule);
        return MenuBar.tile(rule.icon(), "<" + (on ? "#7BE05D" : "#F55C5C") + ">" + rule.label(),
                MenuBar.wrapped("<gray>" + rule.description(), "",
                        Strings.text(on ? "menu.game-rules-menu.toggle.current-on" : "menu.game-rules-menu.toggle.current-off"),
                        "", Strings.text("menu.game-rules-menu.toggle.click-to-toggle")), on);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLD_SETTINGS);
    }
}
