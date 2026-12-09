package com.exanthiax.ecominions.core.text

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.yaml.snakeyaml.Yaml

/**
 * eco validates the shipped `lang/english.yml` against the keys in its own `LangYml`
 * class and warns in console for every plugin missing one, so the defaults have
 * to carry them even where EcoMinions never reads them itself.
 */
class LangResourceTest {

    @Test
    @DisplayName("lang yml carries the keys eco requires")
    fun langYmlCarriesKeysEcoRequires() {
        val lang = checkNotNull(javaClass.classLoader.getResourceAsStream("lang/english.yml")).use {
            Yaml().load<Map<String, Any?>>(it)
        }

        val messages = lang["messages"] as? Map<*, *>
        assertTrue(messages != null, "lang/english.yml is missing the messages section")

        for (key in listOf("prefix", "no-permission", "not-player")) {
            assertTrue(messages!!.containsKey(key), "lang/english.yml is missing messages.$key")
        }
    }
}
