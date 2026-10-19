package com.mythicmc.sandboxmc.build.masks;

import com.google.gson.Gson;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.masks.armorpicker.PlayerArmorPicker;
import com.mythicmc.sandboxmc.build.masks.lookup.MaskWorkCache;
import com.mythicmc.sandboxmc.build.masks.menu.EditMaskItemMenu;
import com.mythicmc.sandboxmc.build.masks.menu.editmask.NoSettingsMaskMenu;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.tools.data.ToolData;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.minestom.server.color.Color;
import net.minestom.server.command.builder.Command;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

public abstract class MaskType<Data> {
    private final String dbKey;
    private final Class<Data> itemBoundClass;
    private final Supplier<Data> defaultItemBound;

    public static final Gson DATA_GSON = ToolData.DATA_GSON;
    protected static final String PREFIX = "<dark_gray>●<gray>";

    protected MaskType(String dbKey, Class<Data> itemBoundClass, Supplier<Data> defaultItemBound) {
        this.dbKey = dbKey;
        this.itemBoundClass = itemBoundClass;
        this.defaultItemBound = defaultItemBound;
    }

    public final String getDbKey() {
        return dbKey;
    }

    public String getCommandLabel() {
        return dbKey;
    }

    public Data getData(String dataJson) {
        if (dataJson == null || dataJson.isEmpty()) {
            return defaultItemBound.get();
        }
        return DATA_GSON.fromJson(dataJson, itemBoundClass);
    }

    @Nullable
    public ItemStack giveToPlayer(BuildPlayer player) {
        MaskWithData<Data> data = createDefault();
        return giveToPlayer(player, data);
    }

    @Nullable
    public ItemStack giveToPlayer(BuildPlayer player, MaskWithData<Data> data) {
        ItemStack item = renderItem(player, data);
        boolean added = player.getInventoryExtras().grab(item);
        if (added) {
            player.msg().send(MsgCat.INVENTORY,
                    NamedTextColor.GREEN, Strings.text("build.masks.mask-type.added.title"), MiniText.mm(Strings.text("build.masks.mask-type.added.message", "mask", getNameMM())),
                    SoundEvent.BLOCK_AMETHYST_CLUSTER_STEP, Pitch.rng(0.5, 0.2));
            return item;
        } else {
            player.msg().send(MsgCat.INVENTORY,
                    NamedTextColor.RED, Strings.text("build.masks.mask-type.oops.title"), MiniText.mm(Strings.text("build.masks.mask-type.oops.message", "mask", getNameMM())),
                    SoundEvent.ENTITY_VILLAGER_NO, 1.0);
            return null;
        }
    }

    public final MaskWithData<Data> createDefault() {
        Data defaultData = defaultItemBound.get();
        return new MaskWithData<>(java.util.UUID.randomUUID(), this, false, defaultData);
    }

    public ItemStack renderItem(BuildPlayer player, MaskWithData<Data> data) {
        Material material = new PlayerArmorPicker(player).pick();
        Color armorColor = MaskItem.generateRandomArmorColor();
        MaskItem maskItem = new MaskItem(material, armorColor, MaskItem.DEFAULT_UNION, Collections.singletonList(data));

        return maskItem.renderItem();
    }

    public abstract ItemBuilder2 getIcon();

    public abstract String getName();

    public String getNameMM() {
        return "<" + getColor().asHexString() + ">" + getName();
    }

    @Nullable
    public String renderNameAppendMM(MaskWithData<Data> mask) {
        return null;
    }

    public TextColor getColor() {
        return MaskItem.TEXT_COLOR;
    }

    public abstract Lore getDatalessDescription();

    public abstract Lore getLore(Data data, boolean negated);

    public abstract Lore getConditionBulletPoint(Data data, boolean negated, boolean onlyPoint);

    public List<Command> createCommands() {
        return Collections.emptyList();
    }

    public ChestMenu createMaskMenu(EditMaskItemMenu parent, MaskWithData<Data> mask) {
        return new NoSettingsMaskMenu(parent, mask);
    }

    public abstract boolean matches(MaskWorkCache workCache, Data data, Block.Getter instance, Point blockPos, Block block);

    public boolean skip(MaskWorkCache workCache, Data data, Block block) {
        return false;
    }
}
