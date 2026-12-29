# Third-party software

The [MIT License](LICENSE) covers original Depth Extender code. The upstream components below retain their own copyrights. See [NOTICE](NOTICE).

## Redistributed build inputs

| Component | Provenance and use | License |
|---|---|---|
| libxposed API 102.0.0 | [libxposed contributors](https://github.com/libxposed/api). Unmodified `classes.jar` extracted from the [Maven Central AAR](https://repo.maven.apache.org/maven2/io/github/libxposed/api/102.0.0/api-102.0.0.aar), used only for Java compilation. | [Apache-2.0](app/libs/LICENSE.txt) |
| Gradle Wrapper 8.11.1 | [Gradle authors](https://docs.gradle.org/8.11.1/userguide/gradle_wrapper.html). Original wrapper JAR, script headers and embedded license retained. | [Apache-2.0](app/libs/LICENSE.txt) |

The full libxposed AAR declares `minCompileSdk=37`. The original project consumes only its Java interface JAR with Android 35 stubs. The installed framework supplies the classes at runtime. This approach was checked on the documented Vector build. The AAR and API implementation are absent from the release APK.

| Input | SHA-256 |
|---|---|
| Upstream API AAR | `423484a6e1807e7a423c4b88fcd8176d104318259d91791877fed88fe91479d0` |
| API JAR in `app/libs` | `a515dd7a53cd7a47c05e101dff77d61acb3091a97b20a885b9ea3494412db985` |
| [Wrapper JAR](https://services.gradle.org/distributions/gradle-8.11.1-wrapper.jar.sha256) | `2db75c40782f5e8ba1fc278a5574bab070adccb2d21ca5a6e5ed840888448046` |
| [Gradle binary distribution](https://services.gradle.org/distributions/gradle-8.11.1-bin.zip.sha256) | `f397b287023acdba1e9f6fc5ea72d22dd63669d59ed4a289a29b1a76eee151c6` |

## Resolved separately

Gradle obtains the Android Gradle Plugin 8.9.2 (Apache-2.0), JUnit 4.13.2 (EPL-1.0) and Hamcrest Core 1.3 (BSD-3-Clause) for the build and tests. Their dependencies are recorded in the [verification metadata](gradle/verification-metadata.xml). The Android SDK and JDK are separate prerequisites. The distribution and build toolchains retain their upstream licenses and notices.

The repository contains no Xiaomi APKs, AI models, wallpaper assets, Vector binaries or third-party module packages. Package and class names identify interoperability targets. Xiaomi, Vector, libxposed and HyperUnlocked are independent of this project.
