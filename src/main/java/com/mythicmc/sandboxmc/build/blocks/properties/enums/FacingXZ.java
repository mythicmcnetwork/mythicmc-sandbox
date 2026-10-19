package com.mythicmc.sandboxmc.build.blocks.properties.enums;

import com.mythicmc.sandboxmc.build.blocks.transforms.FlipTransform;
import com.mythicmc.sandboxmc.build.blocks.transforms.RotationTransform;
import com.mythicmc.sandboxmc.build.support.Axis;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.block.BlockFace;
import net.minestom.server.utils.Direction;
import net.minestom.server.utils.MathUtils;
import net.minestom.server.utils.position.PositionUtils;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

public enum FacingXZ {
    NORTH,
    EAST,
    SOUTH,
    WEST,
    ;

    private static final Map<FacingXZ, Direction> DIRECTION = new LinkedHashMap<>();
    private static final Map<Direction, FacingXZ> DIRECTION_INVERSE = new HashMap<>();
    static {
        register(FacingXZ.NORTH, Direction.NORTH);
        register(FacingXZ.EAST, Direction.EAST);
        register(FacingXZ.SOUTH, Direction.SOUTH);
        register(FacingXZ.WEST, Direction.WEST);
    }

    private static void register(FacingXZ facing, Direction direction) {
        DIRECTION.put(facing, direction);
        DIRECTION_INVERSE.put(direction, facing);
    }

    public Direction toDirection() {
        return DIRECTION.get(this);
    }

    public Axis axis() {
        if (this == EAST || this == WEST) {
            return Axis.X;
        } else {
            return Axis.Z;
        }
    }

    public BlockFace toBlockFace() {
        return switch (this) {
            case NORTH -> BlockFace.NORTH;
            case EAST -> BlockFace.EAST;
            case SOUTH -> BlockFace.SOUTH;
            case WEST -> BlockFace.WEST;
        };
    }

    public FacingXZ opposite() {
        return switch (this) {
            case NORTH -> SOUTH;
            case SOUTH -> NORTH;
            case EAST -> WEST;
            case WEST -> EAST;
        };
    }

    public FacingXZ rotateClockwise() {
        return switch (this) {
            case NORTH -> EAST;
            case EAST -> SOUTH;
            case SOUTH -> WEST;
            case WEST -> NORTH;
        };
    }

    public FacingXZ rotateCounterClockwise() {
        return switch (this) {
            case NORTH -> WEST;
            case WEST -> SOUTH;
            case SOUTH -> EAST;
            case EAST -> NORTH;
        };
    }

    public double radTo(FacingXZ face) {
        int diff = (face.ordinal() + 4 - ordinal()) % 4;
        return (Math.PI / 2) * diff;
    }

    public FacingXZ rotate(RotationTransform rotation) {
        return switch (rotation) {
            case NONE -> this;
            case CLOCKWISE_90 -> rotateClockwise();
            case CLOCKWISE_180 -> opposite();
            case CLOCKWISE_270 -> rotateCounterClockwise();
        };
    }

    public FacingXZ flip(FlipTransform flip) {
        Axis axis = axis();
        boolean shouldFlip = axis == Axis.Z && flip == FlipTransform.LEFT_RIGHT
                             || axis == Axis.X && flip == FlipTransform.FRONT_BACK;
        return shouldFlip ? opposite() : this;
    }

    public static FacingXZ fromDirection(Direction direction) {
        return DIRECTION_INVERSE.get(direction);
    }

    public static FacingXZ fromBlockFace(BlockFace face) {
        return fromDirection(face.toDirection());
    }

    public static FacingXZ fromLook(Pos pos) {
        return fromYaw(pos.yaw());
    }

    public static FacingXZ fromPlayer(Player player) {
        return fromLook(player.getPosition());
    }

    public static FacingXZ fromCursorPos(Vec entry) {
        Vec dir = entry.sub(0.5).normalize();
        float yaw = PositionUtils.getLookYaw(dir.x(), dir.z());
        return fromYaw(yaw);
    }

    public static FacingXZ fromYaw(float yaw) {
        Direction dir = MathUtils.getHorizontalDirection(yaw);
        return fromDirection(dir);
    }
}
