package com.mythicmc.sandboxmc.audit;

/**
 * Marks a command that writes its own audit entry, so SandboxCommands.register skips its generic
 * COMMAND_RUN row. Implement only alongside a real AuditLog.record call, or the command vanishes from
 * the log.
 */
public interface SelfAudited {
}
