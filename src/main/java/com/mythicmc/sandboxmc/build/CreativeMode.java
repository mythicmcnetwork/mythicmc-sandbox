package com.mythicmc.sandboxmc.build;

import com.mythicmc.sandboxmc.build.mode.BuildMode;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.ToolsListener;
import net.minestom.server.item.ItemStack;

public final class CreativeMode {
    public static final CreativeMode INSTANCE = new CreativeMode();

    public ToolsListener getToolsListener() {
        return BuildMode.tools();
    }

    public com.mythicmc.sandboxmc.build.tools.impl.history.HistoryTool getHistoryTool() {
        return (com.mythicmc.sandboxmc.build.tools.impl.history.HistoryTool)
                getToolsListener().get(CreativeToolType.HISTORY);
    }

    public com.mythicmc.sandboxmc.build.tools.impl.waypoint.WaypointsTool getWaypointTool() {
        return (com.mythicmc.sandboxmc.build.tools.impl.waypoint.WaypointsTool)
                getToolsListener().get(CreativeToolType.WAYPOINTS);
    }

    public boolean isTool(ItemStack item) {
        return getToolsListener().get(item) != null;
    }

    public boolean isTool(ItemStack item, CreativeToolType type) {
        CreativeTool<?, ?> tool = getToolsListener().get(item);
        return tool != null && tool.getType() == type;
    }
}
