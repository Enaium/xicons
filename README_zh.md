# XIcons

[English](README.md) | [中文](README_zh.md)

XIcons 是一个强大的 Java 图标库集合，提供了多个流行的图标库的 Java 实现，支持 Swing 和 JavaFX 两种 UI 框架。

## ✨ 特性

- 🎨 **多图标库支持**
- 🧩 **Kotlin Multiplatform 支持**: Compose 与 ImGui(imgui-kmp)模块：包含 Fluent、Antd、Carbon、Font Awesome、Ionicons、Material Design、Tabler 等流行图标库
- 🖥️ **双框架支持**：同时支持 Swing 和 JavaFX 应用程序

## 📚 支持的图标库

### Fluent Icons
- Regular Icons
- Filled Icons

### Ant Design Icons
- Filled Icons
- Outlined Icons
- Twotone Icons

### Carbon Icons
- Default Icons
- Filled Icons
- Round Icons

### Font Awesome Icons
- Default Icons
- Regular Icons

### Ionicons
- Ionicons 4 Default Icons
- Ionicons 5 Default Icons
- Ionicons 5 Sharp Icons

### Material Design Icons
- Filled Icons
- Outlined Icons
- Round Icons
- Sharp Icons
- Twotone Icons

### Tabler Icons
- Default Icons
- Filled Icons
- Sharp Icons

### Remix Icons
- [Remix Icon](https://www.npmjs.com/package/remixicon)(约 1,600 个基础图标,Apache 2.0)
- Line 与 Fill 两种变体

### IntelliJ Icons
- [JetBrains IntelliJ 图标库](https://intellij-icons.jetbrains.design)(约 21,600 个图标)
- 明暗两套变体,保留源 SVG 的颜色

## 🖼️ 效果

![swing](https://s2.loli.net/2025/08/14/9RU1BfotKdzZbNS.png)
![jfx](https://s2.loli.net/2025/08/14/NCuav8jVyzsGoLl.png)

## 📦 安装

需要使用对应图标的classifier

- `all` - 全部图标
- `antd` - Ant Design
- `carbon` - Carbon
- `fa` - Font Awesome Icons
- `fluent` - Fluent Icons
- `ionicons4` - Ionicons 4
- `ionicons5` - Ionicons 5
- `material` - Material Design Icons
- `tabler` - Tabler Icons
- `remix` - Remix Icon

### Maven

在您的 `pom.xml` 文件中添加以下依赖：

#### Swing 版本
```xml
<dependency>
    <groupId>cn.enaium.xicons</groupId>
    <artifactId>xicons-swing</artifactId>
    <version>1.0.3</version>
    <classifier>fluent</classifier>
</dependency>
```

#### JavaFX 版本
```xml
<dependency>
    <groupId>cn.enaium.xicons</groupId>
    <artifactId>xicons-jfx</artifactId>
    <version>1.0.3</version>
    <classifier>fluent</classifier>
</dependency>
```

### Gradle

在您的 `build.gradle` 文件中添加以下依赖：

#### Swing 版本
```gradle
implementation 'cn.enaium.xicons:xicons-swing:1.0.3:fluent'
```

#### JavaFX 版本
```gradle
implementation 'cn.enaium.xicons:xicons-jfx:1.0.3:fluent'
```

或者在 Kotlin DSL (`build.gradle.kts`) 中：

#### Swing 版本
```kotlin
implementation("cn.enaium.xicons:xicons-swing:1.0.3:fluent")
```

#### JavaFX 版本
```kotlin
implementation("cn.enaium.xicons:xicons-jfx:1.0.3:fluent")
```

## 🧩 Kotlin Multiplatform 支持

XIcons 也支持 Kotlin Multiplatform 项目。您可以在 `build.gradle.kts` 中添加如下依赖：

```kotlin
kotlin {
    sourceSets {
        val commonMain by getting {
            dependencies {
                implementation("cn.enaium.xicons:xicons-compose-fluent:1.0.3")
            }
        }
    }
}
```

### ImGui (imgui-kmp)

XIcons 提供基于 [imgui-kmp](https://github.com/Enaium/imgui-kmp) 的 KMP 图标模块，按图标库拆分，每个模块依赖 `xicons-imgui-core`(渲染核心)与对应图标数据：

```kotlin
kotlin {
    sourceSets {
        val commonMain by getting {
            dependencies {
                implementation("cn.enaium.xicons:xicons-imgui-material:1.0.3")
                implementation("cn.enaium.xicons:xicons-imgui-tabler:1.0.3")
                implementation("cn.enaium.imgui:imgui-kmp:1.0.16")
            }
        }
    }
}
```

可用模块：`xicons-imgui-antd`、`xicons-imgui-carbon`、`xicons-imgui-fa`、`xicons-imgui-fluent`、`xicons-imgui-ionicons4`、`xicons-imgui-ionicons5`、`xicons-imgui-material`、`xicons-imgui-tabler`、`xicons-imgui-remix`、`xicons-imgui-intellij`。

```kotlin
import cn.enaium.xicons.imgui.icons.fluent.AnimalDogFilled
import cn.enaium.xicons.imgui.icons.fluent.AnimalDog

// 在 ImGui 光标处绘制(与 ImGui.text 一致),无需位置与尺寸
AnimalDogFilled.draw()

// 在指定位置绘制
AnimalDog.draw(ImVec2(x, y), 32f)

// 居中绘制
AnimalDog.drawCentered(ImVec2(cx, cy), 32f)

// 每个图标都是顶层 val —— 未使用的图标会被裁剪掉
```

### IntelliJ 图标

`xicons-imgui-intellij`、`xicons-compose-intellij` 以及 Swing/JavaFX 的 `:intellij` 产物包含
[JetBrains IntelliJ 图标集](https://intellij-icons.jetbrains.design)(Apache 2.0),约 21,600 个图标。
与其它库不同,这些图标保留源 SVG 的颜色(明暗为两个独立图标,暗色以 `Dark` 结尾)。图标来自官方图库:
`syncIntellijIcons` 任务会在生成前把它们下载到构建目录,因此首次构建需要网络。

图库按**图标集名称首字母**分组生成(避免单个 Kotlin 模块编译两万多个文件),上面的模块会把所有分组
重导出,因此只需一个依赖,所有图标共用 `cn.enaium.xicons.<框架>.icons.intellij` 包。

## 💻 使用方法

```java
import cn.enaium.xicons.swing.icons.FluentIcons;
import javax.swing.*;

// 使用 Regular 图标
JLabel label = new JLabel(FluentIcons.Regular.AnimalDog);

// 使用 Filled 图标
JButton button = new JButton(FluentIcons.Filled.AnimalDog);
```

### 在 JavaFX 应用中使用

```java
import cn.enaium.xicons.jfx.icons.FluentIcons;
import javafx.scene.control.Label;

// 使用 Regular 图标
Label label = new Label("Dog", FluentIcons.Regular.AnimalDog);

// 使用 Filled 图标
Button button = new Button("Dog", FluentIcons.Filled.AnimalDog);
```

### 在 Kotlin Multiplatform 应用中使用

```kotlin
import cn.enaium.xicons.compose.FluentIcons
import cn.enaium.xicons.compose.fluent.AnimalDog

// 使用 Regular 图标
Icon(FluentIcons.Regular.AnimalDog, contentDescription = null)

// 使用 Filled 图标
Icon(FluentIcons.Filled.AnimalDog, contentDescription = null)
```

## 🙏 致谢

感谢以下开源项目提供的图标资源：

- [Fluent Icons](https://github.com/microsoft/fluentui-system-icons)
- [Ant Design Icons](https://github.com/ant-design/ant-design-icons)
- [Carbon Icons](https://github.com/carbon-design-system/carbon-icons)
- [Font Awesome](https://fontawesome.com/)
- [Ionicons](https://ionic.io/ionicons)
- [Material Design Icons](https://material.io/icons)
- [Tabler Icons](https://tabler-icons.io/)

---

⭐ 如果这个项目对你有帮助，请给它一个星标！
