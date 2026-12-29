package dev.depth.extender;

import android.app.Application;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.os.Build;
import android.os.Looper;
import android.os.Process;
import android.os.UserManager;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.lang.ref.WeakReference;
import java.security.MessageDigest;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;

import io.github.libxposed.api.XposedInterface;
import io.github.libxposed.api.XposedModule;

/** Modern Vector/libxposed API 102 only. No entry point in the Android manifest. */
public final class DepthModule extends XposedModule {
    private static final String TAG = "DepthExtender";
    private final AtomicBoolean started = new AtomicBoolean();
    private final AtomicBoolean reported = new AtomicBoolean();
    private final AtomicBoolean verified = new AtomicBoolean();
    private final AtomicBoolean missed = new AtomicBoolean();
    private final Correlation links = new Correlation();
    private final ArrayDeque<Observation> deliveries = new ArrayDeque<>();
    private volatile boolean candidate;
    private volatile boolean armed;
    private Editor editor;
    private String hash;
    private long stamp;

    private static void event(String message) {
        try { Log.i(TAG, message); } catch (Throwable ignored) { /* best effort */ }
    }

    private void stop(String reason) {
        armed = false;
        if (reported.compareAndSet(false, true)) event(reason);
    }

    private boolean supported(String name) {
        return Policy.process(getApiVersion(), Build.VERSION.SDK_INT, Process.myUid(),
                Build.DEVICE, Build.VERSION.INCREMENTAL, name);
    }

    @Override public void onModuleLoaded(ModuleLoadedParam param) {
        try {
            candidate = !param.isSystemServer() && supported(param.getProcessName());
            if (candidate) event("initializing 1.0.0-experimental");
        } catch (Throwable ignored) { candidate = false; }
    }

    private static boolean target(ApplicationInfo info) {
        return info != null && Policy.target(info.packageName, info.uid, info.sourceDir,
                info.splitSourceDirs != null && info.splitSourceDirs.length != 0);
    }

    @Override public void onPackageReady(PackageReadyParam param) {
        try {
            if (!candidate || !Policy.PACKAGE.equals(param.getPackageName()) || !param.isFirstPackage()
                    || !supported(Application.getProcessName()) || !target(param.getApplicationInfo())
                    || !started.compareAndSet(false, true)) return;
            ClassLoader loader = param.getClassLoader();
            if (loader == null) return;
            // Only a one-shot compatibility check. No sleeping, polling or extra inference executor.
            Thread check = new Thread(() -> prepare(loader), "DepthExtender-check");
            check.setDaemon(true);
            check.start();
        } catch (Throwable ignored) { stop("initialization unavailable"); }
    }

    private void prepare(ClassLoader loader) {
        List<XposedInterface.HookHandle> handles = new ArrayList<>(4);
        try {
            File apk = new File(Policy.APK);
            stamp = apk.lastModified();
            if (!sameFile(apk)) { stop("APK metadata mismatch"); return; }
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            try (FileInputStream in = new FileInputStream(apk)) {
                byte[] chunk = new byte[65536];
                int n;
                while ((n = in.read(chunk)) != -1) sha.update(chunk, 0, n);
            }
            StringBuilder hex = new StringBuilder(64);
            for (byte b : sha.digest()) hex.append(Integer.toHexString((b & 255) | 256).substring(1));
            hash = hex.toString();
            if (!Policy.HASH.equals(hash) || !sameFile(apk)) { stop("APK digest mismatch"); return; }
            editor = new Editor(loader);
            // No interceptor can change arguments until the complete set has registered.
            handles.add(hook(editor.picker).setExceptionMode(ExceptionMode.PROTECTIVE).intercept(this::pick));
            handles.add(hook(editor.dispatch).setExceptionMode(ExceptionMode.PROTECTIVE).intercept(this::bind));
            handles.add(hook(editor.deliver).setExceptionMode(ExceptionMode.PROTECTIVE).intercept(this::observe));
            handles.add(hook(editor.waitMethod).setExceptionMode(ExceptionMode.PROTECTIVE).intercept(this::waitFor));
            armed = true;
            event("APK and editor signatures verified");
        } catch (Throwable ignored) {
            stop("editor ABI or hook setup unsupported");
            for (XposedInterface.HookHandle h : handles) {
                try { h.unhook(); } catch (Throwable unused) { /* inactive even if still registered */ }
            }
        }
    }

    private boolean sameFile(File apk) {
        return stamp > 0 && apk.isFile() && apk.length() == Policy.SIZE && apk.lastModified() == stamp;
    }

    @SuppressWarnings("deprecation")
    private boolean ownerWorker() throws Exception {
        Looper main = Looper.getMainLooper();
        if (!armed || main == null || Thread.currentThread() == main.getThread()
                || !supported(Application.getProcessName())) return false;
        Application app = editor.application();
        if (app == null || !Policy.PACKAGE.equals(app.getPackageName()) || !target(app.getApplicationInfo()))
            return false;
        UserManager users = app.getSystemService(UserManager.class);
        if (users == null || !users.isUserForeground()) return false;
        PackageInfo info = app.getPackageManager().getPackageInfo(Policy.PACKAGE, 0);
        if (!Policy.PACKAGE.equals(info.packageName) || !target(info.applicationInfo)
                || (info.splitNames != null && info.splitNames.length > 0)
                || !Policy.version(info.getLongVersionCode(), info.versionName, hash)
                || !sameFile(new File(Policy.APK))) {
            stop("installed version or source mismatch");
            return false;
        }
        if (verified.compareAndSet(false, true)) event("owner, process and editor version verified");
        return true;
    }

    private Object pick(Chain chain) throws Throwable {
        if (!armed) return chain.proceed();
        long token = links.beginSelection();
        Object info = chain.proceed();
        try {
            if (armed && editor.picked(chain.getArg(0), info)) links.selected(token, info);
            else miss();
        } catch (Throwable ignored) { stop("picker metadata unavailable"); }
        return info;
    }

    private void miss() {
        if (missed.compareAndSet(false, true)) event("unconfirmed request skipped");
    }

    private Object bind(Chain chain) throws Throwable {
        Object value = chain.proceed();
        if (!armed) return value;
        try {
            // The editor creates this exact supplier synchronously after publishing resultConsumer.
            if (Looper.myLooper() != Looper.getMainLooper() || Looper.myLooper() == null) return value;
            Object task = chain.getArg(0);
            if (!(task instanceof Future<?>)) return value;
            long number = (Long) chain.getArg(1);
            Object pair = editor.currentPair();
            Object info = editor.request(pair, number);
            if (info == null) miss();
            links.schedule(task, number, pair, info);
        } catch (Throwable ignored) { stop("dispatch metadata unavailable"); }
        return value;
    }

    private boolean recheck(Correlation.Ticket ticket, Future<?> task, long number) {
        try {
            if (!ownerWorker()) return false;
            Object pair = editor.currentPair();
            return ticket.matches(task, number, pair, editor.request(pair, number))
                    && links.current(ticket, editor.currentPair()) && armed;
        } catch (Throwable ignored) {
            stop("worker compatibility unavailable");
            return false;
        }
    }

    private Object waitFor(Chain chain) throws Throwable {
        if (!armed) return chain.proceed();
        WaitFuture<?> wrapper = null;
        Correlation.Ticket ticket = null;
        Long number = null;
        try {
            Object task = chain.getArg(0);
            number = (Long) chain.getArg(1);
            if (task instanceof Future<?> && number != null && Looper.getMainLooper() != null
                    && Thread.currentThread() != Looper.getMainLooper().getThread()) {
                Object pair = editor.currentPair();
                Correlation.Ticket t = links.claim(task, number, pair, editor.request(pair, number));
                if (t != null) {
                    Future<?> future = (Future<?>) task;
                    long id = number;
                    ticket = t;
                    wrapper = new WaitFuture<>(future, () -> recheck(t, future, id), DepthModule::event);
                } else miss();
            }
        } catch (Throwable ignored) { stop("request correlation unavailable"); }
        if (wrapper == null || !armed) return chain.proceed();
        // Never catch and retry proceed(). Xiaomi owns validation, fallback, matching and cancellation.
        Object result = chain.proceed(new Object[] { wrapper, number });
        if (wrapper.extended()) {
            try {
                if (!links.current(ticket, editor.currentPair())) event("result superseded");
                else if (!editor.matchesResult(result, number)) event("empty or unmatched result");
                else remember(new Observation(result, ticket, number));
            } catch (Throwable ignored) { event("delivery observation unavailable"); }
        }
        return result;
    }

    private static final class Observation {
        final WeakReference<Object> value;
        final Correlation.Ticket ticket;
        final long id;
        Observation(Object value, Correlation.Ticket ticket, long id) {
            this.value = new WeakReference<>(value);
            this.ticket = ticket;
            this.id = id;
        }
    }

    private synchronized void remember(Observation record) {
        if (deliveries.size() >= 8) deliveries.removeFirst();
        deliveries.addLast(record);
    }

    private synchronized Observation take(Object value) {
        Iterator<Observation> it = deliveries.iterator();
        while (it.hasNext()) {
            Observation record = it.next();
            Object stored = record.value.get();
            if (stored == null) it.remove();
            else if (stored == value) { it.remove(); return record; }
        }
        return null;
    }

    private Object observe(Chain chain) throws Throwable {
        // Passive, after the original main-thread match and rectangle checks. No result injection.
        Object original = chain.proceed();
        if (armed) {
            try {
                Object value = chain.getArg(0);
                Observation record = take(value);
                if (record != null) {
                    Object pair = editor.currentPair();
                    if (!links.current(record.ticket, pair)) event("result superseded");
                    else if (editor.accepted(value, pair, record.id)) event("validated foreground delivered to editor");
                    else event("result empty, rejected or detached");
                }
            } catch (Throwable ignored) { event("delivery observation unavailable"); }
        }
        return original;
    }
}
