package io.github.kch36.claudiond.oracle;

import com.google.gson.Gson;
import io.github.kch36.claudiond.Claudiond;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** main.json에 적힌 메인 신탁 목록을 읽어서 보관하는 책이에요. */
public final class OracleBook {
	private static final String PATH = "/data/claudiond/oracles/main.json";
	private static final Map<String, OracleDef> ORACLES = new LinkedHashMap<>();
	private static String firstId;

	private OracleBook() {
	}

	/** 모드 안에 들어 있는 main.json을 읽어요. 서버가 켜질 때 한 번 불러요. */
	public static void load() {
		try (InputStream in = OracleBook.class.getResourceAsStream(PATH)) {
			if (in == null) {
				throw new IllegalStateException("신탁 파일을 찾을 수 없어요: " + PATH);
			}
			OracleDef[] defs = new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), OracleDef[].class);
			ORACLES.clear();
			for (OracleDef def : defs) {
				ORACLES.put(def.id(), def);
			}
			firstId = defs.length > 0 ? defs[0].id() : null;
			Claudiond.LOGGER.info("Loaded {} main oracles (first: {})", ORACLES.size(), firstId);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** 번호로 신탁 찾기 */
	public static Optional<OracleDef> get(String id) {
		return Optional.ofNullable(id == null ? null : ORACLES.get(id));
	}

	/** 첫 번째 신탁 (최초의 계시) */
	public static Optional<OracleDef> first() {
		return get(firstId);
	}

	/** 다음 신탁. 아직 안 만든 번호면 비어 있어요 (= 지금까지 만든 스토리의 끝) */
	public static Optional<OracleDef> next(OracleDef current) {
		return get(current.next());
	}

	public static int size() {
		return ORACLES.size();
	}
}
