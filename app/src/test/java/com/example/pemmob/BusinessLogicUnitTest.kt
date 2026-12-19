package com.example.pemmob

import com.example.pemmob.controller.ChatController
import com.example.pemmob.controller.FirebaseHelper
import com.example.pemmob.controller.ServisController
import com.example.pemmob.controller.WifiController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BusinessLogicUnitTest {

    @Test
    fun sha256_producesConsistent64HexHash() {
        val hash1 = FirebaseHelper.sha256("rahasia123")
        val hash2 = FirebaseHelper.sha256("rahasia123")
        val hashOther = FirebaseHelper.sha256("rahasia124")

        assertEquals(64, hash1.length)
        assertEquals(hash1, hash2)
        assertNotEquals(hash1, hashOther)
    }

    @Test
    fun wifiController_calculatePrice_matchesPackages() {
        val wifi = WifiController()
        assertEquals(225000, wifi.calculatePrice("Paket Starter 30 Mbps"))
        assertEquals(325000, wifi.calculatePrice("Paket Fast 50 Mbps"))
        assertEquals(525000, wifi.calculatePrice("Paket Ultra 100 Mbps"))
        assertEquals(150000, wifi.calculatePrice("10 Mbps"))
        assertEquals(250000, wifi.calculatePrice("20 Mbps"))
        assertEquals(325000, wifi.calculatePrice("Paket Tidak Dikenal"))
    }

    @Test
    fun wifiController_getSpeedAndMbps_matchesPackages() {
        val wifi = WifiController()
        assertEquals("30 Mbps", wifi.getSpeed("Starter"))
        assertEquals("50 Mbps", wifi.getSpeed("Fast"))
        assertEquals("100 Mbps", wifi.getSpeed("Ultra"))
        assertEquals(30, wifi.getSpeedMbps("Starter"))
        assertEquals(50, wifi.getSpeedMbps("Fast"))
        assertEquals(100, wifi.getSpeedMbps("Ultra"))
    }

    @Test
    fun chatController_generateRoomId_isOrderIndependent() {
        val chat = ChatController()
        val roomAB = chat.generateRoomId("U002", "T001")
        val roomBA = chat.generateRoomId("T001", "U002")

        assertEquals("T001_U002", roomAB)
        assertEquals(roomAB, roomBA)
    }

    @Test
    fun servisKomputer_displayStatusAndCompletion_worksCorrectly() {
        val defaultServis = ServisController.ServisKomputer()
        assertEquals("Tiket Diterima", defaultServis.getDisplayStatus())
        assertFalse(defaultServis.isSelesai())

        val doneServis = ServisController.ServisKomputer(statusServis = "Selesai")
        assertEquals("Selesai", doneServis.getDisplayStatus())
        assertTrue(doneServis.isSelesai())

        val legacyCompleted = ServisController.ServisKomputer(status = "Completed")
        assertEquals("Completed", legacyCompleted.getDisplayStatus())
        assertTrue(legacyCompleted.isSelesai())
    }
}

