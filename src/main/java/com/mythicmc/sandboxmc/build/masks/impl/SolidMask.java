package com.mythicmc.sandboxmc.build.masks.impl;

import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.masks.MaskType;
import com.mythicmc.sandboxmc.build.masks.lookup.MaskWorkCache;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.Material;

public class SolidMask extends MaskType<SolidMask.Data> {
    public SolidMask(String dbKey) {
        super(dbKey, Data.class, Data::new);
    }

    @Override
    public ItemBuilder2 getIcon() {
        return new ItemBuilder2(Material.POLISHED_BLACKSTONE_SLAB);
    }

    @Override
    public String getName() {
        return Strings.text("build.masks.impl.solid-mask.name");
    }

    @Override
    public Lore getDatalessDescription() {
        return new Lore().wrap(Strings.text("build.masks.impl.solid-mask.dataless-description"));
    }

    @Override
    public Lore getLore(Data data, boolean negated) {
        Lore lore = new Lore();
        if (negated) {
            lore.add(Strings.text("build.masks.impl.solid-mask.lore.negated"));
        } else {
            lore.add(Strings.text("build.masks.impl.solid-mask.lore.normal"));
        }
        return lore;
    }

    @Override
    public Lore getConditionBulletPoint(Data data, boolean negated, boolean onlyPoint) {
        if (negated) {
            return new Lore().wrap(PREFIX + " " + Strings.text("build.masks.impl.solid-mask.condition.negated"));
        } else {
            return new Lore().wrap(PREFIX + " " + Strings.text("build.masks.impl.solid-mask.condition.normal"));
        }
    }

    @Override
    public boolean matches(MaskWorkCache workCache, Data data, Block.Getter instance, Point blockPos, Block block) {
        return block.isSolid();
    }

    public static class Data {}
}
