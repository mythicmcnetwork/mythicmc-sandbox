package com.mythicmc.sandboxmc.build.tools.impl.shape.sphere;

import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.history.Change;
import com.mythicmc.sandboxmc.build.history.ChangeMeta;
import com.mythicmc.sandboxmc.build.jobs.BlocksWork;
import com.mythicmc.sandboxmc.build.masks.lookup.MaskLookup;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.InputFmt;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.ToolSidebar;
import com.mythicmc.sandboxmc.build.tools.click.ToolClick;
import com.mythicmc.sandboxmc.build.tools.data.ToolDataDef;
import com.mythicmc.sandboxmc.build.tools.generics.ToolSoundCd;
import com.mythicmc.sandboxmc.build.tools.generics.snipe.SnipeWorkHandler;
import com.mythicmc.sandboxmc.build.tools.generics.snipe.SnipeWorkTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.sphere.commands.SphereItemCommand;
import com.mythicmc.sandboxmc.build.tools.impl.shape.sphere.menu.SphereToolMenu;
import com.mythicmc.sandboxmc.build.tools.impl.shape.sphere.snipe.SphereSnipe;
import com.mythicmc.sandboxmc.build.tools.impl.shape.sphere.work.SphereGenSettings;
import com.mythicmc.sandboxmc.build.tools.impl.shape.sphere.work.SphereWork;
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

import static com.mythicmc.sandboxmc.build.tools.impl.shape.sphere.SphereTool.Preferences;

public class SphereTool extends CreativeTool<SphereToolSettings, Preferences> implements SnipeWorkTool<SphereToolSettings> {
    public static final String ICON = "⃝";
    public static final int DEFAULT_RADIUS = 4;

    private final SnipeWorkHandler<SphereToolSettings, SphereTool> snipeHandler;
    private final ToolSoundCd soundCd = new ToolSoundCd();

    public SphereTool() {
        super(CreativeToolType.SPHERE, new ToolDataDef<>(SphereToolSettings::new, SphereToolSettings.class, Preferences::new, Preferences.class));
        this.snipeHandler = new SnipeWorkHandler<>(Strings.text("build.tools.impl.shape.sphere.sphere-tool.job-title"), this);
    }

    @Override
    protected void handleUse(BuildPlayer player, ToolClick click) {
        snipeHandler.handleUse(player, click);
    }

    @Override
    public BlocksWork createWork(BuildPlayer player, ToolClick click, BlockVec targetPos, SphereToolSettings settings) {
        MaskLookup maskLookup = player.computeMaskLookup();
        SphereGenSettings genSettings = settings.createGenSettings(targetPos, maskLookup);
        return new SphereWork(player.getInstance(), genSettings);
    }

    @Override
    public ChangeMeta createChangeMeta(BuildPlayer player, ToolClick click, SphereToolSettings settings) {
        return new ChangeMeta(toolType, Strings.text("build.tools.impl.shape.sphere.sphere-tool.change-meta.title"),
                MiniText.mm(Strings.text("build.tools.impl.shape.sphere.sphere-tool.change-meta.desc", "radius", NumberFmt.ONE_DECIMAL.format(settings.getRadius()))),
                SoundEvent.ENTITY_WARDEN_LISTENING, 1.8);
    }

    @Override
    public void onJobComplete(BuildPlayer player, ToolClick click, SphereToolSettings settings, Change change) {
        player.msg().send(MsgCat.TOOL,
                NamedTextColor.AQUA, Strings.text("build.tools.impl.shape.sphere.sphere-tool.subject"),
                MiniText.mm(Strings.text("build.tools.impl.shape.sphere.sphere-tool.details", "radius", NumberFmt.NO_DECIMAL.format(settings.getRadius()))));
        soundCd.play(player, click, SoundEvent.ENTITY_WARDEN_LISTENING, 1.8);
    }

    @Override
    public void writeUsage(List<Component> lore, SphereToolSettings settings, Preferences preferences) {
        lore.add(MiniText.mm(InputFmt.LEFT_CLICK_GREEN + Strings.text("build.tools.impl.shape.sphere.sphere-tool.usage.create")));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.shape.sphere.sphere-tool.usage.create-desc")));
    }

    @Override
    public @Nullable ToolSidebar<SphereToolSettings, Preferences> createSidebar() {
        return (player, settings, preferences) -> {
            Lore lore = new Lore();
            lore.add(MiniText.mm("<white>" + ICON + " " + toolType.getDisplayName()));
            lore.add(MiniText.mm(settings.isCentered()
                    ? Strings.text("build.tools.impl.shape.sphere.sphere-tool.sidebar.radius.odd", "radius", settings.getRadius())
                    : Strings.text("build.tools.impl.shape.sphere.sphere-tool.sidebar.radius.even", "radius", settings.getRadius())));
            List<String> properties = new ArrayList<>();
            if (settings.isHollow()) {
                properties.add(Strings.text("build.tools.impl.shape.sphere.sphere-tool.sidebar.hollow"));
            }
            if (!properties.isEmpty()) {
                lore.add(MiniText.mm("<dark_gray>" + String.join(", ", properties)));
            }
            return lore;
        };
    }

    @Override
    public List<Command> createCommands() {
        return List.of(new SphereItemCommand(this));
    }

    @Override
    public void openSettingsMenu(BuildPlayer player, ItemRef itemRef) {
        new SphereToolMenu(this, itemRef).display(player.getPlayer());
    }

    @Override
    public @Nullable ToolSnipe<SphereToolSettings> createSnipe(BuildPlayer player) {
        return new SphereSnipe(player, this);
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
