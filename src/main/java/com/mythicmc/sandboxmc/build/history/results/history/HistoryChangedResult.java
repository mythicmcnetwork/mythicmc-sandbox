package com.mythicmc.sandboxmc.build.history.results.history;

import com.mythicmc.sandboxmc.build.history.ChangeRecord;
import com.mythicmc.sandboxmc.build.history.results.ChangeResult;

public record HistoryChangedResult(ChangeRecord initialRecord, ChangeResult changeResult) implements HistoryEditResult {
}
