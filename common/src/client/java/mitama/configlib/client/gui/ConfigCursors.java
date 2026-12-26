package mitama.configlib.client.gui;

import com.mojang.blaze3d.platform.cursor.CursorType;
import com.mojang.blaze3d.platform.cursor.CursorTypes;

/** 配置界面用到的光标样式。 */
public final class ConfigCursors {
	public static final CursorType HAND = CursorTypes.POINTING_HAND;
	public static final CursorType EW = CursorTypes.RESIZE_EW;
	public static final CursorType NS = CursorTypes.RESIZE_NS;
	public static final CursorType MOVE = CursorTypes.RESIZE_ALL;
	public static final CursorType NWSE = createStandard(org.lwjgl.sdl.SDLMouse.SDL_SYSTEM_CURSOR_NWSE_RESIZE, "nwseresize");
	public static final CursorType NESW = createStandard(org.lwjgl.sdl.SDLMouse.SDL_SYSTEM_CURSOR_NESW_RESIZE, "neswresize");

	private ConfigCursors() {
	}

	private static CursorType createStandard(int handle, String name) {
		try {
			return CursorType.createStandardCursor(handle, name, CursorType.DEFAULT);
		} catch (Exception e) {
			return CursorType.DEFAULT;
		}
	}
}
