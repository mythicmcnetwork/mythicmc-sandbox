package com.mythicmc.sandboxmc.build.masks.impl.exactblock;

import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.masks.MaskType;
import com.mythicmc.sandboxmc.build.masks.MaskWithData;
import com.mythicmc.sandboxmc.build.masks.lookup.MaskWorkCache;
import com.mythicmc.sandboxmc.build.masks.menu.EditMaskItemMenu;
import com.mythicmc.sandboxmc.build.masks.menu.editmask.block.MaskWithBlock;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.build.tools.impl.tinker.TinkeredBlock;
import net.minestom.server.command.builder.Command;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.Material;

import java.util.List;

public class ExactBlockMask extends MaskType<ExactBlockMask.Data> {
    public ExactBlockMask(String dbKey) {
        super(dbKey, Data.class, Data::new);
    }

    @Override
    public ItemBuilder2 getIcon() {
        return new ItemBuilder2(Material.CHORUS_FLOWER);
    }

    @Override
    public String getCommandLabel() {
        return "block_exact";
    }

    @Override
    public String getName() {
        return Strings.text("build.masks.impl.exactblock.exact-block-mask.name");
    }

    @Override
    public Lore getDatalessDescription() {
        return new Lore().wrap(Strings.text("build.masks.impl.exactblock.exact-block-mask.dataless-description"));
    }

    @Override
    public Lore getLore(Data data, boolean negated) {
        Lore lore = new Lore();
        if (negated) {
            lore.add(Strings.text("build.masks.impl.exactblock.exact-block-mask.lore.negated"));
        } else {
            lore.add(Strings.text("build.masks.impl.exactblock.exact-block-mask.lore.normal"));
        }
        lore.addEmpty();

        TinkeredBlock tinkered = new TinkeredBlock(data.getBlock(), true);
        lore.add(Strings.text("build.masks.impl.exactblock.exact-block-mask.lore.block", "block", tinkered.getNameMM()));

        return lore;
    }

    @Override
    public Lore getConditionBulletPoint(Data data, boolean negated, boolean onlyPoint) {
        Lore lore = new Lore();
        TinkeredBlock tinkered = new TinkeredBlock(data.getBlock(), true);
        if (negated) {
            lore.add(PREFIX + " " + Strings.text("build.masks.impl.exactblock.exact-block-mask.condition.negated", "block", tinkered.getNameMM()));
        } else {
            lore.add(PREFIX + " " + Strings.text("build.masks.impl.exactblock.exact-block-mask.condition.normal", "block", tinkered.getNameMM()));
        }
        return lore;
    }

    @Override
    public boolean matches(MaskWorkCache workCache, Data data, Block.Getter instance, Point blockPos, Block block) {
        return block == data.block;
    }

    @Override
    public List<Command> createCommands() {
        return List.of(new ExactBlockMaskCommand(this));
    }

    @Override
    public ChestMenu createMaskMenu(EditMaskItemMenu parent, MaskWithData<Data> mask) {
        return new ExactBlockMaskMenu(parent, mask);
    }

    public static class Data implements MaskWithBlock {
        private Block block = Block.STONE;

        public Block getBlock() {
            return block;
        }

        public void setBlock(Block block) {
            this.block = block;
        }
    }
}
