package com.mythicmc.sandboxmc.blocktrigger;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.event.player.PlayerBlockBreakEvent;
import net.minestom.server.event.player.PlayerBlockInteractEvent;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.tag.Tag;

public final class BlockTriggerWand {

    private static final Tag<Boolean> WAND = Tag.Boolean("block_trigger_wand");

    private BlockTriggerWand() {
    }

    public static ItemStack item() {
        return new ItemBuilder(Material.BLAZE_ROD)
                .name("#ED4FF5" + Style.smallCaps(Strings.text("blocktrigger.block-trigger-wand.item.name")))
                .lore(
                        Style.LORE + Style.smallCaps(Strings.text("blocktrigger.block-trigger-wand.item.lore.action"))
                                + " &8- " + Style.LORE + Strings.text("blocktrigger.block-trigger-wand.item.lore.wire"),
                        "",
                        Style.CTA + Style.smallCaps(Strings.text("blocktrigger.block-trigger-wand.item.lore.hint")))
                .glow(true)
                .build()
                .withTag(WAND, true);
    }

    public static boolean isWand(ItemStack stack) {
        return stack != null && Boolean.TRUE.equals(stack.getTag(WAND));
    }

    public static void register() {
        var events = MinecraftServer.getGlobalEventHandler();

        events.addListener(PlayerBlockInteractEvent.class, event -> {
            if (event.getHand() != PlayerHand.MAIN || !isWand(event.getPlayer().getItemInMainHand())) {
                return;
            }
            event.setCancelled(true);
            Player player = event.getPlayer();
            if (!Access.can(player, Capability.BUILD)) {
                Msg.fail(player, Strings.text("blocktrigger.block-trigger-wand.no-permission"));
                Sounds.fail(player);
                return;
            }
            House house = SandboxServices.houses() == null ? null
                    : SandboxServices.houses().byInstance(player.getInstance());
            if (house == null) {
                Msg.fail(player, Strings.text("blocktrigger.block-trigger-wand.outside-sandbox"));
                Sounds.fail(player);
                return;
            }
            BlockVec pos = event.getBlockPosition();
            // Audit on first wiring only: getOrCreate runs on every open.
            boolean wasWired = SandboxServices.blockTriggers().get(house, pos) != null;
            BlockTrigger trigger = SandboxServices.blockTriggers().getOrCreate(house, pos);
            if (!wasWired) {
                AuditLog.record(house, player, AuditAction.TRIGGER_SAVED,
                        pos.blockX() + ", " + pos.blockY() + ", " + pos.blockZ(),
                        Strings.text("blocktrigger.block-trigger-wand.audit-detail"), pos);
            }
            Sounds.click(player);
            new BlockTriggerMenu(SandboxServices.engine(), house, pos, trigger).display(player);
        });

        events.addListener(PlayerBlockBreakEvent.class, event -> {
            if (isWand(event.getPlayer().getItemInMainHand())) {
                event.setCancelled(true);
            }
        });
    }
}
