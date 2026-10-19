package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.text.Strings;

import com.mythicmc.sandboxmc.menu.Editors;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.permission.AdminMode;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorDef;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorStore;
import com.mythicmc.sandboxmc.worldgen.gen.SurfaceRuleSet;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;

public final class SurfaceRulesMenu extends GeneratorEditorMenu {

    private final GeneratorStore store;
    private final WorldStore worlds;
    private final String genId;

    public SurfaceRulesMenu(GeneratorStore store, WorldStore worlds, String genId) {
        super(6, Style.TITLE + Style.smallCaps(Strings.text("worldgen.surface-rules-menu.title")));
        this.store = store;
        this.worlds = worlds;
        this.genId = genId;
        build();
    }

    @Override
    protected void reopen(Player player) {
        new SurfaceRulesMenu(store, worlds, genId).open(player);
    }

    private void build() {
        GeneratorDef gen = store.get(genId);
        SurfaceRuleSet s = gen.surface;

        blockTile(10, "#9aa0a6", Strings.text("worldgen.surface-rules-menu.bedrock-block"), s.bedrockBlock, key -> { s.bedrockBlock = key; store.save(gen); });

        valueTile(12, "minecraft:basalt", "#c79a6b", Strings.text("worldgen.surface-rules-menu.bedrock-roughness"), String.valueOf(s.bedrockRoughness),
                List.of(Strings.text("worldgen.surface-rules-menu.bedrock-description")),
                p -> Editors.promptInt(p, Strings.text("worldgen.surface-rules-menu.bedrock-roughness"), s.bedrockRoughness, 0, 16, v -> {
                    s.bedrockRoughness = v;
                    store.save(gen);
                }, () -> reopen(p)));

        blockTile(14, "#54b4f0", Strings.text("worldgen.surface-rules-menu.deepslate-block"), s.deepslateBlock,
                key -> { s.deepslateBlock = key; store.save(gen); });

        valueTile(16, "minecraft:deepslate", "#c792ea", Strings.text("worldgen.surface-rules-menu.deepslate-below-y"), String.valueOf(s.deepslateBelowY),
                List.of(Strings.text("worldgen.surface-rules-menu.deepslate-description-1"), Strings.text("worldgen.surface-rules-menu.deepslate-description-2")),
                p -> Editors.promptInt(p, Strings.text("worldgen.surface-rules-menu.deepslate-below-y"), s.deepslateBelowY, -2032, 2032, v -> {
                    s.deepslateBelowY = v;
                    store.save(gen);
                }, () -> reopen(p)));

        setButton(24, new ItemBuilder(Material.fromKey("minecraft:brick"))
                .name("#fcca56" + Style.smallCaps(Strings.text("worldgen.surface-rules-menu.rules")))
                .lore(Style.LORE + Strings.text("worldgen.surface-rules-menu.rules-description-1"), Style.LORE + Strings.text("worldgen.surface-rules-menu.rules-description-2"),
                        "",
                        Style.LORE + Strings.text("worldgen.surface-rules-menu.rules-count") + s.rules.size(),
                        "",
                        Style.CTA + Style.smallCaps(Strings.text("worldgen.surface-rules-menu.edit-cta")))
                .build(), p -> { Sounds.click(p); new SurfaceRuleListMenu(store, worlds, genId, 0).open(p); });

        setBack(new ItemBuilder(Material.fromKey("minecraft:arrow"))
                        .name(Style.NAV + Style.smallCaps(Strings.text("worldgen.surface-rules-menu.back"))).build(),
                p -> { Sounds.click(p); new GeneratorMenu(store, worlds, genId).open(p); });
        setClose(new ItemBuilder(Material.fromKey("minecraft:barrier"))
                .name(Style.DESTRUCTIVE + Style.smallCaps(Strings.text("worldgen.surface-rules-menu.close"))).build(), Player::closeInventory);
    }

    @Override
    protected MenuGate gate() {
        return MenuGate.custom("worldgen authoring is staff only, matching /worlds and /generators", AdminMode::isActive);
    }
}
