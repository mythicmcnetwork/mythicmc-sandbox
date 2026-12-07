package com.mythicmc.sandboxmc.build.tools.impl.shape.diamond;

import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.history.Change;
import com.mythicmc.sandboxmc.build.history.ChangeMeta;
import com.mythicmc.sandboxmc.build.jobs.BlocksWork;
import com.mythicmc.sandboxmc.build.masks.lookup.MaskLookup;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.InputFmt;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.ToolSidebar;
import com.mythicmc.sandboxmc.build.tools.click.ToolClick;
import com.mythicmc.sandboxmc.build.tools.data.ToolDataDef;
import com.mythicmc.sandboxmc.build.tools.generics.ToolSoundCd;
import com.mythicmc.sandboxmc.build.tools.generics.snipe.SnipeWorkTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.diamond.commands.DiamondItemCommand;
import com.mythicmc.sandboxmc.build.tools.impl.shape.diamond.menu.DiamondToolMenu;
import com.mythicmc.sandboxmc.build.tools.snipe.BoxSnipe;
import net.minestom.server.item.Material;
import net.minestom.server.instance.block.Block;
import net.minestom.server.color.Color;
import net.minestom.server.collision.BoundingBox;
import com.mythicmc.sandboxmc.build.tools.impl.shape.diamond.work.DiamondGenSettings;
import com.mythicmc.sandboxmc.build.tools.impl.shape.diamond.work.DiamondWork;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.tools.snipe.ToolSnipe;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.command.builder.Command;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import static com.mythicmc.sandboxmc.build.tools.impl.shape.diamond.DiamondTool.Preferences;

public class DiamondTool extends SnipeWorkTool<DiamondToolSettings, Preferences> {
    public static final String ICON = "◆";
    public static final int DEFAULT_RADIUS = 4;

    private final ToolSoundCd soundCd = new ToolSoundCd();

    public DiamondTool() {
        super(CreativeToolType.DIAMOND, new ToolDataDef<>(DiamondToolSettings::new, DiamondToolSettings.class, Preferences::new, Preferences.class), Strings.text("build.tools.impl.shape.diamond.diamond-tool.job-title"));
    }

    @Override
    public BlocksWork createWork(BuildPlayer player, ToolClick click, BlockVec targetPos, DiamondToolSettings settings) {
        MaskLookup maskLookup = player.computeMaskLookup();
        DiamondGenSettings genSettings = settings.createGenSettings(targetPos, maskLookup);
        return new DiamondWork(player.getInstance(), genSettings);
    }

    @Override
    public ChangeMeta createChangeMeta(BuildPlayer player, ToolClick click, DiamondToolSettings settings) {
        return new ChangeMeta(toolType, Strings.text("build.tools.impl.shape.diamond.diamond-tool.change-meta.title"),
                MiniText.mm(Strings.text("build.tools.impl.shape.diamond.diamond-tool.change-meta.desc", "radius", NumberFmt.NO_DECIMAL.format(settings.getRadius()))),
                SoundEvent.BLOCK_AMETHYST_CLUSTER_BREAK, 1.4);
    }

    @Override
    public void onJobComplete(BuildPlayer player, ToolClick click, DiamondToolSettings settings, Change change) {
        player.msg().send(MsgCat.TOOL,
                NamedTextColor.AQUA, Strings.text("build.tools.impl.shape.diamond.diamond-tool.subject"),
                MiniText.mm(Strings.text("build.tools.impl.shape.diamond.diamond-tool.details", "radius", NumberFmt.NO_DECIMAL.format(settings.getRadius()))));
        soundCd.play(player, click, SoundEvent.BLOCK_AMETHYST_CLUSTER_BREAK, 1.4);
    }

    @Override
    public void writeUsage(List<Component> lore, DiamondToolSettings settings, Preferences preferences) {
        lore.add(MiniText.mm(InputFmt.LEFT_CLICK_GREEN + Strings.text("build.tools.impl.shape.diamond.diamond-tool.usage.create")));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.shape.diamond.diamond-tool.usage.create-desc")));
    }

    @Override
    public @Nullable ToolSidebar<DiamondToolSettings, Preferences> createSidebar() {
        return (player, settings, preferences) -> {
            Lore lore = new Lore();
            lore.add(MiniText.mm("<white>" + ICON + " " + toolType.getDisplayName()));
            lore.add(MiniText.mm(Strings.text("build.tools.impl.shape.diamond.diamond-tool.sidebar.radius", "radius", (int) settings.getRadius())));
            List<String> properties = new ArrayList<>();
            if (settings.isHollow()) {
                properties.add(Strings.text("build.tools.impl.shape.diamond.diamond-tool.sidebar.hollow"));
            }
            if (!properties.isEmpty()) {
                lore.add(MiniText.mm("<dark_gray>" + String.join(", ", properties)));
            }
            return lore;
        };
    }

    @Override
    public List<Command> createCommands() {
        return List.of(new DiamondItemCommand(this));
    }

    @Override
    public void openSettingsMenu(BuildPlayer player, ItemRef itemRef) {
        new DiamondToolMenu(this, itemRef).display(player.getPlayer());
    }

    @Override
    public @Nullable ToolSnipe<DiamondToolSettings> createSnipe(BuildPlayer player) {
        return new BoxSnipe<>(player, Material.LIGHT_BLUE_STAINED_GLASS, new Color(100, 180, 255), Block.LIGHT_BLUE_STAINED_GLASS, new Color(140, 200, 255),
                (target, s) -> {
                    int radius = (int) s.getRadius();
                    int side = radius * 2 + 1;
                    return new BoundingBox(side, side, side, target.asVec().sub(radius, radius, radius));
                });
    }

    public static class Preferences {
        private boolean animatePreview = true;

        public boolean isAnimatePreview() {
            return animatePreview;
        }

        public void setAnimatePreview(boolean animatePreview) {
            this.animatePreview = animatePreview;
        }
    }
}
