package com.mythicmc.sandboxmc.npc.dialogue;

import com.mythicmc.sandboxmc.house.House;
import net.minestom.server.instance.Instance;

/**
 * One player's live walk through a {@link Dialogue} (house or shared-world instance scope). The random token lets the
 * dispatcher reject stale clicks from a previous conversation.
 */
final class DialogueSession {

    enum Mode { CHAT, GUI }

    final String token;
    final House house;
    final Instance instance;
    final String dialogueId;
    final Mode mode;
    String nodeId;

    DialogueSession(String token, House house, Instance instance, String dialogueId, String nodeId, Mode mode) {
        this.token = token;
        this.house = house;
        this.instance = instance;
        this.dialogueId = dialogueId;
        this.nodeId = nodeId;
        this.mode = mode;
    }
}
