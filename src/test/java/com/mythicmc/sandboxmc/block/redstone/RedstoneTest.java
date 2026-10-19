package com.mythicmc.sandboxmc.block.redstone;

import com.mythicmc.sandboxmc.support.ScopeTestPlayer;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.EntityCreature;
import net.minestom.server.entity.EntityType;
import net.minestom.server.event.Event;
import net.minestom.server.event.EventNode;
import net.minestom.server.instance.DynamicChunk;
import net.minestom.server.instance.InstanceContainer;
import net.minestom.server.instance.block.Block;
import net.minestom.server.world.DimensionType;
import org.junit.jupiter.api.*;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

/** Arcade's RedstoneTest scenarios without TNT, plus the sandbox gates: circuits off, nobody inside, the cap. */
class RedstoneTest {
    private InstanceContainer world;
    private PlotRedstone plot;
    private EventNode<Event> node;
    private final AtomicBoolean circuits = new AtomicBoolean(true);
    private final AtomicBoolean awake = new AtomicBoolean(true);

    @BeforeAll static void initialize() {
        try { MinecraftServer.init(); } catch (IllegalStateException alreadyInitialized) { }
    }
    @BeforeEach void createWorld() {
        world = MinecraftServer.getInstanceManager().createInstanceContainer(DimensionType.OVERWORLD);
        world.setChunkSupplier(DynamicChunk::new);
        plot = new PlotRedstone(world, null, awake::get, circuits::get);
        node = Redstone.node(instance -> instance == world ? plot : null);
        MinecraftServer.getGlobalEventHandler().addChild(node);
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) world.loadChunk(x, z).join();
    }
    @AfterEach void cleanup() {
        MinecraftServer.getGlobalEventHandler().removeChild(node);
        world.getEntities().forEach(Entity::remove);
        MinecraftServer.getInstanceManager().unregisterInstance(world);
    }
    private void tick(int count) { for (int i = 0; i < count; i++) plot.tick(); }
    private String property(int x, int y, int z, String name) { return world.getBlock(x, y, z).getProperty(name); }

    @Test void dustAttenuatesAndTurnsOff() {
        world.setBlock(0, 40, 0, Block.REDSTONE_BLOCK);
        for (int x = 1; x <= 16; x++) world.setBlock(x, 40, 0, Block.REDSTONE_WIRE);
        tick(2);
        assertEquals("15", property(1, 40, 0, "power"));
        assertEquals("1", property(15, 40, 0, "power"));
        assertEquals("0", property(16, 40, 0, "power"));
        world.setBlock(0, 40, 0, Block.AIR);
        tick(2);
        for (int x = 1; x <= 16; x++) assertEquals("0", property(x, 40, 0, "power"));
    }

    @Test void leverConductsThroughStoneButNotGlass() {
        world.setBlock(0, 40, 0, Block.LEVER.withProperty("face", "wall").withProperty("facing", "west").withProperty("powered", "true"));
        world.setBlock(1, 40, 0, Block.STONE);
        world.setBlock(2, 40, 0, Block.IRON_TRAPDOOR);
        tick(2);
        assertEquals("true", property(2, 40, 0, "open"));
        world.setBlock(1, 40, 0, Block.GLASS); tick(2);
        assertEquals("false", property(2, 40, 0, "open"));
    }

    @Test void stickyPistonPushesAndPullsButNotBedrockOrContainers() {
        world.setBlock(0, 40, 0, Block.STICKY_PISTON.withProperty("facing", "east"));
        world.setBlock(1, 40, 0, Block.STONE);
        world.setBlock(0, 40, 1, Block.REDSTONE_BLOCK); tick(2);
        assertTrue(world.getBlock(1, 40, 0).compare(Block.PISTON_HEAD));
        assertTrue(world.getBlock(2, 40, 0).compare(Block.STONE));
        world.setBlock(0, 40, 1, Block.AIR); tick(2);
        assertTrue(world.getBlock(1, 40, 0).compare(Block.STONE));
        assertTrue(world.getBlock(2, 40, 0).isAir());
        world.setBlock(1, 40, 0, Block.BEDROCK);
        world.setBlock(0, 40, 1, Block.REDSTONE_BLOCK); tick(2);
        assertEquals("false", property(0, 40, 0, "extended"));
        world.setBlock(1, 40, 0, Block.CHEST); tick(2);
        assertTrue(world.getBlock(1, 40, 0).compare(Block.CHEST));
        assertEquals("false", property(0, 40, 0, "extended"));
    }

    @Test void pistonHasTwelveBlockLimit() {
        world.setBlock(0, 40, 0, Block.PISTON.withProperty("facing", "east"));
        for (int i = 1; i <= 13; i++) world.setBlock(i, 40, 0, Block.STONE);
        world.setBlock(0, 40, 1, Block.REDSTONE_BLOCK); tick(2);
        assertEquals("false", property(0, 40, 0, "extended"));
        world.setBlock(13, 40, 0, Block.AIR); tick(2);
        assertEquals("true", property(0, 40, 0, "extended"));
        assertTrue(world.getBlock(13, 40, 0).compare(Block.STONE));
    }

    @Test void pushedThingsThatWouldPopOffBreakWithoutDropping() {
        world.setBlock(0, 40, 0, Block.PISTON.withProperty("facing", "east"));
        world.setBlock(1, 40, 0, Block.STONE);
        world.setBlock(2, 40, 0, Block.TORCH);
        world.setBlock(0, 40, 1, Block.REDSTONE_BLOCK); tick(2);
        assertTrue(world.getBlock(2, 40, 0).compare(Block.STONE));
        assertTrue(world.getEntities().stream().noneMatch(e -> e.getEntityType() == EntityType.ITEM));
    }

    @Test void tntIsNotPartOfTheNetwork() {
        world.setBlock(0, 40, 0, Block.TNT);
        world.setBlock(1, 40, 0, Block.REDSTONE_BLOCK); tick(3);
        assertTrue(world.getBlock(0, 40, 0).compare(Block.TNT));
        assertTrue(world.getEntities().isEmpty());
    }

    @Test void repeaterDelaysAndRegeneratesStrength() {
        world.setBlock(0, 40, 0, Block.REDSTONE_BLOCK);
        world.setBlock(1, 40, 0, Block.REPEATER.withProperty("facing", "west").withProperty("delay", "2"));
        world.setBlock(2, 40, 0, Block.REDSTONE_WIRE);
        tick(2);
        assertEquals("false", property(1, 40, 0, "powered"));
        tick(5);
        assertEquals("true", property(1, 40, 0, "powered"));
        assertEquals("15", property(2, 40, 0, "power"));
    }

    @Test void pressedButtonOpensATrapdoorAndPopsBack() {
        var player = new ScopeTestPlayer(world);
        var at = new BlockVec(10, 40, 8);
        world.setBlock(at, Block.STONE_BUTTON.withProperty("face", "floor"));
        world.setBlock(11, 40, 8, Block.IRON_TRAPDOOR);
        plot.click(player, at, world.getBlock(at));
        tick(2);
        assertEquals("true", property(11, 40, 8, "open"));
        tick(20);
        assertEquals("false", property(10, 40, 8, "powered"));
        tick(2);
        assertEquals("false", property(11, 40, 8, "open"));
    }

    @Test void observerPulsesAndTorchInverts() {
        world.setBlock(5, 40, 5, Block.OBSERVER.withProperty("facing", "west"));
        world.setBlock(6, 40, 5, Block.REDSTONE_WIRE); tick(2);
        world.setBlock(4, 40, 5, Block.STONE); tick(3);
        assertEquals("true", property(5, 40, 5, "powered"));
        assertEquals("15", property(6, 40, 5, "power"));
        tick(3);
        assertEquals("false", property(5, 40, 5, "powered"));
        world.setBlock(10, 40, 5, Block.STONE);
        world.setBlock(10, 41, 5, Block.REDSTONE_TORCH);
        world.setBlock(9, 40, 5, Block.LEVER.withProperty("face", "wall").withProperty("facing", "west").withProperty("powered", "true"));
        tick(4);
        assertEquals("false", property(10, 41, 5, "lit"));
        world.setBlock(9, 40, 5, Block.AIR); tick(4);
        assertEquals("true", property(10, 41, 5, "lit"));
    }

    @Test void slimeDragsItsAssemblyButNotHoney() {
        world.setBlock(4, 45, 4, Block.STICKY_PISTON.withProperty("facing", "east"));
        world.setBlock(5, 45, 4, Block.SLIME_BLOCK);
        world.setBlock(5, 45, 5, Block.STONE);
        world.setBlock(5, 45, 3, Block.HONEY_BLOCK);
        world.setBlock(4, 45, 5, Block.REDSTONE_BLOCK); tick(2);
        assertTrue(world.getBlock(6, 45, 4).compare(Block.SLIME_BLOCK));
        assertTrue(world.getBlock(6, 45, 5).compare(Block.STONE));
        assertTrue(world.getBlock(5, 45, 3).compare(Block.HONEY_BLOCK));
        world.setBlock(4, 45, 5, Block.AIR); tick(2);
        assertTrue(world.getBlock(5, 45, 4).compare(Block.SLIME_BLOCK));
        assertTrue(world.getBlock(5, 45, 5).compare(Block.STONE));
    }

    @Test void circuitsWaitForTheGameruleAndForSomeoneInside() {
        circuits.set(false);
        world.setBlock(5, 40, 5, Block.PISTON.withProperty("facing", "east"));
        world.setBlock(5, 40, 6, Block.REDSTONE_BLOCK); tick(4);
        assertEquals("false", property(5, 40, 5, "extended"));
        circuits.set(true);
        awake.set(false); tick(4);
        assertEquals("false", property(5, 40, 5, "extended"));
        awake.set(true); tick(2);
        assertEquals("true", property(5, 40, 5, "extended"));
    }

    @Test void buttonsStillClickWithCircuitsOff() {
        circuits.set(false);
        var at = new BlockVec(3, 40, 3);
        world.setBlock(at, Block.OAK_BUTTON.withProperty("face", "floor"));
        plot.click(new ScopeTestPlayer(world), at, world.getBlock(at));
        tick(1);
        assertEquals("true", property(3, 40, 3, "powered"));
        tick(30);
        assertEquals("false", property(3, 40, 3, "powered"));
    }

    @Test void plateIsPressedWhileSomethingStandsOnIt() {
        world.setBlock(2, 40, 2, Block.OAK_PRESSURE_PLATE);
        world.setBlock(3, 40, 2, Block.IRON_DOOR.withProperty("half", "lower").withProperty("facing", "east"));
        world.setBlock(3, 41, 2, Block.IRON_DOOR.withProperty("half", "upper").withProperty("facing", "east"));
        var zombie = new EntityCreature(EntityType.ZOMBIE);
        zombie.setInstance(world, new Pos(2.5, 40, 2.5)).join();
        tick(2);
        assertEquals("true", property(2, 40, 2, "powered"));
        assertEquals("true", property(3, 40, 2, "open"));
        assertEquals("true", property(3, 41, 2, "open"));
        zombie.remove();
        tick(12);
        assertEquals("false", property(2, 40, 2, "powered"));
        assertEquals("false", property(3, 41, 2, "open"));
    }

    @Test void loadingAChunkFindsItsCircuits() {
        world.setBlock(1, 40, 1, Block.REDSTONE_WIRE);
        world.setBlock(2, 40, 1, Block.STONE);
        world.setBlock(3, 40, 1, Block.LEVER.withProperty("face", "floor"));
        var found = Redstone.scan(world.getChunk(0, 0));
        assertEquals(2, found.size());
        assertTrue(found.contains(new BlockVec(1, 40, 1)));
        assertTrue(found.contains(new BlockVec(3, 40, 1)));
    }

    @Test void aPlotStopsTrackingAtTheCap() {
        int placed = 0;
        for (int y = 0; placed <= PowerNet.MAX_TRACKED; y++)
            for (int x = 0; x < 16 && placed <= PowerNet.MAX_TRACKED; x++)
                for (int z = 0; z < 16 && placed <= PowerNet.MAX_TRACKED; z++, placed++)
                    world.setBlock(x, 10 + y, z, Block.REDSTONE_BLOCK);
        tick(1);
        assertEquals(PowerNet.MAX_TRACKED, plot.tracked());
    }
}
