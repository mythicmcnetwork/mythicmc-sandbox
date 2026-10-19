package com.mythicmc.sandboxmc.build.commands.patterns;

import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.impl.SingleBlockPattern;
import com.mythicmc.sandboxmc.build.patterns.impl.weighted.WeightedPattern;
import com.mythicmc.sandboxmc.build.patterns.impl.weighted.WeightedPatternParser;
import com.mythicmc.sandboxmc.build.selection.CuboidSelection;
import com.mythicmc.sandboxmc.build.selection.OneCuboidSelection;
import com.mythicmc.sandboxmc.build.selection.TwoCuboidSelection;
import com.mythicmc.sandboxmc.build.support.WeightedTable;
import net.kyori.adventure.key.Key;
import net.minestom.server.command.ArgumentParserType;
import net.minestom.server.command.CommandSender;
import net.minestom.server.command.builder.arguments.Argument;
import net.minestom.server.command.builder.arguments.minecraft.ArgumentBlockState;
import net.minestom.server.command.builder.exception.ArgumentSyntaxException;
import net.minestom.server.command.builder.suggestion.Suggestion;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.ItemStack;
import net.minestom.server.network.NetworkBuffer;
import net.minestom.server.registry.Registry;
import net.minestom.server.registry.RegistryTag;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * A block pattern in WorldEdit's syntax: {@code stone}, {@code stone,dirt}, {@code 50%stone,25%dirt},
 * {@code oak_stairs[facing=east]}, {@code *oak_log} (random state), {@code ##wool} (random block from a
 * tag), and {@code hand}, {@code offhand}, {@code pos1}. The client sees a greedy string so commas and
 * percent signs are not flagged red; completion comes from {@link #suggest}.
 */
public class ArgumentPattern extends Argument<CreativePattern> {
    private static final List<String> REFERENCES = List.of("hand", "offhand", "pos1");

    private ArgumentPattern(@NotNull String id) {
        super(id);
        setSuggestionCallback((sender, context, suggestion) -> suggest(suggestion));
    }

    @Override
    public @NotNull CreativePattern parse(@NotNull CommandSender sender, @NotNull String input) throws ArgumentSyntaxException {
        return parsePattern(sender, input);
    }

    @Override
    public ArgumentParserType parser() {
        return ArgumentParserType.STRING;
    }

    @Override
    public byte @Nullable [] nodeProperties() {
        return NetworkBuffer.makeArray(packetWriter -> {
            packetWriter.write(NetworkBuffer.VAR_INT, 2); // Greedy phrase
        });
    }

    @Override
    public String toString() {
        return String.format("Pattern<%s>", getId());
    }

    public static ArgumentPattern create(String id) {
        return new ArgumentPattern(id);
    }

    public static final WeightedPatternParser WEIGHTED_PARSER = new WeightedPatternParser();

    public static CreativePattern parsePattern(String input) throws PatternParseException {
        return parsePattern(null, input);
    }

    public static CreativePattern parsePattern(@Nullable CommandSender sender, String input) throws PatternParseException {
        List<String> parts = splitTopLevel(input);
        if (parts.size() > 1 || WeightedPatternParser.hasWeight(input)) {
            return WEIGHTED_PARSER.parse(sender, parts);
        }
        return parseSingle(sender, input);
    }

    /** One comma-free entry, without its weight. */
    public static CreativePattern parseSingle(@Nullable CommandSender sender, String input) throws PatternParseException {
        String lower = input.toLowerCase(Locale.ROOT);
        if (REFERENCES.contains(lower)) {
            return new SingleBlockPattern(referencedBlock(sender, lower));
        }
        if (lower.startsWith("##")) {
            return tagPattern(lower.substring(2));
        }
        if (lower.startsWith("*")) {
            return randomStatePattern(lower.substring(1));
        }

        Block block = parseBlock(lower);
        if (block == null) {
            throw new PatternParseException(input, Strings.text("build.commands.patterns.argument-pattern.unknown-block"));
        }
        return new SingleBlockPattern(block);
    }

    @Nullable
    public static Block parseBlock(String input) throws PatternParseException {
        if (input.contains(":")) {
            input = input.replace("minecraft:", "");
        }
        try {
            return ArgumentBlockState.staticParse(input);
        } catch (Throwable t) {
            throw new PatternParseException(input, t.getMessage());
        }
    }

    /** Splits on commas outside block-state brackets, so {@code stairs[facing=east,half=top],stone} is two entries. */
    public static List<String> splitTopLevel(String input) throws PatternParseException {
        List<String> parts = new ArrayList<>();
        int depth = 0;
        int start = 0;
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c == '[') depth++;
            else if (c == ']') depth--;
            else if (c == ',' && depth == 0) {
                parts.add(input.substring(start, i));
                start = i + 1;
            }
        }
        parts.add(input.substring(start));
        for (String part : parts) {
            if (part.isEmpty()) {
                throw new PatternParseException(input, Strings.text("build.commands.patterns.argument-pattern.empty-entry"));
            }
        }
        return parts;
    }

    private static Block referencedBlock(@Nullable CommandSender sender, String reference) throws PatternParseException {
        if (!(sender instanceof Player player)) {
            throw new PatternParseException(reference, Strings.text("build.commands.patterns.argument-pattern.players-only"));
        }
        if (reference.equals("pos1")) {
            CuboidSelection selection = BuildPlayer.of(player).getSelection();
            Vec pos = switch (selection) {
                case OneCuboidSelection one -> one.getPos1();
                case TwoCuboidSelection two -> two.getPos1();
                default -> throw new PatternParseException(reference, Strings.text("build.commands.patterns.argument-pattern.no-pos1"));
            };
            // pos1 may sit in a chunk unloaded since it was set; a plain getBlock throws there.
            return com.mythicmc.sandboxmc.build.support.ChunkReads.block(player.getInstance(), pos);
        }
        ItemStack item = reference.equals("hand") ? player.getItemInMainHand() : player.getItemInOffHand();
        Block block = item.material().block();
        if (block == null) {
            throw new PatternParseException(reference, Strings.text("build.commands.patterns.argument-pattern.not-a-block", "item", item.material().key().value()));
        }
        return block;
    }

    private static CreativePattern tagPattern(String name) throws PatternParseException {
        Registry<Block> registry = Block.staticRegistry();
        RegistryTag<Block> tag = registry.getTag(Key.key(name.contains(":") ? name : "minecraft:" + name));
        if (tag == null || tag.size() == 0) {
            throw new PatternParseException("##" + name, Strings.text("build.commands.patterns.argument-pattern.unknown-tag"));
        }
        WeightedTable<CreativePattern> table = new WeightedTable<>();
        for (Block block : Block.values()) {
            if (tag.contains(registry.getKey(block))) {
                table.put(new SingleBlockPattern(block), 1);
            }
        }
        return new WeightedPattern(table);
    }

    /** Every state of the block, keeping only the ones that match any properties the player did give. */
    private static CreativePattern randomStatePattern(String input) throws PatternParseException {
        Block given = parseBlock(input);
        if (given == null) {
            throw new PatternParseException(input, Strings.text("build.commands.patterns.argument-pattern.unknown-block"));
        }
        Map<String, String> fixed = new HashMap<>();
        int open = input.indexOf('[');
        if (open >= 0) {
            for (String property : input.substring(open + 1, input.lastIndexOf(']')).split(",")) {
                String[] pair = property.split("=", 2);
                if (pair.length == 2) fixed.put(pair[0].trim(), given.getProperty(pair[0].trim()));
            }
        }
        WeightedTable<CreativePattern> table = new WeightedTable<>();
        for (Block state : given.possibleStates()) {
            if (state.properties().entrySet().containsAll(fixed.entrySet())) {
                table.put(new SingleBlockPattern(state), 1);
            }
        }
        return new WeightedPattern(table);
    }

    /** Completes the entry after the last top-level comma, keeping any weight or prefix the player typed. */
    private static void suggest(Suggestion suggestion) {
        String input = suggestion.getInput();
        String word = input.substring(input.lastIndexOf(' ') + 1);
        int depth = 0;
        int entryStart = 0;
        for (int i = 0; i < word.length(); i++) {
            char c = word.charAt(i);
            if (c == '[') depth++;
            else if (c == ']') depth--;
            else if (c == ',' && depth == 0) entryStart = i + 1;
        }
        String entry = word.substring(entryStart);
        if (depth != 0 || entry.contains("[")) {
            return;
        }

        int nameStart = entry.indexOf('%') + 1;
        String rest = entry.substring(nameStart);
        boolean tag = rest.startsWith("##");
        if (tag) nameStart += 2;
        else if (rest.startsWith("*")) nameStart += 1;
        String prefix = entry.substring(0, nameStart);
        String typed = entry.substring(nameStart).toLowerCase(Locale.ROOT).replace("minecraft:", "");

        suggestion.setStart(suggestion.getStart() + (word.length() - entry.length()));
        suggestion.setLength(entry.length());

        List<String> names = new ArrayList<>();
        if (tag) {
            for (RegistryTag<Block> blockTag : Block.staticRegistry().tags()) {
                names.add(blockTag.key().hashedKey().replace("#minecraft:", ""));
            }
        } else {
            if (prefix.isEmpty() || prefix.endsWith("%")) names.addAll(REFERENCES);
            for (Block block : Block.values()) {
                names.add(block.key().value());
            }
        }
        names.stream()
                .filter(name -> name.startsWith(typed))
                .sorted()
                .forEach(name -> suggestion.addEntry(new SuggestionEntry(prefix + name)));
    }
}
