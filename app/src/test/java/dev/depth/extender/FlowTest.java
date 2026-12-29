package dev.depth.extender;

import org.junit.Test;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
import static org.junit.Assert.*;

/** Desktop fixture of the caller's observed contract. Does not execute Xiaomi or Vector code. */
public class FlowTest {
    private final Object pair = new Object(), info = new Object(), bitmap = new Object();
    private final Correlation links = new Correlation();
    private final AtomicLong observed = new AtomicLong();
    private Object current = pair;
    private final long request = 7123L;
    private final long duration = 17000L;

    private final Future<Object> source = new CompletableFuture<Object>() {
        @Override public Object get(long time, TimeUnit unit) throws TimeoutException {
            observed.set(unit.toMillis(time));
            if (duration > observed.get()) throw new TimeoutException();
            return bitmap;
        }
    };

    private Correlation.Ticket launch() {
        links.selected(links.beginSelection(), info);
        links.schedule(source, request, pair, info);
        return links.claim(source, request, pair, info);
    }

    private Object runWorker(Correlation.Ticket ticket) {
        Future<?> worker = new WaitFuture<>(source, () -> links.current(ticket, current), s -> {});
        try {
            return worker.get(6000, TimeUnit.MILLISECONDS);
        } catch (Exception originalFallback) {
            return null;
        }
    }

    @Test public void matchingSelectionReturnsSameObject() {
        Correlation.Ticket t = launch();
        assertNotNull(t);
        assertSame(bitmap, runWorker(t));
        assertEquals(30000L, observed.get());
        assertTrue(links.current(t, current));
    }

    @Test public void swappedBeforeGetUsesOriginalWaitAndFallback() {
        Correlation.Ticket t = launch();
        current = new Object();
        assertNull(runWorker(t));
        assertEquals(6000L, observed.get());
        assertFalse(source.isCancelled());
    }

    @Test public void swappedAfterCompletionIsNoLongerCurrent() {
        Correlation.Ticket t = launch();
        assertSame(bitmap, runWorker(t));
        current = new Object();
        assertFalse(links.current(t, current));
        // The production code leaves actual delivery and rejection entirely to the editor.
    }
}
