package mitama.configlib.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** 配置界面通用的可滚动列表。 */
public class OptionListWidget extends AbstractSelectionList<OptionEntry> {
	private double targetScroll = 0;
	private boolean isSmoothScrolling = false;
	private boolean scrolling = false;

	public OptionListWidget(Minecraft mc, int w, int h, int y, int itemHeight) {
		super(mc, w, h, y, y + h, itemHeight);
		this.setRenderBackground(false);
		this.setRenderTopAndBottom(false);
		this.setRenderSelection(false);
	}

	public int getX() {
		return this.x0;
	}

	public int getY() {
		return this.y0;
	}

	public int getRight() {
		return this.x1;
	}

	public int getHeight() {
		return this.height;
	}

	@Override
	protected int getScrollbarPosition() {
		return getScrollbarX();
	}

	@Override
	public boolean mouseClicked(double mx, double my, int btn) {
		if (mx >= getScrollbarX() && mx <= getScrollbarX() + 6) {
			scrolling = true;
			return true;
		}
		EditBox hit = null;
		for (GuiEventListener child : this.children()) {
			if (child instanceof OptionEntry entry) {
				for (GuiEventListener inner : entry.children()) {
					if (inner instanceof EditBox box && box.isMouseOver(mx, my)) hit = box;
				}
			}
		}
		for (GuiEventListener child : this.children()) {
			if (child instanceof OptionEntry entry) {
				for (GuiEventListener inner : entry.children()) {
					if (inner instanceof EditBox box) box.setFocused(box == hit);
				}
			}
		}
		return super.mouseClicked(mx, my, btn);
	}

	@Override
	public boolean mouseReleased(double mx, double my, int btn) {
		scrolling = false;
		return super.mouseReleased(mx, my, btn);
	}

	@Override
	public void updateNarration(NarrationElementOutput n) {
	}

	public void clearEntriesPublic() {
		this.clearEntries();
	}

	public void addEntryPublic(OptionEntry e) {
		this.addEntry(e);
	}

	public Component getTooltipAt(double mx, double my) {
		if (mx < this.getX() || mx > this.getRight()
			|| my < this.getY() || my > this.getY() + this.getHeight()) {
			return null;
		}
		for (GuiEventListener child : this.children()) {
			if (child instanceof OptionEntry entry) {
				Component tip = entry.getTooltipAt((int) mx, (int) my);
				if (tip != null) return tip;
			}
		}
		return null;
	}

	@Override
	public int getRowWidth() {
		return this.width - 20;
	}

	@Override
	public int getRowLeft() {
		return this.getX() + 10;
	}

	public int getScrollbarX() {
		return this.getRight() - 6;
	}

	@Override
	public boolean mouseDragged(double mx, double my, int btn, double dx, double dy) {
		if (scrolling) {
			int bh = this.getHeight(), ch = this.getMaxScroll() + this.getHeight();
			if (ch > bh) {
				int sbh = Math.max(32, (int) ((float) (bh * bh) / (float) ch));
				if (sbh > bh) sbh = bh;
				double d = Math.max(1, this.getMaxScroll() / (double) (bh - sbh));
				this.setScrollAmount(this.getScrollAmount() + dy * d);
			}
			return true;
		}
		return super.mouseDragged(mx, my, btn, dx, dy);
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float delta) {
		this.hovered = this.isMouseOver(mx, my) ? this.getEntryAtPosition(mx, my) : null;
		this.enableScissor(g);
		this.renderList(g, mx, my, delta);
		g.disableScissor();
		int sx = this.getScrollbarX(), sy = this.getY(), sh = this.getHeight();
		int ch = this.getMaxScroll() + this.getHeight();
		if (ch > this.getHeight()) {
			int bh = Math.max(32, (int) ((float) (this.getHeight() * this.getHeight()) / (float) ch));
			if (bh > this.getHeight()) bh = this.getHeight();
			int bt = (int) this.getScrollAmount() * (this.getHeight() - bh) / this.getMaxScroll() + this.getY();
			if (bt < this.getY()) bt = this.getY();
			g.fill(sx, sy, sx + 6, sy + sh, 0x80000000);
			g.fill(sx, bt, sx + 6, bt + bh, 0xA0FFFFFF);
		}
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double vAmt) {
		this.targetScroll = this.getScrollAmount() - vAmt * 80.0;
		this.targetScroll = Math.max(0, Math.min(this.targetScroll, this.getMaxScroll()));
		this.isSmoothScrolling = true;
		return true;
	}

	public void updateSmoothScroll(float delta) {
		if (isSmoothScrolling) {
			double cur = this.getScrollAmount();
			if (Math.abs(cur - targetScroll) < 0.5) {
				this.setScrollAmount(targetScroll);
				isSmoothScrolling = false;
			} else {
				this.setScrollAmount(Mth.lerp(0.5f * delta, cur, targetScroll));
			}
		} else {
			targetScroll = this.getScrollAmount();
		}
	}
}
