package com.mythicmc.sandboxmc.build.blocks.handlers;

import com.mythicmc.sandboxmc.build.blocks.properties.IntProp;
import net.minestom.server.instance.block.Block;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public class SkullBlock {
    public static final IntProp GROUND_ROTATION = new IntProp("rotation", 16);

    public static final Map<Block, Block> BLOCK_TO_WALL;

    static {
        Map<Block, Block> map = new LinkedHashMap<>();
        map.put(Block.SKELETON_SKULL, Block.SKELETON_WALL_SKULL);
        map.put(Block.ZOMBIE_HEAD, Block.ZOMBIE_WALL_HEAD);
        map.put(Block.CREEPER_HEAD, Block.CREEPER_WALL_HEAD);
        map.put(Block.PIGLIN_HEAD, Block.PIGLIN_WALL_HEAD);
        map.put(Block.WITHER_SKELETON_SKULL, Block.WITHER_SKELETON_WALL_SKULL);
        map.put(Block.DRAGON_HEAD, Block.DRAGON_WALL_HEAD);
        map.put(Block.PLAYER_HEAD, Block.PLAYER_WALL_HEAD);
        BLOCK_TO_WALL = map;
    }

    public static final Set<Block> BLOCKS = BLOCK_TO_WALL.keySet();
}
