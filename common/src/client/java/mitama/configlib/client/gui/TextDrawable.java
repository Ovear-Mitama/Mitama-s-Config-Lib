package mitama.configlib.client.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Renderable;

/** 固定位置的纯文本绘制项。 */
public class TextDrawable implements Renderable {
	private final String text;
	private final int x, y;
	private final int color;
	private final Font font;

	public TextDrawable(Font font, String text, int x, int y, int color) {
		this.font = font;
		this.text = text;
		this.x = x;
		this.y = y;
		this.color = color;
	}

	@Override
	public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float delta) {
		guiGraphics.drawString(font, text, x, y, color);
	}
}
