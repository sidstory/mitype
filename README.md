# 小爱输入法增强（LSPosed）

适用于 `com.xiaomi.type`，当前定位规则已对照超级小爱输入法 `0.2.1571.b691a20a`（versionCode `21571`）的 DEX 核对。

- 高级材质会开启 `hyper_material_enabled`，调整高级视觉能力标记，并从材质黑名单中移除当前应用。实际渲染效果取决于系统图形能力。
- 圆角开关独立控制键盘面板的圆角渲染。
- 语音开关在 ASR 配置构造时将 extras 中的 `contentModeration` 设为 `false`。当前版本的两类语音请求本身已有这个设置。作用范围仅限该语音参数，常规候选词过滤和服务端审核不在此范围内。
- 设置页使用 [Miuix Compose](https://github.com/compose-miuix-ui/miuix) 的 `MiuixTheme` 和 `SwitchPreference`。
- 「隐藏桌面图标」默认关闭。开启后可在 LSPosed → 模块 → 小爱输入法增强 → 模块设置中重新打开设置页，关闭开关即可恢复桌面图标。桌面启动器可能需要片刻刷新。
- 「重启小爱输入法」仅在点击时通过 `su` 请求 Root 授权。授权后停止当前用户的小爱输入法并重新启动其服务，原先使用其他输入法时保持原选择。无 Root、拒绝授权、等待超过 20 秒或重启失败时自动打开小爱输入法的应用详情页。请点「强行停止」，再点输入框唤起输入法。

## DexKit 定位与版本缓存

输入法首次启动时，模块在 `Application.attach` 后用 DexKit 扫描输入法 APK。材质、圆角和语音共用一次打开的 DexKit 实例。模块校验找到的方法和字段后，在输入法的设备保护存储区 `xiaoaitweaks_dexkit` 中保存版本标识和成员描述符，开机首次解锁前也能读取。

- 版本标识包含输入法的 `versionCode`、`versionName`、`lastUpdateTime`，以及模块版本和缓存格式版本。
- 输入法升级、降级或覆盖安装导致上述标识变化后，下次启动自动忽略旧缓存，重新扫描并一次写入新结果，无需手动清理数据。
- 同版本启动先按描述符校验成员。全部命中时跳过原生库加载和 APK 扫描。某一项失效时只重扫该项，其他功能继续使用有效缓存。
- 若新版特征变化导致无法唯一定位，跳过对应功能，下次启动再试。LSPosed 日志中的 `DexKit scan` 表示触发扫描，`DexKit cache hit` 表示全部命中，`DexKit … failed` 表示对应项未能加载。

## 构建与启用

使用 Android SDK 37 和 JDK 21。安装模块后，在 LSPosed 中启用模块并勾选 `com.xiaomi.type` 作用域。安装模块或修改输入法功能后，在模块设置页点击「重启小爱输入法」。更改桌面图标无需重启输入法。

- 执行 `./gradlew :app:assembleRelease` 构建发布版。有本地签名配置时产物为 `app/build/outputs/apk/release/app-release.apk`。请安全备份项目根目录下的 `.signing/`，其中包含发布密钥和密码，切勿提交到版本库或随 APK 分发。后续更新需使用同一密钥签名。未配置密钥时生成未签名包。
- 执行 `./gradlew :app:assembleDebug :app:testDebugUnitTest` 构建调试版并运行单元测试，产物为 `app/build/outputs/apk/debug/app-debug.apk`。
- Debug 和 Release 的签名不同，切换版本需先卸载原模块，会清除模块设置。

`xposed-stubs` 仅通过 `compileOnly` 提供编译签名，运行时 API 由 LSPosed 提供。读取模块设置需要 LSPosed 支持 `XSharedPreferences`。

## 当前 APK 定位记录

以下名称来自 DEX，仅供核对，运行时由 DexKit 动态定位。

| 功能 | 定位依据 | 0.2.1571 匹配结果 |
| --- | --- | --- |
| 高级材质 | 从包含材质开关和两组包名版本标签的刷新方法追踪调用和字段读取 | `hb.n0.l()`、`l9.e.a(String, boolean)`、`u7.a.a` 以及 `hb.n0` 的 `x`、`y`、`A` |
| 圆角 | 从 `InnerShadowRenderer` 设置圆角着色器参数的方法查找无参布尔调用 | `hb.l3.c()` 调用 `hb.n0.g()` |
| 语音 | 按 `AsrConfig` 字符串、构造器参数和实例 Map 字段定位 | `oc.a.d` |
