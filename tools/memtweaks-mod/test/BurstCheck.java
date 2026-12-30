package memtweaks;

import java.lang.ref.SoftReference;
import java.lang.ref.WeakReference;

/**
 * Runs IngredientLists without Minecraft. See run-burst-check.sh for the isolated class path.
 * The fake clock and config below are used only while compiling this test.
 */
public final class BurstCheck {
    // Keep a strong reference so a GC during the test cannot look like a successful release.
    private static final Object[] ITEMS = { new Object() };
    private static final int LOAD = 10_000;

    /** ModernFix holds the ingredient strongly and caches the matching items softly. */
    private static final class Cached extends SoftReference<Object[]> {
        final Object ingredient;

        Cached(Object ingredient) {
            super(ITEMS);
            this.ingredient = ingredient;
            IngredientLists.made(this);
        }
    }

    private static Cached[] read(int n) {
        Cached[] references = new Cached[n];
        for (int i = 0; i < n; i++) references[i] = new Cached(new Object());
        return references;
    }

    private static void tick(long elapsedMillis) {
        System.now += elapsedMillis * 1_000_000L;
        IngredientLists.tick();
    }

    private static void expectCleared(Cached[] refs, int expected, String scenario) {
        int actual = 0;
        for (Cached ref : refs) if (ref.refersTo(null)) actual++;
        if (actual != expected) {
            throw new AssertionError(scenario + ": expected " + expected + " cleared, got " + actual);
        }
    }

    private static void splitLoad() {
        Cached[] small = read(LOAD - 1);
        tick(0);
        Cached[] large = read(12_000);
        tick(50);
        tick(59_999);
        expectCleared(large, 0, "before deadline");
        tick(1);
        expectCleared(large, 5_000, "first tick at deadline");
        tick(50);
        expectCleared(large, 10_000, "second tick");
        tick(50);
        expectCleared(large, large.length, "last partial tick");
        expectCleared(small, 0, "smaller burst in adjacent tick");
    }

    private static void overlappingLoads() {
        Cached[] first = read(LOAD);
        tick(0);
        Cached[] second = read(LOAD);
        tick(59_000);
        tick(1_000);
        tick(50);
        expectCleared(first, first.length, "second load must not postpone the first");
        expectCleared(second, 0, "second load has its own deadline");
        tick(58_950);
        tick(50);
        expectCleared(second, second.length, "second load expired");
    }

    private static void disableDuringCleanup() {
        Cached[] pending = read(LOAD);
        tick(0);
        tick(60_000);
        expectCleared(pending, 5_000, "partially cleared load");
        MemTweaks.enabled = false;
        Cached[] off = read(LOAD);
        tick(50);
        MemTweaks.enabled = true;
        tick(60_000);
        tick(50);
        expectCleared(pending, 5_000, "remaining work cancelled");
        expectCleared(off, 0, "created with option off");
    }

    private static void replacedAndReread() {
        Cached[] refs = read(LOAD);
        tick(0);
        Object[] inUse = refs[1].get();
        refs[0].clear();
        Cached replacement = new Cached(refs[0].ingredient);
        tick(100);
        tick(59_900);
        tick(50);
        expectCleared(refs, refs.length, "expired including one already cleared");
        if (inUse != ITEMS || inUse[0] == null) throw new AssertionError("in-flight read lost");
        Cached reread = new Cached(refs[1].ingredient);
        tick(50);
        tick(60_000);
        expectCleared(new Cached[] {replacement, reread}, 0, "ordinary reads stay cached");
    }

    // Return only a probe. The caller cannot accidentally keep the old load alive on its stack.
    private static WeakReference<Object> dropLoad(Cached survivor) {
        Cached[] abandoned = read(LOAD - 1);
        tick(0);
        if (survivor.get() != ITEMS) throw new AssertionError("active list lost during load");
        return new WeakReference<>(abandoned[0].ingredient);
    }

    private static void abandonedIngredientsCanBeCollected() {
        Cached survivor = new Cached(new Object());
        WeakReference<Object> dropped = dropLoad(survivor);
        // The test runner enables explicit GC in this isolated JVM. The fake clock has not advanced.
        java.lang.System.gc();
        if (!dropped.refersTo(null)) {
            throw new AssertionError("pending cleanup kept an abandoned ingredient alive");
        }
        if (survivor.get() != ITEMS) throw new AssertionError("live list cleared before deadline");
        tick(60_000);
        tick(50);
        if (!survivor.refersTo(null)) throw new AssertionError("live list missed cleanup");
    }

    public static void main(String[] args) {
        splitLoad();
        overlappingLoads();
        disableDuringCleanup();
        replacedAndReread();
        abandonedIngredientsCanBeCollected();
        java.lang.System.out.println("Ingredient list checks passed");
    }
}

final class System {
    static long now;
    static long nanoTime() { return now; }
}

final class MemTweaks {
    static boolean enabled = true;
    static boolean releaseIngredientLists() { return enabled; }
    static void logIngredientLists(int count) { }
}
