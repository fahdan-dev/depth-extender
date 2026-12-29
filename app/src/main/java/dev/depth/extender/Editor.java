package dev.depth.extender;

import android.app.Application;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;

import java.lang.ref.WeakReference;
import java.lang.reflect.*;
import java.util.concurrent.Future;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Only the pinned, app-defined ABI. No Android hidden API or system method interception. */
final class Editor {
    private static final String ROOT = "com.miui.keyguard.editor.";
    private static final String BASE = ROOT + "edit.base.";
    private static final String SEG = ROOT + "utils.segment.";
    final Method picker, waitMethod, deliver;
    final Constructor<?> dispatch;
    private final Class<?> info, listener, callback, view, result;
    private final Method first, second;
    private final Field current, app, callbackField, editorField, selectedInfo, init, context, cache;
    private final Field bitmap, type, resource, mode, video, supported, ai, direct, mask, depth, extra, from;
    private final Field sensor, frames, anim, small, output, id, subject;

    Editor(ClassLoader loader) throws ReflectiveOperationException {
        Class<?> handler = own(loader, SEG + "ImageSegmentHandler");
        Class<?> supplier = own(loader, handler.getName() + "$$ExternalSyntheticLambda2");
        Class<?> editor = own(loader, BASE + "ImageSegmentEditor");
        Class<?> wallpaper = own(loader, BASE + "WallpaperEditor");
        listener = own(loader, editor.getName() + "$$ExternalSyntheticLambda0");
        callback = own(loader, BASE + "WallpaperChangedCallBack");
        view = own(loader, BASE + "EffectsTemplateView");
        info = own(loader, ROOT + "data.bean.WallpaperTypeInfo");
        Class<?> sensorClass = own(loader, ROOT + "data.bean.SensorWallpaperPrams");
        result = own(loader, SEG + "SegmentInfo");
        Class<?> pair = Class.forName("kotlin.Pair", false, loader);
        if (!Consumer.class.isAssignableFrom(listener) || !Supplier.class.isAssignableFrom(supplier))
            throw new NoSuchMethodException();
        picker = wallpaper.getDeclaredMethod("processWallpaperInfo", Intent.class, WeakReference.class);
        dispatch = supplier.getDeclaredConstructor(Future.class, long.class);
        waitMethod = handler.getDeclaredMethod("segment$lambda$1", Future.class, long.class);
        deliver = handler.getDeclaredMethod("segment$lambda$4", result);
        if (!Policy.signature(picker, wallpaper, info, Modifier.PUBLIC | Modifier.FINAL,
                Intent.class, WeakReference.class)
                || !Modifier.isPublic(dispatch.getModifiers()) || !dispatch.isSynthetic()
                || !Policy.waitSignature(waitMethod, handler, result)
                || !Policy.signature(deliver, handler, void.class, Policy.PRIVATE_HELPER, result))
            throw new NoSuchMethodException();
        first = pair.getDeclaredMethod("getFirst");
        second = pair.getDeclaredMethod("getSecond");
        if (first.getReturnType() != Object.class || second.getReturnType() != Object.class
                || Modifier.isStatic(first.getModifiers()) || Modifier.isStatic(second.getModifiers()))
            throw new NoSuchMethodException();
        current = field(handler, "resultConsumer", pair, true);
        app = field(handler, "context", Application.class, true);
        callbackField = field(listener, "f$0", callback, false);
        editorField = field(listener, "f$1", editor, false);
        subject = field(editor, "subjectInfo", result, false);
        selectedInfo = field(callback, "wallpaperTypeInfo", info, false);
        init = field(callback, "fromInit", boolean.class, false);
        context = field(callback, "weakContext", WeakReference.class, false);
        cache = field(callback, "pair", pair, false);
        bitmap = field(info, "bitmap", Bitmap.class, false);
        type = field(info, "type", String.class, false);
        resource = field(info, "resourcePath", String.class, false);
        mode = field(info, "mattingMode", int.class, false);
        video = field(info, "videoType", Integer.class, false);
        supported = field(info, "supportSubject", boolean.class, false);
        ai = field(info, "isAiGenerated", boolean.class, false);
        direct = field(info, "isDirectGenerate", boolean.class, false);
        mask = field(info, "maskPath", String.class, false);
        depth = field(info, "depthBitmap", Bitmap.class, false);
        extra = field(info, "extraPath", String.class, false);
        from = field(info, "from", String.class, false);
        sensor = field(info, "sensorWallpaperPrams", sensorClass, false);
        frames = field(sensorClass, "allFrames", Integer.class, false);
        anim = field(sensorClass, "animType", String.class, false);
        small = field(sensorClass, "currentSmallSensorWallpaper", Bitmap.class, false);
        id = field(result, "id", long.class, false);
        output = field(result, "bitmap", Bitmap.class, false);
    }

    private static Class<?> own(ClassLoader loader, String name) throws ClassNotFoundException {
        Class<?> c = Class.forName(name, false, loader);
        if (c.getClassLoader() != loader) throw new ClassNotFoundException();
        return c;
    }

    private static Field field(Class<?> c, String name, Class<?> type, boolean shared)
            throws ReflectiveOperationException {
        Field f = c.getDeclaredField(name);
        if (f.getType() != type || Modifier.isStatic(f.getModifiers()) != shared)
            throw new NoSuchFieldException();
        f.setAccessible(true);
        return f;
    }

    Application application() throws IllegalAccessException { return (Application) app.get(null); }
    Object currentPair() throws IllegalAccessException { return current.get(null); }

    boolean picked(Object input, Object value) throws ReflectiveOperationException {
        if (!(input instanceof Intent)) return false;
        Uri uri = ((Intent) input).getData();
        // Never resolve, open, stringify or log the URI. History and file-path fallbacks are excluded.
        return uri != null && "content".equals(uri.getScheme()) && still(value);
    }

    private boolean still(Object value) throws ReflectiveOperationException {
        if (value == null || value.getClass() != info) return false;
        Bitmap source = (Bitmap) bitmap.get(value);
        if (source == null || source.isRecycled()) return false;
        // The editor also allocates an empty sensor descriptor for ordinary imports.
        Object motion = sensor.get(value);
        if (motion != null) {
            Integer count = (Integer) frames.get(motion);
            String kind = (String) anim.get(motion);
            if (!Policy.dormantSensor(count, kind, small.get(motion) != null)) return false;
        }
        return Policy.still((String) type.get(value), (String) resource.get(value), mode.getInt(value),
                (Integer) video.get(value), supported.getBoolean(value), ai.getBoolean(value),
                direct.getBoolean(value), mask.get(value) != null, depth.get(value) != null,
                extra.get(value) != null, from.get(value) != null);
    }

    private Object receiver(Object pair, long number) throws ReflectiveOperationException {
        if (pair == null || !Long.valueOf(number).equals(first.invoke(pair))) return null;
        Object consumer = second.invoke(pair);
        if (consumer == null || consumer.getClass() != listener) return null;
        Object cb = callbackField.get(consumer);
        if (cb == null || cb.getClass() != callback || init.getBoolean(cb)) return null;
        WeakReference<?> ref = (WeakReference<?>) context.get(cb);
        if (ref == null || !view.isInstance(ref.get())) return null;
        return consumer;
    }

    Object request(Object pair, long number) throws ReflectiveOperationException {
        Object consumer = receiver(pair, number);
        if (consumer == null) return null;
        Object cb = callbackField.get(consumer);
        Object lookup = cache.get(cb);
        // Mode-1 cache miss supplies Pair(resourceMD5, null). Other routes fail closed.
        if (lookup == null || !(first.invoke(lookup) instanceof String)
                || ((String) first.invoke(lookup)).isEmpty() || second.invoke(lookup) != null) return null;
        Object value = selectedInfo.get(cb);
        return still(value) ? value : null;
    }

    boolean matchesResult(Object value, long number) throws IllegalAccessException {
        return value != null && value.getClass() == result && id.getLong(value) == number;
    }

    boolean accepted(Object value, Object pair, long number) throws ReflectiveOperationException {
        if (!matchesResult(value, number) || output.get(value) == null) return false;
        Object consumer = receiver(pair, number);
        // Invalid rectangles are replaced with a different empty SegmentInfo by the original code.
        return consumer != null && subject.get(editorField.get(consumer)) == value;
    }
}
