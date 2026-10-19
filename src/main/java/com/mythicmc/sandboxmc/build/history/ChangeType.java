package com.mythicmc.sandboxmc.build.history;

import com.mythicmc.sandboxmc.build.support.io.MinecraftCodec;
import com.mythicmc.sandboxmc.build.history.builtin.*;
import com.mythicmc.sandboxmc.build.support.EnumQuery;
import org.jetbrains.annotations.Nullable;

public enum ChangeType {
    UNKNOWN(0, UnknownChange.CODEC),
    SET_CUBOID(1, SetCuboidChange.CODEC),
    APPLY_VOLUME(2, ApplyVolumeChange.CODEC),
    TELEPORT(3, UnknownChange.CODEC),
    ADD_WAYPOINT(4, UnknownChange.CODEC),
    REMOVE_WAYPOINT(5, UnknownChange.CODEC),
    FULL_INVENTORY(6, FullInventoryChange.CODEC),
    ADJUST_SELECTION(7, SelectionChange.CODEC),
    BLOCK_CHANGE(8, BlockChange.CODEC),
    NO_CHANGE(9, NoChange.CODEC),
    ARMOR_INVENTORY(10, ArmorInventoryChange.CODEC),
    WEATHER(11, UnknownChange.CODEC),
    TIME(12, UnknownChange.CODEC),
    MULTI(13, MultiChange.CODEC),
    ;

    private final int dbKey;
    private final MinecraftCodec<? extends Change> codec;

    ChangeType(int dbKey, MinecraftCodec<? extends Change> codec) {
        this.dbKey = dbKey;
        this.codec = codec;
    }

    public int getDbKey() {
        return dbKey;
    }

    public MinecraftCodec<? extends Change> getCodec() {
        return codec;
    }

    @Nullable
    public static ChangeType byDbKey(int ordinal) {
        return BY_DB_KEY.get(ordinal);
    }

    public static final ChangeType[] VALUES = values();
    private static final EnumQuery<Integer, ChangeType> BY_DB_KEY = new EnumQuery<>(VALUES, t -> t.dbKey);

}
