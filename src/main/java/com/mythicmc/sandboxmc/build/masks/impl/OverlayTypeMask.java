package com.mythicmc.sandboxmc.build.masks.impl;

import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.masks.MaskType;
import com.mythicmc.sandboxmc.build.masks.lookup.MaskWorkCache;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.block.BlockFace;
import net.minestom.server.item.Material;

public class OverlayTypeMask extends MaskType<OverlayTypeMask.Data> {
    public OverlayTypeMask(String dbKey) {
        super(dbKey, Data.class, Data::new);
    }

    @Override
    public ItemBuilder2 getIcon() {
        return new ItemBuilder2(Material.BIG_DRIPLEAF);
    }

    @Override
    public String getName() {
        return Strings.text("build.masks.impl.overlay-type-mask.name");
    }

    @Override
    public Lore getDatalessDescription() {
        return new Lore().wrap(Strings.text("build.masks.impl.overlay-type-mask.dataless-description"));
    }

    @Override
    public Lore getLore(Data data, boolean negated) {
        Lore lore = new Lore();
        if (negated) {
            lore.add(Strings.text("build.masks.impl.overlay-type-mask.lore.negated"));
        } else {
            lore.add(Strings.text("build.masks.impl.overlay-type-mask.lore.normal"));
        }
        return lore;
    }

    @Override
    public Lore getConditionBulletPoint(Data data, boolean negated, boolean onlyPoint) {
        if (negated) {
            return new Lore().wrap(PREFIX + " " + Strings.text("build.masks.impl.overlay-type-mask.condition.negated"));
        } else {
            return new Lore().wrap(PREFIX + " " + Strings.text("build.masks.impl.overlay-type-mask.condition.normal"));
        }
    }

    @Override
    public boolean matches(MaskWorkCache workCache, Data data, Block.Getter instance, Point blockPos, Block block) {
        return instance.getBlock(blockPos.relative(BlockFace.TOP)).isAir();
    }

    public static class Data {}
}
