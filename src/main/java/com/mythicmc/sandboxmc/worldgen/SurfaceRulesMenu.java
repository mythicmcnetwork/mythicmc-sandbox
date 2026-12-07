package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorStore;
import com.mythicmc.sandboxmc.worldgen.gen.SurfaceRuleSet;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;

public final class SurfaceRulesMenu extends GeneratorEditorMenu {

    private static final String KEY = "worldgen.surface-rules-menu.";

    public SurfaceRulesMenu(GeneratorStore store, WorldStore worlds, String genId) {
        super(Strings.text(KEY + "title"), store, worlds, genId);
        SurfaceRuleSet s = gen.surface;
        blockTile(10, "#9aa0a6", Strings.text(KEY + "bedrock-block"), s.bedrockBlock, key -> s.bedrockBlock = key);
        intTile(12, Material.BASALT, "#c79a6b", Strings.text(KEY + "bedrock-roughness"),
                List.of(Strings.text(KEY + "bedrock-description")), s.bedrockRoughness, 0, 16,
                (p, v) -> s.bedrockRoughness = v);
        blockTile(14, "#54b4f0", Strings.text(KEY + "deepslate-block"), s.deepslateBlock, key -> s.deepslateBlock = key);
        intTile(16, Material.DEEPSLATE, "#c792ea", Strings.text(KEY + "deepslate-below-y"),
                List.of(Strings.text(KEY + "deepslate-description-1"), Strings.text(KEY + "deepslate-description-2")),
                s.deepslateBelowY, -2032, 2032, (p, v) -> s.deepslateBelowY = v);
        tile(24, Material.BRICK, "#fcca56", Strings.text(KEY + "rules"),
                List.of(Style.LORE + Strings.text(KEY + "rules-description-1"),
                        Style.LORE + Strings.text(KEY + "rules-description-2"),
                        "",
                        Style.LORE + Strings.text(KEY + "rules-count") + s.rules.size()),
                Strings.text(KEY + "edit-cta"),
                p -> { Sounds.click(p); new SurfaceRuleListMenu(store, worlds, genId, 0).open(p); });
        nav(Strings.text(KEY + "back"), Strings.text(KEY + "close"), p -> new GeneratorMenu(store, worlds, genId).open(p));
    }

    @Override
    protected void reopen(Player player) {
        new SurfaceRulesMenu(store, worlds, genId).open(player);
    }
}
