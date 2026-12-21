package io.github.kch36.claudiond;

import io.github.kch36.claudiond.oracle.OracleAttachments;
import io.github.kch36.claudiond.oracle.OracleBook;
import io.github.kch36.claudiond.oracle.OracleService;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Claudiond implements ModInitializer {
	public static final String MOD_ID = "claudiond";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		// 메인 신탁 목록 읽기
		OracleBook.load();
		// 플레이어 진행도 저장소 등록
		OracleAttachments.init();

		// 서버 → 클라이언트 패킷 등록
		PayloadTypeRegistry.clientboundPlay().register(OpenOraclePayload.TYPE, OpenOraclePayload.CODEC);

		// 접속할 때: 처음이면 최초의 계시, 이후엔 J 키용으로 현재 신탁만 알려줌
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> OracleService.onJoin(handler.getPlayer()));

		// 침대에서 일어날 때: 아침까지 잤으면 완료 판정
		EntitySleepEvents.STOP_SLEEPING.register((entity, sleepingPos) -> {
			if (entity instanceof ServerPlayer player) {
				long timeOfDay = player.level().getDefaultClockTime() % 24000L;
				if (timeOfDay < 12000L) {
					OracleService.onWakeUp(player);
				}
			}
		});
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
