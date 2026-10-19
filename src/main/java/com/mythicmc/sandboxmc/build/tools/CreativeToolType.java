package com.mythicmc.sandboxmc.build.tools;

import com.mythicmc.sandboxmc.build.support.EnumQuery;
import com.mythicmc.sandboxmc.build.tools.generics.NotImplementedTool;
import com.mythicmc.sandboxmc.build.tools.impl.blend.BlendTool;
import com.mythicmc.sandboxmc.build.tools.impl.copypaste.CopyPasteTool;
import com.mythicmc.sandboxmc.build.tools.impl.erosion.ErosionTool;
import com.mythicmc.sandboxmc.build.tools.impl.fill.FillTool;
import com.mythicmc.sandboxmc.build.tools.impl.move.MoveTool;
import com.mythicmc.sandboxmc.build.tools.impl.path.PathTool;
import com.mythicmc.sandboxmc.build.tools.impl.replace.ReplaceTool;
import com.mythicmc.sandboxmc.build.tools.impl.selection.expander.SelectionExpanderTool;
import com.mythicmc.sandboxmc.build.tools.impl.selection.pusher.SelectionPusherTool;
import com.mythicmc.sandboxmc.build.tools.impl.selection.regular.SelectionTool;
import com.mythicmc.sandboxmc.build.tools.impl.layer.LayerTool;
import com.mythicmc.sandboxmc.build.tools.impl.laser.LaserTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.cube.CubeTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.cylinder.CylinderTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.pyramid.PyramidTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.sphere.SphereTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.spike.SpikeTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.walls.WallsTool;
import com.mythicmc.sandboxmc.build.tools.impl.stack.StackTool;
import net.minestom.server.item.Material;
import com.mythicmc.sandboxmc.text.Strings;
import org.jetbrains.annotations.Nullable;

public enum CreativeToolType {
    HISTORY("history", Strings.text("build.tools.creative-tool-type.history.name"), Material.ECHO_SHARD, CreativeToolCategory.ESSENTIAL, false),
    CLEAR("clear", Strings.text("build.tools.creative-tool-type.clear.name"), Material.SCULK_SENSOR, CreativeToolCategory.ESSENTIAL, true),
    WEATHER("weather", Strings.text("build.tools.creative-tool-type.weather.name"), Material.WATER_BUCKET, CreativeToolCategory.SYSTEM, false),
    TIME("time", Strings.text("build.tools.creative-tool-type.time.name"), Material.CLOCK, CreativeToolCategory.SYSTEM, false),
    SELECTION("selection", Strings.text("build.tools.creative-tool-type.selection.name"), Material.LEAD, CreativeToolCategory.SELECTION, false),
    MAGIC_SELECTION("magicselect", "Magic Selection", Material.AMETHYST_SHARD, CreativeToolCategory.SELECTION, false),
    SELECTION_PUSHER("selection_pusher", Strings.text("build.tools.creative-tool-type.selection-pusher.name"), Material.PISTON, CreativeToolCategory.SELECTION, false),
    SELECTION_EXPANDER("sex", Strings.text("build.tools.creative-tool-type.selection-expander.name"), Material.MUSIC_DISC_5, CreativeToolCategory.SELECTION, false),
    TINKER("tinker", Strings.text("build.tools.creative-tool-type.tinker.name"), Material.FEATHER, CreativeToolCategory.GENERAL, false),
    FILL("fill", Strings.text("build.tools.creative-tool-type.fill.name"), Material.BUCKET, CreativeToolCategory.GENERAL, false),
    REPLACE("replace", Strings.text("build.tools.creative-tool-type.replace.name"), Material.MUSIC_DISC_PRECIPICE, CreativeToolCategory.GENERAL, false),
    COPY_PASTE("copy_paste", Strings.text("build.tools.creative-tool-type.copy-paste.name"), Material.SHEARS, CreativeToolCategory.GENERAL, false),
    MOVE("move", Strings.text("build.tools.creative-tool-type.move.name"), Material.SHULKER_SHELL, CreativeToolCategory.GENERAL, false),
    STACK("stack", Strings.text("build.tools.creative-tool-type.stack.name"), Material.COPPER_GRATE, CreativeToolCategory.GENERAL, false),
    LAYER("layer", Strings.text("build.tools.creative-tool-type.layer.name"), Material.NETHERITE_SHOVEL, CreativeToolCategory.GENERAL, false),
    LASER("laser", Strings.text("build.tools.creative-tool-type.laser.name"), Material.BLAZE_ROD, CreativeToolCategory.GENERAL, false),
    PATH("path", Strings.text("build.tools.creative-tool-type.path.name"), Material.COPPER_SHOVEL, CreativeToolCategory.GENERAL, false),
    SPHERE("sphere", Strings.text("build.tools.creative-tool-type.sphere.name"), Material.HEART_OF_THE_SEA, CreativeToolCategory.SHAPE, false),
    CUBE("cube", Strings.text("build.tools.creative-tool-type.cube.name"), Material.COPPER_INGOT, CreativeToolCategory.SHAPE, false),
    PYRAMID("pyramid", Strings.text("build.tools.creative-tool-type.pyramid.name"), Material.GLOWSTONE_DUST, CreativeToolCategory.SHAPE, false),
    CYLINDER("cylinder", Strings.text("build.tools.creative-tool-type.cylinder.name"), Material.MUSIC_DISC_CREATOR, CreativeToolCategory.SHAPE, false),
    SPIKE("spike", Strings.text("build.tools.creative-tool-type.spike.name"), Material.POINTED_DRIPSTONE, CreativeToolCategory.SHAPE, false),
    WALLS("walls", Strings.text("build.tools.creative-tool-type.walls.name"), Material.COBBLESTONE_WALL, CreativeToolCategory.SHAPE, false),
    DOME("dome", Strings.text("build.tools.creative-tool-type.dome.name"), Material.TURTLE_EGG, CreativeToolCategory.SHAPE, false),
    DISC("disc", Strings.text("build.tools.creative-tool-type.disc.name"), Material.LILY_PAD, CreativeToolCategory.SHAPE, false),
    DIAMOND("diamond", Strings.text("build.tools.creative-tool-type.diamond.name"), Material.DIAMOND, CreativeToolCategory.SHAPE, false),
    TORUS("torus", Strings.text("build.tools.creative-tool-type.torus.name"), Material.HONEY_BLOCK, CreativeToolCategory.SHAPE, false),
    HELIX("helix", Strings.text("build.tools.creative-tool-type.helix.name"), Material.TWISTING_VINES, CreativeToolCategory.SHAPE, false),
    EROSION("erosion", Strings.text("build.tools.creative-tool-type.erosion.name"), Material.WHITE_DYE, CreativeToolCategory.TERRAFORMING, false),
    BLEND("blend", Strings.text("build.tools.creative-tool-type.blend.name"), Material.DROWNED_SPAWN_EGG, CreativeToolCategory.TERRAFORMING, false),
    WAYPOINTS("waypoints", Strings.text("build.tools.creative-tool-type.waypoints.name"), Material.BLUE_BANNER, CreativeToolCategory.MOVEMENT, false),
    HAND("hand", Strings.text("build.tools.creative-tool-type.hand.name"), Material.IRON_SHOVEL, CreativeToolCategory.SYSTEM, false),
    UNKNOWN("unknown", Strings.text("build.tools.creative-tool-type.unknown.name"), Material.STICK, CreativeToolCategory.SYSTEM, false);

    private final String dbKey;
    private final String displayName;
    private final Material material;
    private final CreativeToolCategory category;
    private final boolean availableWithoutBuildPerms;

    CreativeToolType(String dbKey, String displayName, Material material, CreativeToolCategory category, boolean availableWithoutBuildPerms) {
        this.dbKey = dbKey;
        this.displayName = displayName;
        this.material = material;
        this.category = category;
        this.availableWithoutBuildPerms = availableWithoutBuildPerms;
    }

    public String getDbKey() {
        return dbKey;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Material getMaterial() {
        return material;
    }

    public CreativeToolCategory getCategory() {
        return category;
    }

    public boolean isAvailableWithoutBuildPerms() {
        return availableWithoutBuildPerms;
    }

    public boolean canInstantiate() {
        // CLEAR, TIME and WEATHER are history keys/icons only, never palette tools.
        // PATH and MAGIC_SELECTION stay off until they ship, unless SANDBOX_PREVIEW is set. See Preview.
        return this != HAND && this != UNKNOWN
                && this != CLEAR && this != TIME && this != WEATHER
                && (this != PATH || com.mythicmc.sandboxmc.util.Preview.enabled())
                && (this != MAGIC_SELECTION || com.mythicmc.sandboxmc.util.Preview.enabled());
    }

    @Nullable
    public CreativeTool<?, ?> instantiate() {
        if (!canInstantiate()) {
            return null;
        }
        return switch (this) {
            case COPY_PASTE -> new CopyPasteTool();
            case FILL -> new FillTool();
            case MOVE -> new MoveTool();
            case REPLACE -> new ReplaceTool();
            case SELECTION_EXPANDER -> new SelectionExpanderTool();
            case SELECTION_PUSHER -> new SelectionPusherTool();
            case SELECTION -> new SelectionTool();
            case MAGIC_SELECTION -> new com.mythicmc.sandboxmc.build.tools.impl.selection.magic.MagicSelectionTool();
            case LAYER -> new LayerTool();
            case STACK -> new StackTool();
            case CUBE -> new CubeTool();
            case CYLINDER -> new CylinderTool();
            case SPIKE -> new SpikeTool();
            case WALLS -> new WallsTool();
            case DOME -> new com.mythicmc.sandboxmc.build.tools.impl.shape.dome.DomeTool();
            case DISC -> new com.mythicmc.sandboxmc.build.tools.impl.shape.disc.DiscTool();
            case DIAMOND -> new com.mythicmc.sandboxmc.build.tools.impl.shape.diamond.DiamondTool();
            case TORUS -> new com.mythicmc.sandboxmc.build.tools.impl.shape.torus.TorusTool();
            case HELIX -> new com.mythicmc.sandboxmc.build.tools.impl.shape.helix.HelixTool();
            case BLEND -> new BlendTool();
            case EROSION -> new ErosionTool();
            case LASER -> new LaserTool();
            case PATH -> new PathTool();
            case PYRAMID -> new PyramidTool();
            case SPHERE -> new SphereTool();
            case HISTORY -> new com.mythicmc.sandboxmc.build.tools.impl.history.HistoryTool();
            case WAYPOINTS -> new com.mythicmc.sandboxmc.build.tools.impl.waypoint.WaypointsTool();
            case TINKER -> new com.mythicmc.sandboxmc.build.tools.impl.tinker.TinkerTool();
            default -> new NotImplementedTool(this);
        };
    }

    public String getCommandLabel() {
        return switch (this) {
            case SELECTION_PUSHER -> "push";
            case SELECTION_EXPANDER -> "sex";
            default -> dbKey;
        };
    }

    public static final EnumQuery<String, CreativeToolType> BY_DBKEY = new EnumQuery<>(values(), CreativeToolType::getDbKey);
}
