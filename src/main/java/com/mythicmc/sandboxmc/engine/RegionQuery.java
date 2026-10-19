package com.mythicmc.sandboxmc.engine;

import com.mythicmc.sandboxmc.house.House;
import net.minestom.server.coordinate.Pos;

import java.util.Set;

public interface RegionQuery {

    Set<String> regionsAt(House house, Pos pos);

    boolean inRegion(House house, Pos pos, String regionName);

    /** Refills the region's rows fromY..toY with a build pattern (reset_region). Throws naming the region on bad input. */
    void reset(House house, String regionName, String pattern, int fromY, int toY);

    /** The value in force on that one region (live, else saved), or null for Default. Throws on an unknown name. */
    String property(House house, String regionName, String propertyId);

    /**
     * Sets a property for as long as the sandbox is loaded, never saved. "saved" drops it back to the editor's value,
     * "default" forces Default. Throws naming the region and property on a bad value.
     */
    void setLiveProperty(House house, String regionName, String propertyId, String value);

    static RegionQuery none() {
        return new RegionQuery() {
            @Override public Set<String> regionsAt(House house, Pos pos) { return Set.of(); }
            @Override public boolean inRegion(House house, Pos pos, String regionName) { return false; }
            @Override public void reset(House house, String regionName, String pattern, int fromY, int toY) {
                throw new IllegalStateException("reset_region '" + regionName + "': regions are not wired yet");
            }
            @Override public String property(House house, String regionName, String propertyId) {
                throw new IllegalStateException("region_property '" + regionName + "': regions are not wired yet");
            }
            @Override public void setLiveProperty(House house, String regionName, String propertyId, String value) {
                throw new IllegalStateException("set_region_property '" + regionName + "': regions are not wired yet");
            }
        };
    }
}
