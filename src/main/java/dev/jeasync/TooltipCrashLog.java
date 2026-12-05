package dev.jeasync;

import mezz.jei.api.ingredients.IIngredientType;
import mezz.jei.api.runtime.IIngredientManager;
import mezz.jei.common.util.ErrorUtil;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Keeps tooltip failures during an async search-index build from flooding the log.
 * <p>
 * JEI logs every ingredient whose renderer throws from {@code getPlainTooltipForSearch}. In a pack
 * with a broken tooltip renderer - an effect renderer that needs a level, or a plugin that scans a
 * recipe list - that is one full crash-report-style block per ingredient, hundreds of times per
 * build. The first failure of each kind is useful; the rest are not.
 * <p>
 * Only search work is filtered. When JEI asks for a tooltip on the render thread the original log
 * is kept intact, because that is the one a player will actually see and report.
 * <p>
 * The signature is the throwable type, message, cause chain, and the first stack frame. That keeps
 * separate bugs separate while collapsing repeated failures from the same renderer. Failures whose
 * stack trace was stripped by HotSpot's fast-throw optimization collapse to one entry, which is
 * the intended result.
 */
public final class TooltipCrashLog {
	private static final Logger LOGGER = LogManager.getLogger(TooltipCrashLog.class);

	private static final ThreadLocal<Integer> SEARCH_DEPTH = ThreadLocal.withInitial(() -> 0);
	private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();
	private static final AtomicInteger SUPPRESSED = new AtomicInteger();

	private TooltipCrashLog() {
	}

	/** Marks the current thread as computing search strings. Nestable. */
	public static void enterSearch() {
		SEARCH_DEPTH.set(SEARCH_DEPTH.get() + 1);
	}

	public static void exitSearch() {
		int depth = SEARCH_DEPTH.get() - 1;
		if (depth <= 0) {
			SEARCH_DEPTH.remove();
		} else {
			SEARCH_DEPTH.set(depth);
		}
	}

	public static boolean isSearching() {
		return SEARCH_DEPTH.get() > 0;
	}

	public static <T> void logIngredientCrash(
		Throwable throwable,
		String title,
		IIngredientManager ingredientManager,
		IIngredientType<T> ingredientType,
		T ingredient
	) {
		if (!isSearching()) {
			ErrorUtil.logIngredientCrash(throwable, title, ingredientManager, ingredientType, ingredient);
			return;
		}
		if (REPORTED.add(signatureOf(throwable))) {
			ErrorUtil.logIngredientCrash(throwable, title, ingredientManager, ingredientType, ingredient);
		} else {
			SUPPRESSED.incrementAndGet();
		}
	}

	/** Reports how many repeated failures were hidden since the last build or update. */
	public static void flushSummary() {
		int suppressed = SUPPRESSED.getAndSet(0);
		if (suppressed > 0) {
			LOGGER.warn(
				"jeasync: suppressed {} repeated ingredient tooltip failure(s) during async search indexing; "
					+ "the first failure of each kind was logged in full",
				suppressed
			);
		}
	}

	private static String signatureOf(Throwable throwable) {
		StringBuilder signature = new StringBuilder(throwable.getClass().getName());
		signature.append('|').append(throwable.getMessage());
		StackTraceElement[] trace = throwable.getStackTrace();
		if (trace.length > 0) {
			signature.append('|').append(trace[0]);
		}
		for (Throwable cause = throwable.getCause(); cause != null; cause = cause.getCause()) {
			signature.append("<-").append(cause.getClass().getName()).append('|').append(cause.getMessage());
		}
		return signature.toString();
	}
}
