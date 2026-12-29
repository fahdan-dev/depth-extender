package dev.depth.extender;

import org.junit.Test;
import java.lang.reflect.Method;
import java.util.concurrent.Future;
import static org.junit.Assert.*;

public class PolicyTest {
    private static final String PATH =
            "/storage/emulated/0/Android/data/com.miui.aod/cache/wallpaper.0123456789abcdef0123456789abcdef";
    private static final Object segment$lambda$1(Future<?> task, long id) { return null; }
    private static final Object segment$lambda$1(Future<?> task, int id) { return null; }

    @Test public void signature() throws Exception {
        Method good = getClass().getDeclaredMethod("segment$lambda$1", Future.class, long.class);
        Method wrong = getClass().getDeclaredMethod("segment$lambda$1", Future.class, int.class);
        assertTrue(Policy.waitSignature(good, getClass(), Object.class));
        assertFalse(Policy.waitSignature(wrong, getClass(), Object.class));
        assertFalse(Policy.waitSignature(good, getClass(), Void.class));
        assertFalse(Policy.waitSignature(good, String.class, Object.class));
        assertFalse(Policy.waitSignature(null, getClass(), Object.class));
    }

    @Test public void packageAndRuntime() {
        assertTrue(Policy.process(102, 36, 1000, "moon", Policy.BUILD, Policy.PROCESS));
        assertFalse(Policy.process(102, 36, 1101000, "moon", Policy.BUILD, Policy.PROCESS));
        assertFalse(Policy.process(102, 36, 1000, "moon", Policy.BUILD, Policy.PACKAGE));
        assertFalse(Policy.process(102, 36, 1000, "moon", Policy.BUILD, "system_server"));
        assertFalse(Policy.process(101, 36, 1000, "moon", Policy.BUILD, Policy.PROCESS));
        assertFalse(Policy.process(102, 35, 1000, "moon", Policy.BUILD, Policy.PROCESS));
        assertFalse(Policy.process(102, 36, 1000, "moon", "future", Policy.PROCESS));
        assertFalse(Policy.process(102, 36, 1000, "other", Policy.BUILD, Policy.PROCESS));
        assertTrue(Policy.target(Policy.PACKAGE, 1000, Policy.APK, false));
        assertFalse(Policy.target("android", 1000, Policy.APK, false));
        assertFalse(Policy.target(Policy.PACKAGE, 1000, Policy.APK, true));
        assertFalse(Policy.target(Policy.PACKAGE, 1000, "/data/app/base.apk", false));
    }

    @Test public void exactRelease() {
        assertTrue(Policy.version(22328011, Policy.VERSION, Policy.HASH));
        assertFalse(Policy.version(22328012, Policy.VERSION, Policy.HASH));
        assertFalse(Policy.version(22328011, "unknown", Policy.HASH));
        assertFalse(Policy.version(22328011, Policy.VERSION, "bad digest"));
    }

    private boolean still(String path) {
        return Policy.still("image", path, 1, 0, true, false, false, false, false, false, false);
    }

    @Test public void sensorDefaults() {
        assertTrue(Policy.dormantSensor(-1, null, false));
        assertTrue(Policy.dormantSensor(0, "", false));
        assertTrue(Policy.dormantSensor(null, null, false));
        assertFalse(Policy.dormantSensor(12, null, false));
        assertFalse(Policy.dormantSensor(-1, "motion", false));
        assertFalse(Policy.dormantSensor(-1, null, true));
    }

    @Test public void importOnly() {
        assertTrue(still(PATH));
        assertTrue(still(PATH + ".jpg"));
        assertFalse(still(PATH + ".mp4"));
        assertFalse(still(PATH.replace("/0/", "/11/")));
        assertFalse(still(PATH.replace("wallpaper.", "preset.")));
        assertFalse(still(PATH + "/../other"));
        assertFalse(still(null));
        assertFalse(Policy.still("image", PATH, 2, 0, true,false,false,false,false,false,false));
        assertFalse(Policy.still("video", PATH, 1, 0, true,false,false,false,false,false,false));
        assertFalse(Policy.still("image", PATH, 1, 1, true,false,false,false,false,false,false));
        assertFalse(Policy.still("image", PATH, 1, 0, true,false,false,true,false,false,false));
        assertFalse(Policy.still("image", PATH, 1, 0, true,true,false,false,false,false,false));
        assertFalse(Policy.still("image", PATH, 1, 0, false,false,false,false,false,false,false));
    }

    @Test public void oneShotIdentityAndStaleId() {
        Correlation c = new Correlation();
        Object task = new Object(), selected = new Object(), pair = new Object();
        c.selected(c.beginSelection(), selected);
        c.schedule(task, 101, pair, new Object());
        assertNull(c.claim(task, 101, pair, selected));
        c.schedule(task, 101, pair, selected);
        assertNull(c.claim(task, 102, pair, selected));
        assertNull(c.claim(new Object(), 101, pair, selected));
        assertNull(c.claim(task, 101, new Object(), selected));
        assertNull(c.claim(task, 101, pair, new Object()));
        Correlation.Ticket t = c.claim(task, 101, pair, selected);
        assertNotNull(t);
        assertTrue(c.current(t, pair));
        assertFalse(c.current(t, new Object()));
        assertNull(c.claim(task, 101, pair, selected));
        c.beginSelection();
        assertFalse(c.current(t, pair));
    }

    @Test public void latePickerAndNewerTask() {
        Correlation c = new Correlation();
        Object a = new Object(), b = new Object(), pair = new Object(), task = new Object();
        long old = c.beginSelection();
        c.selected(c.beginSelection(), b);
        c.selected(old, a);
        c.schedule(task, 12, pair, a);
        assertNull(c.claim(task, 12, pair, a));
        c.schedule(task, 12, pair, b);
        c.beginSelection();
        assertNull(c.claim(task, 12, pair, b));
    }
}
