package mitama.configlib.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * 通用配置界面外壳：顶部搜索框与可横向滚动的标签页、可滚动选项列表、
 * 底部保存/取消栏，以及未保存更改确认。
 *
 * <p>子类只需提供标签页 key、在各标签页中注册 {@link OptionEntry}，
 * 并实现配置的保存/读取。</p>
 */
public abstract class ConfigScreen extends Screen implements ClickSoundHost {
	private static final int MIN_TAB_WIDTH = 62;
	protected static final int TOP_BAR_HEIGHT = 22;
	private static final int SEARCH_HEIGHT = 13;

	private final Screen parent;
	private final List<OptionEntry> allEntries = new ArrayList<>();
	protected final Map<String, Boolean> expandStates = new HashMap<>();
	protected OptionListWidget optionList;
	protected EditBox searchBox;
	protected String searchQuery = "";
	protected int selectedTab = 0;
	protected boolean hasUnsavedChanges = false;

	private double tabScroll = 0;
	private double tabScrollTarget = 0;
	private int tabsLeft = 0;
	private double selectedVisual = 0;
	private long lastFrameMs = 0;
	private double lastScroll = 0;
	private boolean isBinding = false;
	private ColorPickerPopup colorPicker = null;

	protected ConfigScreen(Screen parent, Component title) {
		super(title);
		this.parent = parent;
	}

	/** 顶部标签页的翻译 key，顺序与 {@link #buildTab(int)} 的索引对应。 */
	protected abstract String[] tabKeys();

	/** 在指定标签页中通过 {@link #addOption(OptionEntry)} 注册选项。 */
	protected abstract void buildTab(int index);

	/** 点击「保存并关闭」时调用。 */
	protected void saveConfig() {
	}

	/** 取消或被要求放弃更改时调用，用于从磁盘重新载入配置。 */
	protected void reloadConfig() {
	}

	/** 判断配置是否真的发生了改动；默认只要调用过 {@link #markChanged()} 就算。 */
	protected boolean computeDirty() {
		return true;
	}

	protected void markChanged() {
		hasUnsavedChanges = computeDirty();
	}

	protected void clearDirty() {
		hasUnsavedChanges = false;
	}

	protected Component saveButtonText() {
		return Component.translatable("gui.done");
	}

	protected Component searchHint() {
		return Component.translatable("text.mitama-config-lib.search");
	}

	protected Component unsavedChangesTitle() {
		return Component.translatable("text.mitama-config-lib.unsaved_title");
	}

	protected Component unsavedChangesMessage() {
		return Component.translatable("text.mitama-config-lib.unsaved");
	}

	/** 在默认的保存/取消按钮之后追加底部控件。 */
	protected void addFooterWidgets(int footerY) {
	}

	/** 在列表与底部按钮之间绘制额外内容（例如实时预览）。 */
	protected void extractFooterOverlay(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float delta) {
	}

	protected final Screen parentScreen() {
		return parent;
	}

	@Override
	protected void init() {
		if (optionList != null) {
			lastScroll = optionList.scrollAmount();
		}
		closeColorPicker();
		this.clearWidgets();

		int footerY = this.height - 35;
		int topY = TOP_BAR_HEIGHT + 8;
		int listHeight = footerY - topY;

		optionList = new OptionListWidget(this.minecraft, this.width, listHeight, topY, 26);
		this.addWidget(optionList);

		int searchWidth = Math.min(120, Math.max(80, this.width / 7));
		searchBox = new EditBox(this.font, 6, 8, searchWidth, SEARCH_HEIGHT, searchHint());
		searchBox.setBordered(false);
		searchBox.setMaxLength(50);
		searchBox.setHint(searchHint().copy().withColor(0xFF808080));
		searchBox.setValue(searchQuery);
		searchBox.setResponder(text -> {
			searchQuery = text == null ? "" : text.trim();
			refreshOptions();
		});
		this.addRenderableWidget(searchBox);
		tabsLeft = 6 + searchWidth + 4;

		int tabsRight = this.width - 6;
		double maxTabScroll = Math.max(0, getTotalTabWidth() - (tabsRight - tabsLeft));
		tabScroll = Math.clamp(tabScroll, 0, maxTabScroll);
		tabScrollTarget = Math.clamp(tabScrollTarget, 0, maxTabScroll);
		initOptionEntries();

		if (optionList != null && lastScroll > 0) optionList.setScrollAmount(lastScroll);

		int buttonWidth = 80;
		int buttonY = footerY + 5;

		this.addRenderableWidget(new StyledButton(this.width - buttonWidth - 10, buttonY, buttonWidth, 20,
			saveButtonText().copy().withColor(0xFFB7F3C8), () -> {
			saveConfig();
			hasUnsavedChanges = false;
			this.minecraft.gui.setScreen(parent);
		}));

		this.addRenderableWidget(new StyledButton(this.width - buttonWidth * 2 - 20, buttonY, buttonWidth, 20,
			Component.translatable("gui.cancel").withColor(0xFFFC887E), () -> {
			if (hasUnsavedChanges) {
				showUnsavedPrompt();
			} else {
				reloadConfig();
				this.minecraft.gui.setScreen(parent);
			}
		}));

		addFooterWidgets(footerY);
	}

	private void showUnsavedPrompt() {
		this.minecraft.gui.setScreen(new ConfirmExitScreen(this, parent,
			unsavedChangesTitle(), unsavedChangesMessage(), this::reloadConfig));
	}

	private void initOptionEntries() {
		optionList.clearEntriesPublic();
		allEntries.clear();

		String[] tabs = tabKeys();
		String query = searchQuery.toLowerCase(Locale.ROOT);
		if (!query.isEmpty()) {
			for (int tab = 0; tab < tabs.length; tab++) {
				allEntries.clear();
				buildTab(tab);
				List<OptionEntry> matched = new ArrayList<>();
				for (OptionEntry entry : allEntries) {
					String text = entry.getSearchText();
					if (!text.isEmpty() && text.toLowerCase(Locale.ROOT).contains(query)) {
						matched.add(entry);
					}
				}
				if (!matched.isEmpty()) {
					optionList.addEntryPublic(new CategoryEntry(tabs[tab]));
					for (OptionEntry entry : matched) optionList.addEntryPublic(entry);
				}
			}
			return;
		}

		buildTab(selectedTab);

		for (OptionEntry entry : allEntries) {
			optionList.addEntryPublic(entry);
		}
	}

	protected boolean isExpanded(String key) {
		if (!searchQuery.isEmpty()) return true;
		return expandStates.getOrDefault(key, false);
	}

	protected void refreshOptions() {
		if (optionList == null) return;
		double scroll = optionList.scrollAmount();
		optionList.clearEntriesPublic();
		initOptionEntries();
		optionList.setScrollAmount(scroll);
	}

	protected void addOption(OptionEntry entry) {
		allEntries.add(entry);
	}

	public void setBinding(boolean binding) {
		this.isBinding = binding;
	}

	public boolean hasOptionList() {
		return optionList != null;
	}

	public int getOptionListLeft() {
		return optionList == null ? 0 : optionList.getX();
	}

	public int getOptionListRight() {
		return optionList == null ? 0 : optionList.getRight();
	}

	@Override
	public void playClickSound() {
		playDefaultClickSound();
	}

	/** 在指定位置打开悬浮颜色选择器（叠加在本界面之上，不新开窗口）。 */
	public void openColorPicker(int anchorX, int anchorY, int color, Consumer<Integer> onChange) {
		closeColorPicker();
		colorPicker = new ColorPickerPopup(this, anchorX, anchorY, color, onChange, this::closeColorPicker);
	}

	public void closeColorPicker() {
		colorPicker = null;
	}

	private int getTabWidth(int index) {
		String text = Component.translatable(tabKeys()[index]).getString();
		return Math.max(MIN_TAB_WIDTH, this.font.width(text) + 16);
	}

	private int tabStart(int index) {
		int x = 0;
		for (int i = 0; i < index; i++) x += getTabWidth(i);
		return x;
	}

	private int getTotalTabWidth() {
		return tabStart(tabKeys().length);
	}

	private void ensureTabVisible(int index) {
		int view = Math.max(1, (this.width - 6) - tabsLeft);
		int start = tabStart(index);
		int end = start + getTabWidth(index);
		double max = Math.max(0, getTotalTabWidth() - view);
		if (start < tabScrollTarget) tabScrollTarget = start;
		else if (end > tabScrollTarget + view) tabScrollTarget = end - view;
		tabScrollTarget = Math.clamp(tabScrollTarget, 0, max);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (colorPicker != null && colorPicker.keyPressed(event)) return true;
		if (isBinding) {
			if (optionList != null) {
				for (GuiEventListener widget : optionList.children()) {
					if (widget instanceof KeybindEntry ke && ke.isBinding()) {
						if (ke.getButton().keyPressed(event)) return true;
					}
				}
			}
			if (event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE) {
				setBinding(false);
				return true;
			}
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean keyReleased(KeyEvent event) {
		if (colorPicker != null && colorPicker.keyReleased(event)) return true;
		return super.keyReleased(event);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (colorPicker != null && colorPicker.charTyped(event)) return true;
		return super.charTyped(event);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		int tabsRight = this.width - 6;
		if (mouseY >= 0 && mouseY <= TOP_BAR_HEIGHT && mouseX >= tabsLeft && mouseX < tabsRight) {
			int view = Math.max(1, tabsRight - tabsLeft);
			double maxTabScroll = Math.max(0, getTotalTabWidth() - view);
			tabScrollTarget = Math.clamp(tabScrollTarget - scrollY * 40.0, 0, maxTabScroll);
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean bl) {
		double mouseX = event.x();
		double mouseY = event.y();
		int button = event.button();

		if (colorPicker != null) {
			if (colorPicker.mouseClicked(event, bl)) return true;
			closeColorPicker();
			return true;
		}

		if (mouseY >= 0 && mouseY <= TOP_BAR_HEIGHT && mouseX >= tabsLeft && mouseX < this.width - 6) {
			double localX = mouseX - tabsLeft + tabScroll;
			int cursor = 0;
			for (int i = 0; i < tabKeys().length; i++) {
				int w = getTabWidth(i);
				if (localX >= cursor && localX < cursor + w) {
					selectedTab = i;
					ensureTabVisible(i);
					playClickSound();
					init();
					return true;
				}
				cursor += w;
			}
		}

		if (searchBox != null) searchBox.setFocused(false);
		if (optionList != null) {
			for (GuiEventListener widget : optionList.children()) {
				if (widget instanceof OptionEntry entry) {
					for (GuiEventListener child : entry.children()) {
						if (child instanceof EditBox tf) tf.setFocused(false);
					}
				}
			}
		}

		if (isBinding) {
			if (optionList != null) {
				for (GuiEventListener widget : optionList.children()) {
					if (widget instanceof KeybindEntry ke && ke.isBinding()) {
						ke.bindMouse(button);
						return true;
					}
				}
			}
			setBinding(false);
			return true;
		}
		return super.mouseClicked(event, bl);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (colorPicker != null && colorPicker.mouseDragged(event, dx, dy)) return true;
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (colorPicker != null) colorPicker.mouseReleased(event);
		return super.mouseReleased(event);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor guiGraphics) {
		int mouseX = guiGraphics.mouseX();
		int mouseY = guiGraphics.mouseY();
		long nowMs = System.currentTimeMillis();
		float delta = lastFrameMs == 0 ? 0.016f
			: Math.clamp((nowMs - lastFrameMs) / 1000f, 0.001f, 0.1f);
		lastFrameMs = nowMs;
		if (this.minecraft != null && this.minecraft.level == null) {
			this.extractPanorama(guiGraphics);
		}

		int tabsRight = this.width - 6;
		int view = Math.max(1, tabsRight - tabsLeft);
		double maxTabScroll = Math.max(0, getTotalTabWidth() - view);
		tabScrollTarget = Math.clamp(tabScrollTarget, 0, maxTabScroll);

		float dtSec = delta;
		float smooth = 1f - (float) Math.exp(-18f * dtSec);

		tabScroll = Mth.lerp(smooth, tabScroll, tabScrollTarget);
		if (Math.abs(tabScroll - tabScrollTarget) < 0.4) tabScroll = tabScrollTarget;

		selectedVisual = Mth.lerp(smooth, selectedVisual, selectedTab);
		if (Math.abs(selectedVisual - selectedTab) < 0.01) selectedVisual = selectedTab;

		guiGraphics.enableScissor(tabsLeft, 0, tabsRight, TOP_BAR_HEIGHT);
		int cursorX = 0;
		int hoveredTab = -1;
		for (int i = 0; i < tabKeys().length; i++) {
			int tabWidth = getTabWidth(i);
			int tabX = tabsLeft + cursorX - (int) Math.round(tabScroll);
			if (mouseX >= tabX && mouseX < tabX + tabWidth && mouseY >= 0 && mouseY < TOP_BAR_HEIGHT) {
				hoveredTab = i;
			}
			int bgColor = i == hoveredTab ? 0x20000000 : 0x10000000;
			guiGraphics.fill(tabX, 0, tabX + tabWidth, TOP_BAR_HEIGHT, bgColor);
			cursorX += tabWidth;
		}

		int selIndex = Math.clamp((int) Math.floor(selectedVisual), 0, tabKeys().length - 1);
		float selFrac = (float) (selectedVisual - selIndex);
		int nextIndex = Math.min(selIndex + 1, tabKeys().length - 1);
		float highlightX = tabsLeft
			+ Mth.lerp(selFrac, (float) tabStart(selIndex), (float) tabStart(nextIndex))
			- (float) tabScroll;
		float highlightW = Mth.lerp(selFrac, (float) getTabWidth(selIndex), (float) getTabWidth(nextIndex));
		guiGraphics.fill((int) highlightX, 0, (int) (highlightX + highlightW), TOP_BAR_HEIGHT, 0x30000000);
		guiGraphics.fill((int) highlightX, TOP_BAR_HEIGHT - 2,
			(int) (highlightX + highlightW), TOP_BAR_HEIGHT, 0xFFB5F0C6);

		cursorX = 0;
		for (int i = 0; i < tabKeys().length; i++) {
			int tabWidth = getTabWidth(i);
			int tabX = tabsLeft + cursorX - (int) Math.round(tabScroll);
			String tabText = Component.translatable(tabKeys()[i]).getString();
			int textColor = i == selectedTab ? 0xFFFFFFFF : (i == hoveredTab ? 0xFFD8D8D8 : 0xFFA0A0A0);
			guiGraphics.centeredText(this.font, tabText, tabX + tabWidth / 2, 7, textColor);
			cursorX += tabWidth;
		}
		guiGraphics.disableScissor();

		guiGraphics.fill(0, TOP_BAR_HEIGHT, this.width, TOP_BAR_HEIGHT + 1, 0xFF555555);

		if (optionList != null) {
			guiGraphics.enableScissor(0, TOP_BAR_HEIGHT + 1, this.width, this.height - 35);
			if (colorPicker != null && colorPicker.contains(mouseX, mouseY)) {
				guiGraphics.extractWithoutMouse(() -> optionList.extractWidgetRenderState(guiGraphics));
			} else {
				optionList.extractWidgetRenderState(guiGraphics);
			}
			guiGraphics.disableScissor();
			// updateSmoothScroll 的 lerp 系数 0.5f*delta 按 partialTick 设计；
			// 此处 delta 是帧秒（约 0.016），直接传入会让列表滚动几乎不动。
			// 与 BonusConfigScreen/ProfileManagerScreen 一致，传入 partialTick。
			optionList.updateSmoothScroll(guiGraphics.partialTicks());
		}

		int footerY = this.height - 35;
		guiGraphics.fill(0, footerY - 1, this.width, footerY, 0xFF555555);

		extractFooterOverlay(guiGraphics, mouseX, mouseY, delta);

		for (GuiEventListener child : this.children()) {
			if (child != optionList && child instanceof AbstractWidget w) {
				w.extractRenderState(guiGraphics);
			}
		}

		if (optionList != null) {
			Component tip = optionList.getTooltipAt(mouseX, mouseY);
			if (tip != null) {
				ConfigTooltips.draw(guiGraphics, this.font, tip, mouseX, mouseY, this.width, this.height);
			}
		}

		if (colorPicker != null) {
			colorPicker.render(guiGraphics, mouseX, mouseY, delta);
		}
	}

	@Override
	public void onClose() {
		if (hasUnsavedChanges) {
			showUnsavedPrompt();
		} else {
			this.minecraft.gui.setScreen(parent);
		}
	}

	private static class CategoryEntry extends OptionEntry {
		private final Component label;

		CategoryEntry(String key) {
			this.label = Component.translatable(key);
		}

		@Override
		protected boolean shouldHighlight() {
			return false;
		}

		@Override
		public void renderContent(GuiGraphicsExtractor g, int idx, int y, int x, int ew, int eh,
								  int mx, int my, boolean hovered, float dt) {
			g.text(Minecraft.getInstance().font, label, x, y + 8, 0xFFB5F0C6);
			int w = Minecraft.getInstance().font.width(label);
			int lineX = x + w + 8;
			if (lineX < x + ew) {
				g.fill(lineX, y + 13, x + ew, y + 14, 0x50B5F0C6);
			}
		}
	}

	protected class ExpandableHeaderEntry extends OptionEntry {
		private final PlainTextButton button;
		private final Component label;
		private final String expandKey;

		public ExpandableHeaderEntry(String key, String expandKey, Consumer<Boolean> onToggle) {
			this(key, expandKey, onToggle, null);
		}

		public ExpandableHeaderEntry(String key, String expandKey, Consumer<Boolean> onToggle, Component tooltip) {
			this.label = Component.translatable(key);
			setSearchText(this.label);
			this.expandKey = expandKey;
			boolean expanded = isExpanded(expandKey);
			this.button = new PlainTextButton(0, 0, 20, 20, Component.literal(expanded ? "-" : "+"), () -> {
				expandStates.put(expandKey, !isExpanded(expandKey));
				onToggle.accept(isExpanded(expandKey));
			}, 0xFFFFFFFF, 0xFFFBFB54);
			if (tooltip != null) {
				setHoverTooltip(tooltip);
			}
		}

		@Override
		public void renderContent(GuiGraphicsExtractor g, int idx, int y, int x, int ew, int eh,
								  int mx, int my, boolean hovered, float dt) {
			boolean isHov = hovered || (mx >= x && mx <= x + ew && my >= y && my <= y + eh);
			int color = isHov ? 0xFFFBFB54 : 0xFFFFFFFF;
			g.text(Minecraft.getInstance().font, label, x, y + 8, color);
			button.setX(x + ew - 25);
			button.setY(y + 2);
			button.setFocused(false);
			button.setForceHover(isHov);
			button.extractRenderState(g);
		}

		@Override
		public boolean mouseClicked(MouseButtonEvent event, boolean bl) {
			if (this.button.mouseClicked(event, bl)) return true;
			expandStates.put(expandKey, !isExpanded(expandKey));
			playClickSound();
			refreshOptions();
			return true;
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
}
