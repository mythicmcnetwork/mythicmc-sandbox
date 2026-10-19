package com.mythicmc.sandboxmc.build.tools;

import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.tools.click.ToolClick;
import com.mythicmc.sandboxmc.build.tools.click.impl.InventoryToolClick;
import com.mythicmc.sandboxmc.build.tools.data.ItemBoundPattern;
import com.mythicmc.sandboxmc.build.tools.data.ToolData;
import com.mythicmc.sandboxmc.build.tools.data.ToolDataDef;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.tools.security.ToolSignature;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.command.builder.Command;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.tag.Tag;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

public abstract class CreativeTool<TItemBound, TPlayerBound> {
    public static final Tag<String> TOOL_TYPE_TAG = Tag.String("sandbox_build:tool_type");
    public static final Tag<String> TOOL_DATA = Tag.String("sandbox_build:tool_data");
    public static final Tag<String> UNSTACKABLE = Tag.String("sandbox_build:unstackable");

    protected final CreativeToolType toolType;
    private final ToolDataDef<TItemBound, TPlayerBound> dataDef;

    protected CreativeTool(CreativeToolType type, ToolDataDef<TItemBound, TPlayerBound> dataDef) {
        this.toolType = type;
        this.dataDef = dataDef;
    }

    public CreativeToolType getType() {
        return toolType;
    }

    public final void giveToPlayer(BuildPlayer player) {
        player.getInventory().addItemStack(renderNewItem(player));
    }

    public final void giveToPlayer(BuildPlayer player, TItemBound itemBound) {
        player.getInventory().addItemStack(renderItem(itemBound, getPlayerBound(player)));
    }

    public boolean isTool(ItemStack item) {
        return toolType.getDbKey().equals(item.getTag(TOOL_TYPE_TAG));
    }

    public final ItemStack renderNewItem(BuildPlayer player) {
        return renderItem(dataDef.createDefaultItemBound(), getPlayerBound(player));
    }

    public final ItemStack renderItem(TItemBound itemBound, BuildPlayer player) {
        return renderItem(itemBound, getPlayerBound(player));
    }

    public final ItemStack renderItem(TItemBound itemBound, TPlayerBound playerBound) {
        ItemStack itemStack = renderOverride(itemBound, playerBound);
        if (itemStack == null) {
            itemStack = toolBuilder(itemBound).lore(getItemLore(itemBound, playerBound)).build();
        }
        return ToolSignature.signed(itemStack);
    }

    @Nullable
    public ItemStack renderOverride(TItemBound itemBound, TPlayerBound playerBound) {
        return null;
    }

    protected List<Component> getItemLore(TItemBound settings, TPlayerBound preferences) {
        List<Component> lore = new ArrayList<>();
        lore.add(toolType.getCategory().getLoreLine());
        lore.add(Component.empty());
        writeUsage(lore, settings, preferences);
        return lore;
    }

    public Component renderName(TItemBound settings) {
        if (settings instanceof ItemBoundPattern withPattern && withPattern.hasPattern()) {
            return MiniText.mm("<white>" + toolType.getDisplayName() + " (" + withPattern.getPattern().labelMM() + "<white>)");
        }
        return MiniText.mm("<white>" + toolType.getDisplayName());
    }

    public void writeUsage(List<Component> lore, TItemBound settings, TPlayerBound preferences) {
        lore.add(MiniText.mm(Strings.text("build.tools.creative-tool.default-usage")));
    }

    protected final ItemBuilder2 toolBuilder(TItemBound settings) {
        return toolBuilder(settings, toolType.getMaterial());
    }

    protected final ItemBuilder2 toolBuilder(TItemBound settings, Material forceMaterial) {
        ItemBuilder2 builder = new ItemBuilder2(forceMaterial)
                .name(renderName(settings))
                .tag(TOOL_TYPE_TAG, toolType.getDbKey())
                .tag(UNSTACKABLE, UUID.randomUUID().toString())
                .hideFlags();
        if (settings != null && dataDef.itemBoundClass() != Void.class) {
            builder.tag(TOOL_DATA, ToolData.DATA_GSON.toJson(settings));
        }
        return builder;
    }

    public TItemBound getItemBound(ItemStack item) {
        String dataJson = item.getTag(TOOL_DATA);
        // Settings a forged item carries are never trusted.
        if (dataJson == null || dataDef.itemBoundClass() == Void.class || !ToolSignature.isValid(item).isValid()) {
            return dataDef.createDefaultItemBound();
        }
        return ToolData.DATA_GSON.fromJson(dataJson, dataDef.itemBoundClass());
    }

    public TItemBound getItemBound(ItemRef itemRef) {
        return getItemBound(itemRef.getItem());
    }

    public boolean editItemBound(BuildPlayer player, ItemRef itemRef, Consumer<TItemBound> editor) {
        TItemBound itemBound = getItemBound(itemRef);
        editor.accept(itemBound);
        return itemRef.setIfDidntChange(renderItem(itemBound, player));
    }

    public TPlayerBound getPlayerBound(BuildPlayer player) {
        return player.getToolsStorage().get(toolType, dataDef.playerBoundClass(), dataDef.defaultPlayerBound());
    }

    public void editPlayerBound(BuildPlayer player, Consumer<TPlayerBound> editor) {
        TPlayerBound playerBound = getPlayerBound(player);
        editor.accept(playerBound);
        player.getToolsStorage().set(toolType, playerBound);
    }

    public TItemBound createDefaultItemBound() {
        return dataDef.createDefaultItemBound();
    }

    public TPlayerBound createDefaultPlayerBound() {
        return dataDef.createDefaultPlayerBound();
    }

    @Nullable
    public ToolSidebar<TItemBound, TPlayerBound> createSidebar() {
        return null;
    }

    @Nullable
    public final Lore generateSidebar(BuildPlayer player, ItemStack inHand) {
        ToolSidebar<TItemBound, TPlayerBound> sidebar = createSidebar();
        return sidebar == null ? null : sidebar.generate(player, getItemBound(inHand), getPlayerBound(player));
    }

    @Nullable
    public com.mythicmc.sandboxmc.build.tools.snipe.ToolSnipe<TItemBound> createSnipe(BuildPlayer player) {
        return null;
    }

    public boolean usesQSnipe(BuildPlayer player) {
        return createSnipe(player) != null;
    }

    public List<Command> createCommands() {
        return Collections.emptyList();
    }

    public void openSettingsMenu(BuildPlayer player, ItemRef itemRef) {
        player.sendMessage(MiniText.mm(Strings.text("build.tools.creative-tool.no-settings", "name", toolType.getDisplayName())));
    }

    public final void handleClick(BuildPlayer player, ToolClick click) {
        if (!player.canEditWorld() && !toolType.isAvailableWithoutBuildPerms()) {
            player.sendMessage(MiniText.mm(Strings.text("build.tools.creative-tool.no-permission")));
            return;
        }
        handleUse(player, click);
    }

    protected abstract void handleUse(BuildPlayer player, ToolClick click);

    public void handleClickInInventory(BuildPlayer player, InventoryToolClick click) {
    }
}
