package nova;

import java.util.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Wurst tarzi, suruklenebilir pencereli menu. */
public class ClickGui extends Screen {
    private static final int W = 120, TITLE = 16, ROW = 14;
    private static final int BLUE = 0xFF00AAE4, DARK = 0xF0171717, GRAY = 0xE0404040, ON = 0xF0375260;

    private static final class Panel {
        final String name;
        int x, y;
        boolean open = true;
        Panel(String name, int x, int y) { this.name = name; this.x = x; this.y = y; }
        List<Module> modules() {
            return Arrays.stream(Module.values()).filter(m -> m.category.equals(name)).toList();
        }
    }

    private static final List<Panel> PANELS = List.of(
            new Panel("Movement", 10, 24), new Panel("Render", 140, 24), new Panel("Intel", 270, 24));
    private Panel dragging;
    private double offsetX, offsetY;

    public ClickGui() { super(Component.literal("Nova")); }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {}

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, 18, 0xC0101010);
        g.drawString(font, "Nova 1.21.11  |  Fly hizi: " + String.format("%.1f", Fly.speed)
                + " (Fly uzerinde fare tekeri)", 5, 5, 0xFFFFFFFF, false);
        for (Panel p : PANELS) {
            g.fill(p.x, p.y, p.x + W, p.y + TITLE, DARK);
            g.drawString(font, p.name, p.x + 5, p.y + 4, 0xFFFFFFFF, false);
            g.fill(p.x + W - 14, p.y + 2, p.x + W - 2, p.y + 14, BLUE);
            g.drawString(font, p.open ? "v" : ">", p.x + W - 11, p.y + 4, 0xFFFFFFFF, false);
            if (!p.open) continue;
            int y = p.y + TITLE;
            for (Module m : p.modules()) {
                g.fill(p.x, y, p.x + W, y + ROW, DARK);
                g.fill(p.x + 1, y + 1, p.x + W - 1, y + ROW - 1, m.enabled ? ON : GRAY);
                if (m.enabled) g.fill(p.x + 1, y + 1, p.x + 3, y + ROW - 1, BLUE);
                g.drawString(font, m.title, p.x + 6, y + 3, 0xFFFFFFFF, false);
                g.fill(p.x + W - 24, y + 4, p.x + W - 4, y + 10, m.enabled ? BLUE : 0xFF252525);
                int knob = m.enabled ? p.x + W - 10 : p.x + W - 22;
                g.fill(knob, y + 5, knob + 4, y + 9, 0xFFFFFFFF);
                y += ROW;
            }
        }
    }

    private Module moduleAt(double mx, double my) {
        for (Panel p : PANELS) {
            if (!p.open || mx < p.x || mx >= p.x + W) continue;
            int y = p.y + TITLE;
            for (Module m : p.modules()) {
                if (my >= y && my < y + ROW) return m;
                y += ROW;
            }
        }
        return null;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != 0) return false;
        double mx = event.x(), my = event.y();
        for (Panel p : PANELS) {
            if (mx >= p.x && mx < p.x + W && my >= p.y && my < p.y + TITLE) {
                if (mx >= p.x + W - 14) p.open = !p.open;
                else {
                    dragging = p;
                    offsetX = mx - p.x;
                    offsetY = my - p.y;
                }
                return true;
            }
        }
        Module m = moduleAt(mx, my);
        if (m == null) return false;
        m.enabled = !m.enabled;
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging == null) return false;
        dragging.x = (int) (event.x() - offsetX);
        dragging.y = (int) (event.y() - offsetY);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = null;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (moduleAt(mx, my) != Module.FLY) return false;
        Fly.speed = Math.max(0.2, Math.min(3.0, Fly.speed + Math.signum(sy) * 0.2));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }
}
