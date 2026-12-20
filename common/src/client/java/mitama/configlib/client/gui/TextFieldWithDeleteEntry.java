package mitama.configlib.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.network.chat.Component;

import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

public class TextFieldWithDeleteEntry extends OptionEntry {
    private static final int FIELD_WIDTH = 160;
    private final EditBox field;
    private final PlainTextButton delBtn;

    public TextFieldWithDeleteEntry(String labelKey, String initial, Consumer<String> onChange, Runnable onDelete) {
        setLabel(labelKey);
        this.field = new EditBox(Minecraft.getInstance().font, 0, 0, FIELD_WIDTH, 18, Component.empty());
        this.field.setBordered(false);
        this.field.setMaxLength(64);
        this.field.setValue(initial != null ? initial : "");
        this.field.setResponder(onChange);
        this.delBtn = new PlainTextButton(0, 0, 20, 20, Component.literal("-"), onDelete, 0xFFFFFFFF, 0xFFFBFB54);
    }

    @Override
    public void renderContent(GuiGraphicsExtractor g, int idx, int y, int x, int ew, int eh,
                              int mx, int my, boolean hovered, float dt) {
        renderLabel(g, x, y);
        int rx = x + ew;
        delBtn.setX(rx - 25);
        delBtn.setY(y + 2);
        delBtn.setForceHover(hovered);
        delBtn.extractRenderState(g, mx, my, dt);
        int fx = rx - 25 - 6 - FIELD_WIDTH;
        field.setX(fx + 4);
        field.setY(y + 7);
        field.setWidth(FIELD_WIDTH - 8);
        field.setHeight(12);
        g.fill(fx, y + 2, fx + FIELD_WIDTH, y + 22, 0x20000000);
        int bc = (field.isFocused() || field.isMouseOver(mx, my)) ? 0xFFFFFFFF : 0xFFA0A0A0;
        g.fill(fx, y + 2, fx + FIELD_WIDTH, y + 3, bc);
        g.fill(fx, y + 21, fx + FIELD_WIDTH, y + 22, bc);
        g.fill(fx, y + 2, fx + 1, y + 22, bc);
        g.fill(fx + FIELD_WIDTH - 1, y + 2, fx + FIELD_WIDTH, y + 22, bc);
        field.extractRenderState(g, mx, my, dt);
    }

    @Override
    public List<? extends GuiEventListener> children() {
        return Arrays.asList(field, delBtn);
    }

    @Override
    public List<? extends NarratableEntry> narratables() {
        return Arrays.asList(field, delBtn);
    }
}
