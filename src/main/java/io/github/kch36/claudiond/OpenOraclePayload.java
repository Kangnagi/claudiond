package io.github.kch36.claudiond;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * 서버 → 클라이언트 신탁 패킷.
 *
 * @param goal  목표 문구 (퀘스트지 아래쪽)
 * @param popup true면 퀘스트지를 띄우고, false면 J 키로 볼 수 있게 내용만 알려줘요.
 */
public record OpenOraclePayload(String title, String body, String goal, boolean popup) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<OpenOraclePayload> TYPE =
			new CustomPacketPayload.Type<>(Claudiond.id("open_oracle"));

	public static final StreamCodec<ByteBuf, OpenOraclePayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, OpenOraclePayload::title,
			ByteBufCodecs.STRING_UTF8, OpenOraclePayload::body,
			ByteBufCodecs.STRING_UTF8, OpenOraclePayload::goal,
			ByteBufCodecs.BOOL, OpenOraclePayload::popup,
			OpenOraclePayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
