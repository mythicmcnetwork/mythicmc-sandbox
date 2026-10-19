package com.mythicmc.sandboxmc.build.commands.preferences;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.CreativeExecutor;
import com.mythicmc.sandboxmc.build.menu.preferences.FlySpeedButton;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.number.ArgumentNumber;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.NotNull;


public class FlySpeedCommand extends Command {
    public static final String LABEL = "flyspeed";

    public static final float DEFAULT_FLY_SPEED = 0.05f;

    public static final float MIN_SPEED = 0.005f;
    public static final float MAX_SPEED = 0.5f;

    public static final float MIN_SPEED_DISPLAY = toFmtSpeedNum(MIN_SPEED);
    public static final float MAX_SPEED_DISPLAY = toFmtSpeedNum(MAX_SPEED);

    public FlySpeedCommand() {
        super(LABEL);

        ArgumentNumber<Float> speedArg = ArgumentType.Float("speed")
                .min(MIN_SPEED_DISPLAY)
                .max(MAX_SPEED_DISPLAY);
        addSyntax(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                float speedInput = context.get(speedArg);
                float flySpeed = fromFmtSpeed(speedInput);
                setFlySpeed(player, flySpeed);
            }

            @Override
            public boolean canRunWithoutBuildPermissions(BuildPlayer player) {
                return true;
            }
        }, speedArg);
    }

    public static void setFlySpeed(BuildPlayer player, float speed) {
        float speedBefore = player.getFlyingSpeed();
        player.getCreativeStorage().setFlySpeed(speed);
        player.setFlyingSpeed(speed);

        double pitch = 0.7 + (speed / MAX_SPEED) * 1.3;
        player.msg().send(MsgCat.PREFERENCE,
                NamedTextColor.YELLOW, Strings.text("build.commands.preferences.fly-speed-command.title"), MiniText.mm(Strings.text("build.commands.preferences.fly-speed-command.message", "before", toFmtSpeed(speedBefore), "after", toFmtSpeed(speed), "icon", FlySpeedButton.ICON)),
                SoundEvent.ENTITY_PARROT_FLY, Pitch.base(pitch), 0.7);
    }

    public static String toFmtSpeed(float speed) {
        return NumberFmt.ONE_DECIMAL.format(toFmtSpeedNum(speed));
    }

    public static float toFmtSpeedNum(float speed) {
        return speed * 100;
    }

    public static float fromFmtSpeed(float speed) {
        return speed / 100;
    }
}
