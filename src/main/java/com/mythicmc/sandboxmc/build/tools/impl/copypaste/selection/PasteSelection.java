package com.mythicmc.sandboxmc.build.tools.impl.copypaste.selection;

import com.mythicmc.sandboxmc.build.storage.datainworld.PasteSelectionStorage;
import com.mythicmc.sandboxmc.build.tools.impl.copypaste.CopyPasteSettings;

public sealed interface PasteSelection permits NoPasteSelection, PastingSelection {
    void tickHolding(CopyPasteSettings settings);

    void tickNotHolding();

    void remove();

    PasteSelectionStorage toStorage();
}
