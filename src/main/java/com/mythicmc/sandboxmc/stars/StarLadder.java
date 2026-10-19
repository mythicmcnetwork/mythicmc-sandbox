package com.mythicmc.sandboxmc.stars;

/**
 * The Sandbox Stars economy in one place.
 */
public final class StarLadder {

    private StarLadder() {
    }

    // Plot edge in blocks per tier; tier 0 is the 500x500 starter. Anchored at the origin so the centre spawn stays on grass.
    public static final int[] TIER_SIZES = {500, 625, 750, 875, 1000};
    // Banked stars to step from tier i to tier i+1. One shorter than TIER_SIZES (the top tier can't grow).
    public static final int[] UPGRADE_COST = {25, 50, 100, 200};

    // Stars an owner earns per brand-new distinct visitor (the guestbook reports a visitor as new once).
    public static final int VISIT_REWARD = 1;
    // Featuring: personal stars buy a /browse top spot; buying again while featured extends from the current expiry.
    public static final int FEATURE_COST = 20;
    public static final long FEATURE_DURATION_MS = 3L * 24 * 60 * 60 * 1000;

    public static int maxTier() {
        return TIER_SIZES.length - 1;
    }

    public static int sizeForTier(int tier) {
        int clamped = Math.max(0, Math.min(maxTier(), tier));
        return TIER_SIZES[clamped];
    }

    public static boolean canUpgrade(int tier) {
        return tier < maxTier();
    }

    public static int costToUpgrade(int tier) {
        if (!canUpgrade(tier)) {
            return -1;
        }
        return UPGRADE_COST[Math.max(0, tier)];
    }
}
