package com.mythicmc.sandboxmc.build.tools.impl.blend;

import com.mythicmc.sandboxmc.build.history.Change;
import com.mythicmc.sandboxmc.build.history.ChangeMeta;
import com.mythicmc.sandboxmc.build.jobs.BlocksWork;
import com.mythicmc.sandboxmc.build.masks.lookup.MaskLookup;
import com.mythicmc.sandboxmc.build.menu.preferences.common.radius.RadiusSettings;
import com.mythicmc.sandboxmc.build.menu.preferences.common.snipeshape.SnipeShapePref;
import com.mythicmc.sandboxmc.build.menu.preferences.common.snipevisibility.SnipeVisibilityPref;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.InputFmt;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.click.ToolClick;
import com.mythicmc.sandboxmc.build.tools.data.ToolDataDef;
import com.mythicmc.sandboxmc.build.tools.generics.snipe.SnipeWorkHandler;
import com.mythicmc.sandboxmc.build.tools.generics.snipe.SnipeWorkTool;
import com.mythicmc.sandboxmc.build.tools.impl.blend.menu.BlendToolMenu;
import com.mythicmc.sandboxmc.build.tools.impl.blend.work.BlendGen;
import com.mythicmc.sandboxmc.build.tools.impl.blend.work.BlendWork;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.tools.snipe.ToolSnipe;
import com.mythicmc.sandboxmc.build.tools.snipe.prebuilt.BasicShapeSnipe;
import com.mythicmc.sandboxmc.build.tools.snipe.settings.SnipeVisibility;
import com.mythicmc.sandboxmc.build.tools.snipe.shape.SnipeShape;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.color.Color;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class BlendTool extends CreativeTool<BlendTool.Settings, BlendTool.Preferences> implements SnipeWorkTool<BlendTool.Settings> {
    private final SnipeWorkHandler<Settings, BlendTool> snipeHandler;

    public BlendTool() {
        super(CreativeToolType.BLEND, new ToolDataDef<>(Settings::new, Settings.class, Preferences::new, Preferences.class));
        this.snipeHandler = new SnipeWorkHandler<>(Strings.text("build.tools.impl.blend.blend-tool.job-title"), this);
    }

    @Override
    protected void handleUse(BuildPlayer player, ToolClick click) {
        snipeHandler.handleUse(player, click);
    }

    @Override
    public BlocksWork createWork(BuildPlayer player, ToolClick click, BlockVec targetPos, Settings settings) {
        Preferences pref = getPlayerBound(player);
        boolean sphere = pref.getSnipeShape() == SnipeShape.SPHERE;
        int radius = settings.getRadius();
        BlendSampling sampling = settings.getSampling();
        boolean doNotSampleAir = click.isLeftClick();
        boolean doNotSampleLiquid = !settings.sampleLiquids;
        boolean doNotChangeOnTies = !settings.changeOnTies;
        MaskLookup mask = player.computeMaskLookup();
        BlendGen blendGen = new BlendGen(targetPos, mask, radius, sampling, sphere, doNotSampleAir, doNotSampleLiquid, doNotChangeOnTies);
        return new BlendWork(player.getInstance(), blendGen);
    }

    @Override
    public ChangeMeta createChangeMeta(BuildPlayer player, ToolClick click, Settings settings) {
        int radius = settings.getRadius();
        return new ChangeMeta(toolType,
                Strings.text("build.tools.impl.blend.blend-tool.change-meta.title"),
                MiniText.mm(Strings.text("build.tools.impl.blend.blend-tool.change-meta.body", "radius", radius)),
                SoundEvent.ENTITY_ENDERMITE_AMBIENT, 0.5);
    }

    @Override
    public void onJobComplete(BuildPlayer player, ToolClick click, Settings settings, Change change) {
        int radius = settings.getRadius();
        player.broadcast().send(MsgCat.TOOL,
                NamedTextColor.LIGHT_PURPLE, Strings.text("build.tools.impl.blend.blend-tool.complete.title"),
                MiniText.mm(Strings.text("build.tools.impl.blend.blend-tool.complete.body", "radius", radius)),
                SoundEvent.ENTITY_ENDERMITE_AMBIENT, Pitch.rng(0.5, 0.3));
    }

    @Override
    public void writeUsage(List<Component> lore, Settings settings, Preferences preferences) {
        lore.add(MiniText.mm(Strings.text("build.tools.impl.blend.blend-tool.usage.blend.header", "icon", InputFmt.RIGHT_CLICK_GREEN)));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.blend.blend-tool.usage.blend.body")));
        lore.add(Component.empty());
        lore.add(MiniText.mm(Strings.text("build.tools.impl.blend.blend-tool.usage.blend-no-air.header", "icon", InputFmt.LEFT_CLICK_GREEN)));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.blend.blend-tool.usage.blend-no-air.body")));
    }

    @Override
    public @Nullable ToolSnipe<Settings> createSnipe(BuildPlayer player) {
        return new BasicShapeSnipe<>(player, this, Material.PINK_STAINED_GLASS, new Color(247, 0, 226));
    }

    @Override
    public void openSettingsMenu(BuildPlayer player, ItemRef itemRef) {
        new BlendToolMenu(this, itemRef, player).display(player.getPlayer());
    }

    public static class Settings implements RadiusSettings {
        public static final int DEFAULT_RADIUS = 4;

        private int radius = DEFAULT_RADIUS;
        private String sampling;
        private boolean sampleLiquids = false;
        private boolean changeOnTies = true;

        @Override
        public int getRadius() {
            return radius;
        }

        @Override
        public void setRadius(int radius) {
            this.radius = radius;
        }

        public BlendSampling getSampling() {
            return BlendSampling.BY_DB_KEY.get(sampling, BlendSampling.CARDINAL);
        }

        public void setSampling(BlendSampling sampling) {
            this.sampling = sampling.getDbKey();
        }

        public boolean isSampleLiquids() {
            return sampleLiquids;
        }

        public void setSampleLiquids(boolean sampleLiquids) {
            this.sampleLiquids = sampleLiquids;
        }

        public boolean isChangeOnTies() {
            return changeOnTies;
        }

        public void setChangeOnTies(boolean changeOnTies) {
            this.changeOnTies = changeOnTies;
        }
    }

    public static class Preferences implements SnipeShapePref, SnipeVisibilityPref {
        private String snipeShape;
        private String snipeVisibility;

        @Override
        public SnipeShape getSnipeShape() {
            return SnipeShape.BY_DB_KEY.get(snipeShape, SnipeShape.SPHERE);
        }

        @Override
        public void setSnipeShape(SnipeShape snipeShape) {
            this.snipeShape = snipeShape.getDbKey();
        }

        @Override
        public SnipeVisibility getSnipeVisibility() {
            return SnipeVisibility.BY_DB_KEY.get(snipeVisibility, SnipeVisibility.GLOWING);
        }

        @Override
        public void setSnipeVisibility(SnipeVisibility visibility) {
            this.snipeVisibility = visibility.getDbKey();
        }
    }
}
