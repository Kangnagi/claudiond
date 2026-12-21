package io.github.kch36.claudiond.oracle;

/**
 * 신탁 하나의 정보. main.json의 항목 하나와 1:1로 대응해요.
 *
 * @param id         신탁 번호 (예: "1-1")
 * @param chapter    장 번호
 * @param title      제목 (퀘스트지 맨 위)
 * @param difficulty 난이도 (1~5)
 * @param condition  완료 조건
 * @param goal       목표 문구 (퀘스트지 아래쪽에 표시 예정)
 * @param oracle     신탁 본문
 * @param next       다음 신탁 번호 (없으면 스토리 끝)
 */
public record OracleDef(String id, int chapter, String title, int difficulty,
		Condition condition, String goal, String oracle, String next) {

	/**
	 * 완료 조건.
	 * type이 "advancement"면 id(발전과제)를,
	 * "item_count"면 item과 count를,
	 * "stat"이면 stat, target, count를 써요.
	 */
	public record Condition(String type, String id, String item, String stat, String target, int count) {
	}
}
