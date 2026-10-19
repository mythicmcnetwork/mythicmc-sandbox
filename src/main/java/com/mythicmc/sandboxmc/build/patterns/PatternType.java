package com.mythicmc.sandboxmc.build.patterns;

import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.menu.patterns.BlockSelectionMenu;
import com.mythicmc.sandboxmc.build.menu.util.CreativeConsumer;
import com.mythicmc.sandboxmc.build.patterns.impl.PassthroughPattern;
import com.mythicmc.sandboxmc.build.patterns.impl.SingleBlockPattern;
import com.mythicmc.sandboxmc.build.patterns.impl.gradient.GradientPattern;
import com.mythicmc.sandboxmc.build.patterns.impl.gradient.menu.GradientPatternMenu;
import com.mythicmc.sandboxmc.build.patterns.impl.grid.GridPattern;
import com.mythicmc.sandboxmc.build.patterns.impl.grid.menu.GridPatternMenu;
import com.mythicmc.sandboxmc.build.patterns.impl.weighted.WeightedPattern;
import com.mythicmc.sandboxmc.build.patterns.impl.weighted.menu.WeightedPatternMenu;
import com.mythicmc.sandboxmc.build.support.EnumQuery;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.build.support.WeightedTable;
import com.mythicmc.sandboxmc.build.support.io.MinecraftCodec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.Material;
import org.jetbrains.annotations.UnknownNullability;

import java.util.Arrays;
import java.util.List;

public enum PatternType {
    SINGLE_BLOCK_LEGACY(0, SingleBlockPattern.OLD_CODEC, Strings.text("build.patterns.pattern-type.block"), Material.STONE,
            Strings.text("build.patterns.pattern-type.description.single-block")),
    PASSTHROUGH(2, PassthroughPattern.CODEC, Strings.text("build.patterns.pattern-type.passthrough"), Material.GLASS,
            Strings.text("build.patterns.pattern-type.description.passthrough")),
    WEIGHTED_RANDOM(1, WeightedPattern.CODEC, Strings.text("build.patterns.pattern-type.weighted-random"), Material.LIGHT_GRAY_GLAZED_TERRACOTTA,
            Strings.text("build.patterns.pattern-type.description.weighted-random")),
    GRID(3, GridPattern.CODEC, Strings.text("build.patterns.pattern-type.grid"), Material.SPAWNER,
            Strings.text("build.patterns.pattern-type.description.grid")),
    SINGLE_BLOCK(4, SingleBlockPattern.CODEC, Strings.text("build.patterns.pattern-type.block"), Material.STONE,
            Strings.text("build.patterns.pattern-type.description.single-block")),
    GRADIENT(5, GradientPattern.CODEC, Strings.text("build.patterns.pattern-type.gradient"), Material.MAGENTA_GLAZED_TERRACOTTA,
            Strings.text("build.patterns.pattern-type.description.gradient")),
    ;

    private final int dbKey;
    private final MinecraftCodec<? extends CreativePattern> codec;
    private final String name;
    private final Material material;
    private final String description;

    PatternType(int dbKey, MinecraftCodec<? extends CreativePattern> codec, String name, Material material, String description) {
        this.dbKey = dbKey;
        this.codec = codec;
        this.name = name;
        this.material = material;
        this.description = description;
    }

    public int getDbKey() {
        return dbKey;
    }

    public MinecraftCodec<? extends CreativePattern> getCodec() {
        return codec;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getPropertyName() {
        return this == SINGLE_BLOCK_LEGACY || this == SINGLE_BLOCK
                ? Strings.text("build.patterns.pattern-type.block")
                : Strings.text("build.patterns.pattern-type.pattern");
    }

    public ItemBuilder2 icon() {
        return MenuStack.of(material);
    }

    public boolean hasEditMenu() {
        return switch (this) {
            case SINGLE_BLOCK_LEGACY, SINGLE_BLOCK, WEIGHTED_RANDOM, GRID, GRADIENT -> true;
            default -> false;
        };
    }

    @UnknownNullability
    public ChestMenu createEditMenu(ChestMenu parent, CreativePattern existing, CreativeConsumer<CreativePattern> onUpdate) {
        return switch (this) {
            case SINGLE_BLOCK_LEGACY, SINGLE_BLOCK -> {
                CreativeConsumer<Block> consumer = (player, block) -> onUpdate.accept(player, new SingleBlockPattern(block));
                yield new BlockSelectionMenu(parent, consumer);
            }
            case WEIGHTED_RANDOM -> new WeightedPatternMenu(parent, (WeightedPattern) existing, onUpdate);
            case GRID -> new GridPatternMenu(parent, (GridPattern) existing, onUpdate);
            case GRADIENT -> new GradientPatternMenu(parent, (GradientPattern) existing, onUpdate);
            default -> null;
        };
    }

    public CreativePattern createDefaultPattern() {
        return switch (this) {
            case SINGLE_BLOCK_LEGACY, SINGLE_BLOCK -> new SingleBlockPattern(Block.STONE);
            case PASSTHROUGH -> new PassthroughPattern();
            case WEIGHTED_RANDOM -> {
                WeightedTable<CreativePattern> table = new WeightedTable<>();
                table.put(new SingleBlockPattern(Block.STONE), 10);
                table.put(new SingleBlockPattern(Block.AIR), 10);
                yield new WeightedPattern(table);
            }
            case GRID -> new GridPattern();
            case GRADIENT -> new GradientPattern();
        };
    }

    public static final EnumQuery<Integer, PatternType> BY_DB_KEY = new EnumQuery<>(values(), t -> t.dbKey);
    public static final List<PatternType> TYPES_EXCEPT_SINGLE = Arrays.stream(values()).filter(p -> p != SINGLE_BLOCK_LEGACY && p != SINGLE_BLOCK)
            .filter(p -> p != GRADIENT || com.mythicmc.sandboxmc.util.Preview.enabled()).toList();
}
