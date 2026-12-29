# Build and verify

The public build produces an unsigned Android application with package `dev.depth.extender`. No phone, framework installation, signing material or editor APK is needed.

| Tool | Version or setting |
|---|---|
| Java | JDK 17 with `java` and `javac` on PATH |
| Android SDK | Platform 35 and Build Tools 35.0.0, with `ANDROID_HOME` pointing at the SDK |
| Gradle | 8.11.1 through the included wrapper |
| Android Gradle Plugin | 8.9.2 |
| Python | 3.10 or later, standard library |
| Windows helpers | PowerShell 7 and `python` on PATH |

The Android project compiles against SDK 35 and declares minimum and target SDK 35. The module's [runtime guards](compatibility.md) require Android 16, SDK 36. The compile-only API is described in the [dependency notes](../THIRD-PARTY.md).

## Build a checkout

Run from the project root. Install the Android SDK components and accept their licenses first. The initial build needs network access to obtain the Gradle distribution and dependencies.

```sh
sdkmanager "platforms;android-35" "build-tools;35.0.0"
python3 -I -B tools/check_inputs.py
./gradlew --no-daemon --dependency-verification strict clean :app:testReleaseUnitTest :app:lintRelease :app:assembleRelease
apk=app/build/outputs/apk/release/app-release-unsigned.apk
python3 -I -B tools/verify.py "$apk"
"$ANDROID_HOME/build-tools/35.0.0/zipalign" -c -P 16 4 "$apk"
```

On Windows use `.\Build.ps1`. With the wrapper and dependencies cached, use `.\Build.ps1 -Offline`. To additionally check the original prerelease, supply `-VerifySignedApk` and an absolute path to the downloaded APK. This checks its fixed digest, Android signature and structure.

The test report is under `app/build/reports/tests/testReleaseUnitTest/` and lint writes to `app/build/reports/`. The unsigned artifact cannot be installed as distributed. Keep signing off CI. A different key cannot update an existing official installation. The signed release and local builds can have different signing blocks and source-control metadata.

## Timing harness

On Windows run `.\Test-Timing.ps1`. On Linux or macOS use the commands below. Allow about 35 seconds. Six simulated tasks run concurrently. The last producer finishes after the 30-second consumer deadline.

```sh
mkdir -p build/timing
javac -encoding UTF-8 -d build/timing app/src/main/java/dev/depth/extender/WaitFuture.java tools/WallClock.java
java -cp build/timing dev.depth.extender.WallClock
```

## What the checks cover

- [Input checks](../tools/check_inputs.py) compare the two repository JARs and wrapper settings with recorded SHA-256 values. The wrapper checks its distribution download. Gradle verifies resolved artifacts and metadata using [the checksum inventory](../gradle/verification-metadata.xml).
- The [workflow](../.github/workflows/build.yml) validates the wrapper independently, runs tests and lint, checks APK structure, alignment and manifest, and retains only the unsigned build for seven days. It has read-only repository permission and no publication step.
- [Structural verification](../tools/verify.py) reads the APK and DEX locally. Optionally pass `--editor /path/to/editor.apk --vector /path/to/vector.dex` after the module path to check the exact supported editor and runtime binaries. These private inputs stay outside Git. An ABI match still needs runtime testing.

When a checksum fails, stop and review the artifact origin. Confirm updates against upstream releases in a separate branch before changing any pins. Never regenerate the entire inventory just to silence a failure. [Testing methodology](testing.md)
