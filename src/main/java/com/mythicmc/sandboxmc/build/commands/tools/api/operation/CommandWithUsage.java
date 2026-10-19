package com.mythicmc.sandboxmc.build.commands.tools.api.operation;

import java.util.List;

public interface CommandWithUsage {
    List<ToolOperationUsage> getUsages();
}
