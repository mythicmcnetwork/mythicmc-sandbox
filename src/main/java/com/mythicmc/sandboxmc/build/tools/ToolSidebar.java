package com.mythicmc.sandboxmc.build.tools;

import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;

public interface ToolSidebar<TItemBound, TPlayerBound> {
    Lore generate(BuildPlayer player, TItemBound itemBound, TPlayerBound playerBound);
}
