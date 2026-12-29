package dev.depth.extender;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** One private invocation only. Never put this object into a shared executor or static field. */
final class WaitFuture<T> implements Future<T> {
    private final Future<T> delegate;
    private final BooleanSupplier eligible;
    private final Consumer<String> sink;
    private final AtomicBoolean first = new AtomicBoolean(true);
    private boolean extended;

    WaitFuture(Future<T> delegate, BooleanSupplier eligible, Consumer<String> sink) {
        this.delegate = delegate;
        this.eligible = eligible;
        this.sink = sink;
    }

    boolean extended() { return extended; }
    @Override public boolean cancel(boolean interrupt) { return delegate.cancel(interrupt); }
    @Override public boolean isCancelled() { return delegate.isCancelled(); }
    @Override public boolean isDone() { return delegate.isDone(); }
    @Override public T get() throws InterruptedException, ExecutionException { return delegate.get(); }

    private void event(String message) {
        try { sink.accept(message); } catch (Throwable ignored) { /* Telemetry cannot change results. */ }
    }

    @Override public T get(long timeout, TimeUnit unit)
            throws InterruptedException, ExecutionException, TimeoutException {
        boolean permitted = false;
        if (first.compareAndSet(true, false) && timeout == 6000L && unit == TimeUnit.MILLISECONDS) {
            try { permitted = eligible.getAsBoolean(); } catch (Throwable ignored) { /* fail closed */ }
        }
        if (!permitted) return delegate.get(timeout, unit);
        extended = true;
        event("foreground wait active 6000 -> 30000 ms");
        long start = System.nanoTime();
        String status = "exception";
        try {
            T result = delegate.get(30_000L, TimeUnit.MILLISECONDS);
            status = result == null ? "empty" : "completed";
            return result;
        } catch (TimeoutException ex) {
            status = "timeout";
            throw ex;
        } catch (CancellationException ex) {
            status = "cancelled";
            throw ex;
        } catch (InterruptedException ex) {
            status = "interrupted";
            throw ex;
        } catch (ExecutionException ex) {
            status = "execution failure";
            throw ex;
        } finally {
            event("worker wait " + status + " in "
                    + TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start) + " ms");
        }
    }
}
