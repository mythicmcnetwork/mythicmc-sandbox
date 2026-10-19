package com.mythicmc.sandboxmc.core.gui.util;

import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.builtin.CloseButton;
import com.mythicmc.sandboxmc.core.gui.builtin.GoBackButton;

import java.util.function.BiConsumer;

public final class CommonReg {
    private final ChestMenu menu;
    private final BiConsumer<Integer, ChestButton> register;

    private ChestButton back;
    private ChestButton close;

    public CommonReg(ChestMenu menu, BiConsumer<Integer, ChestButton> register) {
        this.menu = menu;
        this.register = register;
    }

    public void bottomCenter(ChestButton button) {
        register.accept(menu.size().bottomCenter(), button);
    }

    public void last(ChestButton button) {
        register.accept(menu.size().last(), button);
    }

    public void slot(int slot, ChestButton button) {
        register.accept(slot, button);
    }

    public CommonReg goBack(ChestMenu parent) {
        back = new GoBackButton(parent);
        layoutNav();
        return this;
    }

    public CommonReg close(ChestMenu parent) {
        close = new CloseButton();
        layoutNav();
        return this;
    }

    /**
     * The bottom bar reads Go Back then Close, in that order: Go Back directly left of Close, never
     * Close first. A menu that registers only one of the two centres it, so a lone control still
     * sits in the bottom-middle. Called after each registration so the pair lands right whichever
     * order the menu asked for them in.
     */
    private void layoutNav() {
        int center = menu.size().bottomCenter();
        if (back != null && close != null) {
            register.accept(center - 1, back);
            register.accept(center, close);
        } else if (back != null) {
            register.accept(center, back);
        } else if (close != null) {
            register.accept(center, close);
        }
    }

    public CommonReg breadcrumbs() {
        register.accept(4, menu.getBreadcrumbs());
        return this;
    }

}
