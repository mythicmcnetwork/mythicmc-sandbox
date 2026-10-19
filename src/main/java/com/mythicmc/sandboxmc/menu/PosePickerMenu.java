package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.npc.Npc;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.EntityPose;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.List;

public final class PosePickerMenu extends ChestMenu {

    // Only the humanoid poses a player NPC renders; the rest of EntityPose belongs to specific mobs and looks broken.
    private static final List<EntityPose> POSES = List.of(
            EntityPose.STANDING, EntityPose.SNEAKING, EntityPose.SITTING,
            EntityPose.SLEEPING, EntityPose.SWIMMING, EntityPose.FALL_FLYING);

    private final Npc npc;

    public PosePickerMenu(Npc npc) {
        super(Strings.text("menu.pose-picker-menu.title"));
        this.npc = npc;
        setTitleFunction(p -> MiniText.mm(Strings.text("menu.pose-picker-menu.title")));
    }

    public void open(Player player) {
        display(player);
    }

    @Override
    protected void registerButtons() {
        ChestLayouts.INSIDE.distribute(POSES, (slot, pose) -> {
            boolean selected = pose == npc.pose();
            reg(slot, new TileButton(tile(pose, selected), player -> {
                npc.pose(pose);
                Sounds.confirm(player);
                Msg.changed(player, Msg.SUCCESS, "menu.pose-picker-menu.feedback.subject",
                        "menu.pose-picker-menu.feedback.set", "pose", label(pose));
                new PosePickerMenu(npc).open(player);
            }));
        });

        reg(size.bottomCenter() - 1, new TileButton(backTile(), player -> new NpcEditMenu(npc).open(player)));
        reg(size.bottomCenter(), new TileButton(closeTile(), Player::closeInventory));
    }

    private ItemStack tile(EntityPose pose, boolean selected) {
        Component name = MiniText.mm("<title>" + label(pose));
        Lore lore = new Lore();
        lore.add(MiniText.mm(Strings.text("menu.pose-picker-menu.id-label", "id", pose.name().toLowerCase())));
        lore.addEmpty();
        lore.add(selected ? Strings.text("menu.pose-picker-menu.current") : Strings.text("menu.pose-picker-menu.select-cta"));
        var builder = MenuStack.of(icon(pose)).hideFlags().name(name).lore(lore);
        if (selected) {
            builder.glowing();
        }
        return builder.build();
    }

    private ItemStack backTile() {
        Component name = MiniText.mm(Strings.text("menu.pose-picker-menu.back.name"));
        return MenuStack.of(Material.ARROW, name, new Lore());
    }

    private ItemStack closeTile() {
        return MenuStack.of(Material.BARRIER, MiniText.mm(Strings.text("menu.pose-picker-menu.close.name")), new Lore());
    }

    /** Still names poses the picker no longer offers: an NPC saved with one keeps it. */
    public static String label(EntityPose pose) {
        return switch (pose) {
            case SNEAKING -> Strings.text("menu.pose-picker-menu.label.crouching");
            case FALL_FLYING -> Strings.text("menu.pose-picker-menu.label.flying");
            default -> titleCase(pose.name());
        };
    }

    private static Material icon(EntityPose pose) {
        return switch (pose) {
            case STANDING -> Material.ARMOR_STAND;
            case SNEAKING -> Material.LEATHER_BOOTS;
            case SITTING -> Material.OAK_STAIRS;
            case SLEEPING -> Material.RED_BED;
            case SWIMMING -> Material.WATER_BUCKET;
            case FALL_FLYING -> Material.ELYTRA;
            default -> Material.ARMOR_STAND;
        };
    }

    private static String titleCase(String enumName) {
        StringBuilder out = new StringBuilder();
        for (String word : enumName.toLowerCase().split("_")) {
            if (word.isEmpty()) {
                continue;
            }
            if (out.length() > 0) {
                out.append(' ');
            }
            out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return out.toString();
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.NPCS);
    }
}
