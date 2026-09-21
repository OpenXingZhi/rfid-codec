package com.xingzhi.rfid

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class HexTest {
    @Test
    fun `round-trips uppercase bytes`() {
        val bytes = byteArrayOf(0x07, 0xC2.toByte(), 0x00)

        assertEquals("07C200", Hex.toHex(bytes))
        assertContentEquals(bytes, Hex.hexToBytes("07C200"))
        assertContentEquals(bytes, Hex.hexToBytes("07 C2 00"))
    }

    @Test
    fun `rejects odd-length input`() {
        assertFailsWith<IllegalArgumentException> {
            Hex.hexToBytes("07C")
        }
    }
}
