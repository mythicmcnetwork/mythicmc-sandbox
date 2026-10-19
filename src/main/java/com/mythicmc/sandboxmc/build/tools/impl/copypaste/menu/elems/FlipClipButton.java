package com.mythicmc.sandboxmc.build.tools.impl.copypaste.menu.elems;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.SkinCache;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.tools.impl.copypaste.CopyPasteSettings;
import com.mythicmc.sandboxmc.build.tools.impl.copypaste.CopyPasteTool;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.build.support.Axis;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.network.player.ResolvableProfile;
import net.minestom.server.sound.SoundEvent;

import java.util.function.BiConsumer;
import java.util.function.Function;


public class FlipClipButton implements ChestButton {
    private final CopyPasteTool tool;
    private final ItemRef itemRef;
    private final Axis axis;
    private final Function<CopyPasteSettings, Boolean> isFlipped;
    private final BiConsumer<CopyPasteSettings, Boolean> setFlipped;
    private final int slot;

    public FlipClipButton(CopyPasteTool tool, ItemRef itemRef, Axis axis, Function<CopyPasteSettings, Boolean> isFlipped, BiConsumer<CopyPasteSettings, Boolean> setFlipped, int slot) {
        this.tool = tool;
        this.itemRef = itemRef;
        this.axis = axis;
        this.isFlipped = isFlipped;
        this.setFlipped = setFlipped;
        this.slot = slot;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);

        CopyPasteSettings settings = tool.getItemBound(itemRef);
        boolean flipped = !isFlipped.apply(settings);
        boolean edited = tool.editItemBound(player, itemRef, s -> setFlipped.accept(s, flipped));
        if (edited) {
            player.playSound(SoundEvent.ENTITY_BREEZE_JUMP, Pitch.rng(1.6, 0.2));
            if (flipped) {
                player.msg().send(MsgCat.TOOL, NamedTextColor.GREEN, Strings.text("build.tools.impl.copypaste.menu.elems.flip-clip-button.flipped.title"),
                        MiniText.mm(Strings.text("build.tools.impl.copypaste.menu.elems.flip-clip-button.axis-body", "axis", axis.name())));
            } else {
                player.msg().send(MsgCat.TOOL, NamedTextColor.RED, Strings.text("build.tools.impl.copypaste.menu.elems.flip-clip-button.unflipped.title"),
                        MiniText.mm(Strings.text("build.tools.impl.copypaste.menu.elems.flip-clip-button.axis-body", "axis", axis.name())));
            }

            ChestMenuInv.rerenderButton(slot, p);
        }
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.tools.impl.copypaste.menu.elems.flip-clip-button.title", "axis", axis.name()));

        Lore lore = new Lore();
        lore.wrap(Strings.text("build.tools.impl.copypaste.menu.elems.flip-clip-button.lore", "axis", axis.name()));
        lore.addEmpty();

        CopyPasteSettings settings = tool.getItemBound(itemRef);

        boolean flipped = isFlipped.apply(settings);
        String flippedFmt = flipped
                ? Strings.text("build.tools.impl.copypaste.menu.elems.flip-clip-button.status.yep")
                : Strings.text("build.tools.impl.copypaste.menu.elems.flip-clip-button.status.nope");
        lore.add(MiniText.mm(Strings.text("build.tools.impl.copypaste.menu.elems.flip-clip-button.lore.flipped", "status", flippedFmt)));
        lore.addEmpty();

        lore.add(Strings.text("build.tools.impl.copypaste.menu.elems.flip-clip-button.lore.toggle"));

        ResolvableProfile head = SkinCache.toHead(getHeadValue(flipped));
        return MenuStack.ofHead(head).name(name).lore(lore).build();
    }

    private String getHeadValue(boolean enabled) {
        return switch (axis) {
            case X -> enabled
                    ? "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMmE0Y2FiYjY5Y2E4ZTUxNDY1YjkzYTQ2NDhkYWEzMWMzYzY0MzA2ZDlkYzM4YzczZWEyMmYyYjNkZTQ0YjUwOCJ9fX0="
                    : "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNjhjYmRiOTk4ZmI0ZDVlMjg5NjllMjNmNGJiODdjOWRlNWMzMDNmYmViOTBhOTRkOTFkNzQ0NWE2NzNlYTU5ZCJ9fX0=";
            case Y -> throw new UnsupportedOperationException();
            case Z -> enabled
                    ? "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNWFiYWMyOGQwMjhhZTA3YjhkOTRhZDY5Nzg4MTg5YTE3MDEwZTY4MmIzNDA4YzU4NjhjNTg2MWI5YmI0M2Q0In19fQ=="
                    : "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMTQ1YTI0YjU0YjdjY2EzYjlmOTliMzM3ZWEwZDExMjliYzYxZmY2YWE4ZGYxNzc4MDY4NmQ4Y2M0OGY1NWYyNCJ9fX0=";
        };
    }
}
