package com.mythicmc.sandboxmc.build.patterns.impl.gradient.menu;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.patterns.impl.gradient.GradientPattern;
import com.mythicmc.sandboxmc.build.storage.playerdata.gradients.GradientLibrary;
import com.mythicmc.sandboxmc.build.storage.playerdata.gradients.SavedGradient;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.sign.SignInput;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

import java.util.List;

public class SaveGradientButton implements ChestButton {
    private static final List<String> PROMPT = Strings.lines("build.patterns.impl.gradient.menu.save-gradient-button.prompt");

    private final GradientPatternMenu menu;

    public SaveGradientButton(GradientPatternMenu menu) {
        this.menu = menu;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);

        if (GradientLibrary.isFull(p.getUuid())) {
            player.sendPit(NamedTextColor.RED, Strings.text("build.patterns.impl.gradient.menu.save-gradient-button.clunk-title"),
                    MiniText.mm(Strings.text("build.patterns.impl.gradient.menu.save-gradient-button.library-full",
                            "limit", GradientLibrary.LIMIT)));
            player.playSound(SoundEvent.ENTITY_CAT_DEATH, 1.3);
            return;
        }

        SignInput.open(p, PROMPT, name -> onNamed(p, name));
    }

    private void onNamed(Player p, String name) {
        BuildPlayer player = BuildPlayer.of(p);
        GradientPattern gradient = menu.getPattern();

        SavedGradient saved = GradientLibrary.save(p.getUuid(), name, gradient);
        if (saved == null) {
            player.sendPit(NamedTextColor.RED, Strings.text("build.patterns.impl.gradient.menu.save-gradient-button.clunk-title"),
                    MiniText.mm(Strings.text("build.patterns.impl.gradient.menu.save-gradient-button.library-full",
                            "limit", GradientLibrary.LIMIT)));
            player.playSound(SoundEvent.ENTITY_CAT_DEATH, 1.3);
        } else {
            player.sendPit(NamedTextColor.GREEN, Strings.text("build.patterns.impl.gradient.menu.save-gradient-button.saved-title"),
                    MiniText.mm(Strings.text("build.patterns.impl.gradient.menu.save-gradient-button.saved-message",
                            "name", MiniText.escape(saved.name()))));
            player.playSound(SoundEvent.BLOCK_BEACON_ACTIVATE, Pitch.rng(1.9, 0.1), 0.7);
        }

        menu.reload().display(p);
    }

    @Override
    public ItemStack renderButton(Player p) {
        Component name = MiniText.mm(Strings.text("build.patterns.impl.gradient.menu.save-gradient-button.title"));

        Lore lore = new Lore();
        lore.add(MiniText.mm(Strings.text("build.patterns.impl.gradient.menu.save-gradient-button.subtitle")));
        lore.addEmpty();
        lore.wrap(Strings.text("build.patterns.impl.gradient.menu.save-gradient-button.description"));
        lore.addEmpty();
        lore.add(MiniText.mm(Strings.text("build.patterns.impl.gradient.menu.save-gradient-button.saved-count",
                "count", GradientLibrary.count(p.getUuid()), "limit", GradientLibrary.LIMIT)));
        lore.addEmpty();
        lore.add(Strings.text("build.patterns.impl.gradient.menu.save-gradient-button.click-save"));

        return MenuStack.of(Material.WRITABLE_BOOK, name, lore);
    }
}
