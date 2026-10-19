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
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Pitch picker over the 25 note-block semitones ({@link Notes}); a pick sets the editing {@link TuneStep}'s pitch to
 * the exact multiplier and auditions it.
 */
public final class NotePicker extends ChestMenu {

    private static final String C_NOTE = "#B06BFF";
    private static final String C_SELECTED = "#7BED9F";

    private final TuneStep step;
    private final Consumer<Player> back;
    private final MenuPagination pagination = new MenuPagination(this, ChestLayouts.INSIDE);

    public static void open(Player player, TuneStep step, Consumer<Player> back) {
        new NotePicker(step, back).display(player);
    }

    private NotePicker(TuneStep step, Consumer<Player> back) {
        super(Strings.text("sound.note-picker.title"));
        this.step = step;
        this.back = back;
        setTitleFunction(player -> pagination.titleWithPages(MiniText.mm(Strings.text(player, "sound.note-picker.title"))));
    }

    @Override
    protected void registerButtons() {
        List<Integer> indices = new ArrayList<>(Notes.COUNT);
        for (int i = 0; i < Notes.COUNT; i++) {
            indices.add(i);
        }
        pagination.distribute(indices, (slot, index) -> noteButton(index), this::reg);
        reg(size.bottomCenter() - 1, SoundUi.back("Note", back));
        reg(size.bottomCenter(), SoundUi.close());
    }

    private ChestButton noteButton(int index) {
        return new ChestButton() {
            @Override public ItemStack renderButton(Player player) {
                boolean current = Notes.nearestIndex(step.pitch) == index;
                String name = Notes.NAMES[index];
                float pitch = Notes.pitchFor(index);
                Lore lore = new Lore();
                lore.add(Strings.text(player, "sound.note-picker.pitch", "pitch", round(pitch)));
                lore.addEmpty();
                lore.add(current ? "<" + C_SELECTED + ">" + Strings.text(player, "sound.note-picker.selected")
                        : Cta.click(player, Strings.text(player, "sound.note-picker.use-note")));
                ItemBuilder2 builder = MenuStack.of(current ? Material.NOTE_BLOCK : Material.MUSIC_DISC_CAT)
                        .hideFlags().name(MiniText.mm("<" + C_NOTE + ">" + Strings.text(player, "sound.note-picker.note", "name", name))).lore(lore);
                if (current) builder.glowing();
                return builder.build();
            }
            @Override public void clickButton(Player player, ButtonClick click) {
                step.pitch = Notes.pitchFor(index);
                player.playSound(step.toSound());
                back.accept(player);
            }
        };
    }

    private static String round(float value) {
        return String.valueOf(Math.round(value * 1000.0) / 1000.0);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
