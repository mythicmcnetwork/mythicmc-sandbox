package com.mythicmc.sandboxmc.build.menu.patterns.use;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.menu.util.CreativeConsumer;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.PatternType;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;


public class CreatePatternTypeButton implements ChestButton {
    private final PatternType patternType;
    private final CreativeConsumer<CreativePattern> onCreate;

    public CreatePatternTypeButton(PatternType patternType, CreativeConsumer<CreativePattern> onCreate) {
        this.patternType = patternType;
        this.onCreate = onCreate;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);

        CreativePattern pattern = patternType.createDefaultPattern();
        onCreate.accept(player, pattern);
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm("<title>" + String.valueOf(patternType.getName()));

        Lore lore = new Lore();
        lore.add(Strings.text("build.menu.patterns.use.create-pattern-type-button.lore.type-label"));
        lore.addEmpty();
        lore.wrap("<gray>" + String.valueOf(patternType.getDescription()));
        lore.addEmpty();
        lore.add(Strings.text("build.menu.patterns.use.create-pattern-type-button.lore.click"));

        return patternType.icon().name(name).lore(lore).build();
    }
}
