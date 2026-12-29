package dev.depth.extender;

import java.util.*;
import java.util.concurrent.*;

/** Desktop-only timing exercise. No sleeps or scheduled tasks are included in the APK. */
public final class WallClock {
    public static void main(String[] ignored) throws Exception {
        ScheduledExecutorService producer = Executors.newScheduledThreadPool(2);
        ExecutorService consumers = Executors.newFixedThreadPool(6);
        try {
            List<Future<String>> rows = new ArrayList<>();
            for (int seconds : new int[]{3, 6, 12, 17, 25, 35}) {
                rows.add(consumers.submit(() -> {
                    Object expected = new Object();
                    CompletableFuture<Object> input = new CompletableFuture<>();
                    WaitFuture<?> view = new WaitFuture<>(input, () -> true, s -> {});
                    long start = System.nanoTime();
                    producer.schedule(() -> input.complete(expected), seconds, TimeUnit.SECONDS);
                    String result;
                    try {
                        if (view.get(6000, TimeUnit.MILLISECONDS) != expected || seconds > 30)
                            throw new AssertionError("wrong result");
                        result = "same_object";
                    } catch (TimeoutException timeout) {
                        if (seconds <= 30 || input.isDone()) throw new AssertionError("bad timeout");
                        result = "timeout";
                    }
                    long ms = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
                    if (Math.abs(ms - 1000L * Math.min(30, seconds)) > 1200)
                        throw new AssertionError("unexpected delay " + ms);
                    if (seconds > 30) {
                        if (input.get(8, TimeUnit.SECONDS) != expected) throw new AssertionError();
                        result += "_source_finished_later";
                    }
                    return seconds + "," + ms + "," + result;
                }));
            }
            System.out.println("input_seconds,observed_wait_ms,result");
            for (Future<String> row : rows) System.out.println(row.get(45, TimeUnit.SECONDS));
        } finally {
            producer.shutdownNow();
            consumers.shutdownNow();
        }
    }
}
