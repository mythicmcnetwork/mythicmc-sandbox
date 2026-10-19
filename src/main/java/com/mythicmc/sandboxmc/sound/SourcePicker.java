package com.mythicmc.sandboxmc.sound;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.Cta;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.pagination.MenuPagination;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.kyori.adventure.sound.Sound;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Picks the mixer category ({@link Sound.Source}) a note plays on; it decides which client volume slider controls it. A
 * pick sets it on the editing {@link TuneStep} and auditions the note.
 */
public final class SourcePicker extends ChestMenu {

    private static final String C_CATEGORY = "#B06BFF";
    private static final String C_SELECTED = "#7BED9F";

    private static final Map<Sound.Source, Material> ICONS = Map.ofEntries(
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

    private final TuneStep step;
    private final Consumer<Player> back;
    private final MenuPagination pagination = new MenuPagination(this, ChestLayouts.INSIDE);

    public static void open(Player player, TuneStep step, Consumer<Player> back) {
        new SourcePicker(step, back).display(player);
    }

    private SourcePicker(TuneStep step, Consumer<Player> back) {
        super(Strings.text("sound.source-picker.title"));
        this.step = step;
        this.back = back;
        setTitleFunction(player -> pagination.titleWithPages(MiniText.mm(Strings.text(player, "sound.source-picker.title"))));
    }

    @Override
    protected void registerButtons() {
        pagination.distribute(List.of(Sound.Source.values()), (slot, source) -> sourceButton(source), this::reg);
        reg(size.bottomCenter() - 1, SoundUi.back("Note", back));
        reg(size.bottomCenter(), SoundUi.close());
    }

    private ChestButton sourceButton(Sound.Source source) {
        return new ChestButton() {
            @Override public ItemStack renderButton(Player player) {
                boolean current = source == step.sourceEnum();
                String label = source.name().toLowerCase(Locale.ROOT);
                Lore lore = new Lore();
                lore.wrap(Strings.text(player, "sound.source-picker.description." + label));
                lore.addEmpty();
                lore.add(current ? "<" + C_SELECTED + ">" + Strings.text(player, "sound.source-picker.selected")
                        : Cta.click(player, Strings.text(player, "sound.source-picker.use-category")));
                ItemBuilder2 builder = MenuStack.of(ICONS.getOrDefault(source, Material.NOTE_BLOCK)).hideFlags()
                        .name(MiniText.mm("<" + C_CATEGORY + ">" + Strings.text(player,
                                "sound.source-picker.category." + label))).lore(lore);
                if (current) builder.glowing();
                return builder.build();
            }
            @Override public void clickButton(Player player, ButtonClick click) {
                step.source = source.name().toLowerCase(Locale.ROOT);
                player.playSound(step.toSound());
                back.accept(player);
            }
        };
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
