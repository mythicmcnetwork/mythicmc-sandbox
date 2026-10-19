package com.mythicmc.sandboxmc.build.masks;

import com.mythicmc.sandboxmc.build.masks.impl.OverlayTypeMask;
import com.mythicmc.sandboxmc.build.masks.impl.SolidMask;
import com.mythicmc.sandboxmc.build.masks.impl.blocktype.BlockTypeMask;
import com.mythicmc.sandboxmc.build.masks.impl.exactblock.ExactBlockMask;
import com.mythicmc.sandboxmc.build.masks.impl.inselection.InsideSelectionMask;
import com.mythicmc.sandboxmc.build.masks.impl.proximity.ProximityMask;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class MaskTypes {
    private static final Map<String, MaskType<?>> BY_DB_KEY = new HashMap<>();
    private static final List<MaskType<?>> LIST = new ArrayList<>();

    public static final BlockTypeMask BLOCK_TYPE = reg(new BlockTypeMask("block_type"));
    public static final ExactBlockMask EXACT_BLOCK = reg(new ExactBlockMask("exact_block"));
    public static final OverlayTypeMask OVERLAY = reg(new OverlayTypeMask("overlay"));
    public static final SolidMask SOLID = reg(new SolidMask("solid"));
    public static final InsideSelectionMask INSIDE_SELECTION = reg(new InsideSelectionMask("inside_selection"));
    public static final ProximityMask PROXIMITY = reg(new ProximityMask("proximity"));

    private MaskTypes() {
    }

    private static <T extends MaskType<?>> T reg(T mask) {
        BY_DB_KEY.put(mask.getDbKey(), mask);
        LIST.add(mask);
        return mask;
    }

    @Nullable
    public static MaskType<?> get(String dbKey) {
        return BY_DB_KEY.get(dbKey);
    }

    public static List<MaskType<?>> getList() {
        return LIST;
    }
}
