package com.mythicmc.sandboxmc.boot;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.block.BannerPatternPlacement;
import com.mythicmc.sandboxmc.block.BlockEdits;
import com.mythicmc.sandboxmc.block.BlockEntityRepair;
import com.mythicmc.sandboxmc.block.BlockEntityVisibility;
import com.mythicmc.sandboxmc.block.BlockGravity;
import com.mythicmc.sandboxmc.block.CampfireDouse;
import com.mythicmc.sandboxmc.block.CauldronInteraction;
import com.mythicmc.sandboxmc.block.ContainerBlocks;
import com.mythicmc.sandboxmc.block.CopperChestPlacement;
import com.mythicmc.sandboxmc.block.CopperGolemPose;
import com.mythicmc.sandboxmc.block.CopperTrapdoorOpen;
import com.mythicmc.sandboxmc.block.DryCoralPlacement;
import com.mythicmc.sandboxmc.block.FlowerPotInteraction;
import com.mythicmc.sandboxmc.block.HorizontalFacingPlacement;
import com.mythicmc.sandboxmc.block.Jukebox;
import com.mythicmc.sandboxmc.block.PlantPlacement;
import com.mythicmc.sandboxmc.block.RandomTickGate;
import com.mythicmc.sandboxmc.block.ReplaceablePlacement;
import com.mythicmc.sandboxmc.block.ShelfPlacement;
import com.mythicmc.sandboxmc.block.SkullBlocks;
import com.mythicmc.sandboxmc.block.WaterloggingFix;
import com.mythicmc.sandboxmc.block.redstone.Redstone;
import com.mythicmc.sandboxmc.worldgen.SandboxWorld;
import net.minestom.server.instance.block.Block;
import org.everbuild.blocksandstuff.blocks.BlockBehaviorRuleRegistrations;
import org.everbuild.blocksandstuff.blocks.BlockPickup;
import org.everbuild.blocksandstuff.blocks.BlockPlacementRuleRegistrations;
import org.everbuild.blocksandstuff.blocks.PlacedHandlerRegistration;
import org.everbuild.blocksandstuff.common.item.DroppedItemFactory;
import org.everbuild.blocksandstuff.fluids.MinestomFluids;

import java.util.List;

/**
 * Order is the contract: wrappers run after the registerDefault that created the rule; handlers that
 * must beat the library to a click run before it. Do not sort.
 */
final class BlockModule {

    private BlockModule() {
    }

    static void install(BootContext ctx) {
        BlockPlacementRuleRegistrations.registerDefault();
        // Corals place dry (no auto-waterlog). After registerDefault: wraps its rules.
        DryCoralPlacement.register();
        CopperChestPlacement.register();
        // The library's grounded-plant rule only accepts the trimmed dirt tag, not grass_block.
        PlantPlacement.register();
        // The library's facing rule never sets side_chain, so adjacent shelves render mismatched.
        // After registerDefault.
        ShelfPlacement.register();
        // Clamp facing to horizontal for generic-rule blocks with no vertical facing (copper golem
        // statues); pitch threw IllegalArgumentException. After registerDefault and ShelfPlacement.
        HorizontalFacingPlacement.register();
        // The library's banner rule drops banner_patterns and attaches no block-entity handler.
        BannerPatternPlacement.register();
        // The library's station GUIs are empty shells. Crafting table, stonecutter and smithing table are
        // recipe.Workstations, furnaces are Containers plus recipe.Furnaces; the rest have no logic yet.
        BlockBehaviorRuleRegistrations.registerDefault(List.of(
                Block.CRAFTING_TABLE, Block.ANVIL, Block.CHIPPED_ANVIL, Block.DAMAGED_ANVIL,
                Block.ENCHANTING_TABLE, Block.GRINDSTONE, Block.LOOM, Block.CARTOGRAPHY_TABLE,
                Block.STONECUTTER, Block.SMITHING_TABLE, Block.BREWING_STAND,
                Block.FURNACE, Block.BLAST_FURNACE, Block.SMOKER));
        // Copper trapdoors are not in the library's wooden_trapdoors tag. After registerDefault.
        CopperTrapdoorOpen.register();
        // Random-tick decay obeys the Block Updates gamerule. After registerDefault (adds the random-
        // ticking node).
        RandomTickGate.register();
        BlockGravity.register();
        // The library's player-head rule drops the block-entity handler that syncs the texture. After
        // the placement rules above.
        SkullBlocks.register();
        // Chests, barrels and shulkers render via block entity and come back invisible after a
        // restart.
        ContainerBlocks.register();
        CampfireDouse.register();
        CopperGolemPose.register();
        // Levers, buttons, plates and circuits. After VisitGuard (InteractionModule), so refused clicks arrive cancelled.
        Redstone.register(ctx.houses);
        Jukebox.register();
        // Last placement rule: only claims replaceable blocks no rule above covers.
        ReplaceablePlacement.register();
        // After every specific registration above: only fills in what they did not claim, and never
        // displaces a persisting handler. See BlockEntityVisibility.
        BlockEntityVisibility.register();
        BlockEntityRepair.register();
        PlacedHandlerRegistration.registerDefault();
        // Build sandbox: breaking never drops items. The library spawns dropped items directly,
        // bypassing break handling, so switch it off globally.
        DroppedItemFactory.setDoDropItems(false);
        BlockPickup.INSTANCE.enable();
        // Shared worlds keep player edits in a diff store; everywhere else writes the block directly.
        BlockEdits.install((player, instance, pos, block) -> {
            SandboxWorld world = SandboxServices.worlds() == null ? null : SandboxServices.worlds().byInstance(instance);
            if (world != null) {
                return world.applyEdit(player, pos.blockX(), pos.blockY(), pos.blockZ(), block);
            }
            instance.setBlock(pos, block);
            return true;
        });
        // Must beat the library's click handler: its waterlogging goes through placeBlock and a slab
        // rule would merge into a double slab. See WaterloggingFix.
        WaterloggingFix.register();
        // Before enableFluids so the fluid engine's bucket handler sees a cancelled event.
        CauldronInteraction.register();
        FlowerPotInteraction.register();
        MinestomFluids.enableFluids();
        MinestomFluids.enableVanillaFluids();
        MinestomFluids.enableAutoIngestion();
    }
}
