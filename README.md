# XIcons

Icon library collection for JVM desktop and Kotlin Multiplatform UIs. The same icon sets are generated
as ready-to-use components for **Swing**, **JavaFX**, **Compose Multiplatform** and **ImGui**
(imgui-kmp), with no SVG parsing or tessellation at runtime: filled shapes are pre-triangulated (holes,
concave outlines and nested contours included), stroke widths scale with the icon size, and unused icons
are removed by the shrinker.

## 🎨 Included Icons

More than **46,400 icons** from ten open-source icon sets:

| Icon set | Styles | Icons | Upstream |
| --- | --- | ---: | --- |
| Ant Design Icons | Filled, Outlined, Twotone | 789 | [ant-design/ant-design-icons](https://github.com/ant-design/ant-design-icons) |
| Carbon Icons | Default, Filled | 1,897 | [carbon-design-system/carbon-icons](https://github.com/carbon-design-system/carbon-icons) |
| Font Awesome | Solid, Regular, Brands | 1,607 | [fontawesome.com](https://fontawesome.com/) |
| Fluent Icons | Filled, Regular (24 px) | 3,207 | [microsoft/fluentui-system-icons](https://github.com/microsoft/fluentui-system-icons) |
| Ionicons 4 | Default | 696 | [ionic-team/ionicons](https://github.com/ionic-team/ionicons) |
| Ionicons 5 | Default, Sharp | 1,332 | [ionic-team/ionicons](https://github.com/ionic-team/ionicons) |
| Material Symbols | Filled, Outlined, Round, Sharp, Twotone | 10,515 | [Google Material Symbols](https://fonts.google.com/icons) |
| Tabler Icons | Outline | 1,518 | [tabler/tabler-icons](https://github.com/tabler/tabler-icons) |
| Remix Icon | Line, Fill, logos | 3,229 | [Remix-Design/RemixIcon](https://github.com/Remix-Design/RemixIcon) |
| IntelliJ Icons | Light and dark, source colors | 21,636 | [intellij-icons.jetbrains.design](https://intellij-icons.jetbrains.design) |

Every icon set keeps its upstream license.

### IntelliJ Icons

The IntelliJ gallery keeps its SVG colors, and light and dark variants are separate icons (dark ones
suffixed with `Dark`). The `syncIntellijIcons` task downloads the gallery into the build directory, so
the first build needs network access. Its icons are generated in letter groups — one Kotlin module per
letter — so that no single module has to compile 20k+ files; the published modules re-export every
group, so a single dependency is enough.

## 🖥️ Supported UI Frameworks

### Swing — `xicons-swing`

Every icon is a `javax.swing.Icon` in `cn.enaium.xicons.swing.icons.<library>`.

```java
import cn.enaium.xicons.swing.icons.material.SearchOutlined;
import javax.swing.JLabel;
import javax.swing.SwingConstants;

SearchOutlined icon = new SearchOutlined();
icon.setWidth(32);
icon.setHeight(32);
icon.setColor(java.awt.Color.GRAY);

JLabel label = new JLabel("Search", icon, SwingConstants.CENTER);
```

### JavaFX — `xicons-jfx`

Every icon is a `javafx.scene.Group` in `cn.enaium.xicons.jfx.icons.<library>`.

```java
import cn.enaium.xicons.jfx.icons.material.SearchOutlined;
import javafx.scene.control.Label;
import javafx.scene.paint.Color;

SearchOutlined icon = new SearchOutlined();
icon.setWidth(32);
icon.setHeight(32);
icon.setColor(Color.web("#1677ff"));

Label label = new Label("Search", icon);
```

### Compose Multiplatform — `xicons-compose-<library>`

Every icon is an `ImageVector`. The style moves from the icon name into the collection object, so
`SearchOutlined` becomes `MaterialIcons.Outlined.Search`:

```kotlin
import androidx.compose.material3.Icon
import cn.enaium.xicons.compose.icons.MaterialIcons
import cn.enaium.xicons.compose.icons.material.Search

Icon(MaterialIcons.Outlined.Search, contentDescription = null)
```

### ImGui (imgui-kmp) — `xicons-imgui-<library>`

Every icon is a top-level `val` of type `cn.enaium.xicons.imgui.Icon`. Geometry is triangulated once on
the first draw and cached, so later frames only emit triangles.

```kotlin
import cn.enaium.xicons.imgui.icons.material.SearchOutlined
import cn.enaium.xicons.imgui.drawCentered
import cn.enaium.imgui.ImVec2

SearchOutlined.draw()                        // current cursor, 24 px
SearchOutlined.draw(ImVec2(x, y), 32f)       // top-left corner
SearchOutlined.drawCentered(ImVec2(cx, cy))  // centered on a point
```

## 🖼️ Preview

![swing](https://s2.loli.net/2025/08/14/9RU1BfotKdzZbNS.png)
![jfx](https://s2.loli.net/2025/08/14/NCuav8jVyzsGoLl.png)

## 📦 Installation

Artifacts are published to Maven Central under `cn.enaium.xicons`, version `1.0.3`.

### Swing and JavaFX

`xicons-swing` and `xicons-jfx` ship one classifier per icon set — use the ones you need, or `all` for
everything:

`all`, `antd`, `carbon`, `fa`, `fluent`, `ionicons4`, `ionicons5`, `material`, `tabler`, `remix`, `intellij`

```kotlin
implementation("cn.enaium.xicons:xicons-swing:1.0.3:material")
implementation("cn.enaium.xicons:xicons-jfx:1.0.3:material")
```

```xml
<dependency>
    <groupId>cn.enaium.xicons</groupId>
    <artifactId>xicons-swing</artifactId>
    <version>1.0.3</version>
    <classifier>material</classifier>
</dependency>
```

### Compose Multiplatform and ImGui

Each icon set is its own module. Compose modules only need the Compose runtime already in your project.
ImGui modules need the rendering core and `imgui-kmp` on the compile classpath as well:

```kotlin
implementation("cn.enaium.xicons:xicons-compose-material:1.0.3")

implementation("cn.enaium.xicons:xicons-imgui-core:1.0.3")
implementation("cn.enaium.xicons:xicons-imgui-material:1.0.3")
implementation("cn.enaium.imgui:imgui-kmp:1.0.16")
```

`xicons-compose-<library>` and `xicons-imgui-<library>` exist for every icon set:
`antd`, `carbon`, `fa`, `fluent`, `ionicons4`, `ionicons5`, `material`, `tabler`, `remix`, `intellij`.

## 📄 License

The project itself is MIT licensed (see [LICENSE](LICENSE)); every bundled icon set keeps the license of
its upstream project, linked in the table above.

⭐ If this project helps you, please give it a star!
