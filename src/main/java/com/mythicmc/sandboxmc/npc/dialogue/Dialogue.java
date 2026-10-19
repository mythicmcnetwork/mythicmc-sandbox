package com.mythicmc.sandboxmc.npc.dialogue;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A branching conversation: {@link DialogueNode}s keyed by node id, plus the {@code startNode}. Plain mutable fields
 * for Gson.
 */
public final class Dialogue {

    public String id;

    public String startNode;

    public Map<String, DialogueNode> nodes = new LinkedHashMap<>();

    public Dialogue() {
    }

    public Dialogue(String id) {
        this.id = id;
    }

    public Map<String, DialogueNode> nodes() {
        if (nodes == null) {
            nodes = new LinkedHashMap<>();
        }
        return nodes;
    }

    public DialogueNode addNode(String nodeId) {
        DialogueNode node = new DialogueNode(nodeId);
        nodes().put(nodeId, node);
        if (startNode == null || startNode.isBlank()) {
            startNode = nodeId;
        }
        return node;
    }

    public DialogueNode startNode() {
        Map<String, DialogueNode> map = nodes();
        if (startNode != null) {
            DialogueNode node = map.get(startNode);
            if (node != null) {
                return node;
            }
        }
        return map.isEmpty() ? null : map.values().iterator().next();
    }
}
