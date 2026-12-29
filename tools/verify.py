"""Offline structural checks against owned APK/DEX copies. No device or network access.
This is separate from the Android build-tools cryptographic signature check in Build.ps1.
"""
from pathlib import Path
from struct import unpack_from
from zipfile import ZipFile
from hashlib import sha256
import argparse
import re


def check(ok, message):
    if not ok:
        raise SystemExit("FAIL " + message)


class Dex:
    """Read just the DEX tables and definitions used by the compatibility checks."""
    def __init__(self, data):
        self.d = data
        check(data[:4] == b"dex\n", "ordinary DEX expected")
        table = lambda at: unpack_from("<II", data, at)
        n, base = table(56)
        self.strings = []
        for i in range(n):
            _, start = self.uleb(self.u32(base + 4*i))
            self.strings.append(data[start:data.index(b"\0", start)].decode(errors="replace"))
        n, base = table(64)
        self.types = [self.strings[self.u32(base + 4*i)] for i in range(n)]
        n, base = table(72)
        self.protos = []
        for i in range(n):
            ret, p = table(base + 12*i + 4)
            args = () if not p else unpack_from("<" + "H"*self.u32(p), data, p+4)
            self.protos.append("(" + "".join(self.types[j] for j in args) + ")" + self.types[ret])
        self.fields, self.methods = [], []
        for at, dest, names in [(80, self.fields, self.types), (88, self.methods, self.protos)]:
            n, base = table(at)
            for i in range(n):
                owner, desc, name = unpack_from("<HHI", data, base + i*8)
                dest.append((self.types[owner], self.strings[name], names[desc]))
        self.classes = {}
        n, base = table(96)
        for i in range(n):
            pos = base + i*32
            self.classes[self.types[self.u32(pos)]] = self.u32(pos + 24)

    def u32(self, p):
        return unpack_from("<I", self.d, p)[0]

    def uleb(self, p):
        x = 0
        for shift in range(0, 35, 7):
            b = self.d[p]
            x |= (b & 127) << shift
            p += 1
            if not b & 128:
                return x, p
        raise ValueError("invalid DEX integer")

    def definitions(self, owner):
        p = self.classes[owner]
        if not p:
            return
        counts = []
        for _ in range(4):
            n, p = self.uleb(p)
            counts.append(n)
        for group, count in enumerate(counts):
            index = 0
            for _ in range(count):
                diff, p = self.uleb(p)
                access, p = self.uleb(p)
                index += diff
                code = None
                if group >= 2:
                    code, p = self.uleb(p)
                ref = (self.fields if group < 2 else self.methods)[index]
                yield ref, access, code


def verify_module(path):
    with ZipFile(path) as z:
        check(z.testzip() is None, "ZIP integrity")
        check(len(z.namelist()) == len(set(z.namelist())), "duplicate ZIP entries")
        get = lambda name: z.read("META-INF/xposed/" + name).decode().strip()
        check(get("java_init.list") == "dev.depth.extender.DepthModule", "entry")
        check(get("scope.list") == "com.miui.aod", "scope")
        check(get("module.prop").splitlines() == [
            "minApiVersion=102", "targetApiVersion=102", "staticScope=true", "autoHotReload=false"
        ], "module properties")
        check([f for f in z.namelist() if f.endswith((".dex", ".so", ".apk", ".jar"))] ==
              ["classes.dex"], "nested code or native libraries")
        dex = Dex(z.read("classes.dex"))
        check("Ldev/depth/extender/DepthModule;" in dex.classes, "entry class missing")
        check(all(k.startswith("Ldev/depth/extender/") for k in dex.classes), "foreign class")
        check(not any(k.startswith(("Lcom/miui/", "Lcom/xiaomi/")) for k in dex.types),
              "direct editor dependency")
        check(not any(n in ("deoptimize", "hookClassInitializer", "invokeOrigin") for _, n, _ in dex.methods),
              "unexpected framework capability")
        print("PASS module metadata, scope and", len(dex.classes), "module-only class definitions")
        print("APK SHA-256", sha256(path.read_bytes()).hexdigest())
        return dex


def verify_editor(path):
    check(path.stat().st_size == 32877841 and sha256(path.read_bytes()).hexdigest() ==
          "cec0dc4394532329a967e63785c6eba99898dcc4f5dd1a01aad42df6d1225da9", "editor build")
    with ZipFile(path) as z:
        dexes = [Dex(z.read(f)) for f in z.namelist() if re.fullmatch(r"classes\d*\.dex", f)]
    db = {c: d for d in dexes for c in d.classes}
    root = "Lcom/miui/keyguard/editor/"
    base = root + "edit/base/"
    segment = root + "utils/segment/"
    handler = segment + "ImageSegmentHandler;"
    editor = base + "ImageSegmentEditor;"
    info = root + "data/bean/WallpaperTypeInfo;"
    out = segment + "SegmentInfo;"
    pair = "Lkotlin/Pair;"
    cb = base + "WallpaperChangedCallBack;"
    weak = "Ljava/lang/ref/WeakReference;"
    bitmap = "Landroid/graphics/Bitmap;"
    sensor = root + "data/bean/SensorWallpaperPrams;"
    types = {"handler": handler, "listener": editor[:-1] + "$$ExternalSyntheticLambda0;",
             "editor": editor, "callback": cb, "info": info, "sensorClass": sensor, "result": out,
             "boolean.class": "Z", "int.class": "I", "long.class": "J", "String.class": "Ljava/lang/String;",
             "Application.class": "Landroid/app/Application;", "Integer.class": "Ljava/lang/Integer;",
             "Bitmap.class": bitmap, "pair": pair, "WeakReference.class": weak}
    methods = [
        (base+"WallpaperEditor;", "processWallpaperInfo", "(Landroid/content/Intent;"+weak+")"+info, 0x11),
        (handler[:-1]+"$$ExternalSyntheticLambda2;", "<init>", "(Ljava/util/concurrent/Future;J)V", 0x11001),
        (handler, "segment$lambda$1", "(Ljava/util/concurrent/Future;J)"+out, 0x1a),
        (handler, "segment$lambda$4", "("+out+")V", 0x1a),
        (pair, "getFirst", "()Ljava/lang/Object;", 0x11),
        (pair, "getSecond", "()Ljava/lang/Object;", 0x11)]
    check(base + "EffectsTemplateView;" in db, "template view")
    for owner, name, desc, flags in methods:
        d = db[owner]
        matches = [(a, c) for r, a, c in d.definitions(owner) if r == (owner, name, desc)]
        check(len(matches) == 1 and matches[0][0] == flags, name + " signature")
        if name == "segment$lambda$1":
            code = matches[0][1]
            check(code == 0x54f7c8, "waiter offset")
            units, literal, invoke, mid = unpack_from("<HHHH", d.d, code + 20)
            check((units & 255, literal, invoke & 255) == (0x16, 6000, 0x72), "wait instruction")
            check(d.methods[mid] == ("Ljava/util/concurrent/Future;", "get",
                                      "(JLjava/util/concurrent/TimeUnit;)Ljava/lang/Object;"), "timed Future.get")
            check(d.fields[unpack_from("<H", d.d, code + 18)[0]][1] == "MILLISECONDS", "time unit")
    src = Path(__file__).resolve().parents[1] / "app/src/main/java/dev/depth/extender/Editor.java"
    fields = re.findall(r' = field\((\w+), "([\w$]+)", ([\w.]+), (true|false)\);', src.read_text())
    check(len(fields) >= 25, "incomplete field check")
    for owner, name, typ, shared in fields:
        cls = types[owner]
        check(any(r == (cls, name, types[typ]) and bool(a & 8) == (shared == "true")
                  for r, a, c in db[cls].definitions(cls)), cls + name)
    print("PASS editor digest, four hook targets, Pair getters,", len(fields),
          "fields and original 6000 ms timed Future.get")


def verify_vector(path, module):
    data = path.read_bytes()
    check(sha256(data).hexdigest() ==
          "b75c889406507bae5f5f580efea778df6e2f556944a4bddc9d8f628ea0f3b4fd", "Vector DEX build")
    v = Dex(data)
    api = "Lio/github/libxposed/api/"
    refs = {r for r in module.methods if r[0].startswith(api)}
    defined = {r for c in v.classes if c.startswith(api) for r, _, _ in v.definitions(c)}
    # PackageReadyParam inherits the main package getters from PackageLoadedParam.
    for owner, name, sig in refs:
        declaration = owner
        if owner.endswith("$PackageReadyParam;") and name in {"isFirstPackage", "getApplicationInfo", "getPackageName"}:
            declaration = api + "XposedModuleInterface$PackageLoadedParam;"
        check(owner in v.classes and (declaration, name, sig) in defined,
              "framework method " + name + sig)
    inherited = {"hook", "getApiVersion"}
    life = {"onModuleLoaded", "onPackageReady"}
    found = set()
    for owner, name, sig in module.methods:
        if owner == "Ldev/depth/extender/DepthModule;" and name in inherited | life:
            parent = "XposedInterfaceWrapper;" if name in inherited else "XposedModuleInterface;"
            check((api + parent, name, sig) in defined, "framework base method " + name)
            found.add(name)
    check(found == inherited | life, "incomplete lifecycle references")
    for r in module.fields:
        if r[0].startswith(api):
            check(r in defined, "framework field " + r[1])
    print("PASS Vector DEX hash,", len(refs), "direct method descriptors, inherited API and lifecycle")


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("module", type=Path)
    parser.add_argument("--editor", type=Path)
    parser.add_argument("--vector", type=Path)
    opts = parser.parse_args()
    module = verify_module(opts.module)
    if opts.editor:
        verify_editor(opts.editor)
    if opts.vector:
        verify_vector(opts.vector, module)
