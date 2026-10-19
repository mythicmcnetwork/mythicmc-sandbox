package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.text.Strings;

import com.mythicmc.sandboxmc.menu.Editors;
import com.mythicmc.sandboxmc.menu.EnumPickerMenu;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.permission.AdminMode;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sign.SignInput;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorDef;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorStore;
import com.mythicmc.sandboxmc.worldgen.gen.SurfaceRule;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;

public final class SurfaceRuleMenu extends GeneratorEditorMenu {

    private static final List<String> CONDITIONS =
            List.of("y_above", "underwater", "biome", "noise_threshold", "stone_depth");

    private final GeneratorStore store;
    private final WorldStore worlds;
    private final String genId;
    private final SurfaceRule rule;
    private final int backPage;

    public SurfaceRuleMenu(GeneratorStore store, WorldStore worlds, String genId, SurfaceRule rule, int backPage) {
        super(6, Style.TITLE + Style.smallCaps(Strings.text("worldgen.surface-rule-menu.title")));
        this.store = store;
        this.worlds = worlds;
        this.genId = genId;
        this.rule = rule;
        this.backPage = backPage;
        build();
    }

    @Override
    protected void reopen(Player player) {
        new SurfaceRuleMenu(store, worlds, genId, rule, backPage).open(player);
    }

    private void build() {
        GeneratorDef gen = store.get(genId);

        valueTile(10, "minecraft:comparator", "#c792ea", Strings.text("worldgen.surface-rule-menu.condition"), rule.conditionKind,
                List.of(Strings.text("worldgen.surface-rule-menu.condition-description")),
                p -> {
                    Sounds.click(p);
                    new EnumPickerMenu<>(Strings.text("worldgen.surface-rule-menu.condition"), CONDITIONS, 0, rule.conditionKind,
                            SurfaceRuleMenu::conditionName,
                            s -> Material.fromKey("minecraft:comparator"),
                            (pl, s) -> { rule.conditionKind = s; store.save(gen); reopen(pl); },
                            this::reopen).open(p);
                });

        valueTile(12, "minecraft:ladder", "#54b4f0", Strings.text("worldgen.surface-rule-menu.value-a"), String.valueOf(rule.a),
                List.of(Strings.text("worldgen.surface-rule-menu.value-a-description-1"), Strings.text("worldgen.surface-rule-menu.value-a-description-2")),
                p -> Editors.promptDouble(p, Strings.text("worldgen.surface-rule-menu.value-a"), rule.a, -2032, 2032, v -> {
                    rule.a = v;
                    store.save(gen);
                }, () -> reopen(p)));

        valueTile(16, "minecraft:name_tag", "#fcca56", Strings.text("worldgen.surface-rule-menu.biome-id"),
                rule.biomeId == null || rule.biomeId.isEmpty() ? Strings.text("worldgen.surface-rule-menu.none") : rule.biomeId,
                List.of(Strings.text("worldgen.surface-rule-menu.biome-description-1"), Strings.text("worldgen.surface-rule-menu.biome-description-2")), this::editBiomeId);

        blockTile(31, "#c79a6b", Strings.text("worldgen.surface-rule-menu.result-block"), rule.resultBlock,
                key -> { rule.resultBlock = key; store.save(gen); });

        setBack(new ItemBuilder(Material.fromKey("minecraft:arrow"))
                        .name(Style.NAV + Style.smallCaps(Strings.text("worldgen.surface-rule-menu.back"))).build(),
                p -> { Sounds.click(p); new SurfaceRuleListMenu(store, worlds, genId, backPage).open(p); });
        setClose(new ItemBuilder(Material.fromKey("minecraft:barrier"))
                .name(Style.DESTRUCTIVE + Style.smallCaps(Strings.text("worldgen.surface-rule-menu.close"))).build(), Player::closeInventory);
    }

    private void editBiomeId(Player player) {
        Sounds.click(player);
        GeneratorDef gen = store.get(genId);
        SignInput.open(player, List.of(rule.biomeId == null ? "" : rule.biomeId, "↑ ↑ ↑ ↑ ↑",
                Style.smallCaps(Strings.text("worldgen.surface-rule-menu.biome-id")), ""), id -> {
            rule.biomeId = id == null ? "" : id.trim();
            store.save(gen);
            Sounds.success(player);
            reopen(player);
        });
    }

    private static String conditionName(String id) {
        return switch (id) {
            case "y_above" -> Strings.text("worldgen.surface-rule.condition.y-above");
            case "underwater" -> Strings.text("worldgen.surface-rule.condition.underwater");
            case "biome" -> Strings.text("worldgen.surface-rule.condition.biome");
            case "noise_threshold" -> Strings.text("worldgen.surface-rule.condition.noise-threshold");
            case "stone_depth" -> Strings.text("worldgen.surface-rule.condition.stone-depth");
            default -> id;
        };
    }

    @Override
    protected MenuGate gate() {
        return MenuGate.custom("worldgen authoring is staff only, matching /worlds and /generators", AdminMode::isActive);
    }
}
