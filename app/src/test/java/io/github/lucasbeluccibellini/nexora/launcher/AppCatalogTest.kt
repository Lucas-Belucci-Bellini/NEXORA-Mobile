package io.github.lucasbeluccibellini.nexora.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppCatalogTest {
    private val apps = listOf("Agenda", "Calculadora", "Calendário", "Câmera", "Google Agenda", "Mapa Local")

    private fun search(query: String) = searchByLabel(apps, query) { it }

    @Test
    fun `busca ignora acento e maiuscula nos dois lados`() {
        assertEquals(listOf("Calendário"), search("CALENDARIO"))
        assertEquals(listOf("Câmera"), search("câm"))
        assertEquals(listOf("Câmera"), search("cam"))
    }

    @Test
    fun `quem comeca com a busca vem antes`() {
        assertEquals(listOf("Agenda", "Google Agenda"), search("agenda"))
        assertEquals(listOf("Calculadora", "Calendário", "Mapa Local"), search("cal"))
    }

    @Test
    fun `busca vazia mostra tudo e busca sem resultado mostra nada`() {
        assertEquals(apps, search("   "))
        assertEquals(emptyList<String>(), search("zzz"))
    }

    @Test
    fun `fixar mantem a ordem e remover tira so o app`() {
        assertEquals(listOf("a", "b"), toggleFavorite(listOf("a"), "b"))
        assertEquals(listOf("a", "c"), toggleFavorite(listOf("a", "b", "c"), "b"))
    }

    @Test
    fun `tela cheia recusa novo app mas ainda remove`() {
        val full = listOf("a", "b", "c", "d", "e")
        assertNull(toggleFavorite(full, "f"))
        assertEquals(listOf("b", "c", "d", "e"), toggleFavorite(full, "a"))
    }
}
