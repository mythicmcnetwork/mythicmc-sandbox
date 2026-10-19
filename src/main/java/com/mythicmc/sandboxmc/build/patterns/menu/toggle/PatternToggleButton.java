package com.mythicmc.sandboxmc.build.patterns.menu.toggle;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.builtin.ToggleButton;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.menu.EditPatternMenu;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.build.tools.menus.toggles.ToolToggle;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

import java.util.List;


public class PatternToggleButton<Pattern extends CreativePattern> extends ToggleButton {
    private final EditPatternMenu<Pattern> menu;
    private final ToolToggle<Pattern> toggle;

    private static final ToolDataType DATA_TYPE = ToolDataType.PATTERN_BOUND;

    public PatternToggleButton(EditPatternMenu<Pattern> menu, ToolToggle<Pattern> toggle) {
        this.menu = menu;
        this.toggle = toggle;
    }

    @Override
    public boolean isEnabled(Player player) {
        Pattern pattern = menu.getPattern();
        return toggle.isEnabled().apply(pattern);
    }

    @Override
    public void setEnabled(Player p, boolean enabled) {
        BuildPlayer player = BuildPlayer.of(p);

        Pattern pattern = menu.getPattern();
        pattern = toggle.editEnabled().apply(pattern, enabled);
        menu.updateAndDisplay(player, pattern);
    }

    @Override
    public void onValueChange(Player p, boolean newValue) {
        BuildPlayer player = BuildPlayer.of(p);
        Component msg = newValue
                ? MiniText.mm(Strings.text("build.patterns.menu.toggle.pattern-toggle-button.on", "name", getName()))
                : MiniText.mm(Strings.text("build.patterns.menu.toggle.pattern-toggle-button.off", "name", getName()));

        double pitch = newValue ? 1.9 : 1.5;
        DATA_TYPE.sendMsg(player, msg, SoundEvent.BLOCK_NOTE_BLOCK_PLING, pitch);
    }

    @Override
    public Material getIconMaterial(boolean enabled) {
        return toggle.icon();
    }

    @Override
    public String getName() {
        return toggle.name();
    }

    @Override
    public List<Component> getDescription() {
        List<Component> lore = DATA_TYPE.lore();
        lore.addAll(toggle.lore());
        return lore;
    }
}
