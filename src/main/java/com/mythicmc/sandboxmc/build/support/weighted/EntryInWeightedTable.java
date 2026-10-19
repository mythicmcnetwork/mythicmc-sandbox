package com.mythicmc.sandboxmc.build.support.weighted;

import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import com.mythicmc.sandboxmc.build.support.WeightedEntry;
import com.mythicmc.sandboxmc.build.support.WeightedTable;
import com.mythicmc.sandboxmc.text.Strings;

public record EntryInWeightedTable<T>(
        WeightedTable<T> table,
        WeightedEntry<T> entry
) {
    public Lore weightLore() {
        int weight = entry.weight();
        long total = table.getTotalWeight();
        return weightLore(weight, total);
    }

    public static Lore weightLore(int weight, long total) {
        Lore lore = new Lore();
        lore.add(Strings.text("build.support.weighted.entry-in-weighted-table.weight",
                "weight", NumberFmt.NO_DECIMAL.format(weight), "total", NumberFmt.NO_DECIMAL.format(total)));

        if (total > 0) {
            double percent = ((double) weight / total) * 100;
            lore.add(Strings.text("build.support.weighted.entry-in-weighted-table.percent", "percent", NumberFmt.TWO_DECIMAL.format(percent)));
        }

        return lore;
    }
}
