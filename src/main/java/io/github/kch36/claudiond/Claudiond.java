package io.github.kch36.claudiond;

import io.github.kch36.claudiond.oracle.OracleBook;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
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

		// 서버 → 클라이언트 패킷 등록
		PayloadTypeRegistry.clientboundPlay().register(OpenOraclePayload.TYPE, OpenOraclePayload.CODEC);

		EntitySleepEvents.STOP_SLEEPING.register((entity, sleepingPos) -> {
			if (entity instanceof ServerPlayer player) {
				long timeOfDay = player.level().getDefaultClockTime() % 24000L;

				if (timeOfDay < 12000L) {
					// (임시) 진행도 저장 전까지는 항상 첫 신탁을 보냄 → 4-2, 4-3에서 바뀜
					OracleBook.first().ifPresent(def -> {
						ServerPlayNetworking.send(player, new OpenOraclePayload(def.title(), def.oracle()));
						LOGGER.info("{} woke up in the morning -> oracle {} sent", player.getName().getString(), def.id());
					});
				} else {
					LOGGER.info("{} left bed at night (time={})", player.getName().getString(), timeOfDay);
				}
			}
		});
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
