package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.text.Strings;

import com.mythicmc.sandboxmc.menu.ConfirmMenu;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.PaginatedMenu;
import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.permission.AdminMode;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorDef;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorStore;
import com.mythicmc.sandboxmc.worldgen.gen.SurfaceRule;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;

public final class SurfaceRuleListMenu extends PaginatedMenu<SurfaceRule> {

    private static final int ROWS = 6;

    private final GeneratorStore store;
    private final WorldStore worlds;
    private final String genId;

    public SurfaceRuleListMenu(GeneratorStore store, WorldStore worlds, String genId, int page) {
        super(ROWS, Style.TITLE + Style.smallCaps(Strings.text("worldgen.surface-rule-list-menu.title")),
                new ArrayList<>(store.get(genId).surface.rules), page);
        this.store = store;
        this.worlds = worlds;
        this.genId = genId;
    }

    private static Material icon(String key) {
        Material m = key == null ? null : Material.fromKey(key);
        return m == null ? Material.fromKey("minecraft:stone") : m;
    }

    @Override
    protected ItemStack render(SurfaceRule rule, int globalIndex) {
        ItemBuilder tile = new ItemBuilder(icon(rule.resultBlock))
                .name("#fcca56" + Style.smallCaps(rule.conditionKind == null ? Strings.text("worldgen.surface-rule-list-menu.rule") : rule.conditionKind));
        java.util.List<String> lore = new ArrayList<>();
        lore.add(Style.LORE + Strings.text("worldgen.surface-rule-list-menu.result-line") + rule.resultBlock);
        lore.add(Style.LORE + "a: &f" + rule.a);
        if (Strings.text("worldgen.surface-rule-list-menu.biome").equals(rule.conditionKind)) {
            lore.add(Style.LORE + Strings.text("worldgen.surface-rule-list-menu.biome-line") + rule.biomeId);
        }
        lore.add("");
        lore.add(Style.CTA + Style.smallCaps(Strings.text("worldgen.surface-rule-list-menu.edit-cta")));
        lore.add(Style.LORE + Style.smallCaps(Strings.text("worldgen.surface-rule-list-menu.right-click")) + Strings.text("worldgen.surface-rule-list-menu.remove-hint"));
        return tile.lore(lore).build();
    }

    @Override
    protected void onClick(Player player, SurfaceRule rule, int globalIndex) {
        Sounds.click(player);
        new SurfaceRuleMenu(store, worlds, genId, rule, page()).open(player);
    }

    @Override
    protected void onRightClick(Player player, SurfaceRule rule, int globalIndex) {
        Sounds.click(player);
        ItemStack q = new ItemBuilder(icon(rule.resultBlock))
                .name(Style.DESTRUCTIVE + Style.smallCaps(Strings.text("worldgen.surface-rule-list-menu.remove-prefix") + (rule.conditionKind == null ? Strings.text("worldgen.surface-rule-list-menu.rule") : rule.conditionKind)))
                .lore(Style.LORE + Strings.text("worldgen.surface-rule-list-menu.confirm-lore")).build();
        new ConfirmMenu(Strings.text("worldgen.surface-rule-list-menu.remove-title"), q, p -> {
            GeneratorDef gen = store.get(genId);
            gen.surface.rules.remove(rule);
            store.save(gen);
            Sounds.success(p);
            Msg.changed(p, Msg.WARN, "worldgen.surface-rule-list-menu.feedback.subject",
                    "worldgen.surface-rule-list-menu.feedback.removed", "count", gen.surface.rules.size());
            new SurfaceRuleListMenu(store, worlds, genId, 0).open(p);
        }, p -> new SurfaceRuleListMenu(store, worlds, genId, page()).open(p)).open(player);
    }

    @Override
    protected void openPage(Player player, int targetPage) {
        new SurfaceRuleListMenu(store, worlds, genId, targetPage).open(player);
    }

    @Override
    protected void onLayout(int placedOnThisPage) {
        if (placedOnThisPage < perPage()) {
            setButton(contentSlot(placedOnThisPage), new ItemBuilder(Material.fromKey("minecraft:nether_star"))
                    .name("#7be05d" + Style.smallCaps(Strings.text("worldgen.surface-rule-list-menu.add-name")))
                    .lore(Style.LORE + Strings.text("worldgen.surface-rule-list-menu.add-description-1"),
                            Style.LORE + Strings.text("worldgen.surface-rule-list-menu.add-description-2"),
                            "",
                            Style.CTA + Style.smallCaps(Strings.text("worldgen.surface-rule-list-menu.add-cta")))
                    .build(), this::addRule);
        }
        setBack(new ItemBuilder(Material.fromKey("minecraft:arrow"))
                        .name(Style.NAV + Style.smallCaps(Strings.text("worldgen.surface-rule-list-menu.back"))).build(),
                p -> { Sounds.click(p); new SurfaceRulesMenu(store, worlds, genId).open(p); });
    }

    private void addRule(Player player) {
        Sounds.click(player);
        GeneratorDef gen = store.get(genId);
        SurfaceRule rule = new SurfaceRule();
        gen.surface.rules.add(rule);
        store.save(gen);
        Sounds.success(player);
        Msg.changed(player, Msg.SUCCESS, "worldgen.surface-rule-list-menu.feedback.subject",
                "worldgen.surface-rule-list-menu.feedback.added", "count", gen.surface.rules.size());
        new SurfaceRuleMenu(store, worlds, genId, rule, 0).open(player);
    }

    @Override
    protected MenuGate gate() {
        return MenuGate.custom("worldgen authoring is staff only, matching /worlds and /generators", AdminMode::isActive);
    }
}
