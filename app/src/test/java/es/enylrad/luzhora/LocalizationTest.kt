package es.enylrad.luzhora

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** Verifies every translatable string key exists in EN (`values`), ES (`values-es`), and CA (`values-ca`). */
class LocalizationTest {

    @Test
    fun `all translatable string keys match across en, es, and ca`() {
        val repoRoot = findRepoRoot()
        val moduleResDirs = listOf(
            File(repoRoot, "app/src/main/res"),
            File(repoRoot, "core/designsystem/src/main/res"),
            File(repoRoot, "core/notifications/src/main/res"),
            File(repoRoot, "feature/history/src/main/res"),
            File(repoRoot, "feature/home/src/main/res"),
            File(repoRoot, "feature/settings/src/main/res"),
        )

        var checkedFiles = 0
        for (resDir in moduleResDirs) {
            val defaultDir = File(resDir, "values")
            if (!defaultDir.isDirectory) continue

            val stringFiles = defaultDir.listFiles { file ->
                file.isFile && (file.name == "strings.xml" || file.name == "channels.xml")
            }.orEmpty()

            for (defaultFile in stringFiles) {
                val expectedKeys = parseTranslatableStringKeys(defaultFile)
                if (expectedKeys.isEmpty()) continue
                checkedFiles++

                for (locale in listOf("es", "ca")) {
                    val localizedFile = File(resDir, "values-$locale/${defaultFile.name}")
                    assertTrue(
                        "Missing localized file: ${localizedFile.relativeTo(repoRoot)}",
                        localizedFile.isFile,
                    )
                    val localizedKeys = parseTranslatableStringKeys(localizedFile)
                    assertEquals(
                        "Key mismatch in ${localizedFile.relativeTo(repoRoot)}",
                        expectedKeys,
                        localizedKeys,
                    )
                }
            }
        }
        assertTrue("Expected to check at least one string resource file", checkedFiles > 0)
    }

    private fun parseTranslatableStringKeys(xmlFile: File): Set<String> {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(xmlFile)
        val nodes = document.getElementsByTagName("string")
        val keys = linkedSetOf<String>()
        for (i in 0 until nodes.length) {
            val element = nodes.item(i) as Element
            if (element.getAttribute("translatable") == "false") continue
            keys.add(element.getAttribute("name"))
        }
        return keys
    }

    private fun findRepoRoot(): File {
        var current: File? = File(System.getProperty("user.dir") ?: ".").canonicalFile
        while (current != null) {
            if (File(current, "settings.gradle.kts").isFile) return current
            current = current.parentFile
        }
        error("Could not locate repository root containing settings.gradle.kts")
    }
}
