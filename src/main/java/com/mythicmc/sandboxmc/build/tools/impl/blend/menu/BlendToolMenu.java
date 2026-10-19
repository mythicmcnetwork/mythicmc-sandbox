package com.mythicmc.sandboxmc.build.tools.impl.blend.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.listing.cycle.Cycle;
import com.mythicmc.sandboxmc.core.gui.listing.cycle.CycleButton;
import com.mythicmc.sandboxmc.build.menu.preferences.common.radius.RadiusInputButton;
import com.mythicmc.sandboxmc.build.menu.preferences.common.snipeshape.SnipeShapeButton;
import com.mythicmc.sandboxmc.build.menu.preferences.common.snipevisibility.SnipeVisibilityButton;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.tools.impl.blend.BlendSampling;
import com.mythicmc.sandboxmc.build.tools.impl.blend.BlendTool;
import com.mythicmc.sandboxmc.build.tools.menus.CreativeToolMenu;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.tools.menus.toggles.ToolSettingToggleButton;
import com.mythicmc.sandboxmc.build.tools.menus.toggles.ToolToggle;
import com.mythicmc.sandboxmc.build.tools.snipe.settings.menu.SnipeSettingsMenu;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

import static com.mythicmc.sandboxmc.build.tools.impl.blend.BlendTool.*;

public class BlendToolMenu extends CreativeToolMenu<BlendTool> {
    private final BuildPlayer player;

    private static final ToolToggle<Settings> SAMPLE_LIQUIDS = new ToolToggle<>(
            Material.WATER_BUCKET, Strings.text("build.tools.impl.blend.menu.blend-tool-menu.toggle.sample-liquids.name"),
            MiniText.wrap(Strings.text("build.tools.impl.blend.menu.blend-tool-menu.toggle.sample-liquids.lore")),
            Settings::isSampleLiquids, Settings::setSampleLiquids);

    private static final ToolToggle<Settings> CHANGE_ON_TIES = new ToolToggle<>(
            Material.RAW_COPPER, Strings.text("build.tools.impl.blend.menu.blend-tool-menu.toggle.change-on-ties.name"),
            MiniText.wrap(Strings.text("build.tools.impl.blend.menu.blend-tool-menu.toggle.change-on-ties.lore")),
            Settings::isChangeOnTies, Settings::setChangeOnTies);

    public BlendToolMenu(BlendTool tool, ItemRef itemRef, BuildPlayer player) {
        super(tool, itemRef);
        this.player = player;
    }

    @Override
    protected void registerButtons() {
        reg(10, (Integer slot) -> new RadiusInputButton(slot, tool, itemRef, Settings.DEFAULT_RADIUS, 21));

        Cycle<BlendSampling> sampling = new Cycle<>(BlendSampling.values());
        reg(12, (Integer slot) -> new CycleButton<>(sampling, slot)
                .withIcon(Material.ACACIA_DOOR)
                .withTitle(MiniText.mm(Strings.text("build.tools.impl.blend.menu.blend-tool-menu.cycle.title")))
                .withDescription(MiniText.wrap(Strings.text("build.tools.impl.blend.menu.blend-tool-menu.cycle.lore")))
                .withOnClick((p, mode) -> {
                    BuildPlayer player = BuildPlayer.of(p);
                    tool.editItemBound(player, itemRef, s -> s.setSampling(mode));
                    player.msg().send(MsgCat.TOOL,
                            NamedTextColor.LIGHT_PURPLE, Strings.text("build.tools.impl.blend.menu.blend-tool-menu.cycle.click.title"),
                            MiniText.mm(Strings.text("build.tools.impl.blend.menu.blend-tool-menu.cycle.click.body", "mode", mode.label())),
                            SoundEvent.ENTITY_PARROT_IMITATE_ENDERMITE, Pitch.rng(1.85, 0.15), 0.7);
                }));

        reg(14, (Integer slot) -> new ToolSettingToggleButton<>(slot, tool, itemRef, SAMPLE_LIQUIDS));
        reg(16, (Integer slot) -> new ToolSettingToggleButton<>(slot, tool, itemRef, CHANGE_ON_TIES));

        reg(29, (Integer slot) -> new SnipeShapeButton(slot, tool, player));
        reg(31, SnipeVisibilityButton::new);
        reg(33, new SnipeSettingsMenu(this));
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
