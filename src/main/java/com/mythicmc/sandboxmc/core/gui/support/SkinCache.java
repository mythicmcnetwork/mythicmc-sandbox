package com.mythicmc.sandboxmc.core.gui.support;

import com.mythicmc.sandboxmc.core.auth.Names;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.PlayerSkin;
import net.minestom.server.network.player.GameProfile;
import net.minestom.server.network.player.PlayerConnection;
import net.minestom.server.network.player.PlayerSocketConnection;
import net.minestom.server.network.player.ResolvableProfile;

/**
 * Builds head profiles for player heads. Minestom 26.1 dropped the old item HeadProfile component
 * in favour of {@link ResolvableProfile} (the value of DataComponents.PROFILE), so this port returns
 * that instead. The caching overloads (by UUID / moniker) were removed because they needed the
 * Kloon profile caches, which do not exist in the sandbox. Only the direct, cache-free paths used by
 * the ported helpers remain.
 */
public final class SkinCache {
    private SkinCache() {}

    public static ResolvableProfile get(Player player) {
        PlayerConnection connection = player.getPlayerConnection();
        if (connection instanceof PlayerSocketConnection socketConn) {
            return toHead(socketConn.gameProfile());
        }
        return new ResolvableProfile(new GameProfile(player.getUuid(), Names.real(player)));
    }

    public static ResolvableProfile toHead(String skinValue) {
        return new ResolvableProfile(new PlayerSkin(skinValue, null));
    }

    public static ResolvableProfile toHead(GameProfile profile) {
        return new ResolvableProfile(profile);
    }
}
