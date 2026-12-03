package dev.leivur.stashrange.net;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.List;

/** S2C: what the server decided. The client only renders it. */
public record StashResult(int mode, int itemsMoved, int containers, List<BlockPos> touched) implements CustomPacketPayload {
    public static final Type<StashResult> TYPE = new Type<>(Identifier.fromNamespaceAndPath("stashrange", "result"));
    public static final StreamCodec<RegistryFriendlyByteBuf, StashResult> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, StashResult::mode,
            ByteBufCodecs.VAR_INT, StashResult::itemsMoved,
            ByteBufCodecs.VAR_INT, StashResult::containers,
            BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list(64)), StashResult::touched,
            StashResult::new);

    @Override
    public Type<StashResult> type() {
        return TYPE;
    }
}
