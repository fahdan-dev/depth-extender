package dev.depth.extender;

import java.lang.ref.WeakReference;

/**
 * A single one-shot picker ticket and a single one-shot handoff. No bitmap, path, view,
 * callback, Future or editor is kept alive. Identity comparisons never call app equals().
 */
final class Correlation {
    private WeakReference<Object> selection = new WeakReference<>(null);
    private Ticket scheduled;
    private long generation;

    static final class Ticket {
        private final long id, generation;
        private final WeakReference<Object> future, pair, selection;

        private Ticket(Object future, long id, Object pair, Object selection, long generation) {
            this.future = new WeakReference<>(future);
            this.id = id;
            this.pair = new WeakReference<>(pair);
            this.selection = new WeakReference<>(selection);
            this.generation = generation;
        }

        boolean matches(Object task, long number, Object consumerPair, Object info) {
            return task != null && task == future.get() && number == id
                    && consumerPair != null && consumerPair == pair.get()
                    && info != null && info == selection.get();
        }

        boolean samePair(Object current) { return current != null && current == pair.get(); }
    }

    synchronized long beginSelection() {
        selection.clear();
        scheduled = null;
        return ++generation;
    }

    synchronized void selected(long token, Object info) {
        if (generation == token) selection = new WeakReference<>(info);
    }

    synchronized void schedule(Object task, long id, Object pair, Object info) {
        scheduled = null;
        if (task != null && pair != null && info != null && selection.get() == info) {
            selection.clear();
            scheduled = new Ticket(task, id, pair, info, generation);
        }
    }

    synchronized Ticket claim(Object task, long id, Object pair, Object info) {
        Ticket t = scheduled;
        if (t == null || !t.matches(task, id, pair, info)) return null;
        scheduled = null;
        return t;
    }

    synchronized boolean current(Ticket t, Object pair) {
        return t != null && generation == t.generation && t.samePair(pair);
    }
}
