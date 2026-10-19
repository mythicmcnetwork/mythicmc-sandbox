package com.mythicmc.sandboxmc.build.selection;

import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.history.ChangeContext;
import com.mythicmc.sandboxmc.build.history.builtin.*;
import com.mythicmc.sandboxmc.build.history.results.WorkChangeResult;
import com.mythicmc.sandboxmc.build.jobs.work.cuboid.*;
import com.mythicmc.sandboxmc.build.jobs.work.pasting.*;
import com.mythicmc.sandboxmc.build.patterns.impl.SingleBlockPattern;
import com.mythicmc.sandboxmc.build.selection.rendering.MaskOutline;
import com.mythicmc.sandboxmc.build.support.*;
import com.mythicmc.sandboxmc.build.support.io.*;
import com.mythicmc.sandboxmc.build.tools.impl.copypaste.settings.*;
import com.mythicmc.sandboxmc.build.tools.impl.move.MaskedMoveWork;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.instance.block.Block;
import net.minestom.server.world.DimensionType;
import net.kyori.adventure.nbt.CompoundBinaryTag;
import org.junit.jupiter.api.*;
import java.util.BitSet;
import static org.junit.jupiter.api.Assertions.*;

class IrregularSelectionTest {
    @BeforeAll static void boot() { MinecraftServer.init(); }
    private SelectionMask shape() { return new SelectionMask(new Vec(4, 4, 4), 2, 1, 2, new byte[]{7}); }
    private BoundingBox box() { return new BoundingBox(2, 1, 2, new Vec(4, 4, 4)); }
    private CreativeInstance world() {
        var world = new CreativeInstance(DimensionType.OVERWORLD, null);
        world.loadChunk(0, 0).join();
        return world;
    }
    @Test void fillReplaceAndUndoLeaveHolesAndTheirNbtUntouched() {
        var world = world();
        try {
            var marker = Block.CHEST.withNbt(CompoundBinaryTag.builder().putString("marker", "keep").build());
            world.setBlock(5, 4, 5, marker);
            var fill = new SetCuboidPatternWork(world, box(), new SingleBlockPattern(Block.GOLD_BLOCK), shape().intersect(null));
            assertTrue(fill.work(() -> true));
            assertEquals(Block.GOLD_BLOCK, world.getBlock(4, 4, 4));
            assertEquals(marker, world.getBlock(5, 4, 5));
            var change = (ApplyVolumeChange) fill.getChange();
            assertEquals(3, change.getAfter().count());
            ((WorkChangeResult) change.undo(new ChangeContext(null, null, world))).work().work(() -> true);
            assertEquals(Block.AIR, world.getBlock(4, 4, 4));
            assertEquals(marker, world.getBlock(5, 4, 5));
            ((WorkChangeResult) change.redo(new ChangeContext(null, null, world))).work().work(() -> true);
            var replace = new ReplaceWork(world, box(), (w,p,b) -> shape().contains(p) ? Block.DIAMOND_BLOCK : null);
            replace.work(() -> true);
            assertEquals(3, ((ApplyVolumeChange) replace.getChange()).getAfter().count());
            assertEquals(marker, world.getBlock(5, 4, 5));
        } finally { world.close(); }
    }
    @Test void sparseCopyPasteAndOverlappingCutPreserveUnselectedCells() {
        var world = world();
        try {
            for (int x=4;x<=5;x++) for(int z=4;z<=5;z++) world.setBlock(x,4,z,Block.STONE);
            var read = new ReadVolumeWork(world, box(), shape()::contains);
            read.work(() -> true);
            var volume = ((ReadVolumeChange) read.getChange()).getVolume();
            assertEquals(3, volume.count());
            assertNull(volume.getBlock(5,4,5));
            world.setBlock(9,4,5,Block.GOLD_BLOCK);
            var paste = new PastingWork(world, new Pasting(volume,null,new Vec(8,4,4),new Vec(8,4,4),
                    ClipRotation.ZERO,new ClipFlip(false,false,false),false,true,false));
            paste.work(() -> true);
            assertEquals(Block.STONE,world.getBlock(8,4,4));
            assertEquals(Block.GOLD_BLOCK,world.getBlock(9,4,5), "Missing cells must not paste air");
            var move = new MaskedMoveWork(world,volume,new Vec(1,0,0),null,false,true,true);
            move.work(() -> true);
            assertEquals(Block.AIR,world.getBlock(4,4,4));
            assertEquals(Block.AIR,world.getBlock(4,4,5));
            assertEquals(Block.STONE,world.getBlock(5,4,4), "Overlap belongs to destination");
            assertEquals(Block.STONE,world.getBlock(5,4,5), "Hole in source is not cut");
            ((WorkChangeResult)move.getChange().undo(new ChangeContext(null,null,world))).work().work(() -> true);
            assertEquals(Block.STONE,world.getBlock(4,4,4));
            assertEquals(Block.STONE,world.getBlock(5,4,5));
            assertEquals(Block.AIR,world.getBlock(6,4,4));
        } finally { world.close(); }
    }
    @Test void codecRetainsMaskAndReadsLegacyFollowedByMaskedSelection() throws Exception {
        var legacy = SelectionCuboidStorage.fromVec(new Vec(1,2,3),new Vec(4,5,6));
        var exact = new SelectionCuboidStorage(new StorageVec(shape().min()),new StorageVec(shape().max()),shape());
        var bytes = new java.io.ByteArrayOutputStream();
        var out = new MinecraftOutputStream(bytes);
        out.writeOptional(legacy.pos1(),StorageVec.CODEC); out.writeOptional(legacy.pos2(),StorageVec.CODEC);
        out.write(exact,SelectionCuboidStorage.CODEC);
        out.write(legacy,SelectionCuboidStorage.CODEC);
        var in = new MinecraftInputStream(bytes.toByteArray());
        assertEquals(legacy,in.read(SelectionCuboidStorage.CODEC));
        assertEquals(exact,in.read(SelectionCuboidStorage.CODEC));
        assertEquals(legacy,in.read(SelectionCuboidStorage.CODEC));
        assertEquals(0,in.available());
        var history = new SelectionChange(legacy,exact);
        var roundtrip = MinecraftInputStream.fromBytesSneaky(MinecraftOutputStream.toBytesSneaky(history,SelectionChange.CODEC),SelectionChange.CODEC);
        assertEquals(history.sizeInBytes(),roundtrip.sizeInBytes());
    }
    @Test void outlineFollowsConcaveShapeAndTranslationRetainsHole() {
        assertEquals(18,MaskOutline.contours(shape()).size());
        assertEquals(12,MaskOutline.contours(new SelectionMask(Vec.ZERO,2,1,2,new byte[]{15})).size());
        var shifted = shape().translated(new Vec(-20,2,10));
        assertTrue(shifted.contains(new Vec(-16,6,14)));
        assertFalse(shifted.contains(new Vec(-15,6,15)));
        byte[] copy=shape().packed(); copy[0]=0;
        assertEquals(3,shape().count());
    }
}
