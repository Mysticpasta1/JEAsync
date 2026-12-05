package dev.jeasync.mixin.compat;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/**
 * Applies the optional tooltip guards only to the mods whose classes they target.
 * <p>
 * Both guards are for third-party tooltip renderers, so neither class exists unless that mod is
 * installed. The package prefix is the reliable test: Mixin asks this while the target class is
 * being defined, which can be before the mod list is safe to query. A false cache there would
 * disable the guard for the whole session.
 */
public final class TooltipGuardMixinPlugin implements IMixinConfigPlugin {
	private static final String NEP_PACKAGE = "dev.rylex.nep.";
	private static final String JEED_PACKAGE = "net.mehvahdjukaar.jeed.";

	@Override
	public void onLoad(String mixinPackage) {
	}

	@Override
	public String getRefMapperConfig() {
		return null;
	}

	@Override
	public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
		return targetClassName.startsWith(NEP_PACKAGE) || targetClassName.startsWith(JEED_PACKAGE);
	}

	@Override
	public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
	}

	@Override
	public List<String> getMixins() {
		return null;
	}

	@Override
	public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
	}

	@Override
	public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
	}
}
