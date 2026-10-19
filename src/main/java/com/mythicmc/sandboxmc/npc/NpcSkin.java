package com.mythicmc.sandboxmc.npc;

/**
 * A player-NPC's skin: DEFAULT (UUID-derived), MIRROR (each viewer sees their own skin) or CUSTOM (a signed skin from a texture URL).
 * Only CUSTOM carries data; the signature is required, as online clients ignore unsigned skins.
 */
public record NpcSkin(Mode mode, String textures, String signature, String url) {

    public enum Mode { DEFAULT, MIRROR, CUSTOM }

    private static final NpcSkin DEFAULT = new NpcSkin(Mode.DEFAULT, null, null, null);
    private static final NpcSkin MIRROR = new NpcSkin(Mode.MIRROR, null, null, null);

    public static NpcSkin defaultSkin() {
        return DEFAULT;
    }

    public static NpcSkin mirror() {
        return MIRROR;
    }

    public static NpcSkin custom(String url, String textures, String signature) {
        return new NpcSkin(Mode.CUSTOM, textures, signature, url);
    }

    public static NpcSkin restore(String mode, String textures, String signature, String url) {
        if (mode == null) {
            return DEFAULT;
        }
        return switch (mode) {
            case "MIRROR" -> MIRROR;
            case "CUSTOM" -> new NpcSkin(Mode.CUSTOM, textures, signature, url);
            default -> DEFAULT;
        };
    }
}
