package com.mythicmc.sandboxmc.build.storage.playerdata.gradients;

import com.mythicmc.sandboxmc.build.patterns.impl.gradient.GradientPattern;

import java.util.UUID;

public record SavedGradient(UUID id, String name, long createdAt, long deletedAt, GradientPattern pattern) {
    public boolean isDeleted() {
        return deletedAt > 0;
    }

    public SavedGradient deleted(long now) {
        return new SavedGradient(id, name, createdAt, now, pattern);
    }

    public SavedGradient restored() {
        return new SavedGradient(id, name, createdAt, 0, pattern);
    }

    public SavedGradient renamed(String name) {
        return new SavedGradient(id, name, createdAt, deletedAt, pattern);
    }

    public SavedGradient withPattern(GradientPattern pattern) {
        return new SavedGradient(id, name, createdAt, deletedAt, pattern);
    }
}
