package mitama.configlib.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.network.chat.Component;

import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

public class HexColorEntry extends OptionEntry {
    private final EditBox field;
    private final Component label;
    private final Consumer<Integer> onChange;
    private int currentColor;
    private int swatchX, swatchY, swatchSize;

    public HexColorEntry(String key, int initial, Consumer<Integer> onChange) {
        this.label = Component.translatable(key);
        this.onChange = onChange;
        this.currentColor = initial;
        setSearchText(this.label);
        this.field = new EditBox(Minecraft.getInstance().font, 0, 0, 75, 20, Component.empty());
        this.field.setBordered(false);
        this.field.setMaxLength(6);
        this.field.setValue(String.format("%06X", initial & 0xFFFFFF));
        this.field.setResponder(s -> {
            String filtered = s.replaceAll("[^0-9a-fA-F]", "");
            if (!filtered.equals(s)) {
                this.field.setValue(filtered);
                return;
            }
            try {
                String hex = s.startsWith("#") ? s.substring(1) : s;
                currentColor = (int) Long.parseLong(hex, 16) | 0xFF000000;
                onChange.accept(currentColor);
            } catch (Exception ignored) {
            }
        });
    }

    @Override
    public void renderContent(GuiGraphics g, int idx, int y, int x, int ew, int eh,
                              int mx, int my, boolean hovered, float dt) {
        g.drawString(Minecraft.getInstance().font, label, x, y + 8, 0xFFFFFFFF);
        int sx = x + ew - 110, bx = sx, by = y + 2, bw = 75, bh = 20;
        field.setX(bx + 4);
        field.setY(by + 6);
        field.setWidth(bw - 8);
        field.height = 12;
        g.fill(bx, by, bx + bw, by + bh, 0x20000000);
        int bc = (field.isFocused() || field.isMouseOver(mx, my)) ? 0xFFFFFFFF : 0xFFA0A0A0;
        g.fill(bx, by, bx + bw, by + 1, bc);
        g.fill(bx, by + bh - 1, bx + bw, by + bh, bc);
        g.fill(bx, by, bx + 1, by + bh, bc);
        g.fill(bx + bw - 1, by, bx + bw, by + bh, bc);
        field.render(g, mx, my, dt);
        int ps = 17, px = sx + 80, py = by + 1;
        swatchX = px - 1;
        swatchY = py - 1;
        swatchSize = ps + 2;
        boolean over = mx >= swatchX && mx <= swatchX + swatchSize && my >= swatchY && my <= swatchY + swatchSize;
        g.fill(swatchX, swatchY, swatchX + swatchSize, swatchY + swatchSize, over ? 0xFFB5F0C6 : 0xFFFFFFFF);
        g.fill(px, py, px + ps, py + ps, 0xFF000000 | (currentColor & 0xFFFFFF));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (btn == 0 && swatchSize > 0
            && mx >= swatchX && mx <= swatchX + swatchSize
            && my >= swatchY && my <= swatchY + swatchSize) {
            if (Minecraft.getInstance().screen instanceof ConfigScreen s) {
                s.playClickSound();
                s.openColorPicker(swatchX, swatchY, currentColor, c -> {
                    currentColor = c | 0xFF000000;
                    field.setValue(String.format("%06X", currentColor & 0xFFFFFF));
                    onChange.accept(currentColor);
                });
            }
            return true;
        }
        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public List<? extends GuiEventListener> children() {
        return Collections.singletonList(field);
    }

    @Override
    public List<? extends NarratableEntry> narratables() {
        return Collections.singletonList(field);
    }
}
