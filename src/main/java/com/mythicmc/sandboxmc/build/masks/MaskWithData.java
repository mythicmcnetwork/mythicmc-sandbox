package com.mythicmc.sandboxmc.build.masks;

import com.mythicmc.sandboxmc.build.support.io.MinecraftCodec;
import com.mythicmc.sandboxmc.build.support.io.MinecraftInputStream;
import com.mythicmc.sandboxmc.build.support.io.MinecraftOutputStream;
import com.mythicmc.sandboxmc.build.support.nbt.KloonCompoundBuilder;
import com.mythicmc.sandboxmc.build.support.nbt.NbtCodec;
import net.kyori.adventure.nbt.CompoundBinaryTag;

import java.io.IOException;
import java.util.UUID;

public record MaskWithData<Data>(
        UUID id,
        MaskType<Data> type,
        boolean negated,
        Data data
) {
    public MaskWithData<Data> withNegated(boolean negated) {
        return new MaskWithData<>(id, type, negated, data);
    }

    public static final NbtCodec<MaskWithData> NBT_CODEC = new MaskNbtCodec();
    public static class MaskNbtCodec implements NbtCodec<MaskWithData> {
        @Override
        public void encode(MaskWithData mask, KloonCompoundBuilder c) {
            c.putString("id", mask.id().toString());
            c.putString("type", mask.type().getDbKey());
            c.putBoolean("negate", mask.negated());
            c.putString("data", MaskType.DATA_GSON.toJson(mask.data()));
        }

        @Override
        public MaskWithData decode(CompoundBinaryTag c) {
            UUID id = UUID.fromString(c.getString("id"));
            String typeKey = c.getString("type");
            MaskType<?> maskType = MaskTypes.get(typeKey);
            boolean negated = c.getBoolean("negate", false);
            Object data = maskType.getData(c.getString("data"));
            return new MaskWithData(id, maskType, negated, data);
        }
    }

    public static final McCodec MC_CODEC = new McCodec();
    public static class McCodec implements MinecraftCodec<MaskWithData> {
        @Override
        public void encode(MaskWithData mask, MinecraftOutputStream out) throws IOException {
            out.writeUuid(mask.id());
            out.writeString(mask.type().getDbKey());
            out.writeBoolean(mask.negated());
            out.writeString(MaskType.DATA_GSON.toJson(mask.data()));
        }

        @Override
        public MaskWithData decode(MinecraftInputStream in) throws IOException {
            UUID id = in.readUuid();
            MaskType<?> maskType = MaskTypes.get(in.readString());
            boolean negated = in.readBoolean();
            Object data = maskType.getData(in.readString());
            return new MaskWithData(id, maskType, negated, data);
        }
    }
}
