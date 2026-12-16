package icon;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.util.*;

final class Hud {
    static int GLASS = 0xC0140E22;
    static final int WHITE = 0xFFFFFFFF;
    private static final List<Long> clicks = new ArrayList<>();
    private static boolean wasDown;

    static final String[] NAMES = {"Lila-Pink", "Eisblau", "Grün", "Rot", "Gold", "Weiß"};
    private static final int[][] COLORS = {{0x8B5CF6, 0xEC4899}, {0x38BDF8, 0x6366F1}, {0x22C55E, 0x14B8A6},
            {0xEF4444, 0xF97316}, {0xF59E0B, 0xEAB308}, {0x9CA3AF, 0x6B7280}};

    static int accent(float t) {
        int a = COLORS[Icon.theme[0]][0], b = COLORS[Icon.theme[0]][1], out = 0xFF000000;
        for (int s = 0; s < 24; s += 8) out |= (int) (((a >> s) & 255) * (1 - t) + ((b >> s) & 255) * t) << s;
        return out;
    }

    static void round(GuiGraphics g, int x, int y, int w, int h, int color) {
        int r = Math.min(new int[]{0, 2, 5, 8}[Icon.theme[3]], Math.min(w, h) / 2);
        for (int i = 0; i < r; i++) {
            int in = r - (int) Math.round(Math.sqrt(r * r - (r - i - 0.5) * (r - i - 0.5)));
            g.fill(x + in, y + i, x + w - in, y + i + 1, color);
            g.fill(x + in, y + h - i - 1, x + w - in, y + h - i, color);
        }
        g.fill(x, y + r, x + w, y + h - r, color);
    }

    static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        GLASS = new int[]{0x66, 0x99, 0xC0, 0xE6}[Icon.theme[1]] << 24 | 0x140E22;
        if (mc.player == null || mc.options.hideGui) return;

        boolean down = mc.options.keyAttack.isDown();
        long now = System.currentTimeMillis();
        if (down && !wasDown) clicks.add(now);
        wasDown = down;
        clicks.removeIf(t -> now - t > 1000);

        for (Icon.Module m : Icon.MODULES) {
            if (!m.hud || !m.on) continue;
            if (m.name.equals("Keystrokes")) { keys(g, mc, m); continue; }
            if (m.name.equals("Armor")) { armor(g, mc, m); continue; }
            List<String> lines = new ArrayList<>();
            switch (m.name) {
                case "FPS" -> lines.add(mc.getFps() + " FPS");
                case "Ping" -> {
                    var info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(mc.player.getUUID());
                    lines.add((info == null ? 0 : info.getLatency()) + " ms");
                }
                case "CPS" -> lines.add(clicks.size() + " CPS");
                case "Koordinaten" -> lines.add((int) Math.floor(mc.player.getX()) + " / "
                        + (int) Math.floor(mc.player.getY()) + " / " + (int) Math.floor(mc.player.getZ()));
                case "Totems" -> lines.add("Totems: " + count(mc, Items.TOTEM_OF_UNDYING));
                case "Wind Charges" -> lines.add("Wind: " + count(mc, Items.WIND_CHARGE));
                case "Cooldown" -> lines.add("Cooldown " + (int) (mc.player.getAttackStrengthScale(0) * 100) + "%");
                case "Potions" -> {
                    for (var e : mc.player.getActiveEffects())
                        lines.add(e.getEffect().value().getDisplayName().getString() + " "
                                + (e.getAmplifier() + 1) + "  " + e.getDuration() / 20 + "s");
                    if (lines.isEmpty()) lines.add("Keine Effekte");
                }
                default -> { }
            }
            m.w = 10 + lines.stream().mapToInt(mc.font::width).max().orElse(20);
            m.h = 4 + lines.size() * 11;
            round(g, m.x, m.y, m.w, m.h, GLASS);
            g.fill(m.x, m.y + 3, m.x + 2, m.y + m.h - 3, accent(0.5f));
            for (int i = 0; i < lines.size(); i++) g.drawString(mc.font, lines.get(i), m.x + 6, m.y + 4 + i * 11, WHITE, true);
        }

        if (Icon.on("ArrayList")) {
            int y = 6, i = 0;
            for (Icon.Module m : Icon.MODULES) {
                if (!m.on || m.hud || m.name.equals("ArrayList")) continue;
                int w = mc.font.width(m.name), x = g.guiWidth() - w - 8;
                round(g, x - 3, y - 2, w + 8, 12, GLASS);
                g.drawString(mc.font, m.name, x + 1, y, accent((i++ % 4) / 3f), true);
                y += 13;
            }
        }
    }

    private static int count(Minecraft mc, Item item) {
        var inv = mc.player.getInventory();
        int n = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).is(item)) n += inv.getItem(i).getCount();
        return n;
    }

    private static void armor(GuiGraphics g, Minecraft mc, Icon.Module m) {
        m.w = 80; m.h = 30;
        round(g, m.x, m.y, m.w, m.h, GLASS);
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        for (int i = 0; i < 4; i++) {
            ItemStack s = mc.player.getItemBySlot(slots[i]);
            if (s.isEmpty()) continue;
            g.renderItem(s, m.x + 2 + i * 20, m.y + 2);
            if (s.isDamageableItem()) {
                String p = String.valueOf(100 * (s.getMaxDamage() - s.getDamageValue()) / s.getMaxDamage());
                g.drawString(mc.font, p, m.x + 10 + i * 20 - mc.font.width(p) / 2, m.y + 20, WHITE, true);
            }
        }
    }

    private static void key(GuiGraphics g, Minecraft mc, String label, boolean down, int x, int y, int w) {
        round(g, x, y, w, 18, down ? accent(0.5f) : GLASS);
        g.drawCenteredString(mc.font, label, x + w / 2, y + 5, WHITE);
    }

    private static void keys(GuiGraphics g, Minecraft mc, Icon.Module m) {
        var o = mc.options;
        m.w = 58; m.h = 58;
        key(g, mc, "W", o.keyUp.isDown(), m.x + 20, m.y, 18);
        key(g, mc, "A", o.keyLeft.isDown(), m.x, m.y + 20, 18);
        key(g, mc, "S", o.keyDown.isDown(), m.x + 20, m.y + 20, 18);
        key(g, mc, "D", o.keyRight.isDown(), m.x + 40, m.y + 20, 18);
        key(g, mc, "LMB", o.keyAttack.isDown(), m.x, m.y + 40, 28);
        key(g, mc, "RMB", o.keyUse.isDown(), m.x + 30, m.y + 40, 28);
    }
}
