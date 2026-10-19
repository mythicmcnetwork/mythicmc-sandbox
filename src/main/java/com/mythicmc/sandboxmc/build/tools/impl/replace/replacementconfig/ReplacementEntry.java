package com.mythicmc.sandboxmc.build.tools.impl.replace.replacementconfig;

import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.tools.impl.tinker.TinkeredBlock;
import net.minestom.server.instance.block.Block;

public record ReplacementEntry(Block replacing, CreativePattern whatToReplaceWith, boolean replaceOnExactState) {
    public String labelMM() {
        String replacingLabel = new TinkeredBlock(replacing, replaceOnExactState).getNameMM();
        return (String.valueOf(replacingLabel) + " <dark_gray>\u279c " + String.valueOf(whatToReplaceWith.labelMM()));
    }
}
