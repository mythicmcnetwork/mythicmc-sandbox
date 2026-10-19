package com.mythicmc.sandboxmc.build.tools.generics;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.click.ToolClick;
import com.mythicmc.sandboxmc.build.tools.data.ToolDataDef;
import com.mythicmc.sandboxmc.text.Strings;

public final class NotImplementedTool extends CreativeTool<Void, Void> {
    public NotImplementedTool(CreativeToolType type) {
        super(type, new ToolDataDef<>(() -> null, Void.class, () -> null, Void.class));
    }

    public NotImplementedTool(String dbKey) {
        this(CreativeToolType.BY_DBKEY.get(dbKey, CreativeToolType.UNKNOWN));
    }

    @Override
    protected void handleUse(BuildPlayer player, ToolClick click) {
        player.sendMessage(MiniText.mm(Strings.text("build.tools.generics.not-implemented-tool.message")));
    }
}
