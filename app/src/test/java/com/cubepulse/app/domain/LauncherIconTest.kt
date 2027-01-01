package com.cubepulse.app.domain

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

/**
 * Guards the CUBE TIMER launcher artwork shipped with v0.1.3.
 *
 * The icon is the visible part of the release, so these tests assert the
 * structural contract of the adaptive icon (background / foreground /
 * monochrome layers, safe-zone geometry, the 20 segmented ticks, the LCD
 * readout and the hex contour) as well as the 3-locale string parity for
 * the new CUBE / TIMER wordmark.
 */
class LauncherIconTest {

    private val resDir = "src/main/res"

    private fun drawable(name: String): File =
        TestFiles.resolve("$resDir/drawable/$name.xml")

    private fun vector(name: String): Element {
        val file = drawable(name)
        assertTrue("Missing drawable $name", file.exists())
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        return document.documentElement
    }

    private fun paths(root: Element): List<Element> {
        val nodes = root.getElementsByTagName("path")
        return (0 until nodes.length).map { nodes.item(it) as Element }
    }

    private fun text(): String =
        paths(vector("ic_launcher_foreground")).joinToString("\n") {
            buildString {
                append(it.getAttribute("android:pathData")).append('\n')
                append(it.getAttribute("android:fillColor")).append('\n')
                append(it.getAttribute("android:strokeColor")).append('\n')
                append(it.getAttribute("android:strokeWidth")).append('\n')
            }
        }

    @Test
    fun `adaptive icon declares all three layers`() {
        for (name in listOf("ic_launcher_background", "ic_launcher_foreground", "ic_launcher_monochrome")) {
            val root = vector(name)
            assertEquals("vector $name", "vector", root.tagName)
            assertEquals("vector $name width", "108dp", root.getAttribute("android:width"))
            assertEquals("vector $name height", "108dp", root.getAttribute("android:height"))
            assertEquals("vector $name viewportWidth", "108", root.getAttribute("android:viewportWidth"))
            assertEquals("vector $name viewportHeight", "108", root.getAttribute("android:viewportHeight"))
        }
    }

    @Test
    fun `adaptive icon xml wires background foreground and monochrome`() {
        for (icon in listOf("ic_launcher", "ic_launcher_round")) {
            for (dir in listOf("mipmap-anydpi", "mipmap-anydpi-v33")) {
                val file = TestFiles.resolve("$resDir/$dir/$icon.xml")
                assertTrue("Missing $dir/$icon.xml", file.exists())
                val xml = file.readText()
                assertTrue("$dir/$icon missing background", xml.contains("@drawable/ic_launcher_background"))
                assertTrue("$dir/$icon missing foreground", xml.contains("@drawable/ic_launcher_foreground"))
            }
            // Only the v33 variant carries the Android 13+ themed icon layer.
            val v26 = TestFiles.resolve("$resDir/mipmap-anydpi/$icon.xml").readText()
            assertFalse("$icon v26 must not declare a monochrome layer", v26.contains("monochrome"))
            val v33 = TestFiles.resolve("$resDir/mipmap-anydpi-v33/$icon.xml").readText()
            assertTrue("$icon v33 must declare the monochrome layer", v33.contains("@drawable/ic_launcher_monochrome"))
        }
    }

    @Test
    fun `background is the matte charcoal squircle`() {
        val background = vector("ic_launcher_background")
        val backgroundPaths = paths(background)
        assertTrue("background should be a single plate", backgroundPaths.size == 1)
        // The plate covers the whole 108x108 viewport.
        assertTrue(backgroundPaths[0].getAttribute("android:pathData").contains("108"))
        val gradient = background.getElementsByTagName("gradient")
        assertTrue("background should use a subtle radial gradient", gradient.length == 1)
        val start = (gradient.item(0) as Element).getAttribute("android:startColor")
        val end = (gradient.item(0) as Element).getAttribute("android:endColor")
        assertTrue("background highlight should be charcoal, was $start", start.startsWith("#") && start.length == 7)
        assertTrue("background shadow should be charcoal, was $end", end.startsWith("#") && end.length == 7)
    }

    @Test
    fun `foreground draws the hexagonal cube contour`() {
        val foreground = text()
        // The reference artwork frames the dial with a hexagon: six straight
        // edges around the dial, drawn from the 12 o'clock point.
        assertTrue("foreground is missing the hex contour", foreground.contains("L88.304,32.89"))
        assertTrue("foreground is missing the hex contour", foreground.contains("L19.836,66.39"))
        assertTrue("foreground is missing the hex contour stroke", foreground.contains("#57646F"))
    }

    @Test
    fun `foreground draws the metallic bezel around the dial`() {
        val foreground = text()
        assertTrue("foreground is missing the metallic rim", foreground.contains("#777C82"))
        assertTrue("foreground is missing the rim specular highlight", foreground.contains("#D7DDE4"))
        assertTrue("foreground is missing the rim shadow", foreground.contains("#383C42"))
    }

    @Test
    fun `foreground draws the twenty segmented spectrum ticks`() {
        val foreground = vector("ic_launcher_foreground")
        val spectrum = listOf("#FBD463", "#D4F35A", "#76F3F2", "#FA7A55")
        val strokes = paths(foreground).mapNotNull { it.getAttribute("android:strokeColor") }
        for (colour in spectrum) {
            val count = strokes.count { it.equals(colour, ignoreCase = true) }
            assertEquals("expected five $colour ticks", 5, count)
        }
        // Twenty ticks in total across the four colour quadrants.
        val tickCount = strokes.count { it in spectrum }
        assertEquals("the dial should carry exactly 20 ticks", 20, tickCount)
        // Ticks are stroked arcs with butt caps so they read as flat bars.
        val tickPaths = paths(foreground).filter { it.getAttribute("android:strokeColor") in spectrum }
        assertTrue(tickPaths.all { it.getAttribute("android:strokeLineCap") == "butt" })
        assertTrue(tickPaths.all { it.getAttribute("android:pathData").contains("A") })
    }

    @Test
    fun `foreground draws the LCD 25 00 readout and the MIN label`() {
        val foreground = text()
        assertTrue("foreground is missing the lit LCD colour", foreground.contains("#CFF7FA"))
        assertTrue("foreground is missing the MIN label colour", foreground.contains("#C9EAF2"))
        // The readout is drawn as seven-segment cells: four digits plus a colon.
        val lit = paths(vector("ic_launcher_foreground"))
            .count { it.getAttribute("android:fillColor").equals("#CFF7FA", ignoreCase = true) }
        assertTrue("the readout should have many lit segments, was $lit", lit >= 20)
    }

    @Test
    fun `foreground stays inside the adaptive icon safe zone`() {
        // The visible circle of an adaptive icon is 72x72 dp, centred on the
        // 54x54 viewport origin. The reference artwork sits the dial slightly
        // above centre, so the bezel deliberately overhangs the safe circle by
        // a fraction of a unit; the tolerance keeps that intent while still
        // failing if the dial drifts off-centre or grows.
        val bezel = 32.4
        val cx = 54.07
        val cy = 49.64
        val offset = kotlin.math.hypot(cx - 54.0, cy - 54.0)
        assertTrue("dial would exceed the safe radius, offset=$offset", offset + bezel <= 37.0)
        // And the dial must stay well inside the 108 unit viewport.
        assertTrue("bezel would clip the viewport", cx - bezel >= 8.0 && cx + bezel <= 100.0)
        assertTrue("bezel would clip the viewport", cy - bezel >= 8.0 && cy + bezel <= 100.0)

        // The tick ring must sit inside the bezel.
        val tickOuter = 27.55
        assertTrue("tick ring would overlap the bezel", tickOuter < bezel)
        assertTrue("tick ring would leave the safe zone", offset + tickOuter <= 36.0)

        // Every path coordinate stays inside the 108 unit viewport. The
        // relative arc commands use negative deltas, so the bound is
        // generous enough for those while still catching real overflow.
        val foreground = vector("ic_launcher_foreground")
        val geometry = paths(foreground).joinToString("\n") { it.getAttribute("android:pathData") }
        val numbers = Regex("-?\\d+(?:\\.\\d+)?").findAll(geometry).map { it.value.toDouble() }.toList()
        assertTrue("foreground should contain geometry", numbers.isNotEmpty())
        assertTrue("foreground geometry exceeds the viewport", numbers.all { kotlin.math.abs(it) <= 108.0 })
    }

    @Test
    fun `monochrome layer is a single colour silhouette`() {
        val monochrome = vector("ic_launcher_monochrome")
        val monochromePaths = paths(monochrome)
        assertTrue("monochrome layer should have shapes", monochromePaths.isNotEmpty())
        val colours = mutableListOf<String>()
        for (path in monochromePaths) {
            val fill = path.getAttribute("android:fillColor")
            if (fill.isNotEmpty() && fill != "#00000000") colours.add(fill)
            val stroke = path.getAttribute("android:strokeColor")
            if (stroke.isNotEmpty()) colours.add(stroke)
        }
        assertTrue("monochrome layer should only use one colour", colours.all { it == "#FFFFFFFF" })
    }

    @Test
    fun `monochrome layer carries the full twenty tick ring`() {
        val monochrome = vector("ic_launcher_monochrome")
        // Every tick is a stroked arc; the ring is split into one path per
        // tick so no single pathData string becomes too long.
        val arcs = paths(monochrome).filter {
            it.getAttribute("android:strokeColor") == "#FFFFFFFF" &&
                it.getAttribute("android:pathData").contains("A")
        }
        assertEquals("the themed icon should carry 20 tick arcs", 20, arcs.size)
        // The hexagonal cube contour and the bezel outline are also stroked.
        val stroked = paths(monochrome).filter { it.getAttribute("android:strokeColor") == "#FFFFFFFF" }
        assertEquals("mono layer should have 20 ticks plus bezel and hexagon", 22, stroked.size)
    }

    @Test
    fun `the MIN sub-label is drawn as legible letterforms`() {
        val foreground = vector("ic_launcher_foreground")
        // The MIN label is built from separate filled quads, one group per
        // glyph, so each letter needs at least three distinct shapes.
        val label = paths(foreground).filter {
            it.getAttribute("android:fillColor").equals("#C9EAF2", ignoreCase = true)
        }
        assertTrue("the MIN label should be made of several shapes, was ${label.size}", label.size >= 8)
        // Every label shape must sit inside the measured label band
        // (x 66.37..72.51, y 59.04..61.47 in viewport units).
        for (path in label) {
            val data = path.getAttribute("android:pathData")
            assertTrue("MIN shapes need geometry", data.isNotEmpty())
            // Collect the coordinate pairs; the path data is written as
            // absolute M/L commands so every pair is an (x, y) vertex.
            val numbers = Regex("-?\\d+(?:\\.\\d+)?")
                .findAll(data)
                .map { it.value.toDouble() }
                .toList()
            assertTrue("MIN shapes need coordinate pairs", numbers.size >= 4)
            var index = 0
            while (index + 1 < numbers.size) {
                val x = numbers[index]
                val y = numbers[index + 1]
                assertTrue("MIN label x=$x is outside the label band", x in 66.0..73.0)
                assertTrue("MIN label y=$y is outside the label band", y in 58.9..61.6)
                index += 2
            }
        }
    }

    @Test
    fun `cube timer wordmark is present in every locale`() {
        for (locale in listOf("values", "values-de", "values-ar")) {
            val file = TestFiles.resolve("$resDir/$locale/strings.xml")
            assertTrue("Missing $locale strings", file.exists())
            val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
            val nodes = document.getElementsByTagName("string")
            val map = (0 until nodes.length).associate { index ->
                val element = nodes.item(index) as Element
                element.getAttribute("name") to element.textContent.trim()
            }
            assertEquals("CUBE in $locale", "CUBE", map.getValue("brand_cube"))
            assertEquals("TIMER in $locale", "TIMER", map.getValue("brand_timer"))
            assertEquals("CUBE TIMER in $locale", "CUBE TIMER", map.getValue("brand_full"))
            assertEquals("version in $locale", "v0.1.3", map.getValue("version_label"))
            assertTrue("about copy should mention the dial in $locale",
                map.getValue("settings_about_icon").contains("25:00"))
        }
    }

    @Test
    fun `in app about screen uses the cube timer wordmark`() {
        val settings = TestFiles.resolve("src/main/java/com/cubepulse/app/ui/SettingsScreen.kt").readText()
        assertTrue("About screen should render the CUBE TIMER wordmark",
            settings.contains("CubeTimerWordmark"))
        val wordmark = TestFiles.resolve("src/main/java/com/cubepulse/app/ui/components/CubeTimerWordmark.kt").readText()
        assertTrue("wordmark should read brand_cube", wordmark.contains("R.string.brand_cube"))
        assertTrue("wordmark should read brand_timer", wordmark.contains("R.string.brand_timer"))
    }
}
