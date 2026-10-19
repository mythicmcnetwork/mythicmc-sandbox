package com.mythicmc.sandboxmc.build.history.audit;

import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.build.history.ChangeMeta;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

/** Translates a build-tool edit into an {@link AuditLog} entry. */
public final class BuildAudit {

    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();

    private BuildAudit() {
    }

    public static void edit(BuildPlayer author, ChangeMeta meta) {
        record(author, meta, AuditAction.BUILD_EDIT);
    }

    public static void undo(BuildPlayer author, ChangeMeta meta) {
        record(author, meta, AuditAction.BUILD_UNDO);
    }

    public static void redo(BuildPlayer author, ChangeMeta meta) {
        record(author, meta, AuditAction.BUILD_REDO);
    }

    private static void record(BuildPlayer author, ChangeMeta meta, AuditAction action) {
        if (author == null || meta == null) {
            return;
        }
        CreativeToolType tool = meta.tool();
        AuditLog.record(author.getPlayer(), action,
                tool == null ? "Build" : tool.getDisplayName(),
                describe(meta),
                tool == null ? null : tool.getMaterial());
    }

    /** Tool chat text if present, else the MiniMessage title with tags stripped; stored rows are never re-rendered. */
    private static String describe(ChangeMeta meta) {
        if (meta.chatText() != null) {
            String plain = PLAIN.serialize(meta.chatText()).strip();
            if (!plain.isEmpty()) {
                return plain;
            }
        }
        String title = meta.changeTitleMM();
        if (title == null || title.isBlank()) {
            return null;
        }
        return PLAIN.serialize(com.mythicmc.sandboxmc.core.gui.support.MiniText.mm(title)).strip();
    }
}
