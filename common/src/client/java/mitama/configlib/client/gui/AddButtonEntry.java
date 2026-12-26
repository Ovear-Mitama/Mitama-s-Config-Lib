package mitama.configlib.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.Collections;
import java.util.List;

/** 列表末尾的「添加一项」按钮行。 */
public class AddButtonEntry extends OptionEntry {
	private final PlainTextButton button;
	private final Runnable action;
	private boolean disabled = false;

	public AddButtonEntry(Runnable action) {
		this.action = action;
		this.button = new PlainTextButton(0, 0, 20, 20, Component.literal("+"), action, 0xFFFFFFFF, 0xFFFBFB54);
	}

	public void setDisabled(Component tooltip) {
		this.disabled = tooltip != null;
		this.button.setTooltip(tooltip == null ? null : Tooltip.create(tooltip));
		this.button.setDefaultColor(disabled ? 0xFF808080 : 0xFFFFFFFF);
	}

	@Override
	public void renderContent(GuiGraphicsExtractor g, int idx, int y, int x, int ew, int eh,
							  int mx, int my, boolean hovered, float dt) {
		boolean rowHov = mx >= x && mx <= x + ew && my >= y && my <= y + eh;
		button.setX(x + ew - 25);
		button.setY(y + 2);
		button.setFocused(false);
		button.setForceHover(rowHov && !disabled);
		button.extractRenderState(g, mx, my, dt);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean bl) {
		if (isMouseOver(event.x(), event.y())) {
			if (Minecraft.getInstance().gui.screen() instanceof ClickSoundHost host) host.playClickSound();
			if (!disabled) action.run();
			return true;
		}
		return false;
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
