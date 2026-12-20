package mitama.configlib.client.gui;

import com.mojang.blaze3d.platform.cursor.CursorType;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class ResizeHandles {
    public static final int SIZE = 3;

    public enum Handle {
        TOP_LEFT, TOP, TOP_RIGHT,
        LEFT, RIGHT,
        BOTTOM_LEFT, BOTTOM, BOTTOM_RIGHT
    }

    public record Rect(float x, float y, float w, float h) {
        public float right() {
            return x + w;
        }

        public float bottom() {
            return y + h;
        }
    }

    private ResizeHandles() {
    }

    public static void render(GuiGraphicsExtractor g, Rect r, int color) {
        float half = SIZE / 2f;
        float cx = r.x + r.w / 2f;
        float cy = r.y + r.h / 2f;
        float[][] points = {
            {r.x, r.y}, {cx, r.y}, {r.right(), r.y},
            {r.x, cy}, {r.right(), cy},
            {r.x, r.bottom()}, {cx, r.bottom()}, {r.right(), r.bottom()}
        };
        for (float[] p : points) {
            fillSquare(g, p[0], p[1], half, color);
        }
    }

    private static void fillSquare(GuiGraphicsExtractor g, float cx, float cy, float half, int color) {
        int x0 = Math.round(cx - half);
        int y0 = Math.round(cy - half);
        int x1 = x0 + SIZE;
        int y1 = y0 + SIZE;
        g.fill(x0, y0, x1, y1, color);
    }

    public static Handle hitTest(Rect r, double mx, double my) {
        float half = SIZE / 2f + 1f;
        float cx = r.x + r.w / 2f;
        float cy = r.y + r.h / 2f;
        if (near(mx, my, r.x, r.y, half)) return Handle.TOP_LEFT;
        if (near(mx, my, cx, r.y, half)) return Handle.TOP;
        if (near(mx, my, r.right(), r.y, half)) return Handle.TOP_RIGHT;
        if (near(mx, my, r.x, cy, half)) return Handle.LEFT;
        if (near(mx, my, r.right(), cy, half)) return Handle.RIGHT;
        if (near(mx, my, r.x, r.bottom(), half)) return Handle.BOTTOM_LEFT;
        if (near(mx, my, cx, r.bottom(), half)) return Handle.BOTTOM;
        if (near(mx, my, r.right(), r.bottom(), half)) return Handle.BOTTOM_RIGHT;
        return null;
    }

    private static boolean near(double mx, double my, float px, float py, float half) {
        return mx >= px - half && mx <= px + half && my >= py - half && my <= py + half;
    }

    public static CursorType cursor(Handle h) {
        return switch (h) {
            case TOP_LEFT, BOTTOM_RIGHT -> ConfigCursors.NWSE;
            case TOP_RIGHT, BOTTOM_LEFT -> ConfigCursors.NESW;
            case LEFT, RIGHT -> ConfigCursors.EW;
            case TOP, BOTTOM -> ConfigCursors.NS;
        };
    }

    public static Rect drag(Rect start, Handle h, double dx, double dy, float minW, float minH) {
        float x = start.x;
        float y = start.y;
        float w = start.w;
        float hgt = start.h;

        boolean left = h == Handle.TOP_LEFT || h == Handle.LEFT || h == Handle.BOTTOM_LEFT;
        boolean right = h == Handle.TOP_RIGHT || h == Handle.RIGHT || h == Handle.BOTTOM_RIGHT;
        boolean top = h == Handle.TOP_LEFT || h == Handle.TOP || h == Handle.TOP_RIGHT;
        boolean bottom = h == Handle.BOTTOM_LEFT || h == Handle.BOTTOM || h == Handle.BOTTOM_RIGHT;

        if (left) {
            float newX = start.x + (float) dx;
            float newW = start.right() - newX;
            if (newW < minW) {
                newW = minW;
                newX = start.right() - minW;
            }
            x = newX;
            w = newW;
        } else if (right) {
            w = Math.max(minW, start.w + (float) dx);
        }

        if (top) {
            float newY = start.y + (float) dy;
            float newH = start.bottom() - newY;
            if (newH < minH) {
                newH = minH;
                newY = start.bottom() - minH;
            }
            y = newY;
            hgt = newH;
        } else if (bottom) {
            hgt = Math.max(minH, start.h + (float) dy);
        }

        return new Rect(x, y, w, hgt);
    }
}
