package io.github.kch36.claudiond.client;

import io.github.kch36.claudiond.Claudiond;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class OracleScreen extends Screen {
	private static final Identifier PAPER = Claudiond.id("textures/gui/oracle_paper.png");
	private static final int PAPER_W = 192;
	private static final int PAPER_H = 160;
	private static final int INK = 0xFF4A3420;
	private static final int INK_LIGHT = 0xFF7A5C3A;

	private final Component oracleTitle;
	private final Component oracleBody;

	public OracleScreen(String title, String body) {
		super(Component.literal("신탁"));
		this.oracleTitle = Component.literal(title);
		this.oracleBody = Component.literal(body);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);

		int left = (this.width - PAPER_W) / 2;
		int top = (this.height - PAPER_H) / 2;

		graphics.blit(GuiPipeline.TEXTURED, PAPER, left, top, 0.0F, 0.0F,
				PAPER_W, PAPER_H, PAPER_W, PAPER_H);

		int titleX = left + (PAPER_W - this.font.width(oracleTitle)) / 2;
		graphics.text(this.font, oracleTitle, titleX, top + 22, INK, false);

		graphics.fill(left + 30, top + 34, left + PAPER_W - 30, top + 35, INK_LIGHT);

		graphics.textWithWordWrap(this.font, oracleBody,
				left + 24, top + 44, PAPER_W - 48, INK, false);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
