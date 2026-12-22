package dev.icon.module.movement;

import com.mojang.blaze3d.platform.InputConstants;
import dev.icon.core.Input;
import dev.icon.module.Category;
import dev.icon.module.Module;
import dev.icon.setting.Bind;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/**
 * Haelt die Sprinttaste gedrueckt. Ob wirklich gesprintet wird (Hunger, Richtung, Item benutzen),
 * entscheidet weiterhin Minecraft selbst.
 */
public final class Sprint extends Module {
	public Sprint() {
		super("sprint", "Sprint", "Sprintet automatisch, wenn Minecraft es erlaubt.", Category.MOVEMENT, false);
	}

	@Override protected void onTick() {
		KeyMapping key = Minecraft.getInstance().options.keySprint;
		if (!key.isDown()) key.setDown(true);
	}

	@Override protected void onDeactivate() {
		Minecraft mc = Minecraft.getInstance();
		KeyMapping key = mc.options.keySprint;
		if (mc.options.toggleSprint().get()) {
			// Im Umschalt-Modus kippt setDown(true) den Zustand: nur ausschalten, wenn an.
			if (key.isDown()) key.setDown(true);
		} else {
			InputConstants.Key bound = KeyBindingHelper.getBoundKeyOf(key);
			Bind physical = bound.getType() == InputConstants.Type.MOUSE ? Bind.mouse(bound.getValue()) : Bind.key(bound.getValue());
			key.setDown(Input.isDown(physical));
		}
	}
}
