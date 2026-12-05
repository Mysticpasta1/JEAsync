package dev.jeasync.mixin.compat;

import dev.jeasync.MixinApplied;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.TooltipFlag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * Keeps JEED's effect tooltip out of the client level while there is no level.
 * <p>
 * JEED 1.21-2.3.6 reads {@code Minecraft.level.tickRateManager()} unconditionally. JEI asks for
 * every ingredient's tooltip while building a search index, and that build can still be running
 * when the player disconnects. The level is null then, so JEED throws once per effect ingredient
 * and JEI logs a full ingredient report for each one.
 * <p>
 * There is no duration to format without a level, so an empty tooltip is the correct answer there.
 * The guard only applies when JEED is installed. See {@link TooltipGuardMixinPlugin}.
 */
@Mixin(targets = "net.mehvahdjukaar.jeed.common.EffectRenderer", remap = false)
public abstract class JeedEffectRendererMixin {
	@Inject(method = "getTooltipsWithDescription", at = @At("HEAD"), cancellable = true, remap = false)
	private static void jeasync$skipEffectTooltipWithoutLevel(
		MobEffectInstance effect,
		TooltipFlag tooltipFlag,
		boolean showDuration,
		boolean hidden,
		CallbackInfoReturnable<List<Component>> cir
	) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft == null || minecraft.level == null) {
			MixinApplied.mark("compat.JeedEffectRendererMixin");
			cir.setReturnValue(List.of());
		}
	}
}
