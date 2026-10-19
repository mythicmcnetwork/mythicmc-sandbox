package com.mythicmc.sandboxmc.build.commands.tools.api.give;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.CreativeExecutor;
import com.mythicmc.sandboxmc.build.commands.patterns.PatternParseException;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.item.ItemStack;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public abstract class ToolItemExecutor<ItemBound, PlayerBound> extends CreativeExecutor {
    private static final Logger LOG = LoggerFactory.getLogger(ToolItemExecutor.class);

    private final CreativeTool<ItemBound, PlayerBound> tool;
    private final CreativeToolType toolType;
    private final ToolDataType dataType;

    public ToolItemExecutor(CreativeTool<ItemBound, PlayerBound> tool, ToolDataType dataType) {
        this.tool = tool;
        this.toolType = tool.getType();
        this.dataType = dataType;
    }

    @Override
    public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
        boolean canEdit = player.canEditWorld();

        CreativeToolType toolType = tool.getType();
        if (!toolType.canInstantiate()) {
            player.sendPit(NamedTextColor.RED, Strings.text("build.commands.tools.api.give.tool-item-executor.cant.title"), MiniText.mm(Strings.text("build.commands.tools.api.give.tool-item-executor.cant-spawn.message")));
            return;
        }

        if (!canEdit && !toolType.isAvailableWithoutBuildPerms()) {
            player.sendPit(NamedTextColor.RED, Strings.text("build.commands.tools.api.give.tool-item-executor.cant.title"), MiniText.mm(Strings.text("build.commands.tools.api.give.tool-item-executor.no-perms.message")));
            return;
        }

        ItemStack inHand = player.getItemInMainHand();
        if (tool.isTool(inHand)) {
            ItemRef itemRef = ItemRef.mainHand(player);
            edit(player, itemRef, context);
        } else {
            give(player, context);
        }
    }

    public void give(BuildPlayer player, CommandContext context) {
        ItemStack toolStack;
        try {
            ItemBound itemBound = tool.createDefaultItemBound();
            PlayerBound playerBound = tool.getPlayerBound(player);

            modifyToolData(player, itemBound, playerBound, context);

            if (dataType == ToolDataType.PLAYER_BOUND) {
                player.getToolsStorage().set(tool.getType(), playerBound);
            }

            toolStack = tool.renderItem(itemBound, playerBound);
        } catch (PatternParseException e) {
            e.sendError(player);
            return;
        } catch (Throwable t) {
            LOG.error("Error modifying tool data for command!", t);
            player.sendPitError(MiniText.mm(Strings.text("build.commands.tools.api.give.tool-item-executor.command-error")));
            return;
        }

        int slot = player.getInventoryExtras().addToHotbar(toolStack);
        if (slot >= 0) {
            player.setHeldItemSlot((byte) slot);

            player.msg().send(MsgCat.INVENTORY,
                    NamedTextColor.GREEN, Strings.text("build.commands.tools.api.give.tool-item-executor.commanded.title"), MiniText.mm(Strings.text("build.commands.tools.api.give.tool-item-executor.commanded.message", "tool", toolType.getDisplayName())),
                    SoundEvent.BLOCK_AMETHYST_CLUSTER_STEP, 1.0);
        } else {
            player.playSound(SoundEvent.ENTITY_VILLAGER_NO, 1.0);
            player.sendPit(NamedTextColor.RED, Strings.text("build.commands.tools.api.give.tool-item-executor.eek.title"), MiniText.mm(Strings.text("build.commands.tools.api.give.tool-item-executor.eek.message", "tool", toolType.getDisplayName())));
        }
    }

    public void edit(BuildPlayer player, ItemRef itemRef, CommandContext context) {
        ItemStack toolStack;
        ToolEditFx effect;
        try {
            ItemBound itemBound = tool.getItemBound(itemRef);
            PlayerBound playerBound = tool.getPlayerBound(player);

            modifyToolData(player, itemBound, playerBound, context);

            if (dataType == ToolDataType.PLAYER_BOUND) {
                player.getToolsStorage().set(tool.getType(), playerBound);
            }

            toolStack = tool.renderItem(itemBound, playerBound);
            effect = createEditFx(player, itemBound, playerBound, context);
        } catch (Throwable t) {
            LOG.error("Error modifying tool data for command!", t);
            player.sendPitError(MiniText.mm(Strings.text("build.commands.tools.api.give.tool-item-executor.command-error")));
            return;
        }

        boolean edited = itemRef.setIfDidntChange(toolStack);
        if (!edited) {
            player.playSound(SoundEvent.ENTITY_ENDERMAN_TELEPORT, 0.6);
            player.sendPit(NamedTextColor.RED, Strings.text("build.commands.tools.api.give.tool-item-executor.oops.title"), MiniText.mm(Strings.text("build.commands.tools.api.give.tool-item-executor.oops.message")));
            return;
        }

        dataType.sendPit(player, effect.details());
        player.playSound(effect.sound(), effect.pitch());
    }

    public abstract void modifyToolData(BuildPlayer player, ItemBound settings, PlayerBound pref, CommandContext context) throws PatternParseException;

    public abstract ToolEditFx createEditFx(BuildPlayer player, ItemBound settings, PlayerBound pref, CommandContext context);
}