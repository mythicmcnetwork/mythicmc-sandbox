package com.mythicmc.sandboxmc.build.tools.impl.shape.rotation;

import com.mythicmc.sandboxmc.core.gui.listing.cycle.Cycle;
import com.mythicmc.sandboxmc.core.gui.listing.cycle.CycleButton;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.sound.SoundEvent;

import java.util.function.BiConsumer;
import java.util.function.Function;

public final class ShapeRotationButton {
    private ShapeRotationButton() {
    }

    public static <S> CycleButton<ShapeRotation> create(int slot, CreativeTool<S, ?> tool, ItemRef itemRef,
                                                        Function<S, ShapeRotation> get, BiConsumer<S, ShapeRotation> set) {
        Cycle<ShapeRotation> cycle = new Cycle<>(ShapeRotation.values());
        cycle.select(get.apply(tool.getItemBound(itemRef)));
        return new CycleButton<>(cycle, slot)
                .withIcon(() -> cycle.getSelected().getIcon())
                .withTitle(MiniText.mm(Strings.text("build.tools.impl.shape.rotation.shape-rotation-button.title")))
                .withDescription(MiniText.wrap(Strings.text("build.tools.impl.shape.rotation.shape-rotation-button.description")))
                .withOnClick((p, rotation) -> {
                    BuildPlayer player = BuildPlayer.of(p);
                    tool.editItemBound(player, itemRef, settings -> set.accept(settings, rotation));
                    ToolDataType.ITEM_BOUND.sendMsg(player,
                            MiniText.mm(Strings.text("build.tools.impl.shape.rotation.shape-rotation-button.set", "mode", rotation.label())),
                            SoundEvent.BLOCK_NOTE_BLOCK_PLING, 1.7);
                });
    }
}
