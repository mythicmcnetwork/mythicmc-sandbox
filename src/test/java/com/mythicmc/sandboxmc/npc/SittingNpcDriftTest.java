package com.mythicmc.sandboxmc.npc;

import com.mythicmc.sandboxmc.house.EntitySnapshot;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.EntityPose;
import net.minestom.server.entity.EntityType;
import net.minestom.server.instance.InstanceContainer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A sitting NPC rides a seat lifted {@code SIT_OFFSET_Y} above its feet and Minestom reports a passenger at its vehicle's
 * position, so {@code getPosition()} is the seat. Persisting or respawning from it re-adds the lift and the NPC climbs on
 * every reload. {@link Npc#groundPosition} strips it; a save/load round trip must be a fixed point.
 */
class SittingNpcDriftTest {

    private static final double GROUND_Y = 64.0;
    private static final double SIT_LIFT = 0.3; // Npc.SIT_OFFSET_Y

    @BeforeAll
    static void init() {
        try {
            MinecraftServer.init();
        } catch (IllegalStateException alreadyInitialised) {
            // another test class booted the server in this JVM
        }
    }

    @Test
    void aSittingNpcDoesNotClimbAcrossSaveAndLoad() {
        InstanceContainer instance = MinecraftServer.getInstanceManager().createInstanceContainer();
        Pos ground = new Pos(0.5, GROUND_Y, 0.5);

        Npc npc = new Npc(EntityType.PLAYER);
        npc.setInstance(instance, ground).join();
        npc.pose(EntityPose.SITTING);

        // Riding the seat, the raw position is the vehicle's (lift plus Minestom's passenger offset), well above the feet.
        assertNotNull(npc.getVehicle(), "sitting mounts the NPC on its seat");
        assertTrue(npc.getPosition().y() > GROUND_Y + SIT_LIFT,
                "a passenger reports its vehicle's position, well above the feet: " + npc.getPosition().y());
        assertEquals(GROUND_Y, npc.groundPosition().y(), 1e-6, "groundPosition strips the seat lift");

        EntitySnapshot saved = EntitySnapshot.of(npc);
        assertEquals(GROUND_Y, saved.position().y(), 1e-6, "the save records the feet, not the seat");

        double y = saved.position().y();
        for (int cycle = 0; cycle < 2; cycle++) {
            Npc reloaded = (Npc) saved.toEntity();
            reloaded.setInstance(instance, saved.position()).join();
            saved = EntitySnapshot.of(reloaded);
            assertEquals(y, saved.position().y(), 1e-6, "reload cycle " + cycle + " moved the NPC");
            assertEquals(EntityPose.SITTING.name(), poseOf(saved), "it is still sitting after the reload");
        }
    }

    @Test
    void respawningASittingNpcKeepsItOnTheGround() {
        InstanceContainer instance = MinecraftServer.getInstanceManager().createInstanceContainer();
        Npc npc = new Npc(EntityType.PLAYER);
        npc.setInstance(instance, new Pos(0.5, GROUND_Y, 0.5)).join();
        npc.pose(EntityPose.SITTING);

        Npc respawned = npc.respawn();
        assertEquals(GROUND_Y, respawned.groundPosition().y(), 1e-6, "respawn kept the NPC on the ground");
    }

    private static String poseOf(EntitySnapshot snapshot) {
        return snapshot.npc().pose();
    }
}
