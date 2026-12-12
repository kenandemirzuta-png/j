package dev.crystalforge.gui;

import dev.crystalforge.config.BoolSetting;
import dev.crystalforge.config.ConfigManager;
import dev.crystalforge.config.KeyNames;
import dev.crystalforge.config.KeybindSetting;
import dev.crystalforge.config.ModeSetting;
import dev.crystalforge.config.NumberSetting;
import dev.crystalforge.config.Presets;
import dev.crystalforge.config.Setting;
import dev.crystalforge.config.Settings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Dunkles ClickGUI. Eingaben (Maus/Tasten) werden per GLFW gepollt, damit der Code unabhaengig von
 * den Input-Event-Signaturen der jeweiligen Minecraft-Version bleibt.
 */
public final class ClickGuiScreen extends Screen {
    private static final int C_DIM = 0xA0000000;
    private static final int C_WIN = 0xF2131419;
    private static final int C_SIDE = 0xFF0E0F13;
    private static final int C_HEAD = 0xFF181A21;
    private static final int C_HOVER = 0x18FFFFFF;
    private static final int C_ACCENT = 0xFF8B6CFF;
    private static final int C_TEXT = 0xFFE8E8EE;
    private static final int C_MUTED = 0xFF7E8192;
    private static final int C_OFF = 0xFF3A3D4A;
    private static final int C_ON = 0xFF45D483;
    private static final int C_BAD = 0xFFE5534B;
    private static final int C_TRACK = 0xFF272A35;
    private static final int C_BTN = 0xFF22242E;

    private static final int HEADER = 26;
    private static final int SIDE = 104;
    private static final int FOOTER = 16;
    private static final String[] TABS = {"Placement", "Breaking", "Settings"};

    private static int lastTab = 0;

    private int wx, wy, ww, wh;
    private int contentX, contentW, contentTop, contentBottom;

    private int tab = lastTab;
    private double scroll;
    private int contentHeight;
    private final List<Row> rows = new ArrayList<>();

    private boolean first = true;
    private boolean prevLeft, prevRight;
    private NumberSetting dragging;
    private int dragX, dragW;
    private KeybindSetting listening;
    private String hoverDesc = "";
    private String status = "";
    private long statusUntil;

    public ClickGuiScreen() {
        super(Component.literal("CrystalForge"));
        buildRows();
    }

    // ------------------------------------------------------------------ Screen-Hooks

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return listening == null;
    }

    @Override
    public void removed() {
        ConfigManager.save();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll -= scrollY * 18.0;
        return true;
    }

    // ------------------------------------------------------------------ Layout

    private void layout() {
        ww = Math.min(width - 16, 640);
        wh = Math.min(height - 16, 400);
        wx = (width - ww) / 2;
        wy = (height - wh) / 2;
        contentX = wx + SIDE + 12;
        contentW = ww - SIDE - 24 - 6;
        contentTop = wy + HEADER + 6;
        contentBottom = wy + wh - FOOTER - 4;
    }

    private void buildRows() {
        rows.clear();
        if (tab == 2) {
            rows.add(new HeaderRow("Presets"));
            rows.add(new PresetRow());
        }
        for (Settings.Section section : Settings.CATEGORIES.get(tab).sections()) {
            rows.add(new HeaderRow(section.name()));
            for (Setting s : section.settings()) {
                if (s instanceof BoolSetting b) {
                    rows.add(new BoolRow(b));
                } else if (s instanceof NumberSetting n) {
                    rows.add(new NumRow(n));
                } else if (s instanceof ModeSetting m) {
                    rows.add(new ModeRow(m));
                } else if (s instanceof KeybindSetting k) {
                    rows.add(new KeyRow(k));
                }
            }
        }
        contentHeight = 0;
        for (Row r : rows) {
            contentHeight += r.height();
        }
        scroll = 0;
    }

    private void selectTab(int i) {
        if (i != tab) {
            tab = i;
            lastTab = i;
            listening = null;
            dragging = null;
            buildRows();
        }
    }

    // ------------------------------------------------------------------ Render + Input

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        layout();
        if (!pollInput(mx, my)) {
            return;
        }
        draw(g, mx, my);
    }

    /** @return false, wenn der Screen waehrend der Verarbeitung geschlossen wurde. */
    private boolean pollInput(int mx, int my) {
        long win = GLFW.glfwGetCurrentContext();
        boolean left = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean right = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        if (first) {
            prevLeft = left;
            prevRight = right;
            first = false;
        }
        boolean clickL = left && !prevLeft;
        boolean clickR = right && !prevRight;
        prevLeft = left;
        prevRight = right;
        if (!left) {
            dragging = null;
        }

        if (listening != null) {
            pollListening(win);
        } else if (Settings.KEY_GUI.pressed(win)) {
            onClose();
            return false;
        }

        int viewH = contentBottom - contentTop;
        double maxScroll = Math.max(0, contentHeight - viewH);
        scroll = Math.max(0, Math.min(maxScroll, scroll));

        if (dragging != null) {
            double t = Math.max(0.0, Math.min(1.0, (mx - dragX) / (double) Math.max(1, dragW)));
            dragging.set(dragging.min + t * (dragging.max - dragging.min));
        }

        if (clickL || clickR) {
            int button = clickL ? 0 : 1;
            if (inside(mx, my, wx + ww - 22, wy + 4, 18, 18)) {
                onClose();
                return false;
            }
            for (int i = 0; i < TABS.length; i++) {
                if (inside(mx, my, wx + 6, tabY(i), SIDE - 12, 22)) {
                    selectTab(i);
                    return true;
                }
            }
            if (inside(mx, my, wx + 8, wy + wh - FOOTER - 30, SIDE - 16, 22) && button == 0) {
                Settings.MASTER.toggle();
                return true;
            }
            if (mx >= contentX - 4 && mx < contentX + contentW + 4 && my >= contentTop && my < contentBottom) {
                int y = contentTop - (int) scroll;
                for (Row r : rows) {
                    int h = r.height();
                    if (my >= y && my < y + h) {
                        r.click(contentX, y, contentW, mx, button);
                        break;
                    }
                    y += h;
                }
            }
        }
        return true;
    }

    private void pollListening(long win) {
        for (int k = GLFW.GLFW_KEY_SPACE; k <= GLFW.GLFW_KEY_LAST; k++) {
            if (GLFW.glfwGetKey(win, k) == GLFW.GLFW_PRESS) {
                if (k == GLFW.GLFW_KEY_ESCAPE) {
                    // abbrechen
                } else if (k == GLFW.GLFW_KEY_BACKSPACE || k == GLFW.GLFW_KEY_DELETE) {
                    listening.setKey(-1);
                } else {
                    listening.setKey(k);
                }
                listening = null;
                return;
            }
        }
    }

    private void draw(GuiGraphics g, int mx, int my) {
        g.fill(0, 0, width, height, C_DIM);
        g.fill(wx, wy, wx + ww, wy + wh, C_WIN);

        // Kopfzeile
        g.fill(wx, wy, wx + ww, wy + HEADER, C_HEAD);
        g.fill(wx, wy + HEADER - 1, wx + ww, wy + HEADER, C_ACCENT);
        text(g, "CrystalForge", wx + 10, wy + 9, C_ACCENT);
        text(g, "Crystal PvP Assistant", wx + 10 + font.width("CrystalForge") + 8, wy + 9, C_MUTED);
        boolean overClose = inside(mx, my, wx + ww - 22, wy + 4, 18, 18);
        text(g, "X", wx + ww - 16, wy + 9, overClose ? C_BAD : C_MUTED);

        // Sidebar
        g.fill(wx, wy + HEADER, wx + SIDE, wy + wh, C_SIDE);
        for (int i = 0; i < TABS.length; i++) {
            int ty = tabY(i);
            boolean sel = i == tab;
            boolean hov = inside(mx, my, wx + 6, ty, SIDE - 12, 22);
            if (sel || hov) {
                g.fill(wx + 6, ty, wx + SIDE - 6, ty + 22, sel ? 0x30FFFFFF : C_HOVER);
            }
            if (sel) {
                g.fill(wx + 6, ty, wx + 8, ty + 22, C_ACCENT);
            }
            text(g, TABS[i], wx + 16, ty + 7, sel ? C_TEXT : C_MUTED);
        }
        int my0 = wy + wh - FOOTER - 30;
        boolean on = Settings.MASTER.get();
        g.fill(wx + 8, my0, wx + SIDE - 8, my0 + 22, C_BTN);
        g.fill(wx + 8, my0, wx + 10, my0 + 22, on ? C_ON : C_BAD);
        text(g, "Master: " + (on ? "ON" : "OFF"), wx + 16, my0 + 7, on ? C_ON : C_BAD);

        // Inhalt (mit Scissor, scrollbar)
        hoverDesc = "";
        g.enableScissor(contentX - 4, contentTop, contentX + contentW + 4, contentBottom);
        int y = contentTop - (int) scroll;
        boolean mouseInContent = mx >= contentX - 4 && mx < contentX + contentW + 4
                && my >= contentTop && my < contentBottom;
        for (Row r : rows) {
            int h = r.height();
            if (y + h > contentTop && y < contentBottom) {
                boolean hovered = mouseInContent && my >= y && my < y + h;
                if (hovered && r.description() != null) {
                    hoverDesc = r.description();
                }
                r.draw(g, contentX, y, contentW, mx, hovered);
            }
            y += h;
        }
        g.disableScissor();

        int viewH = contentBottom - contentTop;
        if (contentHeight > viewH) {
            int barX = wx + ww - 6;
            int barH = Math.max(18, (int) ((double) viewH * viewH / contentHeight));
            double maxScroll = contentHeight - viewH;
            int barY = contentTop + (int) ((viewH - barH) * (scroll / maxScroll));
            g.fill(barX, contentTop, barX + 3, contentBottom, C_TRACK);
            g.fill(barX, barY, barX + 3, barY + barH, C_ACCENT);
        }

        // Fusszeile
        g.fill(wx, wy + wh - FOOTER, wx + ww, wy + wh, C_HEAD);
        String footer;
        int footerColor = C_MUTED;
        if (System.currentTimeMillis() < statusUntil) {
            footer = status;
            footerColor = C_ON;
        } else if (!hoverDesc.isEmpty()) {
            footer = hoverDesc;
        } else {
            footer = "Linksklick: aendern  |  Rechtsklick: Standardwert  |  Mausrad: scrollen  |  ESC: schliessen";
        }
        text(g, footer, wx + 8, wy + wh - FOOTER + 4, footerColor);
    }

    private int tabY(int i) {
        return wy + HEADER + 10 + i * 26;
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void text(GuiGraphics g, String s, int x, int y, int color) {
        g.drawString(font, s, x, y, color, false);
    }

    private static String format(NumberSetting s) {
        double v = s.get();
        String num;
        if (s.step >= 1.0) {
            num = Integer.toString((int) Math.round(v));
        } else if (s.step >= 0.1) {
            num = String.format(Locale.ROOT, "%.1f", v);
        } else {
            num = String.format(Locale.ROOT, "%.2f", v);
        }
        return num + s.suffix;
    }

    // ------------------------------------------------------------------ Zeilen

    private interface Row {
        int height();

        void draw(GuiGraphics g, int x, int y, int w, int mx, boolean hovered);

        void click(int x, int y, int w, int mx, int button);

        default String description() {
            return null;
        }
    }

    private final class HeaderRow implements Row {
        private final String title;

        HeaderRow(String title) {
            this.title = title;
        }

        @Override
        public int height() {
            return 24;
        }

        @Override
        public void draw(GuiGraphics g, int x, int y, int w, int mx, boolean hovered) {
            text(g, title.toUpperCase(Locale.ROOT), x, y + 10, C_ACCENT);
            g.fill(x, y + 21, x + w, y + 22, C_TRACK);
        }

        @Override
        public void click(int x, int y, int w, int mx, int button) {
        }
    }

    private final class BoolRow implements Row {
        private final BoolSetting s;

        BoolRow(BoolSetting s) {
            this.s = s;
        }

        @Override
        public int height() {
            return 22;
        }

        @Override
        public String description() {
            return s.description;
        }

        @Override
        public void draw(GuiGraphics g, int x, int y, int w, int mx, boolean hovered) {
            if (hovered) {
                g.fill(x - 4, y, x + w + 4, y + 22, C_HOVER);
            }
            text(g, s.name, x, y + 7, s.isActive() ? C_TEXT : C_MUTED);
            int sx = x + w - 26;
            boolean on = s.get();
            g.fill(sx, y + 6, sx + 24, y + 16, on ? C_ON : C_OFF);
            int kx = on ? sx + 14 : sx + 2;
            g.fill(kx, y + 8, kx + 8, y + 14, 0xFFFFFFFF);
        }

        @Override
        public void click(int x, int y, int w, int mx, int button) {
            if (button == 0) {
                s.toggle();
            } else {
                s.reset();
            }
        }
    }

    private final class NumRow implements Row {
        private final NumberSetting s;

        NumRow(NumberSetting s) {
            this.s = s;
        }

        @Override
        public int height() {
            return 28;
        }

        @Override
        public String description() {
            return s.description;
        }

        @Override
        public void draw(GuiGraphics g, int x, int y, int w, int mx, boolean hovered) {
            if (hovered) {
                g.fill(x - 4, y, x + w + 4, y + 28, C_HOVER);
            }
            int color = s.isActive() ? C_TEXT : C_MUTED;
            text(g, s.name, x, y + 4, color);
            String v = format(s);
            text(g, v, x + w - font.width(v), y + 4, C_ACCENT);
            g.fill(x, y + 17, x + w, y + 21, C_TRACK);
            double t = (s.get() - s.min) / (s.max - s.min);
            int fillW = (int) Math.round(t * w);
            g.fill(x, y + 17, x + fillW, y + 21, s.isActive() ? C_ACCENT : C_OFF);
            int kx = Math.max(x, Math.min(x + w - 4, x + fillW - 2));
            g.fill(kx, y + 15, kx + 4, y + 23, 0xFFFFFFFF);
        }

        @Override
        public void click(int x, int y, int w, int mx, int button) {
            if (button == 0) {
                dragging = s;
                dragX = x;
                dragW = w;
                double t = Math.max(0.0, Math.min(1.0, (mx - x) / (double) Math.max(1, w)));
                s.set(s.min + t * (s.max - s.min));
            } else {
                s.reset();
            }
        }
    }

    private final class ModeRow implements Row {
        private final ModeSetting s;

        ModeRow(ModeSetting s) {
            this.s = s;
        }

        @Override
        public int height() {
            return 22;
        }

        @Override
        public String description() {
            return s.description + "  (Links: weiter, Rechts: zurueck)";
        }

        @Override
        public void draw(GuiGraphics g, int x, int y, int w, int mx, boolean hovered) {
            if (hovered) {
                g.fill(x - 4, y, x + w + 4, y + 22, C_HOVER);
            }
            text(g, s.name, x, y + 7, C_TEXT);
            String v = "< " + s.get() + " >";
            int bw = font.width(v) + 12;
            g.fill(x + w - bw, y + 3, x + w, y + 19, C_BTN);
            text(g, v, x + w - bw + 6, y + 7, C_ACCENT);
        }

        @Override
        public void click(int x, int y, int w, int mx, int button) {
            s.cycle(button == 0 ? 1 : -1);
        }
    }

    private final class KeyRow implements Row {
        private final KeybindSetting s;

        KeyRow(KeybindSetting s) {
            this.s = s;
        }

        @Override
        public int height() {
            return 22;
        }

        @Override
        public String description() {
            return s.description + "  (Links: neu belegen, Rechts: entfernen, im Dialog: Backspace = loeschen)";
        }

        @Override
        public void draw(GuiGraphics g, int x, int y, int w, int mx, boolean hovered) {
            if (hovered) {
                g.fill(x - 4, y, x + w + 4, y + 22, C_HOVER);
            }
            text(g, s.name, x, y + 7, C_TEXT);
            boolean wait = listening == s;
            String v = wait ? "press a key..." : KeyNames.of(s.getKey());
            int bw = Math.max(60, font.width(v) + 12);
            g.fill(x + w - bw, y + 3, x + w, y + 19, wait ? 0xFF3B2F6B : C_BTN);
            text(g, v, x + w - bw + (bw - font.width(v)) / 2, y + 7, wait ? C_TEXT : C_ACCENT);
        }

        @Override
        public void click(int x, int y, int w, int mx, int button) {
            if (button == 0) {
                listening = s;
            } else {
                s.setKey(-1);
                listening = null;
            }
        }
    }

    private final class PresetRow implements Row {
        @Override
        public int height() {
            return 28;
        }

        @Override
        public String description() {
            return "Legit: langsam + Client-Rotation | Balanced: Standard | Rage: maximal schnell | Defensive: wenig Selbstschaden";
        }

        private int buttonWidth(int w) {
            int n = Presets.NAMES.size();
            return (w - 4 * (n - 1)) / n;
        }

        @Override
        public void draw(GuiGraphics g, int x, int y, int w, int mx, boolean hovered) {
            int bw = buttonWidth(w);
            for (int i = 0; i < Presets.NAMES.size(); i++) {
                int bx = x + i * (bw + 4);
                g.fill(bx, y + 3, bx + bw, y + 23, C_BTN);
                g.fill(bx, y + 22, bx + bw, y + 23, C_ACCENT);
                String n = Presets.NAMES.get(i);
                text(g, n, bx + (bw - font.width(n)) / 2, y + 9, C_TEXT);
            }
        }

        @Override
        public void click(int x, int y, int w, int mx, int button) {
            if (button != 0) {
                return;
            }
            int bw = buttonWidth(w);
            for (int i = 0; i < Presets.NAMES.size(); i++) {
                int bx = x + i * (bw + 4);
                if (mx >= bx && mx < bx + bw) {
                    String name = Presets.NAMES.get(i);
                    Presets.apply(name);
                    status = "Preset angewendet: " + name;
                    statusUntil = System.currentTimeMillis() + 2500L;
                    return;
                }
            }
        }
    }
}
