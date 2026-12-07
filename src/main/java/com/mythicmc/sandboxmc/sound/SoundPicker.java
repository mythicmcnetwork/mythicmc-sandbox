package com.mythicmc.sandboxmc.sound;

import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.Cta;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.pagination.MenuPagination;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.key.Key;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

import java.util.Arrays;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Searchable, paginated browser over the whole SoundEvent registry. A pick writes the key onto the editing
 * {@link TuneStep}, plays it and returns. Opens filtered to {@code note_block} since most tunes use instruments.
 */
public final class SoundPicker extends ChestMenu {

    private static final String KEYS = "sound.sound-picker";

    private final String query;
    private final TuneStep step;
    private final Consumer<Player> back;
    private final MenuPagination pagination = new MenuPagination(this, ChestLayouts.INSIDE);

    public static void open(Player player, TuneStep step, Consumer<Player> back) {
        new SoundPicker("note_block", step, back).display(player);
    }

    private SoundPicker(String query, TuneStep step, Consumer<Player> back) {
        super(Strings.text(KEYS + ".choose-title"));
        this.query = query;
        this.step = step;
        this.back = back;
        setTitleFunction(player -> pagination.titleWithPages(MiniText.mm(query.isBlank()
                ? text(player, "choose-title") : text(player, "search-title", "query", query))));
    }

    private static String text(Player player, String key, Object... args) {
        return Strings.text(player, KEYS + "." + key, args);
    }

    @Override
    protected void registerButtons() {
        String q = query.trim().toLowerCase(Locale.ROOT);
        pagination.distribute(SoundEvent.values().stream().map(event -> event.key().asString())
                .filter(key -> key.toLowerCase(Locale.ROOT).contains(q) || prettyName(key).toLowerCase(Locale.ROOT).contains(q))
                .toList(), (slot, key) -> SoundUi.button(p -> SoundUi.option(p, SoundIcons.iconFor(key), "<white>" + prettyName(key),
                new Lore().add("<gray>" + key).addEmpty(), key.equals(step.sound), text(p, "selected"), text(p, "select")),
                p -> pick(p, key)), this::reg);

        boolean filtering = !query.isBlank();
        reg(size.minus(3), SoundUi.button(p -> SoundUi.item(Material.OAK_SIGN, "<title>", text(p, "search"), filtering
                ? new Lore().add(text(p, "filtering", "query", query)).addEmpty().add(Cta.click(p, text(p, "change-search")))
                : new Lore().add(text(p, "find-by-name")).addEmpty().add(Cta.click(p, text(p, "search-cta")))),
                p -> SignUX.display(p, SignUX.inputLines(text(p, "search-prompt")), inputs -> reopen(p, inputs[0].trim()))));
        if (filtering) {
            reg(size.minus(7), SoundUi.button(p -> SoundUi.item(Material.BOOKSHELF, "<title>", text(p, "show-all.title"),
                    new Lore().wrap(text(p, "show-all.description")).addEmpty().add(Cta.click(p, text(p, "show-all.cta")))),
                    p -> reopen(p, "")));
        }
        reg(size.minus(1), SoundUi.button(p -> SoundUi.item(Material.NAME_TAG, "<#F0B23D>", text(p, "custom.title"),
                new Lore().wrap(text(p, "custom.description")).addEmpty().add(Cta.click(p, text(p, "custom.cta")))),
                this::enterCustomKey));
        reg(size.bottomCenter() - 1, SoundUi.back("note", back));
        reg(size.bottomCenter(), SoundUi.close());
    }

    private void reopen(Player player, String newQuery) {
        new SoundPicker(newQuery, step, back).display(player);
    }

    private void pick(Player player, String key) {
        step.sound = key;
        player.playSound(step.toSound());
        back.accept(player);
    }

    private void enterCustomKey(Player player) {
        SignUX.display(player, SignUX.inputLines(text(player, "custom.prompt"), text(player, "custom.example")), inputs -> {
            String raw = inputs[0].trim();
            if (raw.isEmpty()) {
                reopen(player, query);
                return;
            }
            // A bare path means minecraft:, as the client resolves it.
            String key = raw.contains(":") ? raw : "minecraft:" + raw;
            try {
                Key.key(key);
            } catch (RuntimeException e) {
                SoundUi.fail(player);
                SoundUi.pitError(player, text(player, "custom.invalid", "key", key));
                reopen(player, query);
                return;
            }
            pick(player, key);
        });
    }

    /** {@code minecraft:block.note_block.harp} as {@code Block Note Block Harp}. */
    public static String prettyName(String key) {
        if (key == null) {
            return "";
        }
        String path = key.substring(key.indexOf(':') + 1);
        return Arrays.stream(path.replace('_', ' ').replace('.', ' ').trim().split(" ")).filter(w -> !w.isEmpty())
                .map(w -> Character.toUpperCase(w.charAt(0)) + w.substring(1)).collect(Collectors.joining(" "));
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
