package icon;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import org.lwjgl.glfw.GLFW;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public class Icon implements ClientModInitializer {
    static final class Module {
        final String name; final boolean hud;
        boolean on, held; int key = -1, x, y, w, h;
        Module(String name, boolean hud, int x, int y) { this.name = name; this.hud = hud; this.x = x; this.y = y; }
    }
    static final List<Module> MODULES = new ArrayList<>();
    static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("icon.properties");
    static final int[] theme = {0, 2, 1, 2, 1};
    static KeyMapping open;
    static Integer oldFov;
    static boolean gaveVision;

    static void add(String n, boolean hud, int x, int y) { MODULES.add(new Module(n, hud, x, y)); }
    static boolean on(String n) { return MODULES.stream().anyMatch(m -> m.name.equals(n) && m.on); }

    @Override public void onInitializeClient() {
        String[] hud = {"FPS", "Ping", "CPS", "Koordinaten", "Totems", "Wind Charges", "Cooldown", "Potions", "Armor", "Keystrokes"};
        for (int i = 0; i < hud.length; i++) add(hud[i], true, 6, 6 + i * 18);
        add("ArrayList", false, 0, 0);
        add("Toggle Sprint", false, 0, 0);
        add("Fullbright", false, 0, 0);
        add("Zoom (C halten)", false, 0, 0);
        load();

        open = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.icon.gui",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, KeyMapping.Category.MISC));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("icon", "hud"), (g, delta) -> Hud.render(g));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (open.consumeClick()) if (mc.screen == null) mc.setScreen(new Gui());
            if (mc.player != null) tick(mc);
        });
    }

    static void tick(Minecraft mc) {
        for (Module m : MODULES) {
            boolean down = m.key > 0 && InputConstants.isKeyDown(mc.getWindow(), m.key);
            if (down && !m.held && mc.screen == null) { m.on = !m.on; save(); }
            m.held = down;
        }
        if (on("Toggle Sprint") && mc.screen == null) mc.options.keySprint.setDown(true);

        if (on("Fullbright")) {
            if (!mc.player.hasEffect(MobEffects.NIGHT_VISION) || gaveVision) {
                mc.player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, false, false, false));
                gaveVision = true;
            }
        } else if (gaveVision) {
            mc.player.removeEffect(MobEffects.NIGHT_VISION);
            gaveVision = false;
        }

        boolean zoom = on("Zoom (C halten)") && mc.screen == null
                && InputConstants.isKeyDown(mc.getWindow(), GLFW.GLFW_KEY_C);
        if (zoom && oldFov == null) { oldFov = mc.options.fov().get(); mc.options.fov().set(30); }
        else if (!zoom && oldFov != null) { mc.options.fov().set(oldFov); oldFov = null; }
    }

    static void save() {
        Properties p = new Properties();
        for (Module m : MODULES) p.setProperty(m.name, m.on + "," + m.key + "," + m.x + "," + m.y);
        p.setProperty("theme", theme[0] + "," + theme[1] + "," + theme[2] + "," + theme[3] + "," + theme[4]);
        try (Writer out = Files.newBufferedWriter(FILE)) { p.store(out, "Icon"); }
        catch (IOException e) { System.err.println("Icon: Speichern fehlgeschlagen " + e); }
    }

    static void load() {
        if (!Files.exists(FILE)) return;
        Properties p = new Properties();
        try (Reader in = Files.newBufferedReader(FILE)) {
            p.load(in);
            String[] t = p.getProperty("theme", "").split(",");
            if (t.length == 5) for (int i = 0; i < 5; i++) theme[i] = Integer.parseInt(t[i]);
            for (Module m : MODULES) {
                String[] v = p.getProperty(m.name, "").split(",");
                if (v.length != 4) continue;
                m.on = Boolean.parseBoolean(v[0]); m.key = Integer.parseInt(v[1]);
                m.x = Integer.parseInt(v[2]); m.y = Integer.parseInt(v[3]);
            }
        } catch (IOException | NumberFormatException e) { System.err.println("Icon: Laden fehlgeschlagen " + e); }
    }
}
