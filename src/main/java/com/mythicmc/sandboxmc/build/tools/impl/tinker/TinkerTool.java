package com.mythicmc.sandboxmc.build.tools.impl.tinker;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.build.blocks.KloonPlacementRules;
import com.mythicmc.sandboxmc.build.support.CoolSound;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.support.BlockFmt;
import com.mythicmc.sandboxmc.build.support.BoundingBoxUtils;
import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.history.builtin.BlockChange;
import com.mythicmc.sandboxmc.build.menu.patterns.tinker.TinkerBlockMenu;
import com.mythicmc.sandboxmc.build.menu.util.CreativeConsumer;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.click.ToolClick;
import com.mythicmc.sandboxmc.build.tools.click.impl.BlockToolClick;
import com.mythicmc.sandboxmc.build.tools.data.ToolDataDef;
import com.mythicmc.sandboxmc.build.tools.impl.tinker.commands.TinkerCommand;
import com.mythicmc.sandboxmc.build.tools.impl.tinker.edit.TinkerEditHandler;
import com.mythicmc.sandboxmc.build.tools.impl.tinker.edit.TinkerEditHandlers;
import com.mythicmc.sandboxmc.build.tools.impl.tinker.menu.TinkerToolMenu;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.build.support.RandUtil;
import com.mythicmc.sandboxmc.core.gui.support.InputFmt;
import com.mythicmc.sandboxmc.build.support.physics.Collisions;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.command.builder.Command;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.ItemStack;
import net.minestom.server.sound.SoundEvent;

import java.util.Arrays;
import java.util.List;

import static com.mythicmc.sandboxmc.build.tools.impl.tinker.TinkerTool.*;

public class TinkerTool extends CreativeTool<Settings, Preferences> {
    private final TinkerEditHandlers editHandlers = new TinkerEditHandlers();

    public TinkerTool() {
        super(CreativeToolType.TINKER, new ToolDataDef<>(Settings::new, Settings.class, Preferences::new, Preferences.class));
    }

    @Override
    protected void handleUse(BuildPlayer player, ToolClick click) {
        if (player.isSneaking()) {
            handleBlockPick(player, click);
        } else if (click.isRightClick()) {
            handleEditBlock(player, click);
        } else {
            handleOpenEditMenu(player, click);
        }
    }

    private void handleBlockPick(BuildPlayer player, ToolClick click) {
        Point blockPos = player.getTargetBlockPosition(64);
        if (blockPos == null) {
            player.playSound(SoundEvent.ENTITY_ARMADILLO_BRUSH, Pitch.rng(1.9, 0.1));
            return;
        }

        CreativeInstance instance = player.getInstance();
        Block block = instance.getBlock(blockPos);
        ItemStack item = new TinkeredBlock(block).toItem();

        player.msg().send(MsgCat.INVENTORY,
                NamedTextColor.GREEN, Strings.text("build.tools.impl.tinker.tinker-tool.msg.title.picked-up"),
                MiniText.mm(Strings.text("build.tools.impl.tinker.tinker-tool.msg.picked-up", "name", TinkeredBlock.getNameMM(block))),
                SoundEvent.ENTITY_ARMADILLO_BRUSH, Pitch.rng(1.5, 0.2));

        player.getInventoryExtras().grab(item);
    }

    private void handleEditBlock(BuildPlayer player, ToolClick click) {
        if (!(click instanceof BlockToolClick blockClick)) {
            return;
        }
        BlockVec blockPos = blockClick.blockPosition().asBlockVec();
        Block block = player.getInstance().getBlock(blockPos);

        Vec raycastEntry = Collisions.raycastBoxGetPoint(player.getEyeRay(), BoundingBoxUtils.fromBlock(blockPos));
        if (raycastEntry == null) {
            raycastEntry = new Vec(0, 0, 0);
        } else {
            raycastEntry = raycastEntry.sub(blockPos);
        }

        Vec cursorPos = blockClick.cursorPosition();
        if (cursorPos == null) {
            cursorPos = raycastEntry;
        }

        TinkerEditHandler editHandler = editHandlers.get(block);
        if (editHandler == null) {
            player.playSound(SoundEvent.BLOCK_NOTE_BLOCK_BASEDRUM, Pitch.rng(0.9, 0.2), 0.15);
            //player.sendPit(MiniMessageTemplate.TITLE_COLOR, "TINKER", MiniText.mm("<gray>Mmh... nothing happens from clicking " + String.valueOf(BlockFmt.getName(block)) + "..."));
        } else {
            block = editHandler.edit(blockPos, cursorPos, raycastEntry, block);
            if (block == null) {
                player.sendPitError(MiniText.mm(Strings.text("build.tools.impl.tinker.tinker-tool.msg.missing-impl")));
            } else {
                player.getInstance().setBlock(blockPos, block);
                player.playSound(SoundEvent.BLOCK_BAMBOO_WOOD_BUTTON_CLICK_ON, Pitch.rng(0.5, 0.32), 0.15);
            }
        }
    }

    private void handleOpenEditMenu(BuildPlayer player, ToolClick click) {
        Point blockPos = player.getTargetBlockPosition(64);
        if (blockPos == null) {
            player.playSound(SoundEvent.ENTITY_ARMADILLO_BRUSH, Pitch.rng(1.9, 0.1));
            return;
        }

        CreativeInstance instance = player.getInstance();
        Block block = instance.getBlock(blockPos);
        if (block.properties().isEmpty()) {
            player.sendPit(NamedTextColor.RED, RandUtil.getRandom(CONFUSION), MiniText.mm(Strings.text("build.tools.impl.tinker.tinker-tool.msg.cant-tinker", "name", BlockFmt.getName(block))));
            player.playSound(SoundEvent.ENTITY_ARMADILLO_BRUSH, Pitch.rng(1.5, 0.35));
            return;
        }

        CreativeConsumer<Block> editBlock = (_, editedBlock) -> {
            Block blockBefore = instance.getBlock(blockPos);
            editedBlock = KloonPlacementRules.injectHandler(editedBlock);
            instance.setBlock(blockPos, editedBlock);

            CoolSound sound = new CoolSound(SoundEvent.BLOCK_NOTE_BLOCK_CHIME, Pitch.base(computePitch(editedBlock)));
            player.playSound(sound.soundEvent(), sound.pitch(), sound.volume());
            player.addToHistory(CreativeToolType.TINKER, Strings.text("build.tools.impl.tinker.tinker-tool.change.title"),
                    MiniText.mm(Strings.text("build.tools.impl.tinker.tinker-tool.change.description", "name", BlockFmt.getName(editedBlock))), sound,
                    new BlockChange(blockPos, blockBefore, editedBlock));
        };

        player.playSound(SoundEvent.ENTITY_ARMADILLO_BRUSH, Pitch.rng(0.5, 0.35));

        new TinkerBlockMenu(null, block)
                .withOnEdit(editBlock)
                .display(player.getPlayer());
    }

    private double computePitch(Block block) {
        int diff = Math.abs(block.stateId() - block.defaultState().stateId());
        int available = block.possibleStates().size();
        return 0.6 + ((double) diff / available) * 1.3;
    }

    @Override
    public void writeUsage(List<Component> lore, Settings settings, Preferences preferences) {
        lore.add(MiniText.mm(String.valueOf(InputFmt.LEFT_CLICK_GREEN) + Strings.text("build.tools.impl.tinker.tinker-tool.usage.menu.label")));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.tinker.tinker-tool.usage.menu.description")));
        lore.add(Component.empty());
        lore.add(MiniText.mm(String.valueOf(InputFmt.RIGHT_CLICK_GREEN) + Strings.text("build.tools.impl.tinker.tinker-tool.usage.edit.label")));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.tinker.tinker-tool.usage.edit.description")));
        lore.add(Component.empty());
        lore.add(MiniText.mm(String.valueOf(InputFmt.SNEAK_CLICK_GREEN) + Strings.text("build.tools.impl.tinker.tinker-tool.usage.pick.label")));
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.tinker.tinker-tool.usage.pick.description")));
    }

    @Override
    public void openSettingsMenu(BuildPlayer p, ItemRef itemRef) {
        new TinkerToolMenu(this, itemRef).display(p.getPlayer());
    }

    @Override
    public List<Command> createCommands() {
        return Arrays.asList(
                new TinkerCommand()
        );
    }

    public static class Settings {

    }

    public static class Preferences {

    }

    private static final List<String> CONFUSION = Strings.lines("build.tools.impl.tinker.tinker-tool.confusion");
}
