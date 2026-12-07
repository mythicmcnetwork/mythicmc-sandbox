package com.mythicmc.sandboxmc.build.tools.impl.shape.torus;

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
import com.mythicmc.sandboxmc.build.tools.impl.shape.torus.commands.TorusItemCommand;
import com.mythicmc.sandboxmc.build.tools.impl.shape.torus.menu.TorusToolMenu;
import com.mythicmc.sandboxmc.build.tools.snipe.BoxSnipe;
import net.minestom.server.item.Material;
import net.minestom.server.instance.block.Block;
import net.minestom.server.color.Color;
import net.minestom.server.collision.BoundingBox;
import com.mythicmc.sandboxmc.build.tools.impl.shape.torus.work.TorusGenSettings;
import com.mythicmc.sandboxmc.build.tools.impl.shape.torus.work.TorusWork;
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

import static com.mythicmc.sandboxmc.build.tools.impl.shape.torus.TorusTool.Preferences;

public class TorusTool extends SnipeWorkTool<TorusToolSettings, Preferences> {
    public static final String ICON = "◍";
    public static final int DEFAULT_RADIUS = 8;
    public static final int DEFAULT_TUBE = 3;

    private final ToolSoundCd soundCd = new ToolSoundCd();

    public TorusTool() {
        super(CreativeToolType.TORUS, new ToolDataDef<>(TorusToolSettings::new, TorusToolSettings.class, Preferences::new, Preferences.class), Strings.text("build.tools.impl.shape.torus.torus-tool.job-name"));
    }

    @Override
    public BlocksWork createWork(BuildPlayer player, ToolClick click, BlockVec targetPos, TorusToolSettings settings) {
        MaskLookup maskLookup = player.computeMaskLookup();
        TorusGenSettings genSettings = settings.createGenSettings(targetPos, maskLookup);
        return new TorusWork(player.getInstance(), genSettings);
    }

    @Override
    public ChangeMeta createChangeMeta(BuildPlayer player, ToolClick click, TorusToolSettings settings) {
        return new ChangeMeta(toolType, Strings.text("build.tools.impl.shape.torus.torus-tool.change.title"),
                MiniText.mm(Strings.text("build.tools.impl.shape.torus.torus-tool.change.description",
                        "radius", NumberFmt.NO_DECIMAL.format(settings.getRadius()),
                        "tube", NumberFmt.NO_DECIMAL.format(settings.getTube()))),
                SoundEvent.BLOCK_AMETHYST_BLOCK_RESONATE, 1.2);
    }

    @Override
    public void onJobComplete(BuildPlayer player, ToolClick click, TorusToolSettings settings, Change change) {
        player.msg().send(MsgCat.TOOL,
                NamedTextColor.AQUA, Strings.text("build.tools.impl.shape.torus.torus-tool.msg.title"),
                MiniText.mm(Strings.text("build.tools.impl.shape.torus.torus-tool.msg.description",
                        "radius", NumberFmt.NO_DECIMAL.format(settings.getRadius()),
                        "tube", NumberFmt.NO_DECIMAL.format(settings.getTube()))));
        soundCd.play(player, click, SoundEvent.BLOCK_AMETHYST_BLOCK_RESONATE, 1.2);
    }

    @Override
    public void writeUsage(List<Component> lore, TorusToolSettings settings, Preferences preferences) {
        lore.add(MiniText.mm(InputFmt.LEFT_CLICK_GREEN + Strings.text("build.tools.impl.shape.torus.torus-tool.usage.create.label")));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.shape.torus.torus-tool.usage.create.description")));
    }

    @Override
    public @Nullable ToolSidebar<TorusToolSettings, Preferences> createSidebar() {
        return (player, settings, preferences) -> {
            Lore lore = new Lore();
            lore.add(MiniText.mm("<white>" + ICON + " " + toolType.getDisplayName()));
            lore.add(MiniText.mm(Strings.text("build.tools.impl.shape.torus.torus-tool.sidebar.stats",
                    "radius", (int) settings.getRadius(), "tube", (int) settings.getTube())));
            List<String> properties = new ArrayList<>();
            if (settings.isHollow()) {
                properties.add(Strings.text("build.tools.impl.shape.torus.torus-tool.sidebar.property.hollow"));
            }
            if (!properties.isEmpty()) {
                lore.add(MiniText.mm("<dark_gray>" + String.join(", ", properties)));
            }
            return lore;
        };
    }

    @Override
    public List<Command> createCommands() {
        return List.of(new TorusItemCommand(this));
    }

    @Override
    public void openSettingsMenu(BuildPlayer player, ItemRef itemRef) {
        new TorusToolMenu(this, itemRef).display(player.getPlayer());
    }

    @Override
    public @Nullable ToolSnipe<TorusToolSettings> createSnipe(BuildPlayer player) {
        return new BoxSnipe<>(player, Material.MAGENTA_STAINED_GLASS, new Color(220, 100, 220), Block.MAGENTA_STAINED_GLASS, new Color(224, 140, 224),
                (target, s) -> {
                    int tube = (int) s.getTube();
                    int outer = (int) s.getRadius() + tube;
                    return new BoundingBox(outer * 2 + 1, tube * 2 + 1, outer * 2 + 1, target.asVec().sub(outer, tube, outer));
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
