package icon;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.Supplier;

final class Gui extends Screen {
    private record Row(String title, String info, Supplier<Boolean> state, Runnable left, Runnable right,
                       Float frac, Consumer<Float> slider) {
        Row(String title, String info, Supplier<Boolean> state, Runnable left, Runnable right) {
            this(title, info, state, left, right, null, null);
        }
    }
    private interface Action { void run() throws Exception; }

    private static final int W = 360, H = 230, SIDE = 84, ROW = 24;
    private static final String[] TABS = {"Module", "Meteor", "Mods", "Design"};
    private static final String METEOR = "meteordevelopment.meteorclient.";
    private static int tab;
    private final Map<String, float[]> anim = new HashMap<>();
    private final Map<String, Object> factories = new HashMap<>();
    private final List<Row> meteor = new ArrayList<>();
    private String search = "", status = "", input = "", selectedTitle = "";
    private Object selected, editing;
    private Class<?> editingType;
    private Row sliding;
    private Icon.Module binding, drag;
    private int dx, dy;
    private float open, slide, indicator = tab, scroll, target, step;
    private long last = System.nanoTime();

    Gui() { super(Component.literal("Icon")); loadMenus(); loadMeteor(); }

    private static Object call(Object on, String type, String method) throws Exception {
        return Class.forName(type).getMethod(method).invoke(on);
    }

    private void fail(Throwable t) { status = "Ging nicht, siehe Log"; System.err.println("Icon: " + t); }

    private void loadMenus() {
        try {
            Class<?> api = Class.forName("com.terraformersmc.modmenu.api.ModMenuApi");
            for (var c : FabricLoader.getInstance().getEntrypointContainers("modmenu", Object.class)) {
                try {
                    Object entry = c.getEntrypoint();
                    ((Map<?, ?>) api.getMethod("getProvidedConfigScreenFactories").invoke(entry))
                            .forEach((k, v) -> factories.putIfAbsent((String) k, v));
                    factories.put(c.getProvider().getMetadata().getId(), api.getMethod("getModConfigScreenFactory").invoke(entry));
                } catch (Throwable t) { System.err.println("Icon: " + t); }
            }
        } catch (Throwable t) { System.err.println("Icon: Mod Menu fehlt " + t); }
    }

    /** Alle Meteor-Module (inklusive Addons) per Reflection */
    private void loadMeteor() {
        if (!FabricLoader.getInstance().isModLoaded("meteor-client")) return;
        try {
            Class<?> module = Class.forName(METEOR + "systems.modules.Module");
            Object theme = call(null, METEOR + "gui.GuiThemes", "get");
            for (Object t : (List<?>) call(null, METEOR + "gui.tabs.Tabs", "get")) {
                String name = (String) t.getClass().getField("name").get(t);
                meteor.add(new Row("Meteor: " + name, "öffnen >", null, () -> {
                    try {
                        Class.forName(METEOR + "gui.tabs.Tab")
                                .getMethod("openScreen", Class.forName(METEOR + "gui.GuiTheme")).invoke(t, theme);
                    } catch (Throwable e) { fail(e); }
                }, null));
            }
            Object modules = call(null, METEOR + "systems.modules.Modules", "get");
            List<Row> list = new ArrayList<>();
            for (Object m : (Collection<?>) call(modules, METEOR + "systems.modules.Modules", "getAll")) {
                String title = (String) module.getField("title").get(m);
                Object cat = module.getField("category").get(m);
                String group = String.valueOf(cat.getClass().getField("name").get(cat));
                list.add(new Row(title, group, () -> {
                    try { return (Boolean) module.getMethod("isActive").invoke(m); } catch (Exception e) { return false; }
                }, () -> {
                    try { module.getMethod("toggle").invoke(m); } catch (Throwable e) { fail(e); }
                }, () -> show(m, title)));
            }
            list.sort(Comparator.comparing(Row::info).thenComparing(Row::title));
            meteor.addAll(list);
        } catch (Throwable t) { fail(t); }
    }

    private void show(Object m, String title) {
        selected = m; selectedTitle = title; editing = null; search = ""; status = ""; slide = 0; scroll = target = 0;
    }

    private Runnable safe(Action a) {
        return () -> { try { a.run(); } catch (Throwable t) { fail(t); } };
    }

    private void set(Class<?> type, Object setting, Object value) {
        safe(() -> type.getMethod("set", Object.class).invoke(setting, value)).run();
    }

    private void openNative() {
        safe(() -> {
            Object theme = call(null, METEOR + "gui.GuiThemes", "get");
            minecraft.setScreen((Screen) Class.forName(METEOR + "gui.GuiTheme")
                    .getMethod("moduleScreen", Class.forName(METEOR + "systems.modules.Module")).invoke(theme, selected));
        }).run();
    }

    private List<Row> settingRows() {
        List<Row> r = new ArrayList<>();
        r.add(new Row("< Zurück", selectedTitle, null, () -> show(null, ""), null));
        r.add(new Row("In Meteor öffnen", "alles >", null, this::openNative, null));
        try {
            Class<?> type = Class.forName(METEOR + "settings.Setting");
            Object settings = Class.forName(METEOR + "systems.modules.Module").getField("settings").get(selected);
            for (Object group : (Iterable<?>) settings)
                for (Object o : (Iterable<?>) group)
                    if ((Boolean) type.getMethod("isVisible").invoke(o)) r.add(settingRow(type, o));
        } catch (Throwable t) { fail(t); }
        return r;
    }

    private Row settingRow(Class<?> type, Object o) throws Exception {
        String title = (String) type.getField("title").get(o);
        Object value = type.getMethod("get").invoke(o);
        Runnable reset = safe(() -> type.getMethod("reset").invoke(o));
        String kind = o.getClass().getSimpleName();
        if (value instanceof Boolean b)
            return new Row(title, "", () -> b, () -> set(type, o, !b), reset);
        if (kind.equals("IntSetting") || kind.equals("DoubleSetting")) {
            double min = ((Number) o.getClass().getField("sliderMin").get(o)).doubleValue();
            double max = ((Number) o.getClass().getField("sliderMax").get(o)).doubleValue();
            float frac = (float) Math.max(0, Math.min(1, (((Number) value).doubleValue() - min) / Math.max(1e-9, max - min)));
            return new Row(title, String.valueOf(value), null, null, reset, frac, f -> {
                double v = min + f * (max - min);
                set(type, o, value instanceof Integer ? (Object) (int) Math.round(v) : (Object) (Math.round(v * 100) / 100.0));
            });
        }
        if (value instanceof Enum<?> e) {
            Object[] all = e.getDeclaringClass().getEnumConstants();
            return new Row(title, value.toString(), null,
                    () -> set(type, o, all[(e.ordinal() + 1) % all.length]),
                    () -> set(type, o, all[(e.ordinal() + all.length - 1) % all.length]));
        }
        if (value instanceof String text)
            return new Row(title, editing == o ? input + "_" : text, null,
                    () -> { editing = o; editingType = type; input = text; }, reset);
        return new Row(title, "öffnen >", null, this::openNative, reset);
    }

    private void slideTo(double mouseX) {
        sliding.slider().accept((float) Math.max(0, Math.min(1, (mouseX - left() - SIDE - 8) / (W - SIDE - 28))));
    }

    private void openMod(String id) {
        try {
            Object f = factories.get(id);
            if (f != null) {
                Screen s = (Screen) Class.forName("com.terraformersmc.modmenu.api.ConfigScreenFactory")
                        .getMethod("create", Screen.class).invoke(f, this);
                if (s != null) { minecraft.setScreen(s); return; }
            }
            if (id.startsWith("sodium")) { minecraft.setScreen(new VideoSettingsScreen(this, minecraft, minecraft.options)); return; }
            status = "Diese Mod hat kein Menü";
        } catch (Throwable t) { fail(t); }
    }

    private List<Row> rows() {
        List<Row> r = new ArrayList<>();
        if (tab == 0) for (Icon.Module m : Icon.MODULES) {
            String key = binding == m ? "Taste drücken..." : m.key > 0 ? "Taste " + keyName(m.key) : "";
            r.add(new Row(m.name, key, () -> m.on, () -> { m.on = !m.on; Icon.save(); }, () -> binding = m));
        }
        if (tab == 1) r.addAll(selected == null ? meteor : settingRows());
        if (tab == 2) FabricLoader.getInstance().getAllMods().stream()
                .filter(c -> c.getContainingMod().isEmpty())
                .filter(c -> !c.getMetadata().getId().matches("java|minecraft|fabricloader|mixinextras|icon"))
                .sorted(Comparator.comparing(c -> c.getMetadata().getName().toLowerCase()))
                .forEach(c -> {
                    String id = c.getMetadata().getId();
                    r.add(new Row(c.getMetadata().getName(), factories.containsKey(id) || id.startsWith("sodium") ? "öffnen >" : "kein Menü",
                            null, () -> openMod(id), null));
                });
        if (tab == 3) {
            String[][] values = {Hud.NAMES, {"40%", "60%", "75%", "90%"}, {"Langsam", "Normal", "Schnell", "Aus"},
                    {"Eckig", "Leicht", "Rund", "Sehr rund"}, {"Aus", "An"}};
            String[] names = {"Akzentfarbe", "Deckkraft", "Animationen", "Ecken", "Hintergrund abdunkeln"};
            for (int i = 0; i < names.length; i++) {
                int n = i, len = values[i].length;
                r.add(new Row(names[i], values[i][Icon.theme[i]], null,
                        () -> { Icon.theme[n] = (Icon.theme[n] + 1) % len; Icon.save(); },
                        () -> { Icon.theme[n] = (Icon.theme[n] + len - 1) % len; Icon.save(); }));
            }
        }
        String q = search.toLowerCase();
        r.removeIf(x -> !(x.title() + " " + x.info()).toLowerCase().contains(q));
        return r;
    }

    private int left() { return (width - W) / 2; }
    private int top() { return (height - H) / 2; }
    private float ease(float from, float to) { return from + (to - from) * step; }

    private static int mix(int a, int b, float t) {
        int out = 0;
        for (int s = 0; s < 32; s += 8) out |= (int) (((a >>> s) & 255) * (1 - t) + ((b >>> s) & 255) * t) << s;
        return out;
    }

    @Override public void renderBackground(GuiGraphics g, int mx, int my, float delta) {}

    @Override public void render(GuiGraphics g, int mx, int my, float delta) {
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - last) / 1e9f);
        last = now;
        int speed = Icon.theme[2];
        step = speed == 3 ? 1 : (float) (1 - Math.exp(-dt * new int[]{6, 12, 22}[speed]));
        open = ease(open, 1); slide = ease(slide, 1); indicator = ease(indicator, tab); scroll = ease(scroll, target);
        if (Icon.theme[4] == 1) g.fill(0, 0, width, height, (int) (open * 120) << 24);

        int x = left(), y = top() + Math.round((1 - open) * 24);
        Hud.round(g, x, y, W, H, Hud.GLASS);
        Hud.round(g, x + 4, y + 4, SIDE - 8, H - 8, 0x30000000);
        g.drawString(font, "ICON", x + 14, y + 14, Hud.accent(0.5f), true);
        Hud.round(g, x + 8, y + 34 + Math.round(indicator * 22), SIDE - 16, 18, Hud.accent(0.3f));
        for (int i = 0; i < TABS.length; i++) g.drawString(font, TABS[i], x + 16, y + 39 + i * 22, Hud.WHITE, false);
        Hud.round(g, x + SIDE, y + 6, W - SIDE - 8, 18, 0x30FFFFFF);
        g.drawString(font, search.isEmpty() ? "Suchen..." : search + "_", x + SIDE + 8, y + 11, Hud.WHITE, false);

        List<Row> list = rows();
        target = Math.max(0, Math.min(target, list.size() * ROW - (H - 46)));
        g.enableScissor(x + SIDE, y + 30, x + W - 4, y + H - 16);
        for (int i = 0; i < list.size(); i++) {
            int ry = y + 30 + i * ROW - Math.round(scroll);
            if (ry < y + 6 || ry > y + H) continue;
            Row row = list.get(i);
            float[] a = anim.computeIfAbsent(tab + row.title(), k -> new float[2]);
            boolean hover = mx >= x + SIDE && mx < x + W - 8 && my >= ry && my < ry + ROW - 3 && my >= y + 30 && my < y + H - 16;
            boolean on = row.state() != null && row.state().get();
            a[0] = ease(a[0], hover ? 1 : 0); a[1] = ease(a[1], on ? 1 : 0);
            float in = Math.max(0, Math.min(1, slide * 1.8f - (i % 9) * 0.08f));
            int rx = x + SIDE + Math.round((1 - in) * 40 + a[0] * 3);
            Hud.round(g, rx, ry, W - SIDE - 12, ROW - 3, mix(0x18FFFFFF, 0x40FFFFFF, a[0]));
            g.drawString(font, font.plainSubstrByWidth(row.title(), 140), rx + 8, ry + 7, Hud.WHITE, false);
            int end = rx + W - SIDE - 20;
            if (row.state() != null) {
                Hud.round(g, end - 22, ry + 5, 22, 11, mix(0xFF4A4458, Hud.accent(0.5f), a[1]));
                Hud.round(g, end - 20 + Math.round(a[1] * 11), ry + 6, 9, 9, Hud.WHITE);
                end -= 30;
            }
            if (row.frac() != null) {
                int wide = W - SIDE - 28;
                g.fill(rx + 8, ry + ROW - 6, rx + 8 + wide, ry + ROW - 4, 0xFF4A4458);
                g.fill(rx + 8, ry + ROW - 6, rx + 8 + Math.round(wide * row.frac()), ry + ROW - 4, Hud.accent(0.5f));
            }
            String info = font.plainSubstrByWidth(row.info(), 90);
            g.drawString(font, info, end - font.width(info), ry + 7, 0xFFB8B0C8, false);
        }
        g.disableScissor();
        String hint = !status.isEmpty() ? status : tab == 0 ? "Rechtsklick: Taste belegen" : tab == 1 ? (selected == null ? "Rechtsklick: Einstellungen" : "Rechtsklick: zurücksetzen") : "";
        g.drawString(font, hint, x + SIDE, y + H - 12, 0xFF9890A8, false);
    }

    private static String keyName(int key) {
        String n = GLFW.glfwGetKeyName(key, 0);
        return n == null ? "#" + key : n.toUpperCase();
    }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        int x = left(), y = top();
        for (int i = 0; i < TABS.length; i++) {
            if (e.x() >= x + 8 && e.x() < x + SIDE - 8 && e.y() >= y + 34 + i * 22 && e.y() < y + 52 + i * 22) {
                tab = i; slide = 0; scroll = target = 0; search = ""; status = ""; binding = null; selected = editing = null;
                return true;
            }
        }
        if (e.x() >= x + SIDE && e.x() < x + W - 8 && e.y() >= y + 30 && e.y() < y + H - 16) {
            int i = (int) ((e.y() - y - 30 + scroll) / ROW);
            List<Row> list = rows();
            if (i < list.size()) {
                if (e.button() == 0 && list.get(i).slider() != null) { sliding = list.get(i); slideTo(e.x()); return true; }
                Runnable action = e.button() == 1 ? list.get(i).right() : list.get(i).left();
                if (action != null) action.run();
            }
            return true;
        }
        for (Icon.Module m : Icon.MODULES) {
            if (m.hud && m.on && e.x() >= m.x && e.x() < m.x + m.w && e.y() >= m.y && e.y() < m.y + m.h) {
                drag = m; dx = (int) e.x() - m.x; dy = (int) e.y() - m.y;
                return true;
            }
        }
        return false;
    }

    @Override public boolean mouseDragged(MouseButtonEvent e, double ox, double oy) {
        if (sliding != null) { slideTo(e.x()); return true; }
        if (drag == null) return false;
        drag.x = Math.max(0, Math.min(width - drag.w, (int) e.x() - dx));
        drag.y = Math.max(0, Math.min(height - drag.h, (int) e.y() - dy));
        return true;
    }

    @Override public boolean mouseReleased(MouseButtonEvent e) {
        if (drag != null) Icon.save();
        drag = null;
        sliding = null;
        return true;
    }

    @Override public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        target -= (float) sy * ROW;
        return true;
    }

    @Override public boolean keyPressed(KeyEvent e) {
        if (editing != null) {
            if (e.key() == GLFW.GLFW_KEY_ENTER) { set(editingType, editing, input); editing = null; }
            else if (e.key() == GLFW.GLFW_KEY_ESCAPE) editing = null;
            else if (e.key() == GLFW.GLFW_KEY_BACKSPACE && !input.isEmpty()) input = input.substring(0, input.length() - 1);
            return true;
        }
        if (selected != null && e.key() == GLFW.GLFW_KEY_ESCAPE) { show(null, ""); return true; }
        if (binding != null) {
            binding.key = e.key() == GLFW.GLFW_KEY_ESCAPE || e.key() == GLFW.GLFW_KEY_DELETE ? -1 : e.key();
            binding.held = true;
            binding = null;
            Icon.save();
            return true;
        }
        if (e.key() == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) { search = search.substring(0, search.length() - 1); return true; }
        if (Icon.open.matches(e)) { onClose(); return true; }
        return super.keyPressed(e);
    }

    @Override public boolean charTyped(CharacterEvent e) {
        if (editing != null) { input += e.codepointAsString(); return true; }
        if (search.length() < 20) { search += e.codepointAsString(); target = scroll = 0; }
        return true;
    }

    @Override public boolean isPauseScreen() { return false; }
}
