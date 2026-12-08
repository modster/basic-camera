package com.example

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DesignGuidelinesTest {
    private val res = File("src/main/res")
    private val design = File("../DESIGN.md").readText()

    private fun palette(): List<String> =
        Regex("`(#[0-9A-Fa-f]{6})`").findAll(design).map { it.groupValues[1].uppercase() }.toList()

    @Test
    fun launcherUsesDocumentedPalette() {
        val colors = palette()
        val files = listOf("ic_launcher_foreground.xml", "ic_launcher_background.xml")
        for (name in files) {
            val used = Regex("#([0-9A-Fa-f]{6})").findAll(File(res, "drawable/$name").readText())
            for (m in used) assertTrue("$name uses undocumented color ${m.value}", m.value.uppercase() in colors)
        }
    }

    @Test
    fun adaptiveIconsHaveMonochromeAndNoRasterLayers() {
        for (name in listOf("ic_launcher.xml", "ic_launcher_round.xml")) {
            val xml = File(res, "mipmap-anydpi-v26/$name").readText()
            assertTrue("$name needs a monochrome layer", "<monochrome" in xml)
        }
        val raster = File(res, "drawable").listFiles().orEmpty()
            .filter { it.extension in setOf("jpg", "jpeg", "png", "webp") }
        assertTrue("raster drawables found: $raster", raster.isEmpty())
        assertFalse(File(res, "drawable/ic_launcher_foreground.xml").readText().contains("@drawable/optic"))
    }
}
