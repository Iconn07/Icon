package dev.icon.core;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;

/** Merkt sich das zuletzt geschlagene Lebewesen (fuer die Ziel-Anzeige). Nur lesend, aendert keinen Angriff. */
public final class Target {
	private static final long SHOW_MS = 6000;
	private static final double MAX_DIST = 24;
	private static LivingEntity last;
	private static long lastHit;

	private Target() {}

	static void register() {
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (level.isClientSide() && entity instanceof LivingEntity living) {
				last = living;
				lastHit = System.currentTimeMillis();
			}
			return InteractionResult.PASS;
		});
	}

	/** Aktuelles Ziel oder null (zu lange her, tot, zu weit weg oder andere Welt). */
	public static LivingEntity current() {
		Minecraft mc = Minecraft.getInstance();
		if (last == null || mc.player == null) return null;
		if (System.currentTimeMillis() - lastHit > SHOW_MS || last.isRemoved() || last.level() != mc.player.level()
				|| last.distanceTo(mc.player) > MAX_DIST) {
			last = null;
			return null;
		}
		return last;
	}
}
