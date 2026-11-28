# XIcons

[English](README.md) | [中文](README_zh.md)

XIcons is a powerful Java icon library collection that provides Java implementations of multiple popular icon libraries, supporting both Swing and JavaFX UI frameworks.

## ✨ Features

- 🎨 **Multiple Icon Library Support**: Includes popular icon libraries such as Fluent, Antd, Carbon, Font Awesome, Ionicons, Material Design, Tabler, Remix Icon, IntelliJ, and more
- 🖥️ **Dual Framework Support**: Supports both Swing and JavaFX applications

## 📚 Supported Icon Libraries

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
- [Remix Icon](https://www.npmjs.com/package/remixicon) (~1,600 base icons, Apache 2.0)
- Line and Fill variants

### IntelliJ Icons
- The [JetBrains IntelliJ icon gallery](https://intellij-icons.jetbrains.design) (~21,600 icons)
- Light and dark variants, colors kept from the source SVGs

## 🖼️ Preview

![swing](https://s2.loli.net/2025/08/14/9RU1BfotKdzZbNS.png)
![jfx](https://s2.loli.net/2025/08/14/NCuav8jVyzsGoLl.png)

## 📦 Installation

You need to use the corresponding icon classifier:

- `all` - All Icons
- `antd` - Ant Design Icons
- `carbon` - Carbon Icons
- `fa` - Font Awesome Icons
- `fluent` - Fluent Icons
- `ionicons4` - Ionicons 4
- `ionicons5` - Ionicons 5
- `material` - Material Design Icons
- `tabler` - Tabler Icons
- `remix` - Remix Icons

### Maven

Add the following dependencies to your `pom.xml` file:

#### Swing Version
```xml
<dependency>
    <groupId>cn.enaium.xicons</groupId>
    <artifactId>xicons-swing</artifactId>
    <version>1.0.3</version>
    <classifier>fluent</classifier>
</dependency>
```

#### JavaFX Version
```xml
<dependency>
    <groupId>cn.enaium.xicons</groupId>
    <artifactId>xicons-jfx</artifactId>
    <version>1.0.3</version>
    <classifier>fluent</classifier>
</dependency>
```

### Gradle

Add the following dependencies to your `build.gradle` file:

#### Swing Version
```gradle
implementation 'cn.enaium.xicons:xicons-swing:1.0.3:fluent'
```

#### JavaFX Version
```gradle
implementation 'cn.enaium.xicons:xicons-jfx:1.0.3:fluent'
```

Or in Kotlin DSL (`build.gradle.kts`):

#### Swing Version
```kotlin
implementation("cn.enaium.xicons:xicons-swing:1.0.3:fluent")
```

#### JavaFX Version
```kotlin
implementation("cn.enaium.xicons:xicons-jfx:1.0.3:fluent")
```

## 🧩 Kotlin Multiplatform Support

XIcons also supports Kotlin Multiplatform projects. You can add the following dependency in your `build.gradle.kts`:

```kotlin
kotlin {
    sourceSets {
        val commonMain by getting {
            dependencies {
                implementation("cn.enaium.xicons:xicons-compose-fluent:1.0.3")
                implementation("cn.enaium.xicons:xicons-compose-intellij:1.0.3")
            }
        }
    }
}
```

### ImGui (imgui-kmp)

XIcons provides KMP icon modules built on [imgui-kmp](https://github.com/Enaium/imgui-kmp), split per icon library. Each library module depends on `xicons-imgui-core` (the rendering core):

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

Available modules: `xicons-imgui-antd`, `xicons-imgui-carbon`, `xicons-imgui-fa`, `xicons-imgui-fluent`, `xicons-imgui-ionicons4`, `xicons-imgui-ionicons5`, `xicons-imgui-material`, `xicons-imgui-tabler`, `xicons-imgui-remix`, `xicons-imgui-intellij`.

```kotlin
import cn.enaium.xicons.imgui.icons.fluent.AnimalDogFilled
import cn.enaium.xicons.imgui.icons.fluent.AnimalDog

// Draw at current ImGui cursor (like ImGui.text) — no position/size needed
AnimalDogFilled.draw()

// Draw at a specific position
AnimalDog.draw(ImVec2(x, y), 32f)

// Draw centered
AnimalDog.drawCentered(ImVec2(cx, cy), 32f)

// Each icon is a top-level val — only used icons survive shrinking
```

### IntelliJ Icons

`xicons-imgui-intellij`, `xicons-compose-intellij` and the Swing/JavaFX `:intellij` artifacts carry the
[JetBrains IntelliJ icon set](https://intellij-icons.jetbrains.design) (Apache 2.0), about 21,600 icons.
Unlike the other libraries these icons keep their SVG colors (light and dark variants are separate
icons, dark ones suffixed with `Dark`). Icons come from the icon gallery: the `syncIntellijIcons` task
downloads them into the build directory before generation, so the first build needs network access.

The gallery is generated in groups - one per first letter of the icon set name, so that no single
Kotlin module has to compile 20k+ files - and the modules above re-export every group. A single
dependency is therefore enough, and all icons share the
`cn.enaium.xicons.<framework>.icons.intellij` package.

## 💻 Usage

### In Swing Applications

```java
import cn.enaium.xicons.swing.icons.FluentIcons;
import javax.swing.*;

// Using Regular icons
JLabel label = new JLabel(FluentIcons.Regular.AnimalDog);

// Using Filled icons
JButton button = new JButton(FluentIcons.Filled.AnimalDog);
```

### In JavaFX Applications

```java
import cn.enaium.xicons.jfx.icons.FluentIcons;
import javafx.scene.control.Label;

// Using Regular icons
Label label = new Label("Dog", FluentIcons.Regular.AnimalDog);

// Using Filled icons
Button button = new Button("Dog", FluentIcons.Filled.AnimalDog);
```

### In Kotlin Multiplatform Applications

```kotlin
import cn.enaium.xicons.compose.FluentIcons
import cn.enaium.xicons.compose.fluent.AnimalDog

// Using Regular icons
Icon(FluentIcons.Regular.AnimalDog, contentDescription = null)

// Using Filled icons
Icon(FluentIcons.Filled.AnimalDog, contentDescription = null)
```

## 🙏 Acknowledgments

Thanks to the following open-source projects for providing icon resources:

- [Fluent Icons](https://github.com/microsoft/fluentui-system-icons)
- [Ant Design Icons](https://github.com/ant-design/ant-design-icons)
- [Carbon Icons](https://github.com/carbon-design-system/carbon-icons)
- [Font Awesome](https://fontawesome.com/)
- [Ionicons](https://ionic.io/ionicons)
- [Material Design Icons](https://material.io/icons)
- [Tabler Icons](https://tabler-icons.io/)

---

⭐ If this project helps you, please give it a star!
