package com.mythicmc.sandboxmc.sound;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.pagination.MenuPagination;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.List;
import java.util.function.Consumer;

/**
 * A paginated list of pickable tunes: left-click picks (a copy goes back to the {@link TuneChooser} caller), right-
 * click previews.
 */
public final class TunePicker extends ChestMenu {

    private static final String C_NAME = "#4FD6E0";

    private final String title;
    private final List<TuneEntry> entries;
    private final Consumer<Tune> onChosen;
    private final Consumer<Player> back;
    private final MenuPagination pagination = new MenuPagination(this, ChestLayouts.INSIDE);

    public TunePicker(String title, List<TuneEntry> entries, Consumer<Tune> onChosen, Consumer<Player> back) {
        super(title);
        this.title = title;
        this.entries = entries;
        this.onChosen = onChosen;
        this.back = back;
        setTitleFunction(player -> pagination.titleWithPages(MiniText.mm(title)));
    }

    @Override
    protected void registerButtons() {
        pagination.distribute(entries, (slot, entry) -> tuneButton(entry), this::reg);
        reg(size.bottomCenter() - 1, SoundUi.back("Back", back));
        reg(size.bottomCenter(), SoundUi.close());
    }

    private ChestButton tuneButton(TuneEntry entry) {
        Tune tune = entry.tune();
        return new TunesMenu.ViewerButton(player -> {
            Lore lore = new Lore();
            lore.add(Strings.text(player, "sound.tune-picker.details", "count", tune.size(), "duration", seconds(tune.durationTicks())));
            lore.addEmpty();
            lore.add(Strings.text(player, "sound.tune-picker.use-cta"));
            lore.add(Strings.text(player, "sound.tune-picker.preview-cta"));
            return MenuStack.of(Material.JUKEBOX, MiniText.mm("<" + C_NAME + ">" + entry.name()), lore);
        },
                player -> {
                    SoundUi.confirm(player);
                    onChosen.accept(entry.tune().copy());
                },
                player -> TunePlayer.play(player, entry.tune()));
    }

    private static String seconds(int ticks) {
        return (Math.round(ticks / 20.0 * 10.0) / 10.0) + "s";
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
