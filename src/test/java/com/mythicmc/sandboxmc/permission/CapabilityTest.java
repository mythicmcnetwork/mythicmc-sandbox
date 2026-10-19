package com.mythicmc.sandboxmc.permission;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CapabilityTest {

    @Test
    void buildAllowsOwnerAndTrustedButNeverAVisitor() {
        assertTrue(Capability.BUILD.allows(Relationship.OWNER));
        assertTrue(Capability.BUILD.allows(Relationship.TRUSTED));
        assertFalse(Capability.BUILD.allows(Relationship.VISITOR));
        assertFalse(Capability.BUILD.allows(Relationship.NONE));
    }

    @Test
    void vanishIsOwnerOnlyAndNotGrantable() {
        assertTrue(Capability.VANISH.allows(Relationship.OWNER));
        assertFalse(Capability.VANISH.allows(Relationship.TRUSTED));
        assertFalse(Capability.VANISH.allows(Relationship.VISITOR));
        assertFalse(Capability.VANISH.grantable());
    }

    @Test
    void clearInventoryIsSelfScopedSoAllowedToEveryone() {
        for (Relationship r : List.of(Relationship.OWNER, Relationship.TRUSTED,
                Relationship.VISITOR, Relationship.NONE)) {
            assertTrue(Capability.CLEAR_INVENTORY.allows(r), "CLEAR_INVENTORY should allow " + r);
        }
        assertFalse(Capability.CLEAR_INVENTORY.grantable());
    }

    @Test
    void grantableSetIsExactlyTheDelegableCapabilities() {
        List<Capability> grantable = Capability.grantableValues();
        assertTrue(grantable.contains(Capability.BUILD));
        assertTrue(grantable.contains(Capability.WORLDEDIT));
        assertTrue(grantable.contains(Capability.CHANGE_GAMEMODE));
        assertTrue(grantable.contains(Capability.OPEN_MENU));
        assertTrue(grantable.contains(Capability.CONTAINERS));
        assertTrue(grantable.contains(Capability.NPCS));
        assertTrue(grantable.contains(Capability.DECOR));
        assertTrue(grantable.contains(Capability.SCRIPTING));
        assertTrue(grantable.contains(Capability.WORLD_SETTINGS));
        assertFalse(grantable.contains(Capability.VANISH));
        assertFalse(grantable.contains(Capability.CLEAR_INVENTORY));
        assertTrue(grantable.stream().allMatch(Capability::grantable));
    }

    @Test
    void delegableFeatureCapabilitiesNeverAllowAVisitor() {
        for (Capability c : List.of(Capability.CONTAINERS, Capability.NPCS, Capability.DECOR,
                Capability.SCRIPTING, Capability.WORLD_SETTINGS)) {
            assertTrue(c.allows(Relationship.OWNER), c + " should allow OWNER");
            assertTrue(c.allows(Relationship.TRUSTED), c + " should allow TRUSTED");
            assertFalse(c.allows(Relationship.VISITOR), c + " must refuse VISITOR");
            assertFalse(c.allows(Relationship.NONE), c + " must refuse NONE");
            assertTrue(c.grantable(), c + " should be member-grantable");
        }
    }

    @Test
    void adminIsNeverListedOnACapability() {
        // Admin is short-circuited in Access.can before policy is consulted, so it must never appear
        // in a capability's allowed set (that is what lets admin override visitor-preview correctly).
        for (Capability c : Capability.values()) {
            assertFalse(c.allows(Relationship.ADMIN), c + " must not list ADMIN in its policy");
        }
    }

    @Test
    void everyCapabilityHasAStableNonBlankNode() {
        for (Capability c : Capability.values()) {
            assertNotNull(c.node());
            assertFalse(c.node().isBlank(), c + " has a blank node");
        }
    }
}
