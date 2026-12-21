package io.github.kch36.claudiond.oracle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * 플레이어 한 명의 신탁 진행도. 월드 저장 파일에 플레이어 데이터와 함께 저장돼요.
 *
 * @param currentId  지금 받은 (아직 완료 안 한) 메인 신탁 번호
 * @param introduced 최초의 계시를 이미 보여줬는지 (4-4에서 사용)
 */
public record OracleProgress(String currentId, boolean introduced) {

	/** 저장 파일에 쓰고 읽는 규칙 */
	public static final Codec<OracleProgress> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.STRING.fieldOf("current_id").forGetter(OracleProgress::currentId),
			Codec.BOOL.optionalFieldOf("introduced", false).forGetter(OracleProgress::introduced)
	).apply(instance, OracleProgress::new));

	public OracleProgress withCurrent(String id) {
		return new OracleProgress(id, introduced);
	}

	public OracleProgress withIntroduced(boolean value) {
		return new OracleProgress(currentId, value);
	}
}
