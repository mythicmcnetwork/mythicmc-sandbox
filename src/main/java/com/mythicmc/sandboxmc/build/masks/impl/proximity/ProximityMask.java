package com.mythicmc.sandboxmc.build.masks.impl.proximity;

import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.masks.MaskType;
import com.mythicmc.sandboxmc.build.masks.MaskWithData;
import com.mythicmc.sandboxmc.build.masks.impl.proximity.command.ProximityMaskCommand;
import com.mythicmc.sandboxmc.build.masks.impl.proximity.menu.ProximityMaskMenu;
import com.mythicmc.sandboxmc.build.masks.impl.proximity.util.ManhattanIteration;
import com.mythicmc.sandboxmc.build.masks.impl.proximity.util.SwirlIteration;
import com.mythicmc.sandboxmc.build.masks.lookup.MaskWorkCache;
import com.mythicmc.sandboxmc.build.masks.menu.EditMaskItemMenu;
import com.mythicmc.sandboxmc.build.support.Axis;
import com.mythicmc.sandboxmc.build.support.CardinalDirection;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.command.builder.Command;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.Material;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

public class ProximityMask extends MaskType<ProximityMask.Data> {
    public ProximityMask(String dbKey) {
        super(dbKey, Data.class, Data::new);
    }

    @Override
    public ItemBuilder2 getIcon() {
        return MenuStack.of(Material.CAMPFIRE);
    }

    @Override
    public String getName() {
        return Strings.text("build.masks.impl.proximity.proximity-mask.name");
    }

    @Override
    public Lore getDatalessDescription() {
        return new Lore().wrap(Strings.text("build.masks.impl.proximity.proximity-mask.dataless-description"));
    }

    @Override
    public Lore getLore(Data data, boolean negated) {
        Lore lore = new Lore();
        if (negated) {
            lore.add(Strings.text("build.masks.impl.proximity.proximity-mask.lore.negated"));
        } else {
            lore.add(Strings.text("build.masks.impl.proximity.proximity-mask.lore.normal"));
        }
        lore.addEmpty();
        lore.add(Strings.text("build.masks.impl.proximity.proximity-mask.lore.range", "range", data.getRange()));
        lore.add(Strings.text("build.masks.impl.proximity.proximity-mask.lore.manhattan"));
        return lore;
    }

    @Override
    public Lore getConditionBulletPoint(Data data, boolean negated, boolean onlyPoint) {
        ProximityAxis axis = data.getAxis();
        if (axis == ProximityAxis.ALL) {
            if (negated) {
                return new Lore().wrap(PREFIX + " " + Strings.text("build.masks.impl.proximity.proximity-mask.condition.all.negated", "range", data.getRange()));
            } else {
                return new Lore().wrap(PREFIX + " " + Strings.text("build.masks.impl.proximity.proximity-mask.condition.all.normal", "range", data.getRange()));
            }
        } else if (axis == ProximityAxis.AUTO) {
            if (negated) {
                return new Lore().wrap(PREFIX + " " + Strings.text("build.masks.impl.proximity.proximity-mask.condition.auto.negated", "range", data.getRange()));
            } else {
                return new Lore().wrap(PREFIX + " " + Strings.text("build.masks.impl.proximity.proximity-mask.condition.auto.normal", "range", data.getRange()));
            }
        } else {
            if (negated) {
                return new Lore().wrap(PREFIX + " " + Strings.text("build.masks.impl.proximity.proximity-mask.condition.axis.negated", "range", data.getRange(), "axis", axis.name()));
            } else {
                return new Lore().wrap(PREFIX + " " + Strings.text("build.masks.impl.proximity.proximity-mask.condition.axis.normal", "range", data.getRange(), "axis", axis.name()));
            }
        }
    }

    @Override
    public List<Command> createCommands() {
        return List.of(new ProximityMaskCommand(this));
    }

    @Override
    public ChestMenu createMaskMenu(EditMaskItemMenu parent, MaskWithData<Data> mask) {
        return new ProximityMaskMenu(parent, mask);
    }

    @Override
    public boolean matches(MaskWorkCache workCache, Data data, Block.Getter instance, Point blockPos, Block block) {
        if (data.onlyEditAir && !block.isAir()) {
            return false;
        }

        ProximityAxis proximityAxis = data.getAxis();
        if (proximityAxis == ProximityAxis.ALL) {
            double nearestNonAirSq = workCache.proximity3d().computeNearestNonAirWithinSq(instance, blockPos, data.getRange());
            return nearestNonAirSq <= data.getRangeSq();
        }

        Axis axis = proximityAxis == ProximityAxis.AUTO
                ? CardinalDirection.closestDir(workCache.lookDir()).axis()
                : proximityAxis.getAxis();
        double nearestNonAir = computeNearestNonAir2d(instance, blockPos, data.getRange(), axis);
        return nearestNonAir <= data.getRange();
    }

    private double computeNearestNonAir2d(Block.Getter instance, Point center, int radius, Axis axis) {
        AtomicReference<Point> blockPos = new AtomicReference<>();
        SwirlIteration.iterate(center, radius, axis, point -> {
            Block block = instance.getBlock(point);
            if (!block.isAir() && ManhattanIteration.manhattanDistance(center, point) <= radius) {
                blockPos.set(point);
                return false;
            }
            return true;
        });
        Point point = blockPos.get();
        return point == null ? Double.MAX_VALUE : ManhattanIteration.manhattanDistance(center, point);
    }

    public static class Data {
        private String axis;
        private int range = 1;
        private int rangeSq = 1;
        private boolean onlyEditAir = true;

        public ProximityAxis getAxis() {
            return ProximityAxis.BY_DB_KEY.get(axis, ProximityAxis.ALL);
        }

        public void setAxis(ProximityAxis axis) {
            this.axis = axis.getDbKey();
        }

        public void setRange(int range) {
            this.range = range;
            this.rangeSq = range * range;
        }

        public int getRange() {
            return range;
        }

        public int getRangeSq() {
            return rangeSq;
        }

        public boolean isOnlyEditAir() {
            return onlyEditAir;
        }

        public void setOnlyEditAir(boolean onlyEditAir) {
            this.onlyEditAir = onlyEditAir;
        }
    }
}
