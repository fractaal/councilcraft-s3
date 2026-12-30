package memtweaks;

import java.lang.ref.SoftReference;
import java.lang.ref.WeakReference;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Lets go of the item lists that a mass read of recipes, which here means JEI loading, leaves in ModernFix's cache.
 *
 * JEI reads every recipe's ingredients while it loads. In this pack that makes about 1.2 million lists and leaves
 * 200,000 of them cached (2.5 million item stacks, 0.4 GB). ModernFix holds them by SoftReference, and Java keeps an
 * unused one for a second per free MB of heap, over half an hour here. Clearing one is what the garbage collector
 * would do later: ModernFix builds the list again the next time something asks for it.
 *
 * Only bursts of at least {@link #A_LOAD} lists between two ticks are cleared, each a minute after it was made. The
 * rest, such as lists rebuilt for a recipe page, stay ModernFix's to manage.
 */
public final class IngredientLists {
    /** JEI loads on the main thread, so all its lists are made between two ticks. Ordinary play makes a few. */
    private static final int A_LOAD = 10_000;
    private static final long KEEP_NANOS = 60_000_000_000L;
    /** Spreads going through JEI's 1.2 million over about 12 seconds. */
    private static final int PER_TICK = 5_000;

    /**
     * Lists can be made off the main thread. Held weakly, because most of the lists JEI's loading makes are dropped
     * again straight away, and holding them here would keep about a million of them in memory until they are cleared.
     */
    private static final ConcurrentLinkedQueue<WeakReference<SoftReference<?>>> SINCE_LAST_TICK = new ConcurrentLinkedQueue<>();
    /** Oldest first. Each keeps its own deadline, so a second load can't put off clearing the first. */
    private static final ArrayDeque<Load> LOADS = new ArrayDeque<>();

    private static final class Load {
        final ArrayDeque<WeakReference<SoftReference<?>>> lists;
        final long clearAt = System.nanoTime() + KEEP_NANOS;
        int cleared;

        Load(List<WeakReference<SoftReference<?>>> lists) { this.lists = new ArrayDeque<>(lists); }
    }

    private IngredientLists() { }

    /** Called from the ModernFix hook for each list it caches. */
    public static void made(SoftReference<?> list) {
        SINCE_LAST_TICK.add(new WeakReference<>(list));
    }

    /** Called every client tick, in menus too. */
    static void tick() {
        List<WeakReference<SoftReference<?>>> made = new ArrayList<>();
        for (WeakReference<SoftReference<?>> list; (list = SINCE_LAST_TICK.poll()) != null; ) made.add(list);
        if (!MemTweaks.releaseIngredientLists()) {
            LOADS.clear();
            return;
        }
        if (made.size() >= A_LOAD) LOADS.add(new Load(made));
        Load oldest = LOADS.peek();
        if (oldest == null || System.nanoTime() - oldest.clearAt < 0) return;
        for (int i = 0; i < PER_TICK && !oldest.lists.isEmpty(); i++) {
            SoftReference<?> list = oldest.lists.poll().get();
            if (list == null || list.refersTo(null)) continue;
            list.clear();
            oldest.cleared++;
        }
        if (oldest.lists.isEmpty()) {
            LOADS.poll();
            MemTweaks.logIngredientLists(oldest.cleared);
        }
    }
}
