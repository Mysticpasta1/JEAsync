package dev.jeasync.mixin.compat;

import dev.jeasync.MixinApplied;
import net.minecraft.world.item.ItemStack;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Keeps NEP's void-secrets tooltip from taking the game down when a recipe result is null.
 * <p>
 * NEP 0.9.0 scans every recipe while building its item tooltip cache and calls
 * {@code ItemStack.isEmpty()} on the result without checking for null. One broken or unusual
 * recipe is enough to throw, and because the scan is retried for every later tooltip, the
 * exception reaches the render thread and crashes the screen that is drawing the tooltip.
 * <p>
 * A null result already means "nothing to expose here" for this scan, so treating it as empty
 * skips that one recipe and lets the cache finish. The first occurrence is logged once; after
 * that, the normal tooltip path is silent.
 * <p>
 * Optional: only applied when NEP is installed. See {@link TooltipGuardMixinPlugin}.
 */
@Mixin(targets = "dev.rylex.nep.compat.malum.VoidSecretsTooltip", remap = false)
public abstract class NepVoidSecretsTooltipMixin {
	@Unique
	private static final Logger jeasync$logger = LogManager.getLogger();

	@Unique
	private static volatile boolean jeasync$marked;

	@Unique
	private static volatile boolean jeasync$warnedNullResult;

	@Redirect(
		method = "scan",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/item/ItemStack;isEmpty()Z"
		),
		remap = false
	)
	private static boolean jeasync$skipNullRecipeResult(ItemStack result) {
		if (!jeasync$marked) {
			jeasync$marked = true;
			MixinApplied.mark("compat.NepVoidSecretsTooltipMixin");
		}
		if (result == null) {
			if (!jeasync$warnedNullResult) {
				jeasync$warnedNullResult = true;
				jeasync$logger.warn(
					"jeasync: NEP's void-secrets scan produced a null recipe result; "
						+ "skipping that recipe so item tooltips keep working"
				);
			}
			return true;
		}
		return result.isEmpty();
	}
}
