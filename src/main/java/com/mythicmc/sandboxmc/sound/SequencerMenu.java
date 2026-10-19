package com.mythicmc.sandboxmc.sound;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.Cta;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.autoupdate.AutoUpdateMenu;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.preset.PresetLibrary;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.timer.TaskSchedule;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * The Music Studio: a step sequencer grid (four channels, eight steps per page). A second way in, not a second format:
 * Apply compiles the grid to an ordinary {@link Tune} ({@link Pattern#compile()}) and saves the same {@code play_tune}
 * preset, with the grid beside the notes ({@link PatternCodec}).
 * Layout: row 0 info and step ruler; rows 1-4 a channel each (instrument tile, then its cells); row 5 transport and controls.
 * Preview plays through {@link TunePlayer}. The playhead is a separate task that only moves a highlight; it stops via
 * {@link AutoUpdateMenu} on close, and the audio by checking the run's token.
 */
public final class SequencerMenu extends ChestMenu implements AutoUpdateMenu {

    private static final String C_GRID = "#4FD6E0";
    private static final String C_PLAY = "#FCCA56";
    private static final String C_APPLY = "#2EE6A0";
    private static final String C_TEMPO = "#C77DFF";
    private static final String C_LENGTH = "#7FB3FF";
    private static final String C_CLEAR = "#FF6B6B";

    private enum Target { PRESET, CHOOSE }

    private final Pattern pattern;
    private final Target target;
    private final String presetName;        // PRESET: the preset to overwrite, or null for a new one
    private final PresetLibrary library;
    private final Consumer<Player> back;
    private final Consumer<Tune> onChosen;

    private int page;
    /** The step the playhead is on, or -1 when nothing is playing. */
    private int playhead = -1;
    /** Bumped on every stop and start; a run whose token is stale kills itself. */
    private int token;

    public static void openNewPreset(Player player, PresetLibrary library, Consumer<Player> back) {
        new SequencerMenu(Pattern.starter(), Target.PRESET, null, library, back, null).display(player);
    }

    /**
     * Open tune preset {@code name} in the grid. Check {@link #hasPattern} first: a tune with no stored grid opens a
     * fresh one, since rebuilding a grid from notes would be a guess that overwrites the tune on the next save.
     */
    public static void openEditPreset(Player player, PresetLibrary library, String name, Consumer<Player> back) {
        List<ActionInstance> body = library.get(name);
        Pattern pattern = (body != null && !body.isEmpty()) ? PatternCodec.read(body.get(0)) : null;
        new SequencerMenu(pattern != null ? pattern : Pattern.blank(),
                Target.PRESET, name, library, back, null).display(player);
    }

    public static void openForChooser(Player player, Consumer<Tune> onChosen, Consumer<Player> back) {
        new SequencerMenu(Pattern.starter(), Target.CHOOSE, null, null, back, onChosen).display(player);
    }

    public static boolean hasPattern(List<ActionInstance> body) {
        return TuneActions.isTunePreset(body) && PatternCodec.read(body.get(0)) != null;
    }

    private SequencerMenu(Pattern pattern, Target target, String presetName, PresetLibrary library,
                          Consumer<Player> back, Consumer<Tune> onChosen) {
        super(Strings.text("sound.sequencer.title"), ChestSize.SIX);
        this.pattern = pattern;
        this.target = target;
        this.presetName = presetName;
        this.library = library;
        this.back = back;
        this.onChosen = onChosen;
        setTitleFunction(player -> MiniText.mm(Strings.text(player, "sound.sequencer.title")));
    }

    @Override
    protected void registerButtons() {
        reg(0, new ViewerActionButton(this::infoTile, p -> preview(p), p -> stop(p)));
        for (int col = 0; col < Pattern.PAGE; col++) {
            reg(1 + col, new RulerButton(col));
        }

        for (int row = 0; row < Pattern.MAX_CHANNELS; row++) {
            int slot = 9 * (row + 1);
            if (row >= pattern.channels.size()) {
                reg(slot, new TunesMenu.ViewerButton(this::emptyChannelTile, this::reopen));
                continue;
            }
            PatternChannel channel = pattern.channels.get(row);
            reg(slot, new ChannelButton(channel));
            for (int col = 0; col < Pattern.PAGE; col++) {
                reg(slot + 1 + col, new CellButton(channel, col));
            }
        }

        reg(45, new ViewerActionButton(this::pageTile, this::nextPage, this::prevPage));
        reg(46, new ViewerActionButton(this::clearTile, this::clear));
        reg(size.minus(7), new ViewerActionButton(this::tempoTile, p -> nudgeTempo(p, 1), p -> nudgeTempo(p, -1)));
        reg(size.bottomCenter() - 1, SoundUi.back("Back", this::leave));
        reg(size.bottomCenter(), SoundUi.close());
        reg(50, new ViewerActionButton(this::lengthTile, p -> nudgeLength(p, Pattern.PAGE), p -> nudgeLength(p, -Pattern.PAGE)));
        reg(51, new ViewerActionButton(this::playTile, this::preview, this::stop));
        reg(size.minus(2), new ViewerActionButton(this::applyTile, this::apply));
    }

    private int stepOf(int col) {
        return page * Pattern.PAGE + col;
    }

    private final class RulerButton implements ChestButton {
        private final int col;

        RulerButton(int col) {
            this.col = col;
        }

        @Override
        public void clickButton(Player player, ButtonClick click) {
            // The ruler is a read-out, not a control; clicking it does nothing.
        }

        @Override
        public ItemStack renderButton(Player player) {
            int step = stepOf(col);
            boolean here = playhead == step;
            boolean live = step < pattern.steps;
            boolean beat = step % Pattern.STEPS_PER_BEAT == 0;
            Material material = here ? Material.LIME_STAINED_GLASS_PANE
                    : !live ? Material.BLACK_STAINED_GLASS_PANE
                    : beat ? Material.WHITE_STAINED_GLASS_PANE
                    : Material.GRAY_STAINED_GLASS_PANE;
            Lore lore = new Lore();
            if (!live) {
        lore.add(Strings.text(player, "sound.sequencer.ruler.past-end"));
            } else if (beat) {
            lore.add(Strings.text(player, "sound.sequencer.ruler.beat", "beat", step / Pattern.STEPS_PER_BEAT + 1));
            }
        String name = (live ? "<" + C_GRID + ">" : "<dark_gray>") + Strings.text(player, "sound.sequencer.ruler.step", "step", step + 1);
            return MenuStack.of(material, MiniText.mm(name), lore);
        }
    }

    private final class ChannelButton implements ChestButton {
        private final PatternChannel channel;

        ChannelButton(PatternChannel channel) {
            this.channel = channel;
        }

        @Override
        public void clickButton(Player player, ButtonClick click) {
            if (click.isSneakClick()) {
                channel.muted = !channel.muted;
                SoundUi.confirm(player);
                reopen(player);
                return;
            }
            // The pickers edit a TuneStep, so the channel lends them one and takes back what changed; this keeps one
            // sound picker and one note picker.
            TuneStep scratch = channel.toStep();
            if (click.isRightClick()) {
                NotePicker.open(player, scratch, p -> {
                    channel.note = Notes.nearestIndex(scratch.pitch);
                    reopen(p);
                });
            } else {
                SoundPicker.open(player, scratch, p -> {
                    channel.sound = scratch.sound;
                    channel.source = scratch.source;
                    channel.volume = scratch.volume;
                    reopen(p);
                });
            }
        }

        @Override
        public ItemStack renderButton(Player player) {
            Lore lore = new Lore();
            lore.add("<gray>" + SoundPicker.prettyName(channel.sound));
            lore.add(Strings.text(player, "sound.sequencer.channel.details", "note", Notes.NAMES[channel.note],
                    "steps", channel.hits(pattern.steps)));
            lore.addEmpty();
            if (channel.muted) {
                lore.add(Cta.blocked(Strings.text(player, "sound.sequencer.blocked.muted")));
                lore.add(Cta.shift(player, Strings.text(player, "sound.sequencer.cta.unmute")));
            } else {
                lore.add(Cta.right(player, Strings.text(player, "sound.sequencer.cta.change-note")));
                lore.add(Cta.left(player, Strings.text(player, "sound.sequencer.cta.change-instrument")));
                lore.add(Cta.shift(player, Strings.text(player, "sound.sequencer.cta.mute")));
            }
            String name = (channel.muted ? "<dark_gray>" : "<" + C_GRID + ">")
                    + SoundPicker.prettyName(channel.sound);
            return MenuStack.of(channel.muted ? Material.GRAY_DYE : SoundIcons.iconFor(channel.sound),
                    MiniText.mm(name), lore);
        }
    }

    private final class CellButton implements ChestButton {
        private final PatternChannel channel;
        private final int col;

        CellButton(PatternChannel channel, int col) {
            this.channel = channel;
            this.col = col;
        }

        @Override
        public void clickButton(Player player, ButtonClick click) {
            int step = stepOf(col);
            if (step >= pattern.steps) {
                SoundUi.fail(player);
                return;
            }
            channel.toggle(step);
            // The note itself is the click feedback.
            if (channel.on(step) && !channel.muted) {
                player.playSound(channel.toStep().toSound());
            } else {
                SoundUi.confirm(player);
            }
            reopen(player);
        }

        @Override
        public ItemStack renderButton(Player player) {
            int step = stepOf(col);
            boolean live = step < pattern.steps;
            boolean on = channel.on(step);
            boolean here = playhead == step;
            boolean beat = step % Pattern.STEPS_PER_BEAT == 0;

            Material material;
            if (!live) {
                material = Material.BLACK_STAINED_GLASS_PANE;
            } else if (on) {
                material = channel.muted ? Material.GRAY_DYE
                        : here ? Material.GLOWSTONE_DUST : Material.LIME_DYE;
            } else {
                material = beat ? Material.LIGHT_GRAY_STAINED_GLASS_PANE : Material.GRAY_STAINED_GLASS_PANE;
            }

            Lore lore = new Lore();
            if (!live) {
                lore.add(Cta.blocked(Strings.text(player, "sound.sequencer.blocked.past-end")));
            } else {
            lore.add(Strings.text(player, "sound.sequencer.cell.step", "step", step + 1, "total", pattern.steps));
                lore.addEmpty();
                lore.add(Cta.click(player, Strings.text(player, on
                        ? "sound.sequencer.cta.clear-step" : "sound.sequencer.cta.place-note")));
            }
            String name = on
                    ? "<" + C_GRID + ">" + Notes.NAMES[channel.note]
                    : live ? "<dark_gray>" + Strings.text(player, "sound.sequencer.cell.empty")
                    : "<dark_gray>" + Strings.text(player, "sound.sequencer.cell.past-end");
            return MenuStack.of(material, MiniText.mm(name), lore);
        }
    }

    private ItemStack infoTile(Player player) {
        Lore lore = new Lore();
        lore.wrap(Strings.text(player, "sound.sequencer.info.description"));
        lore.addEmpty();
        lore.add(Strings.text(player, "sound.sequencer.info.tempo", "tempo", pattern.actualBpm()));
        lore.add(Strings.text(player, "sound.sequencer.info.length", "steps", pattern.steps, "duration", seconds(pattern.lengthTicks())));
        lore.add(Strings.text(player, "sound.sequencer.info.notes", "count", pattern.compile().size()));
        if (pattern.actualBpm() != pattern.bpm) {
            // Never silently played at a different tempo from the one on screen.
            lore.addEmpty();
            lore.add(Strings.text(player, "sound.sequencer.info.tick-grid-warning", "requested", pattern.bpm,
                    "actual", pattern.actualBpm()));
        }
        lore.addEmpty();
        lore.add(Cta.right(player, Strings.text(player, "sound.sequencer.cta.stop")));
        lore.add(Cta.left(player, Strings.text(player, "sound.sequencer.cta.play-pattern")));
        return MenuStack.of(Material.JUKEBOX, MiniText.mm("<" + C_GRID + ">" + Strings.text(player, "sound.sequencer.title")), lore);
    }

    private ItemStack emptyChannelTile(Player player) {
        Lore lore = new Lore();
        lore.add(Strings.text(player, "sound.sequencer.empty-row.description"));
        return MenuStack.of(Material.LIGHT_GRAY_STAINED_GLASS_PANE, MiniText.mm("<dark_gray>" + Strings.text(player, "sound.sequencer.empty-row.title")), lore);
    }

    private ItemStack pageTile(Player player) {
        Lore lore = new Lore();
        lore.add(Strings.text(player, "sound.sequencer.page.steps", "from", page * Pattern.PAGE + 1,
                "to", (page + 1) * Pattern.PAGE, "total", pattern.steps));
        lore.add(Strings.text(player, "sound.sequencer.page.number", "page", page + 1, "total", pattern.pages()));
        lore.addEmpty();
        lore.add(Cta.right(player, Strings.text(player, "sound.sequencer.cta.previous-page")));
        lore.add(Cta.left(player, Strings.text(player, "sound.sequencer.cta.next-page")));
        return MenuStack.of(Material.SPECTRAL_ARROW, MiniText.mm("<" + C_LENGTH + ">" + Strings.text(player, "sound.sequencer.page.title", "page", page + 1)), lore);
    }

    private ItemStack tempoTile(Player player) {
        Lore lore = new Lore();
        lore.add(Strings.text(player, "sound.sequencer.tempo.description"));
        lore.addEmpty();
        lore.add(Strings.text(player, "sound.sequencer.tempo.set", "tempo", pattern.bpm));
        lore.add(Strings.text(player, "sound.sequencer.tempo.actual", "tempo", pattern.actualBpm(), "ticks", pattern.stepTicks()));
        lore.addEmpty();
        lore.add(Cta.right(player, Strings.text(player, "sound.sequencer.cta.slow")));
        lore.add(Cta.left(player, Strings.text(player, "sound.sequencer.cta.speed")));
        lore.add(Cta.shift(player, Strings.text(player, "sound.sequencer.cta.move-by-ten")));
        return MenuStack.of(Material.CLOCK, MiniText.mm("<" + C_TEMPO + ">" + Strings.text(player, "sound.sequencer.tempo.title")), lore);
    }

    private ItemStack lengthTile(Player player) {
        Lore lore = new Lore();
        lore.add(Strings.text(player, "sound.sequencer.length.description"));
        lore.add(Strings.text(player, "sound.sequencer.length.value", "steps", pattern.steps));
        lore.addEmpty();
        if (pattern.steps >= Pattern.MAX_STEPS) {
            lore.add(Cta.right(player, Strings.text(player, "sound.sequencer.cta.shorten-by-eight")));
            lore.add(Cta.blocked(Strings.text(player, "sound.sequencer.blocked.max-length")));
        } else {
            lore.add(Cta.right(player, Strings.text(player, "sound.sequencer.cta.shorten-by-eight")));
            lore.add(Cta.left(player, Strings.text(player, "sound.sequencer.cta.lengthen-by-eight")));
        }
        return MenuStack.of(Material.STRING, MiniText.mm("<" + C_LENGTH + ">" + Strings.text(player, "sound.sequencer.length.title")), lore);
    }

    private ItemStack playTile(Player player) {
        Lore lore = new Lore();
        lore.add(Strings.text(player, "sound.sequencer.play.description"));
        lore.add(Strings.text(player, "sound.sequencer.play.duration", "duration", seconds(pattern.lengthTicks())));
        lore.addEmpty();
        if (pattern.isEmpty()) {
            lore.add(Cta.blocked(Strings.text(player, "sound.sequencer.blocked.empty")));
        } else {
            lore.add(Cta.right(player, Strings.text(player, "sound.sequencer.cta.stop")));
            lore.add(Cta.left(player, Strings.text(player, "sound.sequencer.cta.play")));
        }
        return MenuStack.of(playhead >= 0 ? Material.NOTE_BLOCK : Material.MUSIC_DISC_CAT,
                MiniText.mm("<" + C_PLAY + ">" + Strings.text(player,
                        playhead >= 0 ? "sound.sequencer.play.playing" : "sound.sequencer.play.title")), lore);
    }

    private ItemStack clearTile(Player player) {
        Lore lore = new Lore();
        lore.wrap(Strings.text(player, "sound.sequencer.clear.description"));
        lore.addEmpty();
        lore.add(Cta.click(player, Strings.text(player, "sound.sequencer.cta.clear-grid")));
        return MenuStack.of(Material.SPONGE, MiniText.mm("<" + C_CLEAR + ">" + Strings.text(player, "sound.sequencer.clear.title")), lore);
    }

    private ItemStack applyTile(Player player) {
        String label = switch (target) {
            case CHOOSE -> Strings.text(player, "sound.sequencer.apply.use-title");
            case PRESET -> presetName == null ? Strings.text(player, "sound.sequencer.apply.save-title") : Strings.text(player, "sound.sequencer.apply.save-changes-title");
        };
        Lore lore = new Lore();
        lore.wrap(switch (target) {
            case CHOOSE -> Strings.text(player, "sound.sequencer.apply.use-description");
            case PRESET -> Strings.text(player, "sound.sequencer.apply.save-description");
        });
        lore.addEmpty();
        lore.add(Strings.text(player, "sound.sequencer.apply.summary", "count", pattern.compile().size(),
                "tempo", pattern.actualBpm(), "steps", pattern.steps));
        lore.addEmpty();
        if (pattern.isEmpty()) {
            lore.add(Cta.blocked(Strings.text(player, "sound.sequencer.blocked.apply-empty")));
        } else {
            lore.add(Cta.click(player, Strings.text(player, "sound.sequencer.cta.apply")));
        }
        return MenuStack.of(Material.NETHER_STAR, MiniText.mm("<" + C_APPLY + ">" + label), lore);
    }

    private void nextPage(Player player) {
        page = (page + 1) % pattern.pages();
        reopen(player);
    }

    private void prevPage(Player player) {
        page = (page - 1 + pattern.pages()) % pattern.pages();
        reopen(player);
    }

    private void nudgeTempo(Player player, int direction) {
        int by = direction * 5;
        pattern.bpm = Math.max(Pattern.MIN_BPM, Math.min(Pattern.MAX_BPM, pattern.bpm + by));
        SoundUi.confirm(player);
        reopen(player);
    }

    private void nudgeLength(Player player, int by) {
        int next = Math.max(Pattern.MIN_STEPS, Math.min(Pattern.MAX_STEPS, pattern.steps + by));
        if (next == pattern.steps) {
            SoundUi.fail(player);
            return;
        }
        pattern.steps = next;
        // Shortening can strand the view past the end, leaving a page that does not exist.
        page = Math.min(page, pattern.pages() - 1);
        SoundUi.confirm(player);
        reopen(player);
    }

    private void clear(Player player) {
        for (PatternChannel channel : pattern.channels) {
            channel.clear();
        }
        SoundUi.confirm(player);
        reopen(player);
    }

    /**
     * Plays the grid via one {@link TunePlayer} call on the compiled tune (so preview matches the engine) while a
     * separate task moves the playhead; a slow render lags the highlight, not the music.
     */
    private void preview(Player player) {
        if (pattern.isEmpty()) {
            SoundUi.fail(player);
            return;
        }
        int mine = ++token;
        TunePlayer.play(player, pattern.compile());
        playhead = 0;

        MinecraftServer.getSchedulerManager().submitTask(() -> {
            if (token != mine || !player.isOnline()) {
                return TaskSchedule.stop();
            }
            playhead++;
            if (playhead >= pattern.steps) {
                playhead = -1;
                return TaskSchedule.stop();
            }
            page = Math.min(playhead / Pattern.PAGE, pattern.pages() - 1);
            return TaskSchedule.tick(pattern.stepTicks());
        });
    }

    private void stop(Player player) {
        token++;
        playhead = -1;
        SoundUi.confirm(player);
        reopen(player);
    }

    @Override
    public boolean shouldReloadMenu() {
        return playhead >= 0;
    }

    @Override
    public TaskSchedule getAutoUpdatePeriod() {
        return TaskSchedule.tick(1);
    }

    private void leave(Player player) {
        token++;
        playhead = -1;
        back.accept(player);
    }

    private void apply(Player player) {
        if (pattern.isEmpty()) {
            SoundUi.fail(player);
            SoundUi.pitError(player, Strings.text(player, "sound.sequencer.error.empty-grid"));
            return;
        }
        token++;
        playhead = -1;
        switch (target) {
            case CHOOSE -> {
                SoundUi.confirm(player);
                if (onChosen != null) {
                    onChosen.accept(pattern.compile());
                }
            }
            case PRESET -> savePreset(player);
        }
    }

    private void savePreset(Player player) {
        if (presetName != null) {
            List<ActionInstance> body = library.get(presetName);
            if (body != null) {
                body.clear();
                body.add(PatternCodec.toAction(pattern.copy()));
                library.save();
            }
            SoundUi.confirm(player);
            SoundUi.pit(player, NamedTextColor.LIGHT_PURPLE, Strings.text(player, "sound.sequencer.saved-title"),
                    Strings.text(player, "sound.sequencer.saved", "name", presetName));
            back.accept(player);
            return;
        }

        House house = SandboxServices.editableHouse(player, Capability.SCRIPTING);
        List<PresetLibrary> libraries = library != null
                ? List.of(library)
                : SandboxServices.presets().librariesFor(player, house);
        if (libraries.isEmpty()) {
            SoundUi.fail(player);
            reopen(player);
            return;
        }
        PresetLibrary target = libraries.get(0);

        SignUX.display(player, SignUX.inputLines(Strings.text(player, "sound.sequencer.tune-name-prompt")), inputs -> {
            String name = inputs[0].trim();
            if (name.isEmpty()) {
                SoundUi.fail(player);
                reopen(player);
                return;
            }
            if (target.exists(name)) {
                SoundUi.fail(player);
                SoundUi.pitError(player, Strings.text(player, "sound.sequencer.error.name-exists", "name", name));
                reopen(player);
                return;
            }
            List<ActionInstance> body = target.create(name);
            if (body == null) {
                SoundUi.fail(player);
                reopen(player);
                return;
            }
            body.add(PatternCodec.toAction(pattern.copy()));
            target.save();
            SoundUi.confirm(player);
            SoundUi.pit(player, NamedTextColor.LIGHT_PURPLE, Strings.text(player, "sound.sequencer.saved-title"),
                    Strings.text(player, "sound.sequencer.saved-to-library", "name", name, "library", target.label()));
            back.accept(player);
        });
    }

    private final class ViewerActionButton implements ChestButton {
        private final Function<Player, ItemStack> render;
        private final Consumer<Player> left;
        private final Consumer<Player> right;

        private ViewerActionButton(Function<Player, ItemStack> render, Consumer<Player> left) {
            this(render, left, null);
        }

        private ViewerActionButton(Function<Player, ItemStack> render, Consumer<Player> left, Consumer<Player> right) {
            this.render = render;
            this.left = left;
            this.right = right;
        }

        @Override public ItemStack renderButton(Player player) { return render.apply(player); }

        @Override public void clickButton(Player player, ButtonClick click) {
            // A right click runs the left action unless the tile has its own.
            Consumer<Player> action = click.isRightClick() && right != null ? right : left;
            if (action != null) action.accept(player);
        }
    }

    private static String seconds(int ticks) {
        return String.format("%.1fs", ticks / 20.0);
    }

    private void reopen(Player player) {
        display(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
