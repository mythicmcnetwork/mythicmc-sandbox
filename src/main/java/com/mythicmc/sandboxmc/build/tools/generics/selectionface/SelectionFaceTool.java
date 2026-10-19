package com.mythicmc.sandboxmc.build.tools.generics.selectionface;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.selection.TwoCuboidSelection;
import com.mythicmc.sandboxmc.build.tools.click.ToolClick;
import com.mythicmc.sandboxmc.build.support.CardinalDirection;

public interface SelectionFaceTool<Settings> {
    void handleClickFace(BuildPlayer player, ToolClick click, Settings settings, TwoCuboidSelection selection, CardinalDirection faceDir);
}
