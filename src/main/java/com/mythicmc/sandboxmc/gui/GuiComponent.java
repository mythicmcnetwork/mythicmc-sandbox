package com.mythicmc.sandboxmc.gui;

import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.ConditionInstance;
import com.mythicmc.sandboxmc.engine.MatchMode;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import net.minestom.server.entity.PlayerSkin;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;

/**
 * Display-only GUI button (look plus click behaviour), not a {@code CustomItemStore} item. Accessors are null-safe for
 * hand-edited files.
 */
public final class GuiComponent {

    public String id;

    public String materialKey = "minecraft:stone";

    public String name = "";

    public List<String> lore = new ArrayList<>();

    public boolean glow;

    public String headTexture;

    public List<ConditionInstance> conditions = new ArrayList<>();

    public MatchMode match = MatchMode.ALL;

    public List<ActionInstance> onPass = new ArrayList<>();

    public List<ActionInstance> onFail = new ArrayList<>();

    public GuiComponent() {
    }

    public GuiComponent(String id) {
        this.id = id;
    }

    public Material material() {
        if (materialKey == null || materialKey.isBlank()) {
            return Material.STONE;
        }
        Material m = Material.fromKey(materialKey);
        return m != null ? m : Material.STONE;
    }

    public List<String> lore() {
        if (lore == null) {
            lore = new ArrayList<>();
        }
        return lore;
    }

    public List<ConditionInstance> conditions() {
        if (conditions == null) {
            conditions = new ArrayList<>();
        }
        return conditions;
    }

    public List<ActionInstance> onPass() {
        if (onPass == null) {
            onPass = new ArrayList<>();
        }
        return onPass;
    }

    public List<ActionInstance> onFail() {
        if (onFail == null) {
            onFail = new ArrayList<>();
        }
        return onFail;
    }

    public MatchMode match() {
        return match != null ? match : MatchMode.ALL;
    }

    public ItemStack toItem() {
        Material material = material();
        ItemBuilder builder = new ItemBuilder(material);
        if (name != null && !name.isBlank()) {
            builder.name(name);
        }
        if (!lore().isEmpty()) {
            builder.lore(lore());
        }
        builder.glow(glow);
        if (material == Material.PLAYER_HEAD && headTexture != null && !headTexture.isBlank()) {
            builder.skin(new PlayerSkin(headTexture, null));
        }
        return builder.build();
    }
}
