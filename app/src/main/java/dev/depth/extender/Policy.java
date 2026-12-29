package dev.depth.extender;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.concurrent.Future;
import java.util.regex.Pattern;

/** Pure policy. All mismatches keep the original behavior. */
final class Policy {
    static final String PACKAGE = "com.miui.aod";
    static final String PROCESS = PACKAGE + ":keyguardeditor";
    static final String APK = "/product/priv-app/MIUIAod/MIUIAod.apk";
    static final long SIZE = 32_877_841L;
    static final String HASH = "cec0dc4394532329a967e63785c6eba99898dcc4f5dd1a01aad42df6d1225da9";
    static final String VERSION = "DEV-PAD-2328.0.1.1-03112242";
    static final String BUILD = "OS3.0.304.0.WNTIDXM";
    static final int PRIVATE_HELPER = Modifier.PRIVATE | Modifier.STATIC | Modifier.FINAL;
    private static final Pattern IMPORT = Pattern.compile(
            "/storage/emulated/0/Android/data/com[.]miui[.]aod/cache/wallpaper[.][0-9a-f]{32}"
                    + "(?:[.](?:jpg|jpeg|png|webp))?");

    private Policy() {}

    static boolean process(int api, int sdk, int uid, String device, String build, String name) {
        // Full Linux UID 1000 encodes Android user 0. It is shared, never sufficient by itself.
        return api == 102 && sdk == 36 && uid == 1000 && "moon".equals(device)
                && BUILD.equals(build) && PROCESS.equals(name);
    }

    static boolean target(String pkg, int uid, String path, boolean splits) {
        return PACKAGE.equals(pkg) && uid == 1000 && APK.equals(path) && !splits;
    }

    static boolean version(long code, String name, String digest) {
        return code == 22328011L && VERSION.equals(name) && HASH.equals(digest);
    }

    static boolean signature(Method m, Class<?> owner, Class<?> result, int flags, Class<?>... params) {
        return m != null && m.getDeclaringClass() == owner && m.getReturnType() == result
                && m.getModifiers() == flags && Arrays.equals(m.getParameterTypes(), params);
    }

    static boolean waitSignature(Method m, Class<?> owner, Class<?> result) {
        return m != null && "segment$lambda$1".equals(m.getName())
                && signature(m, owner, result, PRIVATE_HELPER, Future.class, long.class);
    }

    static boolean dormantSensor(Integer frames, String animation, boolean hasThumbnail) {
        // WallpaperEditor reads sensor_all_frames with the sentinel -1 for ordinary stills.
        return (frames == null || frames == -1 || frames == 0)
                && (animation == null || animation.isEmpty()) && !hasThumbnail;
    }

    static boolean still(String type, String path, int mode, Integer videoType, boolean supported,
                         boolean generated, boolean direct, boolean mask, boolean depth,
                         boolean extra, boolean specifiedSource) {
        return "image".equals(type) && path != null && IMPORT.matcher(path).matches()
                && mode == 1 && Integer.valueOf(0).equals(videoType) && supported
                && !generated && !direct && !mask && !depth && !extra && !specifiedSource;
    }
}
