## ClashForAndroid

<sub>来自 [MetaCubeX/ClashMetaForAndroid](https://github.com/MetaCubeX/ClashMetaForAndroid) 源码，在此基础上二次开发。</sub>

### Feature

- 订阅与配置管理：支持从 URL、文件、二维码或剪贴板导入配置，支持多配置切换
- 策略组与节点：支持策略组切换、节点延迟测试
- 分流模式：规则 / 全局 / 直连模式切换，支持覆写设置（通用、DNS）
- 自定义直连规则（覆写 → 通用）：支持 `DOMAIN`、`DOMAIN-SUFFIX`、`IP-CIDR` 规则，匹配的流量强制直连
  - 支持批量粘贴，可直接粘贴 YAML 规则列表项（如 `- DOMAIN-SUFFIX,example.com,DIRECT`）
  - 仅在运行时临时生成配置，不修改订阅原始文件
- 访问控制：按应用设置代理或直连
- 网络设置：TUN 栈模式等
- 请求日志：查看连接请求与运行日志

### Requirement

- Android 5.0+ (minimum)
- Android 7.0+ (recommend)
- `armeabi-v7a` , `arm64-v8a`, `x86` or `x86_64` Architecture

### Build

1. Update submodules

   ```bash
   git submodule update --init --recursive
   ```

2. Install **OpenJDK 11**, **Android SDK**, **CMake** and **Golang**

3. Create `local.properties` in project root with

   ```properties
   sdk.dir=/path/to/android-sdk
   ```

4. (Optional) Custom app package name. Add the following configuration to `local.properties`.

   ```properties
   # config your ownn applicationId, or it will be 'com.github.metacubex.clash'
   custom.application.id=com.my.compile.clash
   # remove application id suffix, or the applicaion id will be 'com.github.metacubex.clash.alpha'
   remove.suffix=true
   ```

5. Create `signing.properties` in project root with

   ```properties
   keystore.path=/path/to/keystore/file
   keystore.password=<key store password>
   key.alias=<key alias>
   key.password=<key password>
   ```

6. Build

   ```bash
   ./gradlew app:assembleAlphaRelease
   ```

### Automation

APP package name is `com.github.metacubex.clash.meta`

- Toggle service status
  - Send intent to activity `com.github.kr328.clash.ExternalControlActivity` with action `com.github.metacubex.clash.meta.action.TOGGLE_CLASH`
- Start service
  - Send intent to activity `com.github.kr328.clash.ExternalControlActivity` with action `com.github.metacubex.clash.meta.action.START_CLASH`
- Stop service
  - Send intent to activity `com.github.kr328.clash.ExternalControlActivity` with action `com.github.metacubex.clash.meta.action.STOP_CLASH`
- Import a profile
  - URL Scheme `clash://install-config?url=<encoded URI>` or `clashmeta://install-config?url=<encoded URI>`
