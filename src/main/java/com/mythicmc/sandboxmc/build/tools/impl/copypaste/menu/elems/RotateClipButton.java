package com.mythicmc.sandboxmc.build.tools.impl.copypaste.menu.elems;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.core.gui.support.SkinCache;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.tools.impl.copypaste.CopyPasteSettings;
import com.mythicmc.sandboxmc.build.tools.impl.copypaste.CopyPasteTool;
import com.mythicmc.sandboxmc.build.tools.impl.copypaste.settings.ClipRotation;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.network.player.ResolvableProfile;
import net.minestom.server.sound.SoundEvent;


public class RotateClipButton implements ChestButton {
    private final CopyPasteTool copyPaste;
    private final ItemRef itemRef;
    private final boolean clockwise;

    private static final ResolvableProfile LEFT_ARROW = SkinCache.toHead("ewogICJ0aW1lc3RhbXAiIDogMTcyMTkwNDMzMzI4MCwKICAicHJvZmlsZUlkIiA6ICIxMTM1Njg1ZTk3ZGE0ZjYyYTliNDQ3MzA0NGFiZjQ0MSIsCiAgInByb2ZpbGVOYW1lIiA6ICJNYXJpb1dsZXMiLAogICJzaWduYXR1cmVSZXF1aXJlZCIgOiB0cnVlLAogICJ0ZXh0dXJlcyIgOiB7CiAgICAiU0tJTiIgOiB7CiAgICAgICJ1cmwiIDogImh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNDhlOTBiNGM1NmU3YmVmOWE5MDgyZTgyZDRlYTY4YzEyODY3YjFiMWMxZjgwMjExZGQyOGYwMTIyMTAwMGUyIiwKICAgICAgIm1ldGFkYXRhIiA6IHsKICAgICAgICAibW9kZWwiIDogInNsaW0iCiAgICAgIH0KICAgIH0KICB9Cn0=");
    private static final ResolvableProfile RIGHT_ARROW = SkinCache.toHead("eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMzMzYWU4ZGU3ZWQwNzllMzhkMmM4MmRkNDJiNzRjZmNiZDk0YjM0ODAzNDhkYmI1ZWNkOTNkYThiODEwMTVlMyJ9fX0=");

    public RotateClipButton(CopyPasteTool copyPaste, ItemRef itemRef, boolean clockwise) {
        this.copyPaste = copyPaste;
        this.itemRef = itemRef;
        this.clockwise = clockwise;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);

        CopyPasteSettings settings = copyPaste.getItemBound(itemRef);
        ClipRotation rotation = settings.getRotation();
        ClipRotation newRotation = clockwise
                ? rotation.clockwise()
                : rotation.counterwise();

        copyPaste.editItemBound(player, itemRef, s -> {
            s.setRotation(newRotation);
        });

        Component msg = clockwise
                ? MiniText.mm(Strings.text("build.tools.impl.copypaste.menu.elems.rotate-clip-button.clockwise", "rotation", newRotation.label().toLowerCase()))
                : MiniText.mm(Strings.text("build.tools.impl.copypaste.menu.elems.rotate-clip-button.counter-clockwise", "rotation", newRotation.label().toLowerCase()));
        player.msg().send(MsgCat.TOOL,
                NamedTextColor.GREEN, Strings.text("build.tools.impl.copypaste.menu.elems.rotate-clip-button.rotated.title"), msg,
                SoundEvent.ENTITY_BREEZE_SLIDE, Pitch.rng(1.5, 0.2));

        ChestMenuInv.rerender(p);
    }

    @Override
    public ItemStack renderButton(Player p) {
        CopyPasteSettings settings = copyPaste.getItemBound(itemRef);
        ClipRotation rotation = settings.getRotation();

        Component name = clockwise
                ? MiniText.mm(Strings.text("build.tools.impl.copypaste.menu.elems.rotate-clip-button.title.clockwise"))
                : MiniText.mm(Strings.text("build.tools.impl.copypaste.menu.elems.rotate-clip-button.title.counter"));

        Lore lore = new Lore();
        lore.wrap(Strings.text("build.tools.impl.copypaste.menu.elems.rotate-clip-button.lore.desc"));
        lore.addEmpty();
        lore.add(MiniText.mm(Strings.text("build.tools.impl.copypaste.menu.elems.rotate-clip-button.lore.current", "rotation", rotation.label())));
        lore.addEmpty();
        lore.add(Strings.text("build.tools.impl.copypaste.menu.elems.rotate-clip-button.lore.rotate"));

        ItemBuilder2 builder = MenuStack.ofHead(clockwise ? RIGHT_ARROW : LEFT_ARROW);
        return builder.name(name).lore(lore).build();
    }
}
