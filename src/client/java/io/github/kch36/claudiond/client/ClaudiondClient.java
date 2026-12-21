package io.github.kch36.claudiond.client;

import io.github.kch36.claudiond.Claudiond;
import io.github.kch36.claudiond.OpenOraclePayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;

public class ClaudiondClient implements ClientModInitializer {
	private static KeyMapping openOracleKey;

	// 마지막으로 받은 신탁 (J 키로 다시 보기)
	private static String lastTitle = "고요한 꿈";
	private static String lastBody = "아직 내려온 신탁이 없다. 잠들어 신의 목소리를 기다리라.";
	private static String lastGoal = "";

	// 새 신탁을 받았는데 아직 못 띄웠으면 true
	private static boolean pendingPopup = false;

	/** 신탁 열기 키 (OracleScreen에서 J 키로 닫을 때 사용) */
	static KeyMapping openOracleKey() {
		return openOracleKey;
	}

	@Override
	@SuppressWarnings("resource") // Minecraft 객체는 게임이 관리하므로 닫을 필요 없음 (IntelliJ 오탐)
	public void onInitializeClient() {
		KeyMapping.Category category = KeyMapping.Category.register(Claudiond.id("oracle"));

		openOracleKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.claudiond.open_oracle",
				InputConstants.Type.KEYBOARD,
				InputConstants.KEY_J,
				category));

		// 서버에서 신탁 패킷을 받으면 저장하고 화면 열기
		ClientPlayNetworking.registerGlobalReceiver(OpenOraclePayload.TYPE, (payload, context) -> {
			lastTitle = payload.title();
			lastBody = payload.body();
			lastGoal = payload.goal();
			if (payload.popup()) {
				pendingPopup = true; // 다른 화면(로딩, 침대 등)이 닫힌 뒤에 띄움
			}
		});

		// J 키: 마지막 신탁 다시 보기
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			// 새 신탁: 월드에 들어와 있고 다른 화면이 없을 때 띄움
			if (pendingPopup && client.player != null && client.gui.screen() == null) {
				pendingPopup = false;
				client.setScreenAndShow(new OracleScreen(lastTitle, lastBody, lastGoal, true));
			}

			while (openOracleKey.consumeClick()) {
				client.setScreenAndShow(new OracleScreen(lastTitle, lastBody, lastGoal, false));
			}
		});
	}
}
