package com.mythicmc.sandboxmc.head;

/**
 * One custom head from minecraft-heads.com: display name and base64 {@code textures} value for a PLAYER_HEAD. Unsigned: an item head needs no Mojang signature.
 */
public record CustomHead(String name, String textureValue) {
}
