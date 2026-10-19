package com.mythicmc.sandboxmc.build.tools.impl.history;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.history.HistoryCommand;
import com.mythicmc.sandboxmc.build.commands.history.RedoCommand;
import com.mythicmc.sandboxmc.build.commands.history.UndoCommand;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.ToolSidebar;
import com.mythicmc.sandboxmc.build.tools.click.ToolClick;
import com.mythicmc.sandboxmc.build.tools.click.ToolClickSide;
import com.mythicmc.sandboxmc.build.tools.data.ToolDataDef;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.core.gui.support.InputFmt;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;

import static com.mythicmc.sandboxmc.build.tools.impl.history.HistoryTool.*;

public class HistoryTool extends CreativeTool<Settings, Preferences> {
    public HistoryTool() {
        super(CreativeToolType.HISTORY, new ToolDataDef<>(Settings::new, Settings.class, Preferences::new, Preferences.class));
    }

    @Override
    protected void handleUse(BuildPlayer player, ToolClick click) {
        if (click.side() == ToolClickSide.LEFT) {
            UndoCommand.undo(player);
        } else {
            RedoCommand.redo(player);
        }
    }

    @Override
    public void writeUsage(List<Component> lore, Settings settings, Preferences preferences) {
        lore.add(MiniText.mm(String.valueOf(InputFmt.LEFT_CLICK_GREEN) + Strings.text("build.tools.impl.history.history-tool.usage.undo.label")));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.history.history-tool.usage.undo.description")));
        lore.add(Component.empty());
        lore.add(MiniText.mm(String.valueOf(InputFmt.RIGHT_CLICK_GREEN) + Strings.text("build.tools.impl.history.history-tool.usage.redo.label")));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.history.history-tool.usage.redo.description")));
    }

    @Override
    public @Nullable ToolSidebar<Settings, Preferences> createSidebar() {
        return new HistorySidebar();
    }

    @Override
    public void openSettingsMenu(BuildPlayer player, ItemRef itemRef) {
        HistoryCommand.openHistoryMenu(player);
    }

    public static class Settings {}

    public static class Preferences {}
}
