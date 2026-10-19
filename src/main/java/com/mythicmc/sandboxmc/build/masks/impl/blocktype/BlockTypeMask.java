package com.mythicmc.sandboxmc.build.masks.impl.blocktype;

import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.masks.MaskType;
import com.mythicmc.sandboxmc.build.masks.MaskWithData;
import com.mythicmc.sandboxmc.build.masks.lookup.MaskWorkCache;
import com.mythicmc.sandboxmc.build.masks.menu.EditMaskItemMenu;
import com.mythicmc.sandboxmc.build.masks.menu.editmask.block.MaskWithBlock;
import com.mythicmc.sandboxmc.build.support.BlockFmt;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.command.builder.Command;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.Material;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class BlockTypeMask extends MaskType<BlockTypeMask.Data> {
    public BlockTypeMask(String dbKey) {
        super(dbKey, Data.class, Data::new);
    }

    @Override
    public ItemBuilder2 getIcon() {
        return new ItemBuilder2(Material.CHORUS_PLANT);
    }

    @Override
    public String getCommandLabel() {
        return "block";
    }

    @Override
    public String getName() {
        return Strings.text("build.masks.impl.blocktype.block-type-mask.name");
    }

    @Override
    public @Nullable String renderNameAppendMM(MaskWithData<Data> mask) {
        Block block = mask.data().getBlock();
        return mask.negated()
                ? Strings.text("build.masks.impl.blocktype.block-type-mask.append.negated", "block", BlockFmt.getName(block))
                : "<white>" + BlockFmt.getName(block);
    }

    @Override
    public Lore getDatalessDescription() {
        return new Lore().wrap(Strings.text("build.masks.impl.blocktype.block-type-mask.dataless-description"));
    }

    @Override
    public Lore getLore(Data data, boolean negated) {
        Lore lore = new Lore();
        if (negated) {
            lore.add(Strings.text("build.masks.impl.blocktype.block-type-mask.lore.negated"));
        } else {
            lore.add(Strings.text("build.masks.impl.blocktype.block-type-mask.lore.normal"));
        }
        lore.addEmpty();
        lore.add(Strings.text("build.masks.impl.blocktype.block-type-mask.lore.block", "block", BlockFmt.getName(data.getBlock())));
        return lore;
    }

    @Override
    public Lore getConditionBulletPoint(Data data, boolean negated, boolean onlyPoint) {
        Lore lore = new Lore();
        if (negated) {
            lore.add(PREFIX + " " + Strings.text("build.masks.impl.blocktype.block-type-mask.condition.negated", "block", BlockFmt.getName(data.getBlock())));
        } else {
            lore.add(PREFIX + " " + Strings.text("build.masks.impl.blocktype.block-type-mask.condition.normal", "block", BlockFmt.getName(data.getBlock())));
        }
        return lore;
    }

    @Override
    public boolean matches(MaskWorkCache workCache, Data data, Block.Getter instance, Point blockPos, Block block) {
        return block.id() == data.block.id();
    }

    @Override
    public List<Command> createCommands() {
        return List.of(new BlockTypeMaskCommand(this));
    }

    @Override
    public @Nullable ChestMenu createMaskMenu(EditMaskItemMenu parent, MaskWithData<Data> mask) {
        return new BlockTypeMaskMenu(parent, mask);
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
