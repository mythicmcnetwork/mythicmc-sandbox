package com.mythicmc.sandboxmc.build.tools.impl.copypaste.selection;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.storage.datainworld.PasteSelectionStorage;
import com.mythicmc.sandboxmc.build.tools.impl.copypaste.CopyPasteSettings;

public final class NoPasteSelection implements PasteSelection {
    private final BuildPlayer player;

    public NoPasteSelection(BuildPlayer player) {
        this.player = player;
    }

    @Override
    public void tickHolding(CopyPasteSettings settings) {

    }

    @Override
    public void tickNotHolding() {

    }

    @Override
    public void remove() {

    }

    @Override
    public PasteSelectionStorage toStorage() {
        return null;
    }
}
