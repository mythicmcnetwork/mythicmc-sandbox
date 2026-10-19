package com.mythicmc.sandboxmc.build.masks;

import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.build.masks.menu.EditMaskItemMenu;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.support.ArmorSlot;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.support.nbt.NBT;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.tools.security.ToolSignature;
import net.kyori.adventure.nbt.BinaryTag;
import net.kyori.adventure.nbt.CompoundBinaryTag;
import net.kyori.adventure.nbt.ListBinaryTag;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.util.HSVLike;
import net.kyori.adventure.util.RGBLike;
import net.minestom.server.color.Color;
import net.minestom.server.component.DataComponents;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.tag.Tag;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class MaskItem {
    public static final Tag<BinaryTag> TAG = Tag.NBT("kloon_creative:mask_fashion");

    public static final TextColor TEXT_COLOR = TextColor.color(195, 99, 255);
    public static final String TEXT_HEX = TEXT_COLOR.asHexString();

    private final Material material;
    private final Color armorColor;
    private final MasksUnion union;
    private final List<MaskWithData<?>> masks;

    public static final int MASKS_LIMIT = 5;
    public static final MasksUnion DEFAULT_UNION = MasksUnion.OR;

    public MaskItem(Material material, Color armorColor, MasksUnion union, List<MaskWithData<?>> masks) {
        this.material = material;
        this.armorColor = armorColor;
        this.union = union;
        this.masks = masks;
    }

    public Material getMaterial() {
        return material;
    }

    public MasksUnion getUnion() {
        return union;
    }

    public List<MaskWithData<?>> getMasks() {
        return masks;
    }

    public MaskItem withMaterial(Material material) {
        return new MaskItem(material, armorColor, union, new ArrayList<>(masks));
    }

    public MaskItem withArmorColor(Color color) {
        return new MaskItem(material, color, union, new ArrayList<>(masks));
    }

    public MaskItem withUnion(MasksUnion union) {
        return new MaskItem(material, armorColor, union, new ArrayList<>(masks));
    }

    public MaskItem withAddedMask(MaskWithData<?> added) {
        List<MaskWithData<?>> masksCopy = new ArrayList<>(masks);
        masksCopy.removeIf(mask -> mask.id().equals(added.id()));
        masksCopy.add(added);
        masksCopy = masksCopy.subList(0, Math.min(MASKS_LIMIT, masksCopy.size()));
        return new MaskItem(material, armorColor, union, masksCopy);
    }

    public MaskItem withEditedMask(MaskWithData<?> edited) {
        List<MaskWithData<?>> masksCopy = new ArrayList<>(masks);
        masksCopy.replaceAll(mask -> {
            if (mask.id().equals(edited.id())) {
                return edited;
            }
            return mask;
        });
        return new MaskItem(material, armorColor, union, masksCopy);
    }

    public MaskItem withRemovedMask(UUID maskId) {
        List<MaskWithData<?>> masksCopy = new ArrayList<>(masks);
        masksCopy.removeIf(mask -> mask.id().equals(maskId));
        return new MaskItem(material, armorColor, union, masksCopy);
    }

    public ItemStack renderItem() {
        ItemBuilder2 builder = new ItemBuilder2(material);
        builder.name(getItemName());
        builder.lore(getItemLore());
        builder.hideFlags();

        CompoundBinaryTag fashionNbt = NBT.compound(c -> {
            c.putString("union", union.getDbKey());

            List<CompoundBinaryTag> maskTags = masks.stream()
                    .map(mask -> NBT.compound(mask, MaskWithData.NBT_CODEC))
                    .toList();
            c.putCompoundList("masks", maskTags);
        });
        builder.tag(TAG, fashionNbt);

        ItemStack stack = builder.build();
        stack = stack.with(DataComponents.DYED_COLOR, armorColor);
        stack = ToolSignature.signed(stack);
        return stack;
    }

    private Component getItemName() {
        if (masks.isEmpty()) {
            return MiniText.mm(Strings.text("build.masks.mask-item.no-mask"));
        }
        MaskWithData first = masks.getFirst();
        MaskType type = first.type();
        if (masks.size() == 1) {
            String appendMM = type.renderNameAppendMM(first);
            return appendMM == null
                    ? MiniText.mm("<" + type.getColor().asHexString() + ">" + type.getNameMM())
                    : MiniText.mm("<" + type.getColor().asHexString() + ">" + type.getNameMM() + " <white>(" + appendMM + ")");
        }
        boolean allSameType = masks.stream().allMatch(m -> m.type() == type);
        if (allSameType) {
            return MiniText.mm("<" + type.getColor().asHexString() + ">" + Strings.text("build.masks.mask-item.multi-type", "name", type.getNameMM()));
        } else {
            return MiniText.mm("<" + TEXT_COLOR.asHexString() + ">" + Strings.text("build.masks.mask-item.multi-mask"));
        }
    }

    private Lore getItemLore() {
        Lore lore = new Lore();
        lore.add(MiniText.mm(Strings.text("build.masks.mask-item.lore.wearable-mask")));
        lore.addEmpty();

        ArmorSlot slot = ArmorSlot.get(material);
        lore.add(MiniText.mm("<green>" + slot.icon() + " <" + TEXT_COLOR.asHexString() + "><b>" + Strings.text("build.masks.mask-item.lore.wearable")));
        lore.wrap(Strings.text("build.masks.mask-item.lore.filters"));
        lore.addEmpty();

        if (masks.isEmpty()) {
            lore.wrap(Strings.text("build.masks.mask-item.lore.no-masks-defined"));
        } else {
            if (masks.size() > 1) {
                switch (union) {
                    case OR -> lore.add(Strings.text("build.masks.mask-item.lore.at-least-one"));
                    case AND -> lore.add(Strings.text("build.masks.mask-item.lore.all-must"));
                }
            } else {
                lore.add(Strings.text("build.masks.mask-item.lore.must-be-true"));
            }
            masks.forEach(mask -> {
                MaskType type = mask.type();
                lore.add(type.getConditionBulletPoint(mask.data(), mask.negated(), masks.size() == 1));
            });
        }
        return lore;
    }

    public void openEditMenu(BuildPlayer player, ItemRef itemRef) {
        new EditMaskItemMenu(player, this, itemRef).display(player.getPlayer());
    }

    public static boolean is(ItemStack item) {
        return item.getTag(TAG) instanceof CompoundBinaryTag;
    }

    @Nullable
    public static MaskItem get(ItemStack item) {
        BinaryTag tagNbt = item.getTag(TAG);
        if (!(tagNbt instanceof CompoundBinaryTag compound)) {
            return null;
        }

        RGBLike dyedItemColor = item.get(DataComponents.DYED_COLOR);
        Color color = dyedItemColor == null
                ? new Color(255, 0, 0)
                : new Color(dyedItemColor);

        MasksUnion union = MasksUnion.BY_DB_KEY.get(compound.getString("union"), DEFAULT_UNION);

        ListBinaryTag listNbt = compound.getList("masks");
        List<MaskWithData<?>> masks = new ArrayList<>(listNbt.size());
        for (int i = 0; i < listNbt.size(); ++i) {
            CompoundBinaryTag maskNbt = listNbt.getCompound(i);
            MaskWithData<?> mask = MaskWithData.NBT_CODEC.decode(maskNbt);
            masks.add(mask);
        }
        return new MaskItem(item.material(), color, union, masks);
    }

    public static Color generateRandomArmorColor() {
        ThreadLocalRandom rand = ThreadLocalRandom.current();
        HSVLike randHsv = HSVLike.hsvLike(
                rand.nextFloat(),
                0.92f + rand.nextFloat() * 0.08f,
                0.95f + rand.nextFloat() * 0.05f);
        return new Color(TextColor.color(randHsv));
    }
}
