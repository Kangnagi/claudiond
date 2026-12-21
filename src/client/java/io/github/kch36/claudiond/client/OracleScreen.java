package io.github.kch36.claudiond.client;

import io.github.kch36.claudiond.Claudiond;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.NullMarked;

@NullMarked // 마인크래프트 코드와 같은 null 규칙을 쓴다고 표시
public class OracleScreen extends Screen {
	private static final Identifier PAPER = Claudiond.id("textures/gui/oracle_paper.png");
	private static final int PAPER_W = 192;
	private static final int PAPER_H = 160;
	private static final int ROLL_H = 12;                     // 위/아래 나무 막대 높이
	private static final int SHEET_H = PAPER_H - ROLL_H * 2;  // 종이 부분 높이 (136)

	private static final int INK = 0xFF4A3420;       // 진한 갈색 잉크
	private static final int INK_LIGHT = 0xFF7A5C3A; // 옅은 갈색
	private static final int GOAL_INK = 0xFF6B2E1A;  // 목표 문구: 붉은빛 도는 갈색

	private static final long OPEN_MS = 600;  // 펼치는 데 걸리는 시간
	private static final long CLOSE_MS = 450; // 접는 데 걸리는 시간

	private static final int BUTTON_W = 40; // 수락 버튼 너비
	private static final int BUTTON_H = 14; // 수락 버튼 높이

	private static final int MOTES_PER_ROLL = 22; // 막대 하나당 빛 가루 개수

	// 양끝 쇠 마감(회색 봉)에 있는 갈색 녹 자국 위치 (oracle_paper.png의 픽셀 좌표)
	// 텍스처에서 쇠 마감 부분을 다시 그리면 이 목록도 다시 뽑아야 해요.
	private static final int[][] RUST_PIXELS = {
			{3,0}, {5,0}, {185,0}, {6,1}, {0,2}, {187,2}, {191,3}, {6,4},
			{4,5}, {186,5}, {191,5}, {6,6}, {0,7}, {1,7}, {187,8}, {188,8},
			{190,8}, {191,8}, {2,9}, {3,10}, {4,10}, {186,10}, {4,11}, {185,148},
			{186,149}, {190,149}, {3,150}, {190,150}, {5,152}, {186,152}, {189,152}, {0,153},
			{1,153}, {2,153}, {4,153}, {6,153}, {191,153}, {0,154}, {2,155}, {4,155},
			{5,155}, {6,155}, {186,155}, {187,156}, {6,157}, {186,157}, {187,157}, {190,157},
			{6,158}, {186,158},
	};

	// 나무 막대의 갈라진 틈 (위/아래 모양을 다르게)
	private static final List<int[]> topCracks = makeCracks(7L);
	private static final List<int[]> bottomCracks = makeCracks(13L);

	private final Component oracleTitle;
	private final Component oracleBody;
	private final Component oracleGoal; // 비어 있으면 목표 칸을 그리지 않음
	private final boolean isNew; // 새로 받은 신탁이면 true (J 키로 다시 볼 때는 false)

	private long openStart = -1;  // 펼치기 시작한 시각
	private long closeStart = -1; // 접기 시작한 시각 (-1이면 아직 안 접는 중)
	private float closeFrom = 1f; // 접기 시작할 때 펼쳐져 있던 정도
	private Button acceptButton;

	public OracleScreen(String title, String body, String goal, boolean isNew) {
		super(Component.literal("신탁"));
		this.oracleTitle = Component.literal(title);
		this.oracleBody = Component.literal(body);
		this.oracleGoal = goal == null || goal.isBlank() ? null : Component.literal("목표: " + goal);
		this.isNew = isNew;
	}

	@Override
	protected void init() {
		int left = (this.width - PAPER_W) / 2;
		int top = (this.height - PAPER_H) / 2;

		// 수락 버튼: 종이 아래쪽 가운데
		this.acceptButton = this.addRenderableWidget(
				Button.builder(Component.literal("수락"), _ -> this.onClose())
						.bounds(left + (PAPER_W - BUTTON_W) / 2, top + PAPER_H - ROLL_H - BUTTON_H - 6, BUTTON_W, BUTTON_H)
						.build());
		this.acceptButton.setVisible(false); // 다 펼쳐진 뒤에 보이게
	}

	/** 0 = 완전히 말림, 1 = 완전히 펼쳐짐 */
	private float progress() {
		long now = System.currentTimeMillis();
		if (openStart < 0) {
			openStart = now;
		}
		if (closeStart >= 0) {
			float t = Math.min(1f, (now - closeStart) / (float) CLOSE_MS);
			return closeFrom * (1f - easeInOut(t));
		}
		float t = Math.min(1f, (now - openStart) / (float) OPEN_MS);
		return easeOut(t);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		float p = progress();

		int left = (this.width - PAPER_W) / 2;
		int top = (this.height - PAPER_H) / 2;
		int visible = Math.round(SHEET_H * p);   // 지금 보이는 종이 높이
		int bottomRollY = top + ROLL_H + visible; // 아래 막대 위치

		// 1. 종이 (펼쳐진 만큼만 그리기)
		if (visible > 0) {
			graphics.blit(GuiPipeline.TEXTURED, PAPER, left, top + ROLL_H, 0.0F, ROLL_H,
					PAPER_W, visible, PAPER_W, PAPER_H);
		}
		// 2. 위 막대 (고정)
		graphics.blit(GuiPipeline.TEXTURED, PAPER, left, top, 0.0F, 0.0F,
				PAPER_W, ROLL_H, PAPER_W, PAPER_H);
		// 3. 아래 막대 (펼쳐지는 만큼 내려감)
		graphics.blit(GuiPipeline.TEXTURED, PAPER, left, bottomRollY, 0.0F, PAPER_H - ROLL_H,
				PAPER_W, ROLL_H, PAPER_W, PAPER_H);

		// 4. 글씨: 펼쳐진 부분 안에 들어온 줄만 그리기
		int titleY = top + 22;
		if (titleY + this.font.lineHeight <= bottomRollY) {
			int titleX = left + (PAPER_W - this.font.width(oracleTitle)) / 2;
			graphics.text(this.font, oracleTitle, titleX, titleY, INK, false);
		}
		if (top + 35 <= bottomRollY) {
			graphics.fill(left + 30, top + 34, left + PAPER_W - 30, top + 35, INK_LIGHT);
		}
		List<FormattedCharSequence> lines = this.font.split(oracleBody, PAPER_W - 48);
		int lineY = top + 44;
		for (FormattedCharSequence line : lines) {
			if (lineY + this.font.lineHeight > bottomRollY) {
				break;
			}
			graphics.text(this.font, line, left + 24, lineY, INK, false);
			lineY += this.font.lineHeight + 1;
		}

		// 4-2. 목표: 수락 버튼 바로 위에 짧은 구분선과 함께 (가운데 정렬)
		if (oracleGoal != null) {
			int goalBottom = top + PAPER_H - ROLL_H - BUTTON_H - 10; // 버튼 위 4픽셀
			List<FormattedCharSequence> goalLines = this.font.split(oracleGoal, PAPER_W - 48);
			int goalY = goalBottom - goalLines.size() * (this.font.lineHeight + 1);
			if (goalY - 4 + 1 <= bottomRollY) {
				graphics.fill(left + 70, goalY - 5, left + PAPER_W - 70, goalY - 4, INK_LIGHT);
			}
			for (FormattedCharSequence line : goalLines) {
				if (goalY + this.font.lineHeight > bottomRollY) {
					break;
				}
				int x = left + (PAPER_W - this.font.width(line)) / 2;
				graphics.text(this.font, line, x, goalY, GOAL_INK, false);
				goalY += this.font.lineHeight + 1;
			}
		}

		// 5. 새 신탁 이펙트 (처음 받을 때만, 닫힐 때까지 계속)
		if (isNew) {
			drawMysticEffect(graphics, left, top, bottomRollY, p);
		}

		// 6. 수락 버튼: 다 펼쳐졌고 접는 중이 아닐 때만
		this.acceptButton.setVisible(p >= 1f && closeStart < 0);
		super.extractRenderState(graphics);
	}

	/**
	 * 신비로운 이펙트 (처음 받은 신탁에만, 화면이 닫힐 때까지 계속)
	 * 1) 오래된 나무 막대의 갈라진 틈 사이로 빛이 조금씩 흘러나옴
	 * 2) 양끝 쇠 마감의 녹 자국이 불씨처럼 빛남
	 * 3) 위/아래 막대 주변으로 빛 가루가 스멀스멀 흩뿌려짐
	 * 접히는 애니메이션에 맞춰 함께 사라져요.
	 */
	private void drawMysticEffect(GuiGraphicsExtractor g, int left, int top, int bottomRollY, float strength) {
		float t = (System.currentTimeMillis() - openStart) / 1000f; // 열린 뒤 지난 시간(초)

		// 1) 나무 틈 사이로 흐르는 빛
		drawCrackLight(g, topCracks, left, top, t, strength);
		drawCrackLight(g, bottomCracks, left, bottomRollY, t, strength);

		// 2) 쇠 마감의 녹 자국이 불씨처럼 빛남
		drawRustGlow(g, left, top, bottomRollY, t, strength);

		// 3) 막대 주변에 흩뿌려지는 빛 가루
		drawRollMotes(g, 0, left, top, t, strength);
		drawRollMotes(g, 1, left, bottomRollY, t, strength);
	}

	/** 틈을 따라 빛의 물결이 천천히 흘러가요. 틈 위아래로 옅은 번짐도 함께 그려요. */
	private void drawCrackLight(GuiGraphicsExtractor g, List<int[]> cracks, int left, int rollY, float t, float strength) {
		for (int[] px : cracks) {
			int x = left + px[0];
			int y = rollY + px[1];
			int crackId = px[2];
			int order = px[3];
			// 틈마다 다른 박자로, 틈을 따라 빛이 흘러가는 물결
			float wave = (float) Math.sin(t * 2.4f + crackId * 1.9f - order * 0.45f);
			float flicker = 0.85f + 0.15f * (float) Math.sin(t * 7f + crackId * 3.1f + order);
			float intensity = (0.30f + 0.70f * Math.max(0f, wave)) * flicker;
			int a = (int) (255 * intensity * strength);
			g.fill(x, y, x + 1, y + 1, argb(a, 255, 228, 125));          // 틈 속 빛
			int soft = argb((int) (a * 0.35f), 255, 200, 90);
			g.fill(x, y - 1, x + 1, y, soft);                              // 위로 번짐
			g.fill(x, y + 1, x + 1, y + 2, soft);                          // 아래로 번짐
		}
	}

	/** 양끝 쇠 마감의 녹 자국이 불씨처럼 은은하게 깜빡이며 빛나요. */
	private void drawRustGlow(GuiGraphicsExtractor g, int left, int top, int bottomRollY, float t, float strength) {
		for (int[] r : RUST_PIXELS) {
			int x = left + r[0];
			// 위 막대 줄이면 위 막대 기준, 아래 막대 줄이면 (움직이는) 아래 막대 기준
			int y = r[1] < ROLL_H ? top + r[1] : bottomRollY + (r[1] - (PAPER_H - ROLL_H));
			float pulse = 0.55f + 0.45f * (float) Math.sin(t * 3.0f + r[0] * 0.7f + r[1] * 1.3f);
			int a = (int) (255 * pulse * strength);
			g.fill(x, y, x + 1, y + 1, argb(a, 255, 196, 96));       // 녹 자국 자체
			int soft = argb((int) (a * 0.3f), 255, 170, 70);           // 주변으로 살짝 번짐
			g.fill(x - 1, y, x, y + 1, soft);
			g.fill(x + 1, y, x + 2, y + 1, soft);
			g.fill(x, y - 1, x + 1, y, soft);
			g.fill(x, y + 1, x + 1, y + 2, soft);
		}
	}

	/** 막대에서 생겨나 위아래로 조금 퍼지다 사라지는 빛 가루. 사라지면 다른 자리에서 다시 생겨요. */
	private void drawRollMotes(GuiGraphicsExtractor g, int rollIndex, int left, int rollY, float t, float strength) {
		for (int i = 0; i < MOTES_PER_ROLL; i++) {
			int id = rollIndex * 1000 + i;
			float period = 1.8f + 1.6f * hash(id, 0, 7);           // 한 번 생겼다 사라지는 시간(초)
			float tt = t + hash(id, 0, 3) * period;                 // 가루마다 시작 시점을 다르게
			int cycle = (int) Math.floor(tt / period);
			float life = tt / period - cycle;                        // 0 → 1

			// 이번 생애의 출발점: 막대 위 아무 곳
			float sx = left + 4 + (PAPER_W - 8) * hash(id, cycle, 1);
			float sy = rollY + 2 + (ROLL_H - 4) * hash(id, cycle, 2);
			// 퍼지는 방향: 위 또는 아래 + 약간 옆으로
			float dirY = hash(id, cycle, 4) < 0.5f ? -1f : 1f;
			float dirX = (hash(id, cycle, 5) - 0.5f) * 1.4f;
			float dist = 5f + 11f * hash(id, cycle, 6);
			float e = easeOut(life);

			int x = Math.round(sx + dirX * dist * e + 1.5f * (float) Math.sin(t * 2f + id));
			int y = Math.round(sy + dirY * dist * e);

			float fade = (float) Math.sin(Math.PI * life);
			float twinkle = 0.7f + 0.3f * (float) Math.sin(t * 6f + i * 1.3f);
			int a = (int) (255 * fade * twinkle * strength);
			int color = argb(a, 255, 228, 130);

			float kind = hash(id, cycle, 8);
			if (kind < 0.25f) {        // 십자 모양 큰 반짝이
				int soft = argb(a / 2, 255, 228, 130);
				g.fill(x, y, x + 1, y + 1, color);
				g.fill(x - 1, y, x, y + 1, soft);
				g.fill(x + 1, y, x + 2, y + 1, soft);
				g.fill(x, y - 1, x + 1, y, soft);
				g.fill(x, y + 1, x + 1, y + 2, soft);
			} else if (kind < 0.55f) { // 2x2 가루
				g.fill(x, y, x + 2, y + 2, color);
			} else {                   // 1픽셀 가루
				g.fill(x, y, x + 1, y + 1, color);
			}
		}
	}

	/**
	 * 나무 막대의 갈라진 틈 모양을 만들어요 (막대 안쪽 좌표).
	 * 각 칸: {x, y, 틈 번호, 틈 안에서의 순서}
	 */
	private static List<int[]> makeCracks(long seed) {
		java.util.Random rnd = new java.util.Random(seed);
		List<int[]> pixels = new java.util.ArrayList<>();
		int count = 8;
		for (int c = 0; c < count; c++) {
			int x = 10 + c * (PAPER_W - 24) / count + rnd.nextInt(8);
			int y = 3 + rnd.nextInt(6);
			int length = 9 + rnd.nextInt(10);
			for (int j = 0; j < length && x < PAPER_W - 9; j++) {
				pixels.add(new int[]{x, y, c, j});
				x++;
				int r = rnd.nextInt(10);
				if (r < 3 && y > 2) {
					y--;
				} else if (r < 6 && y < ROLL_H - 3) {
					y++;
				}
			}
		}
		return pixels;
	}

	/** (a, b, c)마다 항상 같은 0~1 값을 돌려주는 간단한 난수 */
	private static float hash(int a, int b, int c) {
		int h = a * 73856093 ^ b * 19349663 ^ c * 83492791;
		h ^= h >>> 13;
		h *= 0x5bd1e995;
		h ^= h >>> 15;
		return (h & 0xFFFFFF) / (float) 0x1000000;
	}

	@SuppressWarnings("SameParameterValue") // 지금은 빨강이 늘 255지만 나중에 다른 색을 쓸 수 있게 남겨둠
	private static int argb(int a, int r, int gr, int b) {
		a = Math.clamp(a, 0, 255);
		return (a << 24) | (r << 16) | (gr << 8) | b;
	}

	private static float easeOut(float t) {
		float u = 1f - t;
		return 1f - u * u * u;
	}

	private static float easeInOut(float t) {
		return t < 0.5f ? 4f * t * t * t : 1f - (float) Math.pow(-2f * t + 2f, 3) / 2f;
	}

	/** 다시 열어본 신탁(J 키로 연 화면)은 J 키를 한 번 더 누르면 닫힘 */
	@Override
	public boolean keyPressed(KeyEvent event) {
		boolean openedLongEnough = openStart >= 0 && System.currentTimeMillis() - openStart > 200;
		if (!isNew && openedLongEnough && ClaudiondClient.openOracleKey().matches(event)) {
			this.onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	/** ESC나 수락 버튼을 누르면 바로 닫지 않고 접는 애니메이션 시작 */
	@Override
	public void onClose() {
		if (closeStart < 0) {
			closeFrom = progress();
			closeStart = System.currentTimeMillis();
			this.acceptButton.setVisible(false);
		}
	}

	/** 접는 애니메이션이 끝나면 진짜로 화면 닫기 */
	@Override
	public void tick() {
		super.tick();
		if (closeStart >= 0 && System.currentTimeMillis() - closeStart >= CLOSE_MS) {
			super.onClose();
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
