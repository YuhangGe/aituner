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
  --v4-signing-enabled false --out "$release_dir/Tuner-1.0-release.apk" \
  "$release_dir/app-release-unsigned.apk"
"$apksigner" verify "$release_dir/Tuner-1.0-release.apk"

adb install -r "$release_dir/Tuner-1.0-release.apk"
```

## GitHub Actions 与 Releases

[Android build and release](.github/workflows/android.yml) 只在手动运行时启动。打开 **Actions → Android build and release → Run workflow**，将 `release_tag` 留空即可运行单元测试、Lint 和 Release 构建。未签名 APK 可在该次运行的 Artifacts 中下载。[GitHub 手动运行工作流文档](https://docs.github.com/en/actions/how-tos/manage-workflow-runs/manually-run-a-workflow)

### 首次配置

在 GitHub 仓库的 **Settings → Secrets and variables → Actions** 中配置以下仓库 Secrets。[GitHub Actions Secrets 文档](https://docs.github.com/en/actions/how-tos/write-workflows/choose-what-workflows-do/use-secrets)

| Secret | 内容 |
| --- | --- |
| `ANDROID_RELEASE_KEYSTORE_BASE64` | 发布用 PKCS#12 密钥库的 Base64 内容。密钥别名为 `aituner`。 |
| `ANDROID_RELEASE_KEYSTORE_PASSWORD` | 发布密钥库的密码。 |

已有安装需要使用同一发布密钥签名才能覆盖更新。请保留发布密钥及密码的备份。使用已登录的 GitHub CLI 时，可以直接从本地文件写入 Secrets。[GitHub CLI 文档](https://cli.github.com/manual/gh_secret_set)

```sh
signing_dir="$HOME/.android/aituner-release"
base64 < "$signing_dir/release.p12" | tr -d '\n' | gh secret set ANDROID_RELEASE_KEYSTORE_BASE64
tr -d '\r\n' < "$signing_dir/password" | gh secret set ANDROID_RELEASE_KEYSTORE_PASSWORD
```

### 发布一个构建

提交并推送源码、项目文档和工作流后，在要发布的提交上创建标签。

```sh
git tag v1.0-build.1
git push origin v1.0-build.1
```

然后在 GitHub 的 **Run workflow** 表单中填写 `release_tag`，或运行以下命令。工作流会检出该标签对应的源码、构建和签名，再将 `Tuner-1.0-release.apk` 上传到该标签的 GitHub Release。

```sh
gh workflow run android.yml -f release_tag=v1.0-build.1
```

包名为 `com.aituner.app`，当前 Android 显示版本为 `1.0`，内部版本代码为 `7`。连续发布构建时可使用 `v1.0-build.2` 等新标签区分 GitHub Releases。
