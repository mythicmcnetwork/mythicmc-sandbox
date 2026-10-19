package com.mythicmc.sandboxmc.block;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.nbt.BinaryTag;
import net.minestom.server.MinecraftServer;
import net.minestom.server.codec.Transcoder;
import net.minestom.server.component.DataComponents;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.block.BlockHandler;
import net.minestom.server.instance.block.BlockManager;
import net.minestom.server.instance.block.rule.BlockPlacementRule;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.component.BannerPatterns;
import net.minestom.server.registry.RegistryTranscoder;
import net.minestom.server.tag.Tag;

import java.util.Collection;
import java.util.List;

/**
 * Keeps a patterned banner's layers on placement and across reloads; the library rule drops the item's banner_patterns.
 */
public final class BannerPatternPlacement {

    private static final Key BANNER_ENTITY = Key.key("minecraft:banner");
    private static final Tag<BinaryTag> PATTERNS = Tag.NBT("patterns");

    private BannerPatternPlacement() {
    }

    public static void register() {
        BlockManager blocks = MinecraftServer.getBlockManager();

        // Anvil keys every banner colour and the wall variants by the shared "minecraft:banner" id.
        blocks.registerHandler(BANNER_ENTITY, BannerDisplay::new);

        for (Block block : Block.values()) {
            if (!block.registry().isBlockEntity() || !BANNER_ENTITY.equals(block.registry().blockEntity())) {
                continue;
            }
            BlockPlacementRule original = blocks.getBlockPlacementRule(block);
            if (original != null) {
                blocks.registerBlockPlacementRule(new PatternedBannerRule(original));
            }
        }
    }

    private static Block withPatterns(Block placed, ItemStack used) {
        Block banner = placed.withHandler(new BannerDisplay());
        if (used == null) {
            return banner;
        }
        BannerPatterns patterns = used.get(DataComponents.BANNER_PATTERNS);
        if (patterns == null || patterns.layers().isEmpty()) {
            return banner;
        }
        // The component and the "patterns" block-entity tag share one NBT shape; encoding needs the registry-aware
        // transcoder.
        BinaryTag nbt = BannerPatterns.CODEC
                .encode(new RegistryTranscoder<>(Transcoder.NBT, MinecraftServer.process()), patterns)
                .orElse(null);
        return nbt == null ? banner : banner.withTag(PATTERNS, nbt);
    }

    private static final class PatternedBannerRule extends BlockPlacementRule {
        private final BlockPlacementRule delegate;

        private PatternedBannerRule(BlockPlacementRule delegate) {
            super(delegate.getBlock());
            this.delegate = delegate;
        }

        @Override
        public Block blockPlace(PlacementState state) {
            Block placed = delegate.blockPlace(state);
            return placed == null ? null : withPatterns(placed, state.usedItemStack());
        }

        @Override
        public Block blockUpdate(UpdateState state) {
            return delegate.blockUpdate(state);
        }

        @Override
        public boolean isSelfReplaceable(Replacement replacement) {
            return delegate.isSelfReplaceable(replacement);
        }

        @Override
        public int maxUpdateDistance() {
            return delegate.maxUpdateDistance();
        }
    }

    private record BannerDisplay() implements BlockHandler {
        @Override
        public Key getKey() {
            return BANNER_ENTITY;
        }

        @Override
        public Collection<Tag<?>> getBlockEntityTags() {
            return List.<Tag<?>>of(PATTERNS);
        }
    }
}
