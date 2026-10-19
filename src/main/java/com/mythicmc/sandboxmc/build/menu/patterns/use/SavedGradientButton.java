package com.mythicmc.sandboxmc.build.menu.patterns.use;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.menu.util.CreativeConsumer;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.impl.gradient.GradientPattern;
import com.mythicmc.sandboxmc.build.patterns.impl.gradient.menu.GradientPatternMenu;
import com.mythicmc.sandboxmc.build.storage.playerdata.gradients.GradientLibrary;
import com.mythicmc.sandboxmc.build.storage.playerdata.gradients.SavedGradient;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.sound.SoundEvent;

public class SavedGradientButton implements ChestButton {
    private final SavedGradientsMenu menu;
    private final SavedGradient gradient;
    private final CreativeConsumer<CreativePattern> onSelect;

    public SavedGradientButton(SavedGradientsMenu menu, SavedGradient gradient,
                               CreativeConsumer<CreativePattern> onSelect) {
        this.menu = menu;
        this.gradient = gradient;
        this.onSelect = onSelect;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);

        if (click.isSneakClick()) {
            GradientLibrary.delete(p.getUuid(), gradient.id());
            player.sendPit(NamedTextColor.GREEN, Strings.text("build.menu.patterns.use.saved-gradient-button.pit.removed-title"),
                    MiniText.mm(Strings.text("build.menu.patterns.use.saved-gradient-button.pit.removed-message",
                            "name", MiniText.escape(gradient.name()))));
            player.playSound(SoundEvent.ENTITY_ITEM_FRAME_REMOVE_ITEM, Pitch.rng(1.4, 0.1), 0.7);
            menu.reload().display(p);
            return;
        }

        if (click.isRightClick()) {
            new GradientPatternMenu(menu, (GradientPattern) gradient.pattern().copy(), onSelect).display(p);
            return;
        }

        onSelect.accept(player, gradient.pattern().copy());
    }

    @Override
    public ItemStack renderButton(Player player) {
        GradientPattern pattern = gradient.pattern();

        Component name = MiniText.mm("<title>" + MiniText.escape(gradient.name()));

        Lore lore = new Lore();
        lore.add(MiniText.mm(Strings.text("build.menu.patterns.use.saved-gradient-button.lore.subtitle")));
        lore.addEmpty();
        lore.add(pattern.lore());
        lore.addEmpty();
        lore.add(Strings.text("build.menu.patterns.use.saved-gradient-button.lore.use"));
        lore.add(Strings.text("build.menu.patterns.use.saved-gradient-button.lore.edit"));
        lore.add(MiniText.mm(Strings.text("build.menu.patterns.use.saved-gradient-button.lore.remove")));

        return pattern.icon().name(name).lore(lore).hideFlags().build();
    }
}
