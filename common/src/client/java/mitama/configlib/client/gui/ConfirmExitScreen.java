package mitama.configlib.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** 未保存更改的确认对话框。 */
public class ConfirmExitScreen extends Screen {
	private final Screen settingsScreen;
	private final Screen parent;
	private final Runnable onDiscard;
	private final Component message;
	private final Minecraft mcl;

	public ConfirmExitScreen(Screen settingsScreen, Screen parent, Component title,
							 Component message, Runnable onDiscard) {
		super(title);
		this.settingsScreen = settingsScreen;
		this.parent = parent;
		this.onDiscard = onDiscard;
		this.message = message;
		this.mcl = Minecraft.getInstance();
	}

	@Override
	protected void init() {
		this.clearWidgets();
		int centerX = this.width / 2;
		int buttonY = this.height / 2 + 20;

		this.addRenderableWidget(new StyledButton(centerX - 105, buttonY, 100, 20,
			Component.translatable("gui.cancel").withColor(0xFFFC887E),
			() -> mcl.gui.setScreen(settingsScreen)));

		this.addRenderableWidget(new StyledButton(centerX + 5, buttonY, 100, 20,
			Component.translatable("gui.confirm").withColor(0xFFB7F3C8),
			() -> {
				onDiscard.run();
				mcl.gui.setScreen(parent);
			}));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float delta) {
		if (this.minecraft != null && this.minecraft.level == null) {
			this.extractPanorama(guiGraphics, delta);
		}

		guiGraphics.centeredText(this.font, message, this.width / 2, this.height / 2 - 25, 0xFFFFFFFF);

		for (var child : this.children()) {
			if (child instanceof net.minecraft.client.gui.components.Renderable r) {
				r.extractRenderState(guiGraphics, mouseX, mouseY, delta);
			}
		}
	}

	@Override
	public void onClose() {
		mcl.gui.setScreen(settingsScreen);
	}
}
