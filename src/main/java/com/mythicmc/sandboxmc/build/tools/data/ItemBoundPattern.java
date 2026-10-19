package com.mythicmc.sandboxmc.build.tools.data;

import com.mythicmc.sandboxmc.build.patterns.CreativePattern;

public interface ItemBoundPattern {
    CreativePattern getPattern();

    void setPattern(CreativePattern pattern);

    default boolean hasPattern() {
        return getPattern() != null;
    }
}
