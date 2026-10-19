package com.mythicmc.sandboxmc.build.menu.worldadmin.time;

import com.mythicmc.sandboxmc.build.support.io.MinecraftCodec;
import com.mythicmc.sandboxmc.build.support.io.MinecraftInputStream;
import com.mythicmc.sandboxmc.build.support.io.MinecraftOutputStream;
import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.history.Change;
import com.mythicmc.sandboxmc.build.history.ChangeContext;
import com.mythicmc.sandboxmc.build.history.ChangeType;
import com.mythicmc.sandboxmc.build.history.results.ChangeResult;
import com.mythicmc.sandboxmc.build.history.results.InstantResult;
import com.mythicmc.sandboxmc.build.storage.datainworld.world.CreativeTimeStorage;

import java.io.IOException;

public class TimeChange implements Change {
    private final Time before;
    private final Time after;

    public TimeChange(Time before, Time after) {
        this.before = before;
        this.after = after;
    }

    @Override
    public ChangeType getType() {
        return ChangeType.TIME;
    }

    @Override
    public ChangeResult undo(ChangeContext ctx) {
        return setTime((CreativeInstance) ctx.instance(), before);
    }

    @Override
    public ChangeResult redo(ChangeContext ctx) {
        return setTime((CreativeInstance) ctx.instance(), after);
    }

    private ChangeResult setTime(CreativeInstance instance, Time time) {
        instance.setTime((long) time.time);

        CreativeTimeStorage timeStorage = instance.getWorldStorage().getTime();
        timeStorage.setTime(time.time);
        timeStorage.setTimeRate(time.timeRate);

        return new InstantResult();
    }

    public record Time(double time, double timeRate) {}

    public static final Codec CODEC = new Codec();
    public static class Codec implements MinecraftCodec<TimeChange> {
        @Override
        public void encode(TimeChange change, MinecraftOutputStream out) throws IOException {
            out.write(change.before, TIME_CODEC);
            out.write(change.after, TIME_CODEC);
        }

        @Override
        public TimeChange decode(MinecraftInputStream in) throws IOException {
            return new TimeChange(
                    in.read(TIME_CODEC),
                    in.read(TIME_CODEC)
            );
        }
    }

    private static final TimeCodec TIME_CODEC = new TimeCodec();
    private static class TimeCodec implements MinecraftCodec<Time> {
        @Override
        public void encode(Time time, MinecraftOutputStream out) throws IOException {
            out.writeDouble(time.time);
            out.writeDouble(time.timeRate);
        }

        @Override
        public Time decode(MinecraftInputStream in) throws IOException {
            return new Time(
                    in.readDouble(),
                    in.readDouble()
            );
        }
    }
}
