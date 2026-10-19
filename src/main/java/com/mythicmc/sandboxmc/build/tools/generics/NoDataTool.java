package com.mythicmc.sandboxmc.build.tools.generics;

import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.data.ToolDataDef;

public abstract class NoDataTool extends CreativeTool<Void, Void> {
    protected NoDataTool(CreativeToolType type) {
        super(type, new ToolDataDef<>(() -> null, Void.class, () -> null, Void.class));
    }
}
