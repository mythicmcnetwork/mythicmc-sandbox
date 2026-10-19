package com.mythicmc.sandboxmc.build.menu.preferences.common.snipevisibility;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.listing.cycle.Cycle;
import com.mythicmc.sandboxmc.core.gui.listing.cycle.CycleButton;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.tools.snipe.settings.SnipeVisibility;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;


public class SnipeVisibilityButton extends CycleButton<SnipeVisibility> {
    public SnipeVisibilityButton(int slot) {
        super(new Cycle<>(SnipeVisibility.values()), slot);

        withIcon(Material.SPYGLASS);
        withTitle(MiniText.mm(Strings.text("build.menu.preferences.common.snipevisibility.snipe-visibility-button.title")));
        withDescription(MiniText.wrap(Strings.text("build.menu.preferences.common.snipevisibility.snipe-visibility-button.description")));
        withOnClick((p, vis) -> {
            BuildPlayer player = BuildPlayer.of(p);
            player.getCreativeStorage().getSnipe().setShapeVisibility(vis);

            player.sendPit(NamedTextColor.LIGHT_PURPLE, Strings.text("build.menu.preferences.common.snipevisibility.snipe-visibility-button.pit.title"),
                    MiniText.mm(Strings.text("build.menu.preferences.common.snipevisibility.snipe-visibility-button.pit.message", "label", vis.label())));
            player.playSound(SoundEvent.ENTITY_ALLAY_ITEM_GIVEN, 1.1 + 0.2 * vis.ordinal());

            ChestMenuInv.rerenderButton(slot, player.getPlayer());
        });
    }

    @Override
    public ItemStack renderButton(Player p) {
        BuildPlayer player = BuildPlayer.of(p);

        SnipeVisibility snipeVisibility = player.getSnipe().getVisibility();
        cycle.select(snipeVisibility);

        return super.renderButton(p);
    }
}
