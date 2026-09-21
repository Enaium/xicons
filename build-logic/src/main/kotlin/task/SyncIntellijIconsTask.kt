/*
 * Copyright (c) 2026 Enaium
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package task

import com.google.gson.JsonParser
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URLEncoder
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Downloads every SVG icon of every set listed in the JetBrains icon gallery
 * (https://intellij-icons.jetbrains.design, Apache 2.0) into
 * `<outputDir>/<libName>/`.
 *
 * The gallery publishes one file per icon (`icons/<set>/<section>/<name>.svg`)
 * plus an optional `_dark` variant (data.json `dark`/`variants`); the site's
 * ZIP download is assembled client-side, so files are fetched individually.
 * Section paths are flattened into camel-cased names because the per-file
 * generators consume a flat directory per library.
 *
 * @author Enaium
 */
abstract class SyncIntellijIconsTask : DefaultTask() {

    /** Library directory name created inside [outputDir] (used as package name). */
    @get:Input
    abstract val libName: Property<String>

    /** Root directory receiving `<libName>/` with the downloaded SVGs. */
    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun execute() {
        val libDir = File(outputDir.get().asFile, libName.get())

        val sets = loadSets()
        // Icons are grouped by the first letter of their set name (AllIcons -> a,
        // KotlinBaseResourcesIcons -> k): the group tells you what is inside, and
        // every group lands in its own module so that no single module has to
        // compile the whole gallery.
        val jobs = ArrayList<Pair<String, File>>()
        val used = HashMap<String, String>()
        // A couple of entries normalize to the same identifier (e.g. the
        // "Apache Phoenix" wordmark vs. the apachePhoenix icon); suffix the
        // later ones so every icon keeps its own file.
        fun uniqueName(candidate: String, source: String): String {
            var name = candidate
            var index = 2
            while (used.putIfAbsent(name, source) != null) {
                name = candidate + index
                index++
            }
            return name
        }

        for (entry in sets) {
            val setName = entry.get("set").asString
            val group = letterGroup(setName)
            // Icons of the main set keep their plain name; the other sets are
            // prefixed so equal icon names cannot collide in one flat library.
            val prefix = if (setName == MAIN_SET) "" else sanitizeSet(setName)
            for (icon in entry.get("icons")?.asJsonArray ?: continue) {
                val iconObject = icon.asJsonObject
                if (iconObject.get("kind")?.asString != "svg") continue
                val section = iconObject.get("section")?.asString.orEmpty()
                val name = iconObject.get("name").asString
                val dark = iconObject.get("dark")?.asBoolean ?: false
                val variants = iconObject.get("variants")?.asInt ?: 1
                val base = uniqueName(prefix + flatName(section, name), "$setName/$section/$name")
                // Icons are spread over several output roots: every part keeps the
                // library directory name, so the generated package is identical in
                // all of them while each module stays small enough to compile.
                val part = File(outputDir.get().asFile, "$group/${libName.get()}")
                if (!dark || variants > 1) {
                    jobs.add(url(setName, section, name, "") to File(part, "$base.svg"))
                }
                if (dark) {
                    jobs.add(url(setName, section, name, "_dark") to File(part, "${base}Dark.svg"))
                }
            }
        }

        logger.lifecycle("Downloading ${jobs.size} IntelliJ icons (all sets) into ${outputDir.get().asFile}")
        val pool = Executors.newFixedThreadPool(24)
        val failed = ArrayList<String>()
        try {
            jobs.forEach { (url, file) ->
                pool.submit {
                    if (file.exists()) return@submit
                    try {
                        val bytes = stripDoctype(fetch(url))
                        synchronized(this) {
                            file.parentFile.mkdirs()
                            file.writeBytes(bytes)
                        }
                    } catch (e: HttpStatusException) {
                        // A few data.json entries reference an unpublished
                        // asset (dark-only icons); skip those.
                        synchronized(failed) { failed.add("${e.status} $url") }
                    } catch (e: Exception) {
                        synchronized(failed) { failed.add("$url: ${e.message}") }
                    }
                }
            }
        } finally {
            pool.shutdown()
            pool.awaitTermination(30, TimeUnit.MINUTES)
        }

        val downloaded = outputDir.get().asFile.listFiles().orEmpty().filter { it.isDirectory }.sumOf { group ->
            File(group, libName.get()).listFiles { f -> f.extension == "svg" }?.size ?: 0
        }
        logger.lifecycle("IntelliJ icons ready: $downloaded files in ${outputDir.get().asFile.path}/<group>/${libName.get()}/")
        // Only unpublished assets may fail; download failures abort the build
        // so a partial icon set is never silently generated.
        val unexpected = failed.filterNot { it.startsWith("404") }
        check(unexpected.isEmpty()) { "failed to download ${unexpected.size} icons:\n" + unexpected.joinToString("\n") }
        failed.forEach { logger.info("skipped unpublished icon: $it") }
    }

    /**
     * Downloads and parses `data.json`. Truncated responses (the gallery
     * occasionally closes the connection early, which used to surface as a
     * Gson `EOFException`) and transient failures are retried.
     */
    private fun loadSets() = withRetry("$BASE/data.json") {
        JsonParser.parseString(download("$BASE/data.json").decodeToString()).asJsonArray
            .map { it.asJsonObject }
    }

    /**
     * Removes a legacy `<!DOCTYPE ...>` prolog. Some sets (the rebranding
     * logos, a few React Buddy icons) ship the SVG 1.1 DTD reference, which the
     * XML parser rejects outright (`disallow-doctype-decl`). None of those files
     * use DTD entities, so dropping the declaration keeps them parseable.
     */
    private fun stripDoctype(bytes: ByteArray): ByteArray {
        val text = String(bytes, Charsets.ISO_8859_1)
        val start = text.indexOf("<!DOCTYPE")
        if (start < 0) return bytes
        var inSubset = false
        var end = -1
        for (i in start until text.length) {
            when (text[i]) {
                '[' -> inSubset = true
                ']' -> inSubset = false
                '>' -> if (!inSubset) {
                    end = i
                    break
                }
            }
        }
        if (end < 0) return bytes
        return (text.substring(0, start) + text.substring(end + 1)).toByteArray(Charsets.ISO_8859_1)
    }

    /** Downloads [url] in one attempt, retrying only through [withRetry]. */
    private fun fetch(url: String): ByteArray = withRetry(url) { download(url) }

    private fun download(url: String): ByteArray {
        val conn = URI(url).toURL().openConnection() as HttpURLConnection
        conn.connectTimeout = CONNECT_TIMEOUT_MS
        conn.readTimeout = READ_TIMEOUT_MS
        try {
            val status = conn.responseCode
            if (status !in 200..299) throw HttpStatusException(status)
            val bytes = conn.inputStream.use { it.readBytes() }
            // A response that ends before its advertised length is not parsed:
            // it is retried instead.
            val expected = conn.contentLengthLong
            if (expected >= 0 && bytes.size.toLong() != expected) {
                throw IOException("$url: truncated response, ${bytes.size} of $expected bytes")
            }
            return bytes
        } finally {
            conn.disconnect()
        }
    }

    private fun <T> withRetry(url: String, block: () -> T): T {
        var last: Exception? = null
        for (attempt in 1..ATTEMPTS) {
            try {
                return block()
            } catch (e: HttpStatusException) {
                // 4xx is permanent (the gallery has no such asset); 5xx is worth another try.
                if (e.status < 500) throw e
                last = e
            } catch (e: Exception) {
                last = e
            }
            if (attempt < ATTEMPTS) {
                logger.lifecycle("Retrying $url (attempt ${attempt + 1}/$ATTEMPTS): ${last?.message}")
                Thread.sleep(RETRY_DELAY_MS * attempt)
            }
        }
        throw IOException("failed to download $url after $ATTEMPTS attempts", last)
    }

    /** Non-2xx response; 404 means the gallery entry has no published asset. */
    private class HttpStatusException(val status: Int) : IOException("HTTP $status")

    private fun url(set: String, section: String, name: String, suffix: String): String {
        val sec = if (section.isEmpty()) "" else "/" + section.split("/").joinToString("/") { encode(it) }
        return "$BASE/icons/${encode(set)}$sec/${encode(name)}$suffix.svg"
    }

    /** Set name turned into an identifier prefix, e.g. `NetIcons126` -> `NetIcons126`. */
    private fun sanitizeSet(set: String): String = set.filter { it.isLetterOrDigit() }

    private fun encode(part: String): String = URLEncoder.encode(part, Charsets.UTF_8).replace("+", "%20")

    private fun flatName(section: String, name: String): String {
        val joined = (section.split('/', '_', '-', ' ') + name.split('_', '-', ' '))
            .filter { it.isNotEmpty() }
            .joinToString("") { part -> part.replaceFirstChar { it.uppercase() } }
        // keep names valid identifiers (@size suffixes are dropped entirely)
        return joined.filter { it.isLetterOrDigit() }
    }

    /** First letter of a set name, or `other` when it does not start with one. */
    private fun letterGroup(setName: String): String =
        setName.firstOrNull()?.lowercaseChar()?.takeIf { it.isLetter() }?.toString() ?: "other"

    private companion object {
        const val BASE = "https://intellij-icons.jetbrains.design"


        /** Set whose icons keep their plain name (the IntelliJ Platform set). */
        const val MAIN_SET = "AllIcons"
        const val CONNECT_TIMEOUT_MS = 30_000
        const val READ_TIMEOUT_MS = 60_000
        const val ATTEMPTS = 4
        const val RETRY_DELAY_MS = 1_000L
    }
}
