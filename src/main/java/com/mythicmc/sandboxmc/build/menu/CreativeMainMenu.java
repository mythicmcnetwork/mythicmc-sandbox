package com.mythicmc.sandboxmc.build.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.build.CreativeMode;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.build.menu.history.HistoryMenu;
import com.mythicmc.sandboxmc.build.menu.jobs.JobsManagementMenu;
import com.mythicmc.sandboxmc.build.menu.masks.MasksSelectionMenu;
import com.mythicmc.sandboxmc.build.menu.patterns.PatternSelectionProxy;
import com.mythicmc.sandboxmc.build.menu.preferences.CreativePreferencesMenu;
import com.mythicmc.sandboxmc.build.menu.random.ClearInventoryButton;
import com.mythicmc.sandboxmc.build.menu.tools.ToolsSelectionMenu;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;

public class CreativeMainMenu extends ChestMenu {
    public static final String ICON = "🌌";

    private final BuildPlayer player;
    private final CreativeMode creative;

    private final CreativePreferencesMenu settingsMenu;

    public CreativeMainMenu(BuildPlayer player) {
        super(Strings.text("build.menu.creative-main-menu.title", "icon", ICON));
        this.player = player;
        this.creative = player.getCreative();

        this.settingsMenu = new CreativePreferencesMenu(this, true);

        setTitleFunction(_ -> {
            if (player.canEditWorld()) {
                return MiniText.mm(Strings.text("build.menu.creative-main-menu.title", "icon", ICON));
            } else {
                return MiniText.mm(Strings.text("build.menu.creative-main-menu.title-visitor", "icon", ICON));
            }
        });
    }

    public BuildPlayer getPlayer() {
        return player;
    }

    public CreativePreferencesMenu getSettingsMenu() {
        return settingsMenu;
    }

    @Override
    protected void registerButtons() {
        if (player.canEditWorld()) {
            reg(10, new ToolsSelectionMenu(player, this, creative.getToolsListener()));
            reg(12, new MasksSelectionMenu(this));
            reg(14, new PatternSelectionProxy(this));

            reg(16, new HistoryMenu(creative.getHistoryTool(), this, player));

            com.mythicmc.sandboxmc.house.House house = com.mythicmc.sandboxmc.worldedit.WorldEdit
                    .buildHouse(player.getPlayer(), com.mythicmc.sandboxmc.SandboxServices.houses());
            if (house != null) {
                reg(28, new CreativeRegionsButton(house));
            }
            reg(30, new com.mythicmc.sandboxmc.build.menu.clipboard.ClipboardMenu(this, creative.getToolsListener()));
            if (house != null) {
                reg(32, new com.mythicmc.sandboxmc.build.menu.blueprints.BlueprintsMenu(this, player, house));
            }

            reg(34, new JobsManagementMenu(player.getInstance().getJobQueue(), this));

            reg(45, new ClearInventoryButton());

            reg(size.bottomCenter() - 1, new BackToSandboxMenuButton());
            reg(size.bottomCenter(), new CloseButton());

        } else {
            reg(21, new ToolsSelectionMenu(player, this, creative.getToolsListener()));
            reg(23, new ClearInventoryButton());
        }

        reg(size.last(), settingsMenu);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
