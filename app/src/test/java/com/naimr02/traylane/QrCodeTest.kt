package com.naimr02.traylane

import com.naimr02.traylane.web.MAX_QR_BYTES
import com.naimr02.traylane.web.qrModules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class QrCodeTest {

    @Test
    fun matchesACodeMadeByAnotherEncoder() {
        // Made with python-qrcode 8.3.1: version 3, error correction M, byte mode.
        val expected = """
            #######.##.##..##...#.#######
            #.....#...#####.#.....#.....#
            #.###.#.##.##.#######.#.###.#
            #.###.#..#.##.#..#..#.#.###.#
            #.###.#...######.#..#.#.###.#
            #.....#.###.#..#......#.....#
            #######.#.#.#.#.#.#.#.#######
            ...........##.###............
            #.#...##.######..##....#..#.#
            .#.###...#.####..#.#.##....##
            .#..#.###.###..#...##.#.###.#
            .#.###.###...#...#.#..#......
            ..#.#.#.####.#.###...##.....#
            .#.###...####...#..#.##...###
            ..#.#.#..#...##.######.#.#..#
            .#.#....#.##..###.#....##....
            .#...####..#.##..###.###.#..#
            ...###.###...##..###..#..####
            #####.#...#.#..#...##..#....#
            ..#..#...##..#...#.#..#......
            ##..###..#.#.#.###.#######.#.
            ........####....#..##...###.#
            #######.##.#.##.###.#.#.#...#
            #.....#..##.#.###.#.#...#....
            #.###.#..#...##..########..#.
            #.###.#..#...##..##.#..##..#.
            #.###.#.#..###.#.......##.###
            #.....#..#.#..#..#..#..#.....
            #######.#..#.#.###.##.##....#
        """.trimIndent()

        val actual = qrModules("http://192.168.1.20:8080")
            .joinToString("\n") { row -> row.joinToString("") { if (it) "#" else "." } }

        assertEquals(expected, actual)
    }

    @Test
    fun holdsTheLongestAddressAndRefusesMoreThanFits() {
        qrModules("http://255.255.255.255:65535")
        qrModules("a".repeat(MAX_QR_BYTES))
        assertThrows(IllegalArgumentException::class.java) { qrModules("a".repeat(MAX_QR_BYTES + 1)) }
    }
}
