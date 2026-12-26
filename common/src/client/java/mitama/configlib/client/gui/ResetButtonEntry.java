package mitama.configlib.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.network.chat.Component;

import java.util.Collections;
import java.util.List;

/** 带二次确认与结果提示的「重置」按钮行。 */
public class ResetButtonEntry extends OptionEntry {
	private final StyledButton button;
	private final Component label;
	private final Component resetText;
	private final Component confirmText;
	private final Component doneText;
	private int state = 0;
	private long actionTime = 0;

	public ResetButtonEntry(String labelKey, Component resetText, Component confirmText,
							Component doneText, Runnable onReset) {
		this.label = Component.translatable(labelKey);
		this.resetText = resetText;
		this.confirmText = confirmText;
		this.doneText = doneText;
		setSearchText(this.label);
		int color = 0xFFFC887E;
		Component btnText = resetText;
		if (state == 1) btnText = confirmText.copy().append("?");
		else if (state == 2) {
			color = 0xFFB5F0C6;
			btnText = doneText;
		}
		final int buttonColor = color;
		this.button = new StyledButton(0, 0, 100, 20, btnText.copy().withStyle(s -> s.withColor(buttonColor)), () -> handleClick(onReset));
	}

	private void handleClick(Runnable onReset) {
		if (state == 0) {
			state = 1;
			button.setMessage(confirmText.copy().append("?").withStyle(s -> s.withColor(0xFFFC887E)));
			actionTime = System.currentTimeMillis();
		} else if (state == 1) {
			state = 2;
			actionTime = System.currentTimeMillis();
			onReset.run();
			button.setMessage(doneText.copy().withStyle(s -> s.withColor(0xFFB5F0C6)));
		}
	}

	@Override
	public void renderContent(GuiGraphics g, int idx, int y, int x, int ew, int eh,
							  int mx, int my, boolean hovered, float dt) {
		if (state == 2 && System.currentTimeMillis() - actionTime > 3000) {
			state = 0;
			button.setMessage(resetText.copy().withStyle(s -> s.withColor(0xFFFC887E)));
		} else if (state == 1 && System.currentTimeMillis() - actionTime > 5000) {
			state = 0;
			button.setMessage(resetText.copy().withStyle(s -> s.withColor(0xFFFC887E)));
		}
		g.drawString(Minecraft.getInstance().font, label, x, y + 8, 0xFFFC887E);
		button.setX(x + ew - 110);
		button.setY(y + 2);
		button.setFocused(false);
		button.render(g, mx, my, dt);
	}

	@Override
	public List<? extends GuiEventListener> children() {
		return Collections.singletonList(button);
	}

	@Override
	public List<? extends NarratableEntry> narratables() {
		return Collections.singletonList(button);
	}
}
