package dev.depth.extender;

import org.junit.Test;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.Assert.*;

public class WaitFutureTest {
    private static final class Virtual implements Future<Object> {
        final Object answer = new Object();
        final TimeoutException timeout = new TimeoutException();
        final List<Long> requests = new ArrayList<>();
        final long finish;
        long elapsed;
        boolean cancelled, interrupt;
        Virtual(long finish) { this.finish = finish; }
        @Override public Object get(long limit, TimeUnit unit) throws TimeoutException {
            long ms = unit.toMillis(limit);
            requests.add(ms);
            if (cancelled) throw new CancellationException();
            elapsed = Math.min(ms, finish);
            if (finish > ms) throw timeout;
            return answer;
        }
        @Override public Object get() { elapsed = finish; return answer; }
        @Override public boolean isDone() { return cancelled || elapsed >= finish; }
        @Override public boolean isCancelled() { return cancelled; }
        @Override public boolean cancel(boolean mayInterrupt) {
            interrupt = mayInterrupt;
            cancelled = true;
            return true;
        }
    }

    private void simulate(int seconds) throws Exception {
        Virtual v = new Virtual(seconds * 1000L);
        List<String> log = new ArrayList<>();
        WaitFuture<Object> w = new WaitFuture<>(v, () -> true, log::add);
        if (seconds <= 30) {
            assertSame(v.answer, w.get(6000, TimeUnit.MILLISECONDS));
            assertEquals(seconds * 1000L, v.elapsed);
            assertTrue(w.isDone());
        } else {
            assertSame(v.timeout, assertThrows(TimeoutException.class, () -> w.get(6000, TimeUnit.MILLISECONDS)));
            assertEquals(30000L, v.elapsed);
            assertFalse(w.isCancelled());
            assertFalse(w.isDone());
            assertTrue(log.get(1).contains("timeout"));
        }
        assertEquals(Collections.singletonList(30000L), v.requests);
        assertEquals(2, log.size());
        assertTrue(w.extended());
    }
    @Test public void at3() throws Exception { simulate(3); }
    @Test public void at6() throws Exception { simulate(6); }
    @Test public void at12() throws Exception { simulate(12); }
    @Test public void at17() throws Exception { simulate(17); }
    @Test public void at25() throws Exception { simulate(25); }
    @Test public void at35() throws Exception { simulate(35); }

    @Test public void passthroughForOtherDurationsAndUnits() throws Exception {
        Virtual v = new Virtual(1);
        new WaitFuture<>(v, () -> true, s -> {}).get(5999, TimeUnit.MILLISECONDS);
        new WaitFuture<>(v, () -> true, s -> {}).get(6, TimeUnit.SECONDS);
        new WaitFuture<>(v, () -> true, s -> {}).get(6000, TimeUnit.MICROSECONDS);
        assertSame(v.answer, new WaitFuture<>(v, () -> true, s -> {}).get());
        assertEquals(Arrays.asList(5999L, 6000L, 6L), v.requests);
    }

    @Test public void onceOnly() throws Exception {
        Virtual v = new Virtual(1);
        WaitFuture<?> w = new WaitFuture<>(v, () -> true, s -> {});
        w.get(6000, TimeUnit.MILLISECONDS);
        w.get(6000, TimeUnit.MILLISECONDS);
        assertEquals(Arrays.asList(30000L, 6000L), v.requests);
    }

    @Test public void cancellation() {
        Virtual v = new Virtual(12000);
        WaitFuture<?> w = new WaitFuture<>(v, () -> true, s -> {});
        assertTrue(w.cancel(true));
        assertTrue(v.interrupt && w.isCancelled() && w.isDone());
        assertThrows(CancellationException.class, () -> w.get(6000, TimeUnit.MILLISECONDS));
    }

    @Test public void guardFailsClosedAndLoggingCannotSwallowOriginal() throws Exception {
        Virtual v = new Virtual(8000);
        WaitFuture<?> disabled = new WaitFuture<>(v, () -> false, s -> {});
        assertSame(v.timeout, assertThrows(TimeoutException.class,
                () -> disabled.get(6000, TimeUnit.MILLISECONDS)));
        WaitFuture<?> error = new WaitFuture<>(v, () -> { throw new LinkageError(); }, s -> {});
        assertSame(v.timeout, assertThrows(TimeoutException.class,
                () -> error.get(6000, TimeUnit.MILLISECONDS)));
        WaitFuture<?> noisy = new WaitFuture<>(v, () -> true, s -> { throw new RuntimeException(); });
        assertSame(v.answer, noisy.get(6000, TimeUnit.MILLISECONDS));
        assertEquals(Arrays.asList(6000L, 6000L, 30000L), v.requests);
    }

    @Test public void originalFailureAndInterrupt() {
        CompletableFuture<Object> task = new CompletableFuture<>();
        WaitFuture<?> w = new WaitFuture<>(task, () -> true, s -> {});
        RuntimeException cause = new RuntimeException();
        task.completeExceptionally(cause);
        assertSame(cause, assertThrows(ExecutionException.class,
                () -> w.get(6000, TimeUnit.MILLISECONDS)).getCause());
        CompletableFuture<Object> blocked = new CompletableFuture<>();
        Thread.currentThread().interrupt();
        try {
            assertThrows(InterruptedException.class, () ->
                    new WaitFuture<>(blocked, () -> true, s -> {}).get(6000, TimeUnit.MILLISECONDS));
            assertFalse(blocked.isCancelled());
        } finally { Thread.interrupted(); }
    }

    @Test public void realCancellationDuringWait() throws Exception {
        CompletableFuture<Object> task = new CompletableFuture<>();
        CountDownLatch entered = new CountDownLatch(1);
        WaitFuture<?> w = new WaitFuture<>(task, () -> true, s -> entered.countDown());
        FutureTask<Object> job = new FutureTask<>(() -> w.get(6000, TimeUnit.MILLISECONDS));
        Thread t = new Thread(job);
        t.start();
        assertTrue(entered.await(2, TimeUnit.SECONDS));
        task.cancel(false);
        ExecutionException e = assertThrows(ExecutionException.class, () -> job.get(2, TimeUnit.SECONDS));
        assertTrue(e.getCause() instanceof CancellationException);
        t.join(1000);
        assertFalse(t.isAlive());
    }
}
