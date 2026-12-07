package com.mythicmc.sandboxmc.sound;

import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.pagination.MenuPagination;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.sound.Sound;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.stream.IntStream;

/**
 * Picks one field of the editing {@link TuneStep}: the pitch among the 25 note-block semitones ({@link #notes}) or the
 * mixer category that decides which client volume slider controls it ({@link #sources}). A pick sets it, auditions
 * the note and goes back.
 */
final class StepPicker<T> extends ChestMenu {

    private static final String C_NAME = "<#B06BFF>";
    private static final Map<Sound.Source, Material> SOURCE_ICONS = Map.ofEntries(
            Map.entry(Sound.Source.MASTER, Material.NETHER_STAR),
            Map.entry(Sound.Source.MUSIC, Material.MUSIC_DISC_13),
            Map.entry(Sound.Source.RECORD, Material.JUKEBOX),
            Map.entry(Sound.Source.WEATHER, Material.WATER_BUCKET),
            Map.entry(Sound.Source.BLOCK, Material.STONE),
            Map.entry(Sound.Source.HOSTILE, Material.ROTTEN_FLESH),
            Map.entry(Sound.Source.NEUTRAL, Material.LEATHER),
            Map.entry(Sound.Source.PLAYER, Material.PLAYER_HEAD),
            Map.entry(Sound.Source.AMBIENT, Material.GLOWSTONE_DUST),
            Map.entry(Sound.Source.VOICE, Material.GOAT_HORN),
            Map.entry(Sound.Source.UI, Material.OAK_BUTTON));

    private interface Render<T> {
        ItemStack render(Player player, T option, boolean current);
    }

    private final List<T> options;
    private final BiPredicate<TuneStep, T> isCurrent;
    private final Render<T> render;
    private final BiConsumer<TuneStep, T> apply;
    private final TuneStep step;
    private final Consumer<Player> back;
    private final MenuPagination pagination = new MenuPagination(this, ChestLayouts.INSIDE);

    private StepPicker(String titleKey, List<T> options, BiPredicate<TuneStep, T> isCurrent, Render<T> render,
                       BiConsumer<TuneStep, T> apply, TuneStep step, Consumer<Player> back) {
        super(Strings.text(titleKey));
        this.options = options;
        this.isCurrent = isCurrent;
        this.render = render;
        this.apply = apply;
        this.step = step;
        this.back = back;
        setTitleFunction(player -> pagination.titleWithPages(MiniText.mm(Strings.text(player, titleKey))));
    }

    static void notes(Player player, TuneStep step, Consumer<Player> back) {
        new StepPicker<>("sound.note-picker.title", IntStream.range(0, Notes.COUNT).boxed().toList(),
                (s, i) -> Notes.nearestIndex(s.pitch) == i,
                (p, i, current) -> SoundUi.option(p, current ? Material.NOTE_BLOCK : Material.MUSIC_DISC_CAT,
                        C_NAME + Strings.text(p, "sound.note-picker.note", "name", Notes.NAMES[i]),
                        new Lore().add(Strings.text(p, "sound.note-picker.pitch", "pitch",
                                String.valueOf(Math.round(Notes.pitchFor(i) * 1000.0) / 1000.0))).addEmpty(),
                        current, Strings.text(p, "sound.note-picker.selected"), Strings.text(p, "sound.note-picker.use-note")),
                (s, i) -> s.pitch = Notes.pitchFor(i), step, back).display(player);
    }

    static void sources(Player player, TuneStep step, Consumer<Player> back) {
        new StepPicker<>("sound.source-picker.title", List.of(Sound.Source.values()),
                (s, source) -> source == s.sourceEnum(),
                (p, source, current) -> {
                    String label = source.name().toLowerCase(Locale.ROOT);
                    return SoundUi.option(p, SOURCE_ICONS.getOrDefault(source, Material.NOTE_BLOCK),
                            C_NAME + Strings.text(p, "sound.source-picker.category." + label),
                            new Lore().wrap(Strings.text(p, "sound.source-picker.description." + label)).addEmpty(),
                            current, Strings.text(p, "sound.source-picker.selected"), Strings.text(p, "sound.source-picker.use-category"));
                },
                (s, source) -> s.source = source.name().toLowerCase(Locale.ROOT), step, back).display(player);
    }

    @Override
    protected void registerButtons() {
        pagination.distribute(options, (slot, option) -> SoundUi.button(p -> render.render(p, option, isCurrent.test(step, option)), p -> {
            apply.accept(step, option);
            p.playSound(step.toSound());
            back.accept(p);
        }), this::reg);
        reg(size.bottomCenter() - 1, SoundUi.back("note", back));
        reg(size.bottomCenter(), SoundUi.close());
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
