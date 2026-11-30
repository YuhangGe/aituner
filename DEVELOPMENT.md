# 开发与发布

调音器使用 Kotlin、Jetpack Compose 和 Material 3。

## 本地构建

设备需要 Android 7.0（API 24）或以上。开发环境使用 JDK 21 和 Android SDK Platform 37.1。Gradle 版本由仓库中的 Wrapper 管理。

在 Android Studio 中打开仓库根目录，或在命令行设置 `ANDROID_HOME` 并运行以下命令。签名时使用 Android SDK Build Tools 37.0.0。

```sh
sdkmanager 'platforms;android-37.1' 'build-tools;36.0.0' 'build-tools;37.0.0'
./gradlew testDebugUnitTest lintDebug assembleRelease
```

Gradle 生成的未签名 APK 位于 `app/build/outputs/apk/release/app-release-unsigned.apk`。可用当前的发布密钥在本地签名并安装。

```sh
signing_dir="$HOME/.android/aituner-release"
release_dir=app/build/outputs/apk/release
apksigner="$ANDROID_HOME/build-tools/37.0.0/apksigner"

"$apksigner" sign --ks "$signing_dir/release.p12" --ks-type PKCS12 \
  --ks-key-alias aituner --ks-pass "file:$signing_dir/password" \
  --v4-signing-enabled false --out "$release_dir/Tuner-1.0-universal.apk" \
  "$release_dir/app-release-unsigned.apk"
"$apksigner" verify "$release_dir/Tuner-1.0-universal.apk"

adb install -r "$release_dir/Tuner-1.0-universal.apk"
```

## 手动发布 GitHub Release

推送构建对应的源码提交后，在 GitHub 的 **Releases → Draft a new release** 中为该提交创建或选择标签，附上本地签名生成的 `Tuner-1.0-universal.apk`，然后发布。已有安装需要使用同一发布密钥签名才能覆盖更新。

包名为 `com.aituner.app`，当前 Android 显示版本为 `1.0`，内部版本代码为 `7`。连续发布构建时可使用 `v1.0-build.2` 等新标签区分 GitHub Releases。
