package dev.omalauncher.widgets

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class StoreOriginTest {
    @Test
    fun acceptsCatalogAndAssetPaths() {
        for (path in listOf("ru/index.json", "themes.json", "apps/account/hello-world/app.owl", "panels/account/example/screens/2/Tokyo-night.webp")) {
            assertEquals(Market.BASE + path, Market.catalogUrl(path))
        }
    }

    @Test
    fun rejectsUrlsAndPathsOutsideTheStore() {
        for (path in listOf("", "/index.json", "../index.json", "apps/../index.json", "%2e%2e/index.json", "index.json?query=x", "https://example.test/entry.owl")) {
            assertThrows(IllegalArgumentException::class.java) { Market.catalogUrl(path) }
        }
    }
}
