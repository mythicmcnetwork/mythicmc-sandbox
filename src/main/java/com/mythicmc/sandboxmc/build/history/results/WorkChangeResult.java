package com.mythicmc.sandboxmc.build.history.results;

import com.mythicmc.sandboxmc.build.jobs.BlocksWork;

public record WorkChangeResult(BlocksWork work) implements ChangeResult {
}
