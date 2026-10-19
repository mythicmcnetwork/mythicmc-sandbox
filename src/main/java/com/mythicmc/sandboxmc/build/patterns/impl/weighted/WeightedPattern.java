package com.mythicmc.sandboxmc.build.patterns.impl.weighted;

import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.PatternContext;
import com.mythicmc.sandboxmc.build.patterns.PatternType;
import com.mythicmc.sandboxmc.build.patterns.RecursivePattern;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.support.WeightedEntry;
import com.mythicmc.sandboxmc.build.support.WeightedTable;
import com.mythicmc.sandboxmc.build.support.io.MinecraftCodec;
import com.mythicmc.sandboxmc.build.support.io.MinecraftInputStream;
import com.mythicmc.sandboxmc.build.support.io.MinecraftOutputStream;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.format.TextColor;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.Instance;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class WeightedPattern extends CreativePattern implements RecursivePattern {
    private final WeightedTable<CreativePattern> table;
    private @Nullable CreativePattern parent;

    public static final int MAX_ENTRIES = 27;

    public static final TextColor PERCENT_COLOR = TextColor.color(104, 119, 105);
    public static final String PERCENT_HEX = PERCENT_COLOR.asHexString();

    public WeightedPattern(WeightedTable<CreativePattern> table) {
        super(PatternType.WEIGHTED_RANDOM);
        this.table = table;
        table.getTypes().forEach(child -> {
            if (child instanceof RecursivePattern recursive) {
                recursive.setParent(this);
            }
        });
    }

    public void put(WeightedEntry<CreativePattern> entry) {
        put(entry.type(), entry.weight());
    }

    public void put(CreativePattern pattern, int weight) {
        table.put(pattern, weight);
        if (pattern instanceof RecursivePattern recursive) {
            recursive.setParent(this);
        }
    }

    public void remove(CreativePattern pattern) {
        table.remove(pattern);
        if (pattern instanceof RecursivePattern rec) {
            rec.setParent(null);
        }
    }

    public long getTotalWeight() {
        return table.getTotalWeight();
    }

    public List<WeightedEntry<CreativePattern>> getChildrenAndWeights() {
        return table.getTypeAndWeights();
    }

    @Override
    public void setParent(@Nullable CreativePattern parent) {
        this.parent = parent;
    }

    @Override
    public @Nullable CreativePattern parent() {
        return parent;
    }

    @Override
    public Set<CreativePattern> children() {
        return table.getTypes();
    }

    public int size() {
        return children().size();
    }

    @Override
    public String labelMM() {
        long totalWeight = table.getTotalWeight();
        List<WeightedEntry<CreativePattern>> entries = table.getTypeAndWeights();
        int limit = 3;
        List<String> labels = new ArrayList<>(limit);
        for (int i = 0; i < Math.min(entries.size(), limit); ++i) {
            WeightedEntry<CreativePattern> entry = entries.get(i);
            String entryLabel = entry.type().labelMM();
            if (entry.type() instanceof WeightedPattern) {
                entryLabel = Strings.text("build.patterns.impl.weighted.weighted-pattern.weighted-label");
            }

            long percent = Math.round((double) entry.weight() / totalWeight * 100);
            String label = percent + "%" + entryLabel;
            labels.add(label);
        }
        String joined = String.join("<" + PERCENT_HEX + ">,", labels);
        String append = entries.size() > limit ? "<" + PERCENT_HEX + ">..." : "";
        return "<" + PERCENT_HEX + ">" + joined + append;
    }

    @Override
    public Lore lore() {
        long totalWeight = table.getTotalWeight();
        Lore lore = new Lore();
        int limit = 4;
        List<WeightedEntry<CreativePattern>> entries = table.getTypeAndWeights();
        entries.stream().limit(limit).forEach(entry -> {
            long percent = Math.round((double) entry.weight() / totalWeight * 100);
            lore.add(MiniText.mm("<" + PERCENT_HEX + ">" + percent + "% " + entry.type().labelMM()));
        });
        if (entries.size() > limit) {
            int over = entries.size();
            lore.add(MiniText.mm(Strings.text("build.patterns.impl.weighted.weighted-pattern.more-count", "hex", PERCENT_HEX, "count", over)));
        }
        return lore;
    }

    @Override
    public ItemBuilder2 icon() {
        List<WeightedEntry<CreativePattern>> entries = table.getTypeAndWeights();
        if (!entries.isEmpty()) {
            return entries.getFirst().type().icon();
        }
        return getType().icon();
    }

    @Override
    public CreativePattern compute(Instance instance, Point blockPos) {
        return table.roll().compute(instance, blockPos);
    }

    @Override
    public CreativePattern compute(Instance instance, Point blockPos, PatternContext context) {
        return table.roll().compute(instance, blockPos, context);
    }

    @Override
    public CreativePattern copy() {
        WeightedTable<CreativePattern> tableCopy = new WeightedTable<>();
        for (WeightedEntry<CreativePattern> entry : table.getTypeAndWeights()) {
            tableCopy.put(entry.type().copy(), entry.weight());
        }
        WeightedPattern pattern = new WeightedPattern(tableCopy);
        pattern.parent = parent;
        return pattern;
    }

    @Override
    public boolean canBePickedUp() {
        return !table.getTypeAndWeights().isEmpty();
    }

    public static final Codec CODEC = new Codec();
    public static class Codec implements MinecraftCodec<WeightedPattern> {
        @Override
        public void encode(WeightedPattern obj, MinecraftOutputStream out) throws IOException {
            Set<CreativePattern> patterns = obj.table.getTypes();
            out.writeVarInt(patterns.size());
            for (CreativePattern pattern : patterns) {
                out.write(pattern, CreativePattern.CODEC);
                out.writeVarInt(obj.table.getWeight(pattern));
            }
        }

        @Override
        public WeightedPattern decode(MinecraftInputStream in) throws IOException {
            WeightedTable<CreativePattern> table = new WeightedTable<>();
            int size = in.readVarInt();
            for (int i = 0; i < size; ++i) {
                table.put(in.read(CreativePattern.CODEC), in.readVarInt());
            }
            return new WeightedPattern(table);
        }
    }
}
