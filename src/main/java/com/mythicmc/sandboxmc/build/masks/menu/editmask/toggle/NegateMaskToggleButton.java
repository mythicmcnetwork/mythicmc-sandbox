package com.mythicmc.sandboxmc.build.masks.menu.editmask.toggle;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.builtin.ToggleButton;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.masks.MaskWithData;
import com.mythicmc.sandboxmc.build.masks.menu.EditMaskItemMenu;
import com.mythicmc.sandboxmc.build.masks.menu.editmask.EditMaskMenu;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

import java.util.List;


public class NegateMaskToggleButton extends ToggleButton {
    private final EditMaskItemMenu menu;
    private final MaskWithData<?> mask;

    private static final ToolDataType DATA_TYPE = ToolDataType.MASK_BOUND;

    public NegateMaskToggleButton(EditMaskItemMenu menu, MaskWithData<?> mask) {
        this.menu = menu;
        this.mask = mask;
    }

    public NegateMaskToggleButton(EditMaskMenu<?> menu) {
        this(menu.getParent(), menu.getMask());
    }

    @Override
    public boolean isEnabled(Player player) {
        return mask.negated();
    }

    @Override
    public void setEnabled(Player p, boolean enabled) {
        BuildPlayer player = BuildPlayer.of(p);
        MaskWithData<?> edited = mask.withNegated(enabled);
        menu.updateMaskAndDisplay(player, edited);
    }

    @Override
    public void onValueChange(Player p, boolean newValue) {
        BuildPlayer player = BuildPlayer.of(p);
        Component msg = newValue
                ? MiniText.mm(Strings.text("build.masks.menu.editmask.toggle.negate-mask-toggle-button.toggled-on", "name", getName()))
                : MiniText.mm(Strings.text("build.masks.menu.editmask.toggle.negate-mask-toggle-button.toggled-off", "name", getName()));

        DATA_TYPE.sendPit(player, msg);

        double pitch = newValue ? 1.9 : 1.5;
        player.playSound(SoundEvent.BLOCK_NOTE_BLOCK_DIDGERIDOO, pitch);
    }

    @Override
    public Material getIconMaterial(boolean enabled) {
        return enabled ? Material.RED_BANNER : Material.LIME_DYE;
    }

    @Override
    public String getName() {
        return Strings.text("build.masks.menu.editmask.toggle.negate-mask-toggle-button.name");
    }

    @Override
    protected Component getStateLine(Player player, boolean enabled) {
        return enabled
                ? MiniText.mm(Strings.text(player, "build.masks.menu.editmask.toggle.negate-mask-toggle-button.state-negated"))
                : MiniText.mm(Strings.text(player, "build.masks.menu.editmask.toggle.negate-mask-toggle-button.state-normal"));
    }

    @Override
    public List<Component> getDescription() {
        return MiniText.wrap(Strings.text("build.masks.menu.editmask.toggle.negate-mask-toggle-button.lore"));
    }
}
