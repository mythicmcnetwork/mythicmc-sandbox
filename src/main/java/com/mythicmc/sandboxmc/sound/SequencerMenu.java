package com.mythicmc.sandboxmc.sound;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.Cta;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.autoupdate.AutoUpdateMenu;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.preset.PresetLibrary;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.sound.SoundUi.Target;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.timer.TaskSchedule;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * The Music Studio: a step sequencer grid (four channels, eight steps per page) that compiles to an ordinary {@link Tune}
 * ({@link Pattern#compile()}) and saves the same {@code play_tune} preset, with the grid beside the notes ({@link PatternCodec}).
 * Row 0 is info and the step ruler, rows 1-4 a channel each, row 5 the controls. The playhead only moves a highlight; it
 * stops via {@link AutoUpdateMenu} on close, and the audio by checking the run's token.
 */
public final class SequencerMenu extends ChestMenu implements AutoUpdateMenu {

    private static final String KEYS = "sound.sequencer";
    private static final String C_GRID = "<#4FD6E0>";
    private static final String C_LENGTH = "<#7FB3FF>";

    private final Pattern pattern;
    private final Target target;
    private final Consumer<Player> back;

    private int page;
    /** The step the playhead is on, or -1 when nothing is playing. */
    private int playhead = -1;
    /** Bumped on every stop and start; a run whose token is stale kills itself. */
    private int token;

    public static void openNewPreset(Player player, PresetLibrary library, Consumer<Player> back) {
        new SequencerMenu(Pattern.starter(), new Target.Preset(library, null), back).display(player);
    }

    /**
     * Opens tune preset {@code name} in the grid. Check {@link #hasPattern} first: a tune with no stored grid opens a
     * fresh one, since rebuilding a grid from notes would be a guess that overwrites the tune on the next save.
     */
    public static void openEditPreset(Player player, PresetLibrary library, String name, Consumer<Player> back) {
        List<ActionInstance> body = library.get(name);
        Pattern pattern = body != null && !body.isEmpty() ? PatternCodec.read(body.getFirst()) : null;
        new SequencerMenu(pattern != null ? pattern : Pattern.blank(), new Target.Preset(library, name), back).display(player);
    }

    public static boolean hasPattern(List<ActionInstance> body) {
        return TuneActions.isTunePreset(body) && PatternCodec.read(body.getFirst()) != null;
    }

    private SequencerMenu(Pattern pattern, Target target, Consumer<Player> back) {
        super(Strings.text(KEYS + ".title"), ChestSize.SIX);
        this.pattern = pattern;
        this.target = target;
        this.back = back;
        setTitleFunction(player -> MiniText.mm(Strings.text(player, KEYS + ".title")));
    }

    @Override
    protected void registerButtons() {
        reg(0, button(this::infoTile, this::preview, this::stop));
        for (int col = 0; col < Pattern.PAGE; col++) {
            int c = col;
            reg(1 + col, button(p -> rulerTile(p, stepOf(c)), p -> { }));
        }
        for (int row = 0; row < Pattern.MAX_CHANNELS; row++) {
            int slot = 9 * (row + 1);
            if (row >= pattern.channels.size()) {
                reg(slot, button(p -> SoundUi.item(Material.LIGHT_GRAY_STAINED_GLASS_PANE, "<dark_gray>", text(p, "empty-row.title"),
                        new Lore().add(text(p, "empty-row.description"))), this::reopen));
                continue;
            }
            PatternChannel channel = pattern.channels.get(row);
            reg(slot, channelButton(channel));
            for (int col = 0; col < Pattern.PAGE; col++) {
                int c = col;
                reg(slot + 1 + col, button(p -> cellTile(p, channel, stepOf(c)), p -> toggle(p, channel, stepOf(c))));
            }
        }
        reg(45, button(this::pageTile, p -> turnPage(p, 1), p -> turnPage(p, -1)));
        reg(46, button(p -> SoundUi.item(Material.SPONGE, "<#FF6B6B>", text(p, "clear.title"),
                new Lore().wrap(text(p, "clear.description")).addEmpty().add(Cta.click(p, text(p, "cta.clear-grid")))), this::clear));
        reg(size.minus(7), button(this::tempoTile, p -> nudgeTempo(p, 1), p -> nudgeTempo(p, -1)));
        reg(size.bottomCenter() - 1, SoundUi.back("back", this::leave));
        reg(size.bottomCenter(), SoundUi.close());
        reg(50, button(this::lengthTile, p -> nudgeLength(p, Pattern.PAGE), p -> nudgeLength(p, -Pattern.PAGE)));
        reg(51, button(this::playTile, this::preview, this::stop));
        reg(size.minus(2), button(this::applyTile, this::apply));
    }

    private static ChestButton button(Function<Player, ItemStack> render, Consumer<Player> left, Consumer<Player> right) {
        return SoundUi.button(render, left, right);
    }

    private static ChestButton button(Function<Player, ItemStack> render, Consumer<Player> left) {
        return SoundUi.button(render, left);
    }

    private static String text(Player player, String key, Object... args) {
        return Strings.text(player, KEYS + "." + key, args);
    }

    private int stepOf(int col) {
        return page * Pattern.PAGE + col;
    }

    private ItemStack rulerTile(Player player, int step) {
        boolean live = step < pattern.steps;
        boolean beat = step % Pattern.STEPS_PER_BEAT == 0;
        Material material = playhead == step ? Material.LIME_STAINED_GLASS_PANE
                : !live ? Material.BLACK_STAINED_GLASS_PANE
                : beat ? Material.WHITE_STAINED_GLASS_PANE
                : Material.GRAY_STAINED_GLASS_PANE;
        Lore lore = new Lore();
        if (!live) {
            lore.add(text(player, "ruler.past-end"));
        } else if (beat) {
            lore.add(text(player, "ruler.beat", "beat", step / Pattern.STEPS_PER_BEAT + 1));
        }
        return SoundUi.item(material, live ? C_GRID : "<dark_gray>", text(player, "ruler.step", "step", step + 1), lore);
    }

    private ChestButton channelButton(PatternChannel channel) {
        return new ChestButton() {
            @Override public void clickButton(Player player, ButtonClick click) {
                if (click.isSneakClick()) {
                    channel.muted = !channel.muted;
                    SoundUi.confirm(player);
                    reopen(player);
                    return;
                }
                // The pickers edit a TuneStep, so the channel lends them one and takes back what changed.
                TuneStep scratch = channel.toStep();
                if (click.isRightClick()) {
                    StepPicker.notes(player, scratch, p -> {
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

            @Override public ItemStack renderButton(Player player) {
                Lore lore = new Lore().add("<gray>" + SoundPicker.prettyName(channel.sound))
                        .add(text(player, "channel.details", "note", Notes.NAMES[channel.note], "steps", channel.hits(pattern.steps)))
                        .addEmpty();
                if (channel.muted) {
                    lore.add(Cta.blocked(text(player, "blocked.muted"))).add(Cta.shift(player, text(player, "cta.unmute")));
                } else {
                    lore.add(Cta.right(player, text(player, "cta.change-note")))
                            .add(Cta.left(player, text(player, "cta.change-instrument")))
                            .add(Cta.shift(player, text(player, "cta.mute")));
                }
                return SoundUi.item(channel.muted ? Material.GRAY_DYE : SoundIcons.iconFor(channel.sound),
                        channel.muted ? "<dark_gray>" : C_GRID, SoundPicker.prettyName(channel.sound), lore);
            }
        };
    }

    private void toggle(Player player, PatternChannel channel, int step) {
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

    private ItemStack cellTile(Player player, PatternChannel channel, int step) {
        boolean live = step < pattern.steps;
        boolean on = channel.on(step);
        Material material = !live ? Material.BLACK_STAINED_GLASS_PANE
                : on ? (channel.muted ? Material.GRAY_DYE : playhead == step ? Material.GLOWSTONE_DUST : Material.LIME_DYE)
                : step % Pattern.STEPS_PER_BEAT == 0 ? Material.LIGHT_GRAY_STAINED_GLASS_PANE : Material.GRAY_STAINED_GLASS_PANE;
        Lore lore = new Lore();
        if (!live) {
            lore.add(Cta.blocked(text(player, "blocked.past-end")));
        } else {
            lore.add(text(player, "cell.step", "step", step + 1, "total", pattern.steps)).addEmpty()
                    .add(Cta.click(player, text(player, on ? "cta.clear-step" : "cta.place-note")));
        }
        return on ? SoundUi.item(material, C_GRID, Notes.NAMES[channel.note], lore)
                : SoundUi.item(material, "<dark_gray>", text(player, live ? "cell.empty" : "cell.past-end"), lore);
    }

    private ItemStack infoTile(Player player) {
        Lore lore = new Lore().wrap(text(player, "info.description")).addEmpty()
                .add(text(player, "info.tempo", "tempo", pattern.actualBpm()))
                .add(text(player, "info.length", "steps", pattern.steps, "duration", SoundUi.seconds(pattern.lengthTicks())))
                .add(text(player, "info.notes", "count", pattern.compile().size()));
        if (pattern.actualBpm() != pattern.bpm) {
            // Never silently played at a different tempo from the one on screen.
            lore.addEmpty().add(text(player, "info.tick-grid-warning", "requested", pattern.bpm, "actual", pattern.actualBpm()));
        }
        lore.addEmpty().add(Cta.right(player, text(player, "cta.stop"))).add(Cta.left(player, text(player, "cta.play-pattern")));
        return SoundUi.item(Material.JUKEBOX, C_GRID, text(player, "title"), lore);
    }

    private ItemStack pageTile(Player player) {
        Lore lore = new Lore()
                .add(text(player, "page.steps", "from", page * Pattern.PAGE + 1, "to", (page + 1) * Pattern.PAGE, "total", pattern.steps))
                .add(text(player, "page.number", "page", page + 1, "total", pattern.pages())).addEmpty()
                .add(Cta.right(player, text(player, "cta.previous-page"))).add(Cta.left(player, text(player, "cta.next-page")));
        return SoundUi.item(Material.SPECTRAL_ARROW, C_LENGTH, text(player, "page.title", "page", page + 1), lore);
    }

    private ItemStack tempoTile(Player player) {
        Lore lore = new Lore().add(text(player, "tempo.description")).addEmpty()
                .add(text(player, "tempo.set", "tempo", pattern.bpm))
                .add(text(player, "tempo.actual", "tempo", pattern.actualBpm(), "ticks", pattern.stepTicks())).addEmpty()
                .add(Cta.right(player, text(player, "cta.slow"))).add(Cta.left(player, text(player, "cta.speed")))
                .add(Cta.shift(player, text(player, "cta.move-by-ten")));
        return SoundUi.item(Material.CLOCK, "<#C77DFF>", text(player, "tempo.title"), lore);
    }

    private ItemStack lengthTile(Player player) {
        Lore lore = new Lore().add(text(player, "length.description"))
                .add(text(player, "length.value", "steps", pattern.steps)).addEmpty()
                .add(Cta.right(player, text(player, "cta.shorten-by-eight")))
                .add(pattern.steps >= Pattern.MAX_STEPS ? Cta.blocked(text(player, "blocked.max-length"))
                        : Cta.left(player, text(player, "cta.lengthen-by-eight")));
        return SoundUi.item(Material.STRING, C_LENGTH, text(player, "length.title"), lore);
    }

    private ItemStack playTile(Player player) {
        Lore lore = new Lore().add(text(player, "play.description"))
                .add(text(player, "play.duration", "duration", SoundUi.seconds(pattern.lengthTicks()))).addEmpty();
        if (pattern.isEmpty()) {
            lore.add(Cta.blocked(text(player, "blocked.empty")));
        } else {
            lore.add(Cta.right(player, text(player, "cta.stop"))).add(Cta.left(player, text(player, "cta.play")));
        }
        boolean playing = playhead >= 0;
        return SoundUi.item(playing ? Material.NOTE_BLOCK : Material.MUSIC_DISC_CAT, "<#FCCA56>",
                text(player, playing ? "play.playing" : "play.title"), lore);
    }

    private ItemStack applyTile(Player player) {
        Lore lore = new Lore().wrap(SoundUi.applyDescription(player, KEYS, target)).addEmpty()
                .add(text(player, "apply.summary", "count", pattern.compile().size(), "tempo", pattern.actualBpm(), "steps", pattern.steps))
                .addEmpty()
                .add(pattern.isEmpty() ? Cta.blocked(text(player, "blocked.apply-empty")) : Cta.click(player, text(player, "cta.apply")));
        return SoundUi.item(Material.NETHER_STAR, "<#2EE6A0>", SoundUi.applyTitle(player, KEYS, target), lore);
    }

    private void turnPage(Player player, int by) {
        page = Math.floorMod(page + by, pattern.pages());
        reopen(player);
    }

    private void nudgeTempo(Player player, int direction) {
        pattern.bpm = Math.clamp(pattern.bpm + direction * 5L, Pattern.MIN_BPM, Pattern.MAX_BPM);
        SoundUi.confirm(player);
        reopen(player);
    }

    private void nudgeLength(Player player, int by) {
        int next = Math.clamp(pattern.steps + (long) by, Pattern.MIN_STEPS, Pattern.MAX_STEPS);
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
        pattern.channels.forEach(PatternChannel::clear);
        SoundUi.confirm(player);
        reopen(player);
    }

    /** Plays the compiled tune in one {@link TunePlayer} call while a separate task moves the playhead. */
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

    private void halt() {
        token++;
        playhead = -1;
    }

    private void stop(Player player) {
        halt();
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
        halt();
        back.accept(player);
    }

    private void apply(Player player) {
        if (pattern.isEmpty()) {
            SoundUi.fail(player);
            SoundUi.pitError(player, text(player, "error.empty-grid"));
            return;
        }
        halt();
        SoundUi.apply(player, target, KEYS, pattern.compile(), PatternCodec.toAction(pattern.copy()), back, this::reopen);
    }

    private void reopen(Player player) {
        display(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
