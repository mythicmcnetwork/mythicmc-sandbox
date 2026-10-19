package com.mythicmc.sandboxmc.build.masks.impl.inselection;

import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.masks.MaskType;
import com.mythicmc.sandboxmc.build.masks.MaskWithData;
import com.mythicmc.sandboxmc.build.masks.lookup.MaskWorkCache;
import com.mythicmc.sandboxmc.build.masks.menu.EditMaskItemMenu;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.Material;

public class InsideSelectionMask extends MaskType<InsideSelectionMask.Data> {
    public InsideSelectionMask(String dbKey) {
        super(dbKey, Data.class, Data::new);
    }

    @Override
    public ItemBuilder2 getIcon() {
        return new ItemBuilder2(Material.LEAD);
    }

    @Override
    public String getCommandLabel() {
        return "selection";
    }

    @Override
    public String getName() {
        return Strings.text("build.masks.impl.inselection.inside-selection-mask.name");
    }

    @Override
    public Lore getDatalessDescription() {
        return new Lore().wrap(Strings.text("build.masks.impl.inselection.inside-selection-mask.dataless-description"));
    }

    @Override
    public Lore getLore(Data data, boolean negated) {
        Lore lore = new Lore();
        if (negated) {
            lore.add(Strings.text("build.masks.impl.inselection.inside-selection-mask.lore.negated"));
        } else {
            lore.add(Strings.text("build.masks.impl.inselection.inside-selection-mask.lore.normal"));
        }
        return lore;
    }

    @Override
    public Lore getConditionBulletPoint(Data data, boolean negated, boolean onlyPoint) {
        if (negated) {
            return new Lore().wrap(PREFIX + " " + Strings.text("build.masks.impl.inselection.inside-selection-mask.condition.negated"));
        } else {
            return new Lore().wrap(PREFIX + " " + Strings.text("build.masks.impl.inselection.inside-selection-mask.condition.normal"));
        }
    }

    @Override
    public boolean matches(MaskWorkCache workCache, Data data, Block.Getter instance, Point blockPos, Block block) {
        if (workCache.selectionMask() != null) return workCache.selectionMask().contains(blockPos);
        BoundingBox selection = workCache.selectionBb();
        if (selection == null) {
            return data.inactiveOnNoSelection;
        }
        Point start = selection.relativeStart();
        Point end = selection.relativeEnd();
        return blockPos.x() >= start.x() && blockPos.x() < end.x()
                && blockPos.y() >= start.y() && blockPos.y() < end.y()
                && blockPos.z() >= start.z() && blockPos.z() < end.z();
    }

    @Override
    public boolean skip(MaskWorkCache workCache, Data data, Block block) {
        return data.inactiveOnNoSelection && workCache.selectionBb() == null;
    }

    @Override
    public ChestMenu createMaskMenu(EditMaskItemMenu parent, MaskWithData<Data> mask) {
        return new InsideSelectionMenu(parent, mask);
    }

    public static class Data {
        private boolean inactiveOnNoSelection = true;

        public boolean isInactiveOnNoSelection() {
            return inactiveOnNoSelection;
        }

        public void setInactiveOnNoSelection(boolean inactiveOnNoSelection) {
            this.inactiveOnNoSelection = inactiveOnNoSelection;
        }
    }
}
