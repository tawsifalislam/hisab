package com.hisab.app.util

import com.hisab.app.data.local.entity.Customer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BengaliVoiceParserTest {
    @Test
    fun `preferred baki parses name village product and amount`() {
        val draft = BengaliVoiceParser.parseDashboardCommand(
            "করিম বড়লোই বিস্কুট দশ টাকা",
            preferredAction = DashboardVoiceAction.BAKI
        )

        assertEquals(DashboardVoiceAction.BAKI, draft.action)
        assertEquals("করিম", draft.name)
        assertEquals("বড়লোই", draft.village)
        assertEquals("বিস্কুট", draft.product)
        assertEquals(10.0, draft.amount)
    }

    @Test
    fun `duplicate words and repeated phrase are normalized`() {
        val draft = BengaliVoiceParser.parseDashboardCommand(
            "করিম বড়লোই বড়লোই বিস্কুট দশ টাকা বিস্কুট দশ টাকা",
            preferredAction = DashboardVoiceAction.BAKI
        )

        assertEquals(DashboardVoiceAction.BAKI, draft.action)
        assertEquals("করিম", draft.name)
        assertEquals("বড়লোই", draft.village)
        assertEquals("বিস্কুট", draft.product)
        assertEquals(10.0, draft.amount)
    }

    @Test
    fun `duplicate village phrase leaves amount empty and incomplete draft`() {
        val draft = BengaliVoiceParser.parseDashboardCommand(
            "করিম বড় লই বড় লই",
            preferredAction = DashboardVoiceAction.BAKI
        )

        assertEquals("করিম", draft.name)
        assertEquals("বড় লই", draft.village)
        assertNull(draft.amount)
    }

    @Test
    fun `consecutive duplicate name is removed`() {
        val draft = BengaliVoiceParser.parseDashboardCommand(
            "করিম করিম",
            preferredAction = DashboardVoiceAction.BAKI
        )

        assertEquals("করিম", draft.name)
        assertNull(draft.amount)
    }

    @Test
    fun `explicit numeric baki parses as before`() {
        val draft = BengaliVoiceParser.parseDashboardCommand("রহিম ৫০০ টাকা বাকি")

        assertEquals(DashboardVoiceAction.BAKI, draft.action)
        assertEquals("রহিম", draft.name)
        assertEquals(500.0, draft.amount)
    }

    @Test
    fun `baki joma type word wins and parses payment`() {
        val draft = BengaliVoiceParser.parseDashboardCommand(
            "বাকি জমা করিম ৩০০ টাকা",
            knownCustomers = listOf(
                Customer(id = 1, name = "করিম", phone = "", village = "")
            )
        )

        assertEquals(DashboardVoiceAction.BAKI_JOMA, draft.action)
        assertEquals("করিম", draft.name)
        assertEquals(300.0, draft.amount)
    }

    @Test
    fun `baki joma with no saved customer still parses name`() {
        val draft = BengaliVoiceParser.parseDashboardCommand("বাকি জমা করিম ৩০০ টাকা")

        assertEquals(DashboardVoiceAction.BAKI_JOMA, draft.action)
        assertEquals("করিম", draft.name)
        assertEquals(300.0, draft.amount)
    }

    @Test
    fun `gram label assigns village and never leaks village into product`() {
        val draft = BengaliVoiceParser.parseDashboardCommand(
            "করিম গ্রাম বড়লই দশ টাকা",
            preferredAction = DashboardVoiceAction.BAKI
        )
        assertEquals("করিম", draft.name)
        assertEquals("বড়লই", draft.village)
        assertEquals("", draft.product)
    }

    @Test
    fun `known product before name and village is recognized`() {
        val draft = BengaliVoiceParser.parseDashboardCommand(
            "বিস্কুট করিম গ্রাম বড়লই দশ টাকা",
            preferredAction = DashboardVoiceAction.BAKI,
            knownProducts = listOf("বিস্কুট")
        )
        assertEquals("বিস্কুট", draft.product)
        assertEquals("করিম", draft.name)
        assertEquals("বড়লই", draft.village)
    }

    @Test
    fun `positional product before village remains order independent`() {
        val draft = BengaliVoiceParser.parseDashboardCommand(
            "করিম বড়লই বিস্কুট দশ টাকা",
            preferredAction = DashboardVoiceAction.BAKI,
            knownProducts = listOf("বিস্কুট")
        )
        assertEquals("বিস্কুট", draft.product)
        assertEquals("করিম", draft.name)
        assertEquals("বড়লই", draft.village)
    }

    @Test
    fun `gram first with name later parses both fields`() {
        val draft = BengaliVoiceParser.parseDashboardCommand(
            "গ্রাম বড়লই করিম দশ টাকা",
            preferredAction = DashboardVoiceAction.BAKI
        )
        assertEquals("করিম", draft.name)
        assertEquals("বড়লই", draft.village)
        assertEquals("", draft.product)
    }

    @Test
    fun `history product spoken first is not treated as name`() {
        val draft = BengaliVoiceParser.parseDashboardCommand(
            "সাবান করিম গ্রাম বড়লই পাঁচ টাকা",
            preferredAction = DashboardVoiceAction.BAKI,
            knownProducts = listOf("সাবান")
        )
        assertEquals("সাবান", draft.product)
        assertEquals("করিম", draft.name)
        assertEquals("বড়লই", draft.village)
    }
}
