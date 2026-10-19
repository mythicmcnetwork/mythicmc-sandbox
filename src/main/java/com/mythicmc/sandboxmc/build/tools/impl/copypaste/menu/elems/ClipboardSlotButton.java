package com.mythicmc.sandboxmc.build.tools.impl.copypaste.menu.elems;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.storage.world.WorldDef;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.support.BoundingBoxUtils;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.storage.playerdata.clipboard.WorldClip;
import com.mythicmc.sandboxmc.build.storage.playerdata.clipboard.WorldClipDetails;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.impl.copypaste.CopyPasteSettings;
import com.mythicmc.sandboxmc.build.tools.impl.copypaste.CopyPasteTool;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

import java.util.UUID;


public class ClipboardSlotButton implements ChestButton {
    private final int clipboardIndex;
    private final int slot;

    public ClipboardSlotButton(int clipboardIndex, int slot) {
        this.clipboardIndex = clipboardIndex;
        this.slot = slot;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);

        if (click.isRightClick()) {
            handleClearSlot(player);
        } else {
            handleLeftClick(player);
        }
    }

    public void handleClearSlot(BuildPlayer player) {
        WorldClip clip = player.getClipboard().getClip(clipboardIndex);
        if (clip == null) {
            return;
        }

        player.getClipboard().remove(clip);
        ChestMenuInv.rerender(player.getPlayer());

        player.msg().send(MsgCat.TOOL,
                NamedTextColor.GREEN, Strings.text("build.tools.impl.copypaste.menu.elems.clipboard-slot-button.cleared.title"),
                MiniText.mm(Strings.text("build.tools.impl.copypaste.menu.elems.clipboard-slot-button.cleared.body", "index", clipboardIndex + 1)),
                SoundEvent.ENTITY_BREEZE_SLIDE, Pitch.rng(1.8, 0.2));
    }

    public void handleLeftClick(BuildPlayer player) {
        WorldClip clip = player.getClipboard().getClip(clipboardIndex);
        if (clip == null) {
            return;
        }

        ItemStack inHand = player.getItemInMainHand();
        CopyPasteTool copyPaste = (CopyPasteTool) player.getCreative().getToolsListener().get(CreativeToolType.COPY_PASTE);
        if (copyPaste.isTool(inHand)) {
            UUID selectedId = copyPaste.getItemBound(inHand).getClipId();
            if (clip.id().equals(selectedId)) {
                return;
            }

            copyPaste.editItemBound(player, ItemRef.mainHand(player), settings -> {
                settings.setClip(clip);
                ToolDataType.ITEM_BOUND.sendMsg(player, MiniText.mm(Strings.text("build.tools.impl.copypaste.menu.elems.clipboard-slot-button.set.body", "index", clipboardIndex + 1)),
                        SoundEvent.ENTITY_BREEZE_SLIDE, 0.62f, 0.5f);
            });
            ChestMenuInv.rerender(player.getPlayer());
        } else {
            CopyPasteSettings settings = new CopyPasteSettings();
            settings.setClip(clip);
            copyPaste.giveToPlayer(player, settings);
        }
    }

    @Override
    public ItemStack renderButton(Player p) {
        BuildPlayer player = BuildPlayer.of(p);

        Component name = MiniText.mm(Strings.text("build.tools.impl.copypaste.menu.elems.clipboard-slot-button.title", "index", clipboardIndex + 1));

        Lore lore = new Lore();
        lore.add(MiniText.mm(Strings.text("build.tools.impl.copypaste.menu.elems.clipboard-slot-button.subtitle")));
        lore.addEmpty();

        WorldClip clip = player.getClipboard().getClip(clipboardIndex);
        if (clip == null) {
            lore.add(MiniText.mm(Strings.text("build.tools.impl.copypaste.menu.elems.clipboard-slot-button.empty")));
            return MenuStack.of(Material.STONE_BUTTON, name, lore);
        }

        WorldClipDetails details = clip.details();
        BoundingBox boundingBox = clip.volume().toCuboid();

        String dimensionsFmt = BoundingBoxUtils.fmtDimensions(boundingBox);
        lore.add(MiniText.mm(Strings.text("build.tools.impl.copypaste.menu.elems.clipboard-slot-button.dimensions", "dims", dimensionsFmt)));

        long volume = BoundingBoxUtils.volumeRounded(boundingBox);
        String volumeFmt = NumberFmt.NO_DECIMAL.format(volume);
        if (volume == 1) {
            lore.add(MiniText.mm(Strings.text("build.tools.impl.copypaste.menu.elems.clipboard-slot-button.volume.one")));
        } else {
            lore.add(MiniText.mm(Strings.text("build.tools.impl.copypaste.menu.elems.clipboard-slot-button.volume.many", "volume", volumeFmt)));
        }
        lore.addEmpty();

        WorldDef worldDef = player.getInstance().getWorldDef();
        if (worldDef.id().equals(details.originWorldId())) {
            lore.add(MiniText.mm(Strings.text("build.tools.impl.copypaste.menu.elems.clipboard-slot-button.origin.this-world")));
        } else {
            lore.add(MiniText.mm(Strings.text("build.tools.impl.copypaste.menu.elems.clipboard-slot-button.origin.other-world", "world", details.originWorldName())));
        }

        lore.addEmpty();
        lore.add(Strings.text("build.tools.impl.copypaste.menu.elems.clipboard-slot-button.hint.clear"));

        ItemBuilder2 builder = MenuStack.of(Material.HEAVY_CORE);

        ItemStack inHand = player.getItemInMainHand();
        CreativeTool tool = player.getCreative().getToolsListener().get(inHand);
        if (tool instanceof CopyPasteTool copyPaste) {
            UUID selectedId = copyPaste.getItemBound(inHand).getClipId();
            if (clip.id().equals(selectedId)) {
                builder.glowing();
                lore.add(Strings.text("build.tools.impl.copypaste.menu.elems.clipboard-slot-button.hint.in-use"));
            } else{
                lore.add(Strings.text("build.tools.impl.copypaste.menu.elems.clipboard-slot-button.hint.select"));
            }
        } else {
            lore.add(Strings.text("build.tools.impl.copypaste.menu.elems.clipboard-slot-button.hint.grab"));
        }

        return builder.name(name).lore(lore).build();
    }
}
