package com.mythicmc.sandboxmc.region;

import module java.base;

import com.mythicmc.sandboxmc.engine.RegionQuery;
import com.mythicmc.sandboxmc.house.House;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Pos;

/**
 * The real {@link RegionQuery}; stateless, reads {@link House#regions()}. WorldGuard-style overlap: the highest-priority
 * active region covering the point that sets a property wins, ties break by name, and with none the value is null
 * (Default) so the caller applies the sandbox's own rule. A region with Active off is invisible here.
 */
public final class RegionServiceImpl implements RegionQuery {

    /** Every covering region by name, highest priority first, and the winning value of each property set there. */
    public record View(Set<String> names, Map<RegionProperty, String> values) {

        public String value(RegionProperty property) {
            return values.get(property);
        }

        /** True for on, false for off, null for Default. */
        public Boolean toggle(RegionProperty property) {
            return RegionServiceImpl.toggle(values.get(property));
        }

        public Double number(RegionProperty property) {
            String v = values.get(property);
            return v == null ? null : Double.valueOf(v);
        }
    }

    public View resolve(House house, Point point) {
        return resolve(ordered(house), point);
    }

    static View resolve(List<Region> ordered, Point point) {
        Set<String> names = new LinkedHashSet<>();
        Map<RegionProperty, String> values = new EnumMap<>(RegionProperty.class);
        for (Region region : ordered) {
            if (!region.active() || !region.contains(point)) continue;
            names.add(region.name);
            for (RegionProperty property : RegionProperty.values()) {
                if (property == RegionProperty.ACTIVE || values.containsKey(property)) continue;
                String v = region.value(property);
                if (v != null) values.put(property, v);
            }
        }
        return new View(Collections.unmodifiableSet(names), Collections.unmodifiableMap(values));
    }

    static Boolean toggle(String value) {
        if (value == null) return null;
        return RegionProperty.ON.equals(value);
    }

    @Override
    public Set<String> regionsAt(House house, Pos pos) {
        Set<String> out = new LinkedHashSet<>();
        for (Region region : stackAt(house, pos)) {
            out.add(region.name);
        }
        return out;
    }

    @Override
    public boolean inRegion(House house, Pos pos, String regionName) {
        if (house == null || house.regions() == null || regionName == null) {
            return false;
        }
        Region region = house.regions().get(regionName);
        return region != null && pos != null && region.active() && region.contains(pos);
    }

    @Override
    public void reset(House house, String regionName, String pattern, int fromY, int toY) {
        RegionReset.start(house, require(house, regionName, "reset_region"), pattern, fromY, toY);
    }

    @Override
    public String property(House house, String regionName, String propertyId) {
        Region region = require(house, regionName, "region_property");
        return region.value(requireProperty(propertyId, "region_property"));
    }

    @Override
    public void setLiveProperty(House house, String regionName, String propertyId, String value) {
        Region region = require(house, regionName, "set_region_property");
        RegionProperty property = requireProperty(propertyId, "set_region_property");
        String raw = value == null ? "" : value.trim();
        if (raw.equalsIgnoreCase("saved")) {
            region.setLive(property, null);
        } else if (raw.equalsIgnoreCase(Region.LIVE_DEFAULT)) {
            region.setLive(property, Region.LIVE_DEFAULT);
        } else {
            try {
                region.setLive(property, property.normalize(raw));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("set_region_property on '" + region.name + "': " + e.getMessage(), e);
            }
        }
        RegionRuntime.refresh(house);
    }

    private static Region require(House house, String regionName, String action) {
        Region region = house == null ? null : house.regions().get(regionName);
        if (region == null) {
            throw new IllegalArgumentException(action + ": no region named '" + regionName + "' in this sandbox");
        }
        return region;
    }

    private static RegionProperty requireProperty(String id, String action) {
        RegionProperty property = RegionProperty.byId(id);
        if (property == null) {
            throw new IllegalArgumentException(action + ": no region property '" + id + "', try one of "
                    + String.join(", ", RegionProperty.ids()));
        }
        return property;
    }

    /** Active regions covering the point, highest priority first. */
    public List<Region> stackAt(House house, Point point) {
        List<Region> out = new ArrayList<>();
        for (Region region : ordered(house)) {
            if (region.active() && region.contains(point)) {
                out.add(region);
            }
        }
        return out;
    }

    /** The winning value of one property at a point, or null for Default. */
    public String effective(House house, Point point, RegionProperty property) {
        for (Region region : stackAt(house, point)) {
            String v = region.value(property);
            if (v != null) {
                return v;
            }
        }
        return null;
    }

    public Boolean toggleAt(House house, Point point, RegionProperty property) {
        return toggle(effective(house, point, property));
    }

    /**
     * The {@code PvpStyle.id()} the highest-priority covering region forces, or null. Resolved from the point alone, so
     * PvpService can call it without the movement runtime's state.
     */
    public String pvpStyleOverride(House house, Point point) {
        return effective(house, point, RegionProperty.COMBAT_STYLE);
    }

    private List<Region> ordered(House house) {
        if (house == null || house.regions() == null) {
            return List.of();
        }
        return house.regions().ordered();
    }
}
