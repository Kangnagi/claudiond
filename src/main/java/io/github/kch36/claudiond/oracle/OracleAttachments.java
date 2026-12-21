package io.github.kch36.claudiond.oracle;

import io.github.kch36.claudiond.Claudiond;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.server.level.ServerPlayer;

/** 플레이어에게 신탁 진행도를 붙여서 저장하는 곳이에요 (Fabric Data Attachment). */
public final class OracleAttachments {
	/** persistent: 월드에 저장 / copyOnDeath: 죽어도 유지 */
	public static final AttachmentType<OracleProgress> PROGRESS = AttachmentRegistry.<OracleProgress>builder()
			.persistent(OracleProgress.CODEC)
			.copyOnDeath()
			.buildAndRegister(Claudiond.id("oracle_progress"));

	private OracleAttachments() {
	}

	/** 모드 시작 때 불러서 위의 PROGRESS를 등록시켜요. */
	public static void init() {
	}

	/** 플레이어의 진행도. 처음이면 첫 신탁(1-1)부터 시작해요. */
	public static OracleProgress get(ServerPlayer player) {
		OracleProgress progress = player.getAttached(PROGRESS);
		if (progress == null) {
			String firstId = OracleBook.first().map(OracleDef::id).orElse("");
			progress = new OracleProgress(firstId, false);
			player.setAttached(PROGRESS, progress);
		}
		return progress;
	}

	public static void set(ServerPlayer player, OracleProgress progress) {
		player.setAttached(PROGRESS, progress);
	}
}
