package com.mythicmc.sandboxmc.build.tools.impl.selection.magic;

import com.mythicmc.sandboxmc.build.selection.SelectionMask;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.instance.block.Block;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ConnectedSelectionScanTest {
    @BeforeAll static void init() { MinecraftServer.init(); }
    static boolean spheres(int x,int y,int z) {
        for(int i=0;i<10;i++) {
            int radius=6+i%3, xx=x-i*9, yy=y-12-i%2*3;
            if(xx*xx+yy*yy+z*z<=radius*radius) return true;
        }
        return false;
    }
    static Block scene(int x,int y,int z) {
        if(y<=0) return y==0 ? Block.GRASS_BLOCK : Block.DIRT;
        if(spheres(x,y,z) || (x==0 && z==0 && y<=12)) return Block.STONE;
        if(x==40 && y==2 && z==25) return Block.STONE; // disconnected distractor
        return Block.AIR;
    }
    static SelectionMask finish(ConnectedSelectionScan scan) {
        for(int i=0;i<10000 && !scan.complete();i++) scan.advance(2048,Long.MAX_VALUE);
        assertTrue(scan.complete());
        return scan.result();
    }
    @Test void oneClickFindsEveryLobeAcrossChunkBoundaries() {
        var left=finish(new ConnectedSelectionScan(ConnectedSelectionScanTest::scene,new Vec(0,12,0),-64));
        var right=finish(new ConnectedSelectionScan(ConnectedSelectionScanTest::scene,new Vec(81,15,0),-64));
        assertEquals(left,right,"Clicking either end must select the same complete structure");
        int expected=0;
        for(int x=-9;x<=90;x++) for(int y=1;y<=26;y++) for(int z=-9;z<=9;z++) {
            boolean belongs=spheres(x,y,z) || (x==0 && z==0 && y<=12);
            assertEquals(belongs,left.contains(new Vec(x,y,z)),x+","+y+","+z);
            if(belongs) expected++;
        }
        assertEquals(expected,left.count());
        assertTrue(left.sizeX()>64);
        assertFalse(left.contains(new Vec(40,2,25)));
        assertFalse(left.contains(Vec.ZERO));
    }
    @Test void unloadedChunkRetryDoesNotLoseThePendingCell() {
        boolean[] loaded={false};
        var scan=new ConnectedSelectionScan((x,y,z)-> {
            if(x>=32 && y>0 && !loaded[0]) throw new IllegalStateException("load chunk");
            return y==0 ? Block.GRASS_BLOCK : y==1 && z==0 && x>=0 && x<=100 ? Block.STONE : Block.AIR;
        },new Vec(0,1,0),-64);
        assertThrows(IllegalStateException.class,()->scan.advance(100000,Long.MAX_VALUE));
        loaded[0]=true;
        assertEquals(101,finish(scan).count());
    }
    @Test void budgetNeverExposesPartialMask() {
        var scan=new ConnectedSelectionScan(ConnectedSelectionScanTest::scene,new Vec(0,12,0),-64);
        scan.advance(1,Long.MAX_VALUE);
        assertFalse(scan.complete());
        assertThrows(IllegalStateException.class,scan::result);
    }
    @Test void diagonalConnectionsAndHolesArePreserved() {
        var mask=finish(new ConnectedSelectionScan((x,y,z)->y==0?Block.GRASS_BLOCK:
                x==y && y==z && y>=1 && y<=100?Block.STONE:Block.AIR,new Vec(1,1,1),-64));
        assertEquals(100,mask.count());
        assertFalse(mask.contains(new Vec(20,21,20)));
        var storage = new com.mythicmc.sandboxmc.build.support.SelectionCuboidStorage(
                new com.mythicmc.sandboxmc.build.support.StorageVec(mask.min()),
                new com.mythicmc.sandboxmc.build.support.StorageVec(mask.max()),mask);
        var bytes=com.mythicmc.sandboxmc.build.support.io.MinecraftOutputStream.toBytesSneaky(storage,
                com.mythicmc.sandboxmc.build.support.SelectionCuboidStorage.CODEC);
        assertTrue(bytes.length>32768,"New masks must exceed the old 64-cube storage limit");
        assertEquals(storage,com.mythicmc.sandboxmc.build.support.io.MinecraftInputStream.fromBytesSneaky(bytes,
                com.mythicmc.sandboxmc.build.support.SelectionCuboidStorage.CODEC));
    }
    @Test void detailedTreeOnSlopingGroundStopsAtEveryTerrainHeight() {
        java.util.Map<Vec,Block> tree=new java.util.HashMap<>();
        for(int y=6;y<=11;y++) tree.put(new Vec(0,y,0),Block.OAK_FENCE.withProperty("north","true"));
        for(int x=-3;x<=3;x++) tree.put(new Vec(x,11,0),Block.OAK_FENCE);
        for(int x=-4;x<=4;x++) for(int z=-2;z<=2;z++) {
            tree.put(new Vec(x,12,z),Block.OAK_LEAVES.withProperty("persistent","true"));
            if((x+z)%2==0) tree.put(new Vec(x,13,z),Block.POPPY);
        }
        // Builders top leaves with a lone upper half of tall grass or a sunflower.
        tree.put(new Vec(-3,13,0),Block.TALL_GRASS.withProperty("half","upper"));
        tree.put(new Vec(3,13,0),Block.SUNFLOWER.withProperty("half","upper"));
        tree.put(new Vec(-4,13,-1),Block.SHORT_GRASS);
        // A low branch below the raised soil on the uphill side must not be clipped.
        tree.put(new Vec(-1,6,0),Block.OAK_FENCE);
        int[] reads={0};
        ConnectedSelectionScan.Source source=(x,y,z)-> {
            reads[0]++;
            Block detail=tree.get(new Vec(x,y,z));
            if(detail!=null) return detail;
            int ground=5+Math.floorDiv(x,2);
            if(x==1 && z==1 && y==ground+1) return Block.SHORT_GRASS; // grass on the ground beside the trunk
            return y<=ground ? (y==ground?Block.GRASS_BLOCK:Block.DIRT) : Block.AIR;
        };
        var trunk=finish(new ConnectedSelectionScan(source,new Vec(0,7,0),-64));
        assertTrue(reads[0]<3000,"A small tree must not scan broad ground layers");
        var flower=finish(new ConnectedSelectionScan(source,new Vec(0,13,0),-64));
        assertEquals(trunk,flower);
        assertEquals(tree.size(),trunk.count());
        tree.keySet().forEach(position->assertTrue(trunk.contains(position)));
        assertFalse(trunk.contains(new Vec(1,6,1)));
    }
    @Test void floatingDecorationDoesNotSearchDownToWorldBottom() {
        int[] reads={0};
        var mask=finish(new ConnectedSelectionScan((x,y,z)-> {
            reads[0]++;
            assertTrue(Math.abs(x)<=1 && Math.abs(z)<=1 && y>=199 && y<=201);
            return x==0 && y==200 && z==0?Block.LANTERN:Block.AIR;
        },new Vec(0,200,0),-64));
        assertEquals(1,mask.count());
        assertEquals(27,reads[0]);
    }
    @Test void terrainClickIsRejectedAndFlowingWaterCannotJoinStructure() {
        var ground=new ConnectedSelectionScan((x,y,z)->Block.DIRT,Vec.ZERO,-64);
        assertThrows(IllegalStateException.class,()->finish(ground));
        var mask=finish(new ConnectedSelectionScan((x,y,z)->x==0 && y==1 && z==0 ? Block.STONE :
                Block.WATER.withProperty("level","3"),new Vec(0,1,0),-64));
        assertEquals(1,mask.count());
    }
    private record LampFixture(int[] origin,int[] size,String[] palette,int[] cells) {}
    @Test void actualGreeceLampCannotEscapeThroughGrassIntoNearbyBuilds() throws Exception {
        LampFixture fixture;
        try(var stream=getClass().getResourceAsStream("/magic-selection/greece-lamp.json")) {
            assertNotNull(stream);
            fixture=new com.google.gson.Gson().fromJson(new java.io.InputStreamReader(stream,
                    java.nio.charset.StandardCharsets.UTF_8),LampFixture.class);
        }
        Block[] palette=java.util.Arrays.stream(fixture.palette()).map(Block::fromKey).toArray(Block[]::new);
        int[] reads={0};
        ConnectedSelectionScan.Source source=(x,y,z)-> {
            reads[0]++;
            int xx=x-fixture.origin()[0], yy=y-fixture.origin()[1], zz=z-fixture.origin()[2];
            assertTrue(xx>=0 && xx<13 && yy>=0 && yy<14 && zz>=0 && zz<13,
                    "Scan escaped the real lamp neighborhood: "+x+","+y+","+z);
            return palette[fixture.cells()[(xx*14+yy)*13+zz]];
        };
        var mask=finish(new ConnectedSelectionScan(source,new Vec(-20,85,-283),-64));
        assertEquals(40,mask.count());
        assertTrue(reads[0]<1000,"Small lamp should finish in a small scan");
        assertEquals(mask,finish(new ConnectedSelectionScan(source,new Vec(-20,84,-283),-64)));
        assertFalse(mask.contains(new Vec(-19,82,-282)),"Adjacent grass is not part of the lamp");
        assertFalse(mask.contains(new Vec(-16,82,-282)),"Nearby birch decoration is not part of the lamp");
    }
    @Test void groundFlowersCannotBridgeButFlowersOnLeavesRemainIncluded() {
        var mask=finish(new ConnectedSelectionScan((x,y,z)-> {
            if(y==0)return Block.GRASS_BLOCK;
            if(x==0 && z==0 && y==1)return Block.OAK_FENCE;
            if(x==0 && z==0 && y==2)return Block.OAK_LEAVES;
            if(x==0 && z==0 && y==3)return Block.POPPY;
            if(x>=1 && x<=10 && z==0 && y==1)return Block.POPPY;
            if(x==11 && z==0 && y==1)return Block.STONE;
            return Block.AIR;
        },new Vec(0,1,0),-64));
        assertEquals(3,mask.count());
        assertTrue(mask.contains(new Vec(0,3,0)));
    }
    @Test void displayFloorDoesNotJoinRocksAndSnowRemainsSelected() {
        for (Block floor : new Block[]{Block.LIGHT_GRAY_CONCRETE, Block.STONE, Block.TERRACOTTA, Block.SNOW_BLOCK}) {
            int[] reads = {0};
            ConnectedSelectionScan.Source source = (x,y,z) -> {
                reads[0]++;
                if (y <= 0) return (x % 16 == 0 || z % 16 == 0) ? Block.GRAY_CONCRETE : floor;
                if (Math.abs(x) <= 5 && Math.abs(z) <= 5 && y <= 8)
                    return y == 8 ? Block.SNOW_BLOCK : Block.STONE;
                if (x >= 12 && x <= 20 && Math.abs(z) <= 4 && y <= 7) return Block.STONE;
                return Block.AIR;
            };
            var mask = finish(new ConnectedSelectionScan(source, new Vec(5,4,0), -64));
            assertEquals(11*11*8, mask.count(), floor.name());
            assertFalse(mask.contains(Vec.ZERO));
            assertFalse(mask.contains(new Vec(12,1,0)));
            assertTrue(mask.contains(new Vec(0,8,0)));
            assertTrue(reads[0] < 15000, "A display rock must not scan the world");
            assertEquals(mask, finish(new ConnectedSelectionScan(source,new Vec(0,8,0),-64)));
            assertEquals(mask, finish(new ConnectedSelectionScan(source,new Vec(5,1,0),-64)));
        }
    }
    @Test void floorProbeRetriesMissingChunkBeforeCommittingItsDecision() {
        boolean[] loaded = {false};
        var scan = new ConnectedSelectionScan((x,y,z) -> {
            if (Math.abs(x) >= 16 && !loaded[0]) throw new IllegalStateException("load chunk");
            if (y <= 0) return Block.STONE;
            return x == 0 && z == 0 && y <= 3 ? Block.SNOW_BLOCK : Block.AIR;
        }, new Vec(0,2,0), -64);
        assertThrows(IllegalStateException.class, () -> scan.advance(100000,Long.MAX_VALUE));
        loaded[0] = true;
        assertEquals(3, finish(scan).count());
    }
    @Test void broadSolidInteriorIsNotAnExposedFloor() {
        var mask = finish(new ConnectedSelectionScan((x,y,z) -> {
            if (y == 0) return Block.GRASS_BLOCK;
            return Math.abs(x) <= 26 && Math.abs(z) <= 26 && y >= 1 && y <= 4 ? Block.STONE : Block.AIR;
        },new Vec(0,4,0),-64));
        assertEquals(53*53*4,mask.count());
    }

    @Test void denselyPackedDisplayYardStillRecognizesFloor() {
        ConnectedSelectionScan.Source source = (x,y,z) -> {
            if (y <= 0) return x % 16 == 0 || z % 16 == 0 ? Block.GRAY_CONCRETE : Block.LIGHT_GRAY_CONCRETE;
            int localX = Math.floorMod(x+6,16)-6, localZ = Math.floorMod(z+6,16)-6;
            return Math.abs(localX) <= 5 && Math.abs(localZ) <= 5 && y <= 8 ? Block.STONE : Block.AIR;
        };
        var mask = finish(new ConnectedSelectionScan(source,new Vec(5,4,0),-64));
        assertEquals(11*11*8,mask.count());
        assertEquals(new Vec(-5,1,-5),mask.min());
        assertEquals(new Vec(5,8,5),mask.max());
    }

    @Test void canopyTouchingAWallDiagonallyStaysSeparate() {
        ConnectedSelectionScan.Source source=(x,y,z)-> {
            if(y<=0) return Block.GRASS_BLOCK;
            if(x==0 && z==0 && y<=6) return Block.OAK_LOG;
            if(Math.abs(x)<=2 && Math.abs(z)<=2 && y>=5 && y<=7) return Block.OAK_LEAVES;
            if(x==3 && z==3 && y>=1 && y<=8) return Block.STONE_BRICKS; // wall corner, diagonal to the canopy
            if(x>=3 && x<=10 && z==3 && y>=1 && y<=8) return Block.STONE_BRICKS;
            return Block.AIR;
        };
        var tree=finish(new ConnectedSelectionScan(source,new Vec(0,3,0),-64));
        assertEquals(6+5*5*3-2,tree.count());
        assertFalse(tree.contains(new Vec(3,6,3)));
        var wall=finish(new ConnectedSelectionScan(source,new Vec(5,4,3),-64));
        assertEquals(8*8,wall.count());
        assertFalse(wall.contains(new Vec(2,6,2)));
    }
    @Test void faceContactStillJoinsTreeMaterialToItsSupport() {
        var mask=finish(new ConnectedSelectionScan((x,y,z)->y<=0?Block.GRASS_BLOCK:
                x==0 && z==0 && y==1?Block.STONE_BRICKS:x==0 && z==0 && y<=4?Block.OAK_LOG:Block.AIR,
                new Vec(0,4,0),-64));
        assertEquals(4,mask.count());
    }
    @Test void pavingOnTheGroundDoesNotJoinTreeToBuildings() {
        ConnectedSelectionScan.Source source=(x,y,z)-> {
            if(y<0) return Block.DIRT;
            if(y==0) return Math.abs(z)<=1 ? Block.STONE_BRICKS : Block.GRASS_BLOCK; // path along x
            if(y==1 && Math.abs(z)<=1 && x%7==0) return Block.STONE_BRICK_SLAB; // stepping caps
            if(x==0 && z==2 && y>=1 && y<=6) return Block.OAK_LOG;
            if(Math.abs(x)<=1 && z>=1 && z<=3 && y==6) return Block.OAK_LEAVES;
            if(x>=4 && x<=8 && z==-2 && y>=1 && y<=5) return Block.BRICKS; // building beside the path
            return Block.AIR;
        };
        var tree=finish(new ConnectedSelectionScan(source,new Vec(0,4,2),-64));
        assertEquals(5+9,tree.count());
        assertFalse(tree.contains(new Vec(0,0,1)));
        assertFalse(tree.contains(new Vec(5,3,-2)));
    }
    @Test void structureWiderThanTheReachFailsFast() {
        int[] reads={0};
        var scan=new ConnectedSelectionScan((x,y,z)-> {
            reads[0]++;
            return y<=0 ? Block.GRASS_BLOCK : y==1 && z==0 ? Block.STONE : Block.AIR;
        },new Vec(0,1,0),-64);
        var error=assertThrows(IllegalStateException.class,()->finish(scan));
        assertTrue(error.getMessage().contains("joined to nearby builds"));
        assertTrue(reads[0]<20_000,"Reach failure must not crawl the whole structure: "+reads[0]);
    }

    @Test void canopyTouchingARockPillarOrCliffStaysSeparate() {
        // The real case: a canopy face-touching an andesite pillar, a trunk against a terracotta cliff.
        ConnectedSelectionScan.Source source=(x,y,z)-> {
            if(y<=0) return Block.GRASS_BLOCK;
            if(x==0 && z==0 && y<=6) return Block.OAK_WOOD;
            if(Math.abs(x)<=2 && Math.abs(z)<=2 && y>=5 && y<=7) return Block.BIRCH_LEAVES;
            if(x==3 && z==0 && y>=1 && y<=9) return Block.ANDESITE;            // pillar touching the canopy's face
            if(x==-1 && z==0 && y>=1 && y<=3) return Block.TERRACOTTA;         // cliff against the trunk
            if(x==-1 && z==0 && y==4) return Block.COBBLESTONE_STAIRS;
            return Block.AIR;
        };
        var tree=finish(new ConnectedSelectionScan(source,new Vec(0,3,0),-64));
        assertEquals(6+5*5*3-2,tree.count());
        assertFalse(tree.contains(new Vec(3,6,0)));
        assertFalse(tree.contains(new Vec(-1,2,0)));
        var pillar=finish(new ConnectedSelectionScan(source,new Vec(3,4,0),-64));
        assertEquals(9,pillar.count());
    }
    private record AreaFixture(int[] origin,int[] size,int[] click,String[] palette,int[] cells) {}
    @Test void actualBadlandsTreeDoesNotSwallowTheAndesitePillarBesideIt() throws Exception {
        // Saved by a 👎 on the build server: the rules took 379 blocks of a neighbouring andesite pillar.
        AreaFixture area;
        try(var stream=getClass().getResourceAsStream("/magic-selection/badlands-tree-andesite.json")) {
            area=new com.google.gson.Gson().fromJson(new java.io.InputStreamReader(stream,
                    java.nio.charset.StandardCharsets.UTF_8),AreaFixture.class);
        }
        Block[] palette=java.util.Arrays.stream(area.palette()).map(Block::fromState).toArray(Block[]::new);
        int[] o=area.origin(), n=area.size();
        ConnectedSelectionScan.Source source=(x,y,z)-> {
            int xx=x-o[0], yy=y-o[1], zz=z-o[2];
            if(xx<0 || yy<0 || zz<0 || xx>=n[0] || yy>=n[1] || zz>=n[2]) return Block.AIR;
            return palette[area.cells()[(xx*n[1]+yy)*n[2]+zz]];
        };
        var mask=finish(new ConnectedSelectionScan(source,
                new Vec(o[0]+area.click()[0],o[1]+area.click()[1],o[2]+area.click()[2]),-64));
        java.util.Map<String,Integer> taken=new java.util.TreeMap<>();
        for(int x=0;x<n[0];x++) for(int y=0;y<n[1];y++) for(int z=0;z<n[2];z++)
            if(mask.contains(new Vec(o[0]+x,o[1]+y,o[2]+z)))
                taken.merge(palette[area.cells()[(x*n[1]+y)*n[2]+z]].name(),1,Integer::sum);
        assertNull(taken.get("minecraft:andesite"),"The pillar must stay out: "+taken);
        assertTrue(taken.getOrDefault("minecraft:oak_wood",0)>=19,"The trunk must stay in: "+taken);
        assertTrue(taken.getOrDefault("minecraft:birch_leaves",0)>=200,"The canopy must stay in: "+taken);
    }
}
