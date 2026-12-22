package com.chethan616.clearpdf.books

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BookProgressTest {

    @Test
    fun stableKeyIsDeterministic() {
        val uri = "content://provider/document/123"

        assertEquals(BookProgress.stableKey(uri), BookProgress.stableKey(uri))
    }

    @Test
    fun stableKeyIsSha256Hex() {
        val key = BookProgress.stableKey("content://provider/document/123")

        assertEquals(64, key.length)
        assertTrue(key.all { it in '0'..'9' || it in 'a'..'f' })
    }

    @Test
    fun differentUrisHaveDifferentKeys() {
        assertNotEquals(
            BookProgress.stableKey("content://provider/document/123"),
            BookProgress.stableKey("content://provider/document/456"),
        )
    }
}
