package com.mythicmc.sandboxmc.build.menu.preferences.numberinput;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.menu.EditPatternMenu;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;

public class PatternNumberButton<Pattern extends CreativePattern> extends AbstractNumberInputButton<Pattern> {
    private final EditPatternMenu<Pattern> menu;

    public PatternNumberButton(int slot, EditPatternMenu<Pattern> menu, NumberInput<Pattern> number) {
        super(slot, ToolDataType.PATTERN_BOUND, number);
        this.menu = menu;
    }

    @Override
    protected double getValue(BuildPlayer player) {
        Pattern pattern = menu.getPattern();
        return number.getValue().apply(pattern);
    }

    @Override
    protected void setValue(BuildPlayer player, double value) {
        Pattern pattern = menu.getPattern();
        pattern = number.editValue().apply(pattern, value);
        menu.updateAndDisplay(player, pattern);
    }
}
