package dev.jeasync.mixin.compat;

import dev.jeasync.MixinApplied;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Covers the direct {@code MinecraftInstanceHelper.instance.player()} reads that bypass the static
 * helper method.
 * <p>
 * Iron's Spellbooks 3.16.4 installs this anonymous implementation from {@code ClientSetup}. Several
 * tooltip and display-name paths reach the player through the {@code instance} field directly, so
 * guarding only {@link IronSpellbooksClientPlayerMixin} would leave them able to touch the live
 * client player on a search worker. The class is client-only and the mixin config only applies on
 * a client, matching where this implementation exists.
 */
@Mixin(targets = "io.redspace.ironsspellbooks.setup.ClientSetup$1", remap = false)
public abstract class IronSpellbooksClientPlayerImplMixin {
	@Inject(method = "player", at = @At("HEAD"), cancellable = true, remap = false)
	private void jeasync$hideClientPlayerOffThread(CallbackInfoReturnable<Player> cir) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft == null || !minecraft.isSameThread()) {
			MixinApplied.mark("compat.IronSpellbooksClientPlayerImplMixin");
			cir.setReturnValue(null);
		}
	}
}
