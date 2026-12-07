package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorStore;
import com.mythicmc.sandboxmc.worldgen.gen.SurfaceRule;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;

public final class SurfaceRuleMenu extends GeneratorEditorMenu {

    private static final String KEY = "worldgen.surface-rule-menu.";
    private static final List<String> CONDITIONS =
            List.of("y_above", "underwater", "biome", "noise_threshold", "stone_depth");

    private final SurfaceRule rule;
    private final int backPage;

    public SurfaceRuleMenu(GeneratorStore store, WorldStore worlds, String genId, SurfaceRule rule, int backPage) {
        super(Strings.text(KEY + "title"), store, worlds, genId);
        this.rule = rule;
        this.backPage = backPage;
        pickTile(10, Material.COMPARATOR, "#c792ea", Strings.text(KEY + "condition"), rule.conditionKind,
                List.of(Strings.text(KEY + "condition-description")), CONDITIONS, rule.conditionKind,
                SurfaceRuleMenu::conditionName, c -> Material.COMPARATOR, (p, c) -> rule.conditionKind = c);
        doubleTile(12, Material.LADDER, "#54b4f0", Strings.text(KEY + "value-a"),
                List.of(Strings.text(KEY + "value-a-description-1"), Strings.text(KEY + "value-a-description-2")),
                rule.a, -2032, 2032, (p, v) -> rule.a = v);
        valueTile(16, Material.NAME_TAG, "#fcca56", Strings.text(KEY + "biome-id"),
                rule.biomeId == null || rule.biomeId.isEmpty() ? Strings.text(KEY + "none") : rule.biomeId,
                List.of(Strings.text(KEY + "biome-description-1"), Strings.text(KEY + "biome-description-2")),
                this::editBiomeId);
        blockTile(31, "#c79a6b", Strings.text(KEY + "result-block"), rule.resultBlock, key -> rule.resultBlock = key);
        nav(Strings.text(KEY + "back"), Strings.text(KEY + "close"),
                p -> new SurfaceRuleListMenu(store, worlds, genId, backPage).open(p));
    }

    @Override
    protected void reopen(Player player) {
        new SurfaceRuleMenu(store, worlds, genId, rule, backPage).open(player);
    }

    /** Blank is allowed here: it clears the biome. */
    private void editBiomeId(Player player) {
        sign(player, rule.biomeId, Strings.text(KEY + "biome-id"), id -> {
            rule.biomeId = id == null ? "" : id.trim();
            store.save(gen);
            Sounds.success(player);
            reopen(player);
        });
    }

    private static String conditionName(String id) {
        String key = "worldgen.surface-rule.condition." + id.replace('_', '-');
        return CONDITIONS.contains(id) ? Strings.text(key) : id;
    }
}
