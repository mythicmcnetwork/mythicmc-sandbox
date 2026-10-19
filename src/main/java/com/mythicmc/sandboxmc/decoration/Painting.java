package com.mythicmc.sandboxmc.decoration;

import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.Metadata;
import net.minestom.server.entity.MetadataDef;
import net.minestom.server.entity.metadata.other.PaintingMeta;
import net.minestom.server.entity.metadata.other.PaintingVariant;
import net.minestom.server.network.packet.server.play.EntityMetaDataPacket;
import net.minestom.server.registry.RegistryKey;
import net.minestom.server.utils.Direction;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Not a bare Entity: instanceof drives the entity cap, the break handler and persistence. The anchor is a field
 * because an even-sided painting's position cannot be reversed to it. No gravity, or it would fall off the wall.
 */
public class Painting extends Entity {

    private final RegistryKey<PaintingVariant> variant;
    private final Direction facing;
    private final BlockVec anchor;
    private final int width;
    private final int height;

    public Painting(RegistryKey<PaintingVariant> variant, Direction facing, BlockVec anchor) {
        super(EntityType.PAINTING);
        this.variant = variant;
        this.facing = facing;
        this.anchor = anchor;
        PaintingVariant value = Hangings.variant(variant);
        // Unresolvable variant counts as 1x1 so a plot load does not throw.
        this.width = value == null ? 1 : Math.max(1, value.width());
        this.height = value == null ? 1 : Math.max(1, value.height());

        setNoGravity(true);
        setHasPhysics(false);
        PaintingMeta meta = (PaintingMeta) getEntityMeta();
        meta.setDirection(facing);
        meta.set(MetadataDef.Painting.VARIANT, variant);
    }

    /**
     * Minestom omits metadata equal to its default, and the default (kebab) then renders client-side as the first
     * registry entry (wither, 2x2) in open air. Force the variant onto the wire.
     */
    @Override
    public EntityMetaDataPacket getMetadataPacket() {
        Map<Integer, Metadata.Entry<?>> entries =
                new HashMap<>(super.getMetadataPacket().entries());
        entries.put(MetadataDef.Painting.VARIANT.index(), Metadata.PaintingVariant(variant));
        return new EntityMetaDataPacket(getEntityId(), entries);
    }

    public RegistryKey<PaintingVariant> variant() {
        return variant;
    }

    public Direction facing() {
        return facing;
    }

    public BlockVec anchor() {
        return anchor;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public List<BlockVec> cells() {
        return Hangings.cells(anchor, facing, width, height);
    }

    public net.minestom.server.coordinate.Pos placement() {
        return Hangings.position(anchor, facing, width, height);
    }
}
