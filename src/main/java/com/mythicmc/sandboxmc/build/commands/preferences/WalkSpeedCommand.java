package com.mythicmc.sandboxmc.build.commands.preferences;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.CreativeExecutor;
import com.mythicmc.sandboxmc.build.menu.preferences.WalkSpeedButton;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.number.ArgumentNumber;
import net.minestom.server.entity.attribute.Attribute;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.NotNull;


public class WalkSpeedCommand extends Command {
    public static final String LABEL = "walkspeed";

    public static final float DEFAULT_WALK_SPEED = 0.1f;

    public static final float MIN_SPEED = 0.01f;
    public static final float MAX_SPEED = 1f;

    public static final float MIN_SPEED_DISPLAY = FlySpeedCommand.toFmtSpeedNum(MIN_SPEED);
    public static final float MAX_SPEED_DISPLAY = FlySpeedCommand.toFmtSpeedNum(MAX_SPEED);

    public WalkSpeedCommand() {
        super(LABEL);

        ArgumentNumber<Float> speedArg = ArgumentType.Float("speed")
                .min(MIN_SPEED_DISPLAY)
                .max(MAX_SPEED_DISPLAY);
        addSyntax(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                float speedInput = context.get(speedArg);
                float walkSpeed = FlySpeedCommand.fromFmtSpeed(speedInput);
                setWalkSpeed(player, walkSpeed);
            }

            @Override
            public boolean canRunWithoutBuildPermissions(BuildPlayer player) {
                return true;
            }
        }, speedArg);
    }

    public static void setWalkSpeed(BuildPlayer player, float speed) {
        float speedBefore = (float) player.getAttributeValue(Attribute.MOVEMENT_SPEED);
        player.getCreativeStorage().setWalkSpeed(speed);
        player.applyWalkSpeedFromStorage();

        String fmtBefore = FlySpeedCommand.toFmtSpeed(speedBefore);
        String fmtAfter = FlySpeedCommand.toFmtSpeed(speed);

        double pitch = 0.7 + (speed / MAX_SPEED) * 1.3;
        player.msg().send(MsgCat.PREFERENCE,
                NamedTextColor.GOLD, Strings.text("build.commands.preferences.walk-speed-command.title"), MiniText.mm(Strings.text("build.commands.preferences.walk-speed-command.message", "before", fmtBefore, "after", fmtAfter, "icon", WalkSpeedButton.ICON)),
                SoundEvent.ENTITY_PIGLIN_BRUTE_STEP, pitch, 0.7);
    }
}
