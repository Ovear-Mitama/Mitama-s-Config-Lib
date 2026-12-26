package mitama.configlib.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.network.chat.Component;

import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/** 多模式循环切换行。 */
public class ModeSelectorEntry extends OptionEntry {
	private static final int COLOR_ON = 0xFFB5F0C6;
	private final StyledButton button;
	private String mode;

	public ModeSelectorEntry(String key, String initial, String[] modes, Consumer<String> onChange) {
		this(key, initial, modes, null, onChange, m -> Component.literal(m).withStyle(s -> s.withColor(COLOR_ON)));
	}

	public ModeSelectorEntry(String key, String initial, String[] modes, Component tooltip,
							 Consumer<String> onChange, Function<String, Component> modeLabel) {
		setLabel(key);
		this.mode = initial;
		final StyledButton[] ref = new StyledButton[1];
		ref[0] = new StyledButton(0, 0, CONTROL_WIDTH, CONTROL_HEIGHT, modeLabel.apply(mode), () -> {
			int idx = 0;
			for (int i = 0; i < modes.length; i++) {
				if (modes[i].equals(mode)) {
					idx = i;
					break;
				}
			}
			mode = modes[(idx + 1) % modes.length];
			ref[0].setMessage(modeLabel.apply(mode));
			onChange.accept(mode);
		});
		this.button = ref[0];
		if (tooltip != null) {
			setHoverTooltip(tooltip);
		}
	}

	@Override
	public void renderContent(GuiGraphics g, int idx, int y, int x, int ew, int eh,
							  int mx, int my, boolean hovered, float dt) {
		renderLabel(g, x, y);
		renderButton(g, button, x, y, ew, mx, my, dt);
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
