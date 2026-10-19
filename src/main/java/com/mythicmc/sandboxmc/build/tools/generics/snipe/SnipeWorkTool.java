package com.mythicmc.sandboxmc.build.tools.generics.snipe;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.history.Change;
import com.mythicmc.sandboxmc.build.history.ChangeMeta;
import com.mythicmc.sandboxmc.build.jobs.BlocksWork;
import com.mythicmc.sandboxmc.build.tools.click.ToolClick;
import net.minestom.server.coordinate.BlockVec;

public interface SnipeWorkTool<ItemBound> {
    BlocksWork createWork(BuildPlayer player, ToolClick click, BlockVec targetPos, ItemBound settings);

    ChangeMeta createChangeMeta(BuildPlayer player, ToolClick click, ItemBound settings);

    void onJobComplete(BuildPlayer player, ToolClick click, ItemBound settings, Change change);
}
