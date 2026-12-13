package dev.jeasync.mixin.compat;

import dev.jeasync.MixinApplied;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Keeps Iron's Spellbooks tooltips from reaching the live client player on a worker thread.
 * <p>
 * JEI asks for every ingredient's tooltip while building the tooltip search prefix, and JEAsync
 * does that on workers. Iron's Spellbooks 3.16.4 looks the client player up from this helper while
 * formatting scroll, spellbook and Infernal armor tooltips. Those paths read curios, post
 * {@code ModifySpellLevelEvent} on the game bus, and read Iron's cooldown and cast-time attributes.
 * The attribute reads lazily create entries in {@code AttributeMap}'s plain fastutil map, and the
 * client thread is touching the same player map at the same time. Additional Attributes'
 * spell-level handler is the frame in the reported crash, but the event post and the attribute
 * reads are all unsafe here; guarding only that handler would leave the rest.
 * <p>
 * Returning {@code null} is the same as "no current player", which every one of those tooltip
 * methods already handles. Player-specific values do not belong in an index that outlives them.
 * Normal tooltips on the client thread are unchanged. Some paths read the {@code instance} field
 * directly instead of calling this method; those are covered by
 * {@link IronSpellbooksClientPlayerImplMixin}.
 * <p>
 * Optional: only applied when Iron's Spellbooks is installed. See
 * {@link IronSpellbooksCompatMixinPlugin}.
 */
@Mixin(targets = "io.redspace.ironsspellbooks.util.MinecraftInstanceHelper", remap = false)
public abstract class IronSpellbooksClientPlayerMixin {
	@Inject(method = "getPlayer", at = @At("HEAD"), cancellable = true, remap = false)
	private static void jeasync$hideClientPlayerOffThread(CallbackInfoReturnable<Player> cir) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft == null || !minecraft.isSameThread()) {
			MixinApplied.mark("compat.IronSpellbooksClientPlayerMixin");
			cir.setReturnValue(null);
		}
	}
}
