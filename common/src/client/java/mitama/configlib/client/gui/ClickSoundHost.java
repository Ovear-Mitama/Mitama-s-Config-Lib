package mitama.configlib.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

/** 由配置界面实现，用于统一播放按钮点击音效。 */
public interface ClickSoundHost {
	void playClickSound();

	default void playDefaultClickSound() {
		try {
			Minecraft client = Minecraft.getInstance();
			if (client != null) {
				client.getSoundManager().play(
					SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.0F));
			}
		} catch (Exception ignored) {
		}
	}

	static void playFromScreen() {
		Minecraft client = Minecraft.getInstance();
		if (client != null && client.screen instanceof ClickSoundHost host) {
			host.playClickSound();
		}
	}
}
