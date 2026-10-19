package com.mythicmc.sandboxmc.build.patterns.blocks;

import com.mythicmc.sandboxmc.core.gui.support.InputFmt;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.support.io.MinecraftInputStream;
import com.mythicmc.sandboxmc.build.support.io.MinecraftOutputStream;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.PatternType;
import com.mythicmc.sandboxmc.build.patterns.impl.SingleBlockPattern;
import com.mythicmc.sandboxmc.build.tools.impl.tinker.TinkeredBlock;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.tools.security.ToolSignature;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.nbt.BinaryTag;
import net.kyori.adventure.nbt.ByteArrayBinaryTag;
import net.kyori.adventure.text.Component;
import net.minestom.server.item.ItemStack;
import net.minestom.server.sound.SoundEvent;
import net.minestom.server.tag.Tag;
import org.jetbrains.annotations.Nullable;

public record PatternBlock(CreativePattern pattern) {
    public static final Tag<BinaryTag> TAG = Tag.NBT("pattern");

    public ItemStack toItem() {
        PatternType patternType = pattern.getType();
        if (pattern instanceof SingleBlockPattern single) {
            return new TinkeredBlock(single.getBlock()).toItem();
        }

        Component name = MiniText.mm(String.valueOf(pattern.labelMM()));

        Lore lore = new Lore();
        lore.add(MiniText.mm(Strings.text("build.patterns.blocks.pattern-block.header")));
        lore.addEmpty();
        lore.add(pattern.lore());

        if (patternType.hasEditMenu()) {
            lore.addEmpty();
            lore.add(MiniText.mm(Strings.text("build.patterns.blocks.pattern-block.configure-hint", "keyboard", InputFmt.KEYBOARD)));
            lore.wrap(Strings.text("build.patterns.blocks.pattern-block.settings-hint",
                    "type", patternType.getName().toLowerCase(java.util.Locale.ROOT)));
        }

        ItemBuilder2 builder = pattern.icon().name(name).lore(lore);

        byte[] bytes = MinecraftOutputStream.toBytesSneaky(pattern, CreativePattern.CODEC);
        builder.tag(TAG, ByteArrayBinaryTag.byteArrayBinaryTag(bytes));

        ItemStack stack = builder.build();
        stack = ToolSignature.signed(stack);
        return stack;
    }

    @Nullable
    public ChestMenu createEditMenu(@Nullable ChestMenu parent, ItemRef itemRef) {
        return pattern.getType().createEditMenu(parent, pattern, (player, updated) -> {
            ItemStack updatedItem = new PatternBlock(updated).toItem();
            itemRef.setIfDidntChange(updatedItem);

            //player.sendPit(TinkeredBlock.COLOR, "PATTERN BLOCK", MiniText.mm("<gray>Updated!"));
            //player.playSound(SoundEvent.ENTITY_AXOLOTL_SPLASH, Pitch.rng(1.8, 0.2), 0.7);
        });
    }

    @Nullable
    public static PatternBlock get(ItemStack item) {
        BinaryTag patternNbt = item.getTag(TAG);
        if (!(patternNbt instanceof ByteArrayBinaryTag binaryTag)) {
            return null;
        }

        CreativePattern pattern = MinecraftInputStream.fromBytesSneaky(binaryTag.value(), CreativePattern.CODEC);
        return new PatternBlock(pattern);
    }
}
