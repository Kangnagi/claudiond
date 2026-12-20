package io.github.kch36.claudiond;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record OpenOraclePayload(String title, String body) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<OpenOraclePayload> TYPE =
			new CustomPacketPayload.Type<>(Claudiond.id("open_oracle"));

	public static final StreamCodec<ByteBuf, OpenOraclePayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, OpenOraclePayload::title,
			ByteBufCodecs.STRING_UTF8, OpenOraclePayload::body,
			OpenOraclePayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
