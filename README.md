# Native-LicenseSystem

一套完整的软件授权保护方案，包含卡密生成器（桌面端 + 安卓端）和卡密验证模块（dex），实现一机一码的软件授权管理。

## 功能特性

### 一机一码
- 设备码基于设备固定特征（ANDROID_ID、硬件指纹、型号、序列号等）哈希生成
- 16 位 Base36 编码（大写字母 + 数字组合）
- 同一设备固定不变，换设备即失效

### 6 种卡密算法
- **2 种格式**：纯数字 / 大写字母+数字组合
- **3 种长度**：10 位 / 16 位 / 32 位
- 每种组合使用独立的 HMAC 算法（MD5 / SHA1 / SHA256）
- 设备码指纹嵌入卡密 + 完整设备码参与校验，双重绑定防伪造

## 界面预览

<p align="center">
  <img src="images/卡密生成器UI.jpg" width="400" alt="卡密生成器">
  <img src="images/卡密界面UI.jpg" width="400" alt="验证界面">
</p>



### 7 种卡类型
| 卡类型 | 有效期 |
|--------|--------|
| 日卡 | 1 天 |
| 周卡 | 7 天 |
| 月卡 | 30 天 |
| 季卡 | 90 天 |
| 半年卡 | 180 天 |
| 年卡 | 365 天 |
| 终身卡 | 永久有效 |

### 其他特性
- 密钥自动保存，避免重复输入
- 验证 dex 注入目标 APK 后替换原入口为卡密验证界面
- 验证成功后自动跳转原软件入口
- 激活信息持久化存储，有效期内启动自动通过
- 验证界面自动读取目标软件应用名称

## 项目结构

```
Native-LicenseSystem/
├── 01卡密生成器源码/          # 安卓端卡密生成器（Android APK）
│   ├── app/
│   │   ├── src/main/
│   │   │   ├── java/com/license/generator/
│   │   │   │   ├── core/          # 卡密生成核心逻辑
│   │   │   │   ├── util/          # 加密工具类
│   │   │   │   └── MainActivity.java
│   │   │   ├── res/                # 资源文件
│   │   │   └── AndroidManifest.xml
│   │   └── build.gradle
│   ├── gradle/
│   ├── build.gradle
│   ├── settings.gradle
│   ├── gradlew
│   └── gradlew.bat
├── 02-验证Dex源码/             # 卡密验证模块（dex）
│   ├── src/com/license/verify2/
│   │   ├── CryptoUtil.java       # 加密工具（HMAC/MD5/Base36/设备码生成）
│   │   ├── LicenseVerify.java    # 验证核心逻辑
│   │   ├── VerifyActivity.java   # 验证界面
│   │   ├── VerifyResult.java     # 验证结果封装
│   │   ├── CardType.java         # 卡类型枚举
│   │   ├── CardFormat.java       # 卡密格式枚举
│   │   └── CardLength.java       # 卡密长度枚举
│   └── build-dex.bat             # 编译脚本
├── 03-桌面生成器源码/           # 桌面端卡密生成器（Java Swing）
│   ├── src/com/license/
│   │   ├── core/                 # 卡密生成核心逻辑
│   │   ├── ui/                   # Swing 界面
│   │   ├── util/                 # 加密工具类
│   │   ├── Main.java
│   │   └── SelfTest.java
│   └── build.bat                 # 编译脚本
├── .gitignore
└── README.md
```

## 快速开始

### 桌面端卡密生成器

**环境要求**：JDK 17+

```bash
cd 03-桌面生成器源码
# 编译
javac -encoding UTF-8 -d out -sourcepath src src/com/license/Main.java
# 运行
java -cp out com.license.Main
```

或直接双击 `build.bat` 编译打包为可运行 jar。

### 安卓端卡密生成器

**环境要求**：Android Studio + JDK 17 + Android SDK

```bash
cd 01卡密生成器源码
./gradlew assembleDebug
```

APK 输出路径：`app/build/outputs/apk/debug/app-debug.apk`

### 卡密验证 dex

**环境要求**：JDK 17 + Android SDK（build-tools）

修改 `build-dex.bat` 中的 SDK 路径，然后双击运行：

```bash
cd 02-验证Dex源码
build-dex.bat
```

输出：`LicenseVerifyV3.dex`

## 使用流程

```
1. 目标设备安装注入验证 dex 的 APK
   ↓
2. 验证界面自动显示该设备的 16 位设备码（带复制按钮）
   ↓
3. 复制设备码，在卡密生成器（桌面/安卓）中粘贴
   ↓
4. 选择卡类型、卡密格式、长度，输入密钥，生成卡密
   ↓
5. 将卡密输入目标设备的验证界面
   ↓
6. 验证通过 → 跳转原软件入口
   ↓
7. 有效期内再次启动自动通过，到期或换设备需重新激活
```

## 卡密结构说明

卡密由以下部分组成（不同格式长度各段位数不同）：

| 段 | 说明 |
|----|------|
| 类型位 | 标识卡类型（日卡/周卡/月卡等） |
| 设备指纹 | 设备码的哈希短码，实现设备绑定 |
| 时间/随机 | 生成时间戳或随机串，防止重放 |
| 校验码 | HMAC 校验码，防止伪造篡改 |

验证时同时校验设备指纹匹配 + HMAC 校验码匹配，任一不通过即验证失败。

## 技术栈

- **语言**：Java
- **桌面端**：Java Swing
- **安卓端**：Android SDK / Gradle
- **验证模块**：Android SDK / d8
- **加密算法**：HMAC-MD5 / HMAC-SHA1 / HMAC-SHA256 / MD5
- **编码**：Base36

## 许可证

本项目仅供学习交流使用，请勿用于非法用途。
