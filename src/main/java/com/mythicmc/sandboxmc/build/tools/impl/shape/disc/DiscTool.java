package com.mythicmc.sandboxmc.build.tools.impl.shape.disc;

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
import com.mythicmc.sandboxmc.build.tools.impl.shape.disc.commands.DiscItemCommand;
import com.mythicmc.sandboxmc.build.tools.impl.shape.disc.menu.DiscToolMenu;
import com.mythicmc.sandboxmc.build.tools.snipe.BoxSnipe;
import net.minestom.server.item.Material;
import net.minestom.server.instance.block.Block;
import net.minestom.server.color.Color;
import net.minestom.server.collision.BoundingBox;
import com.mythicmc.sandboxmc.build.tools.impl.shape.disc.work.DiscGenSettings;
import com.mythicmc.sandboxmc.build.tools.impl.shape.disc.work.DiscWork;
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

import static com.mythicmc.sandboxmc.build.tools.impl.shape.disc.DiscTool.Preferences;

public class DiscTool extends SnipeWorkTool<DiscToolSettings, Preferences> {
    public static final String ICON = "●";
    public static final int DEFAULT_RADIUS = 5;

    private final ToolSoundCd soundCd = new ToolSoundCd();

    public DiscTool() {
        super(CreativeToolType.DISC, new ToolDataDef<>(DiscToolSettings::new, DiscToolSettings.class, Preferences::new, Preferences.class), Strings.text("build.tools.impl.shape.disc.disc-tool.job-title"));
    }

    @Override
    public BlocksWork createWork(BuildPlayer player, ToolClick click, BlockVec targetPos, DiscToolSettings settings) {
        MaskLookup maskLookup = player.computeMaskLookup();
        DiscGenSettings genSettings = settings.createGenSettings(targetPos, maskLookup);
        return new DiscWork(player.getInstance(), genSettings);
    }

    @Override
    public ChangeMeta createChangeMeta(BuildPlayer player, ToolClick click, DiscToolSettings settings) {
        String desc = settings.isHollow()
                ? Strings.text("build.tools.impl.shape.disc.disc-tool.change-meta.desc.ring", "radius", NumberFmt.NO_DECIMAL.format(settings.getRadius()))
                : Strings.text("build.tools.impl.shape.disc.disc-tool.change-meta.desc.disc", "radius", NumberFmt.NO_DECIMAL.format(settings.getRadius()));
        return new ChangeMeta(toolType, Strings.text("build.tools.impl.shape.disc.disc-tool.change-meta.title"),
                MiniText.mm(desc),
                SoundEvent.BLOCK_AMETHYST_BLOCK_CHIME, 1.2);
    }

    @Override
    public void onJobComplete(BuildPlayer player, ToolClick click, DiscToolSettings settings, Change change) {
        String subject = settings.isHollow() ? Strings.text("build.tools.impl.shape.disc.disc-tool.subject.ring") : Strings.text("build.tools.impl.shape.disc.disc-tool.subject.disc");
        player.msg().send(MsgCat.TOOL,
                NamedTextColor.AQUA, subject, MiniText.mm(Strings.text("build.tools.impl.shape.disc.disc-tool.details", "radius", NumberFmt.NO_DECIMAL.format(settings.getRadius()))));
        soundCd.play(player, click, SoundEvent.BLOCK_AMETHYST_BLOCK_CHIME, 1.2);
    }

    @Override
    public void writeUsage(List<Component> lore, DiscToolSettings settings, Preferences preferences) {
        lore.add(MiniText.mm(InputFmt.LEFT_CLICK_GREEN + Strings.text("build.tools.impl.shape.disc.disc-tool.usage.create")));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.shape.disc.disc-tool.usage.create-desc")));
    }

    @Override
    public @Nullable ToolSidebar<DiscToolSettings, Preferences> createSidebar() {
        return (player, settings, preferences) -> {
            Lore lore = new Lore();
            lore.add(MiniText.mm("<white>" + ICON + " " + toolType.getDisplayName()));
            lore.add(MiniText.mm(Strings.text("build.tools.impl.shape.disc.disc-tool.sidebar.radius", "radius", (int) settings.getRadius())));
            List<String> properties = new ArrayList<>();
            if (settings.isHollow()) {
                properties.add(Strings.text("build.tools.impl.shape.disc.disc-tool.sidebar.ring"));
            }
            if (!properties.isEmpty()) {
                lore.add(MiniText.mm("<dark_gray>" + String.join(", ", properties)));
            }
            return lore;
        };
    }

    @Override
    public List<Command> createCommands() {
        return List.of(new DiscItemCommand(this));
    }

    @Override
    public void openSettingsMenu(BuildPlayer player, ItemRef itemRef) {
        new DiscToolMenu(this, itemRef).display(player.getPlayer());
    }

    @Override
    public @Nullable ToolSnipe<DiscToolSettings> createSnipe(BuildPlayer player) {
        return new BoxSnipe<>(player, Material.CYAN_STAINED_GLASS, new Color(0, 200, 200), Block.CYAN_STAINED_GLASS, new Color(84, 224, 224),
                (target, s) -> {
                    int radius = (int) s.getRadius();
                    int side = radius * 2 + 1;
                    return new BoundingBox(side, 1, side, target.asVec().sub(radius, 0, radius));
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
