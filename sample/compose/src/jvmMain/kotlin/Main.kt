import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import java.io.File
import java.util.jar.JarFile

/**
 * @author Enaium
 */
public fun main() {
    val iconSets = buildIconSets()
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "XIcons KMP",
        ) {
            App(iconSets)
        }
    }
}

/**
 * Discovers icons by scanning the generated classes on the classpath.
 *
 * Compose icons are extension properties on the per-style objects
 * (`AntdIcons.Filled.AccountBookFilled`), so they are not members of those
 * objects; each one compiles to a static getter taking the style object in
 * its own file class. No generated `all` lists exist, so unused icons stay
 * prunable while the sample still finds them at runtime.
 */
private fun buildIconSets(): List<IconSet> {
    val libs = listOf("antd", "carbon", "fa", "fluent", "ionicons4", "ionicons5", "material", "tabler", "intellij")
    val classNames = scanClassNames("cn/enaium/xicons/compose/icons")
    val sets = mutableListOf<IconSet>()

    for (lib in libs) {
        val prefix = "cn.enaium.xicons.compose.icons.$lib."
        val byStyle = LinkedHashMap<Class<*>, MutableList<Pair<String, ImageVector>>>()
        for (className in classNames.filter { it.startsWith(prefix) && !it.contains('$') }.sorted()) {
            val iconName = className.substringAfterLast('.').removeSuffix("Kt")
            val getter = try {
                Class.forName(className).methods.firstOrNull { method ->
                    method.parameterCount == 1 && method.returnType == ImageVector::class.java
                }
            } catch (e: Throwable) {
                null
            } ?: continue
            val styleClass = getter.parameterTypes[0]
            val styleInstance = try {
                styleClass.getDeclaredField("INSTANCE").get(null)
            } catch (e: Throwable) {
                continue
            }
            val icon = try {
                getter.invoke(null, styleInstance) as? ImageVector
            } catch (e: Throwable) {
                null
            } ?: continue
            byStyle.getOrPut(styleClass) { mutableListOf() }.add(iconName to icon)
        }
        for ((styleClass, icons) in byStyle) {
            val style = styleClass.simpleName
            val title = lib.replaceFirstChar { it.uppercase() }
            sets.add(IconSet("$title $style", icons))
        }
    }
    return sets
}

/** Enumerates class names under [pkgPath] from every classpath entry. */
private fun scanClassNames(pkgPath: String): List<String> {
    val found = LinkedHashSet<String>()
    val cp = System.getProperty("java.class.path").split(File.pathSeparator)
    for (entry in cp) {
        val f = File(entry)
        if (f.isDirectory) {
            val root = f.toPath()
            java.nio.file.Files.walk(root).use { stream ->
                stream.filter { it.toString().endsWith(".class") && it.toString().contains(pkgPath) }
                    .forEach { p ->
                        val rel = root.relativize(p).toString().removeSuffix(".class")
                            .replace(File.separatorChar, '.')
                        found.add(rel)
                    }
            }
        } else if (f.isFile && f.name.endsWith(".jar")) {
            try {
                JarFile(f).use { jar ->
                    jar.entries().asSequence()
                        .filter { it.name.startsWith("$pkgPath/") && it.name.endsWith(".class") }
                        .forEach { found.add(it.name.removeSuffix(".class").replace('/', '.')) }
                }
            } catch (e: Exception) {
                // unreadable jar: skip
            }
        }
    }
    return found.toList()
}
