package io.github.kch36.claudiond;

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
		// 서버 → 클라이언트 패킷 등록
		PayloadTypeRegistry.clientboundPlay().register(OpenOraclePayload.TYPE, OpenOraclePayload.CODEC);

		EntitySleepEvents.STOP_SLEEPING.register((entity, sleepingPos) -> {
			if (entity instanceof ServerPlayer player) {
				long timeOfDay = player.level().getDefaultClockTime() % 24000L;

				if (timeOfDay < 12000L) {
					ServerPlayNetworking.send(player, new OpenOraclePayload(
							"최초의 계시",
							"깨어났느냐, 인간이여. 나는 클라우디온, 너의 꿈에만 닿는 목소리이니라. "
							+ "밤은 너를 삼키려 하니, 양의 털로 잠자리를 엮고 눈을 감으라."));
					LOGGER.info("{} woke up in the morning -> oracle sent", player.getName().getString());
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
