package com.mythicmc.sandboxmc.build.patterns.impl.weighted;

import com.mythicmc.sandboxmc.build.commands.patterns.ArgumentPattern;
import com.mythicmc.sandboxmc.build.commands.patterns.PatternParseException;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.support.WeightedTable;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.command.CommandSender;
import org.jetbrains.annotations.Nullable;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * WorldEdit's random pattern: entries split on commas, each optionally {@code <weight>%}. Weights are
 * relative, an entry without one weighs 1, and decimals are scaled up to whole numbers for the table.
 */
public class WeightedPatternParser {
    private static final Pattern WEIGHT = Pattern.compile("^([^%\\[]*)%(.*)$");
    private static final int MAX_DECIMALS = 3;

    public static boolean hasWeight(String entry) {
        return WEIGHT.matcher(entry).matches();
    }

    public WeightedPattern parse(String input) throws PatternParseException {
        return parse(null, ArgumentPattern.splitTopLevel(input));
    }

    public WeightedPattern parse(@Nullable CommandSender sender, List<String> entries) throws PatternParseException {
        List<CreativePattern> patterns = new ArrayList<>(entries.size());
        List<BigDecimal> weights = new ArrayList<>(entries.size());
        int scale = 0;
        for (String entry : entries) {
            Matcher matcher = WEIGHT.matcher(entry);
            BigDecimal weight = BigDecimal.ONE;
            String body = entry;
            if (matcher.matches()) {
                try {
                    weight = new BigDecimal(matcher.group(1)).stripTrailingZeros();
                } catch (NumberFormatException e) {
                    throw new PatternParseException(entry, Strings.text("build.patterns.impl.weighted.weighted-pattern-parser.error.bad-weight"));
                }
                if (weight.signum() < 0 || weight.scale() > MAX_DECIMALS) {
                    throw new PatternParseException(entry, Strings.text("build.patterns.impl.weighted.weighted-pattern-parser.error.bad-weight"));
                }
                body = matcher.group(2);
            }
            patterns.add(ArgumentPattern.parseSingle(sender, body));
            weights.add(weight);
            scale = Math.max(scale, weight.scale());
        }

        WeightedTable<CreativePattern> table = new WeightedTable<>();
        for (int i = 0; i < patterns.size(); i++) {
            int weight;
            try {
                weight = weights.get(i).movePointRight(scale).intValueExact();
            } catch (ArithmeticException e) {
                throw new PatternParseException(entries.get(i), Strings.text("build.patterns.impl.weighted.weighted-pattern-parser.error.bad-weight"));
            }
            table.put(patterns.get(i), weight);
        }
        if (table.getTotalWeight() <= 0) {
            throw new PatternParseException(String.join(",", entries), Strings.text("build.patterns.impl.weighted.weighted-pattern-parser.error.no-weight"));
        }
        return new WeightedPattern(table);
    }
}
