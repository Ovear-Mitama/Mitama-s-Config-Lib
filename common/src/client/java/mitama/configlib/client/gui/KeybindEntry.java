package mitama.configlib.client.gui;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** 按键绑定行。 */
public class KeybindEntry extends OptionEntry {
	private final Component label;
	private final BindingButton button;
	private final KeyMapping keyBinding;
	private final Component unboundText;
	private final Component conflictText;
	private List<KeyMapping> conflicts = Collections.emptyList();
	private boolean binding = false;

	public KeybindEntry(String keyName, KeyMapping kb, Component unboundText, Component conflictText) {
		this.label = Component.translatable(keyName);
		this.keyBinding = kb;
		this.unboundText = unboundText;
		this.conflictText = conflictText;
		setSearchText(this.label);
		this.button = new BindingButton(0, 0, 100, 20, Component.literal("BIND"), () -> setBinding(true));
		updateMessage();
	}

	private void setBinding(boolean v) {
		this.binding = v;
		if (Minecraft.getInstance().gui.screen() instanceof ConfigScreen s) s.setBinding(v);
		updateMessage();
	}

	public boolean isBinding() {
		return binding;
	}

	public BindingButton getButton() {
		return button;
	}

	private void finishBinding() {
		setBinding(false);
		Minecraft.getInstance().options.save();
		KeyMapping.resetMapping();
	}

	public void bindMouse(int btn) {
		keyBinding.setKey(com.mojang.blaze3d.platform.InputConstants.Type.MOUSE.getOrCreate(btn));
		finishBinding();
	}

	private void updateMessage() {
		Component text;
		List<KeyMapping> foundConflicts = new ArrayList<>();
		if (binding) {
			text = Component.literal("> ").withColor(0xFFFFFF55)
				.append((keyBinding.isUnbound() ? unboundText.copy() : keyBinding.getTranslatedKeyMessage().copy())
					.withStyle(net.minecraft.ChatFormatting.UNDERLINE).withColor(0xFFFFFFFF))
				.append(Component.literal(" <").withColor(0xFFFFFF55));
		} else {
			if (keyBinding.isUnbound()) {
				text = unboundText.copy().withColor(0xFFFFFFFF);
			} else {
				for (KeyMapping k : Minecraft.getInstance().options.keyMappings) {
					if (k != keyBinding && k.same(keyBinding)) foundConflicts.add(k);
				}
				text = foundConflicts.isEmpty() ? keyBinding.getTranslatedKeyMessage().copy()
					: Component.literal("[ ").withColor(0xFFFFFF55)
						.append(keyBinding.getTranslatedKeyMessage().copy().withColor(0xFFFFFFFF))
						.append(Component.literal(" ]").withColor(0xFFFFFF55));
			}
		}
		conflicts = foundConflicts;
		button.setMessage(text);
		if (!conflicts.isEmpty()) {
			net.minecraft.network.chat.MutableComponent tt = conflictText.copy().append("\n");
			for (int i = 0; i < conflicts.size(); i++) {
				if (i > 0) tt.append(Component.literal(", "));
				tt.append(Component.translatable(conflicts.get(i).getName()));
			}
			button.setTooltip(Tooltip.create(tt));
		} else button.setTooltip(null);
	}

	@Override
	public void renderContent(GuiGraphicsExtractor g, int idx, int y, int x, int ew, int eh,
							  int mx, int my, boolean hovered, float dt) {
		if (!binding) updateMessage();
		g.text(Minecraft.getInstance().font, label, x, y + 8, 0xFFFFFFFF);
		button.setX(x + ew - 110);
		button.setY(y + 2);
		button.setWidth(100);
		button.setFocused(false);
		button.extractRenderState(g, mx, my, dt);
	}

	@Override
	public List<? extends GuiEventListener> children() {
		return Collections.singletonList(button);
	}

	@Override
	public List<? extends NarratableEntry> narratables() {
		return Collections.singletonList(button);
	}

	public class BindingButton extends AbstractWidget {
		private final Runnable onPress;

		public BindingButton(int x, int y, int w, int h, Component msg, Runnable onPress) {
			super(x, y, w, h, msg);
			this.onPress = onPress;
		}

		@Override
		public void playDownSound(net.minecraft.client.sounds.SoundManager sm) {
			if (Minecraft.getInstance().gui.screen() instanceof ClickSoundHost host) host.playClickSound();
			else super.playDownSound(sm);
		}

		@Override
		public boolean mouseClicked(MouseButtonEvent event, boolean bl) {
			if (this.active && this.visible && event.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT && this.isMouseOver(event.x(), event.y())) {
				this.playDownSound(Minecraft.getInstance().getSoundManager());
				this.onPress.run();
				return true;
			}
			return false;
		}

		@Override
		protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mx, int my, float d) {
			int bc = isHovered() || isBinding() ? 0xFFFFFFFF : 0xFFA0A0A0;
			int x = getX(), y = getY(), w = getWidth(), h = getHeight();
			g.fill(x, y, x + w, y + 1, bc);
			g.fill(x, y + h - 1, x + w, y + h, bc);
			g.fill(x, y, x + 1, y + h, bc);
			g.fill(x + w - 1, y, x + w, y + h, bc);
			g.centeredText(Minecraft.getInstance().font, getMessage(), x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
		}

		@Override
		protected void updateWidgetNarration(NarrationElementOutput b) {
			this.defaultButtonNarrationText(b);
		}

		@Override
		public boolean keyPressed(KeyEvent event) {
			if (isBinding()) {
				if (event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE) {
					keyBinding.setKey(com.mojang.blaze3d.platform.InputConstants.UNKNOWN);
				} else {
					keyBinding.setKey(com.mojang.blaze3d.platform.InputConstants.Type.KEYBOARD.getOrCreate(event.key()));
				}
				finishBinding();
				return true;
			}
			return false;
		}
	}
}
