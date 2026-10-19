package com.mythicmc.sandboxmc.decoration;

import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.metadata.other.ItemFrameMeta;
import net.minestom.server.item.ItemStack;
import net.minestom.server.utils.Direction;
import net.minestom.server.utils.Rotation;

public class ItemFrame extends Entity {

    private static final int ROTATION_STEPS = Rotation.values().length;

    private final Direction facing;
    private final BlockVec anchor;

    public ItemFrame(boolean glowing, Direction facing, BlockVec anchor) {
        super(glowing ? EntityType.GLOW_ITEM_FRAME : EntityType.ITEM_FRAME);
        this.facing = facing;
        this.anchor = anchor;

        setNoGravity(true);
        setHasPhysics(false);
        meta().setDirection(facing);
    }

    public Direction facing() {
        return facing;
    }

    public BlockVec anchor() {
        return anchor;
    }

    public boolean glowing() {
        return getEntityType() == EntityType.GLOW_ITEM_FRAME;
    }

    public Pos placement() {
        return Hangings.position(anchor, facing, 1, 1);
    }

    public ItemStack item() {
        return meta().getItem();
    }

    public void item(ItemStack item) {
        meta().setItem(item);
    }

    public Rotation rotation() {
        return meta().getRotation();
    }

    public void rotation(Rotation rotation) {
        meta().setRotation(rotation);
    }

    public void rotate() {
        Rotation current = rotation();
        int next = ((current == null ? 0 : current.ordinal()) + 1) % ROTATION_STEPS;
        rotation(Rotation.values()[next]);
    }

    private ItemFrameMeta meta() {
        return (ItemFrameMeta) getEntityMeta();
    }
}
