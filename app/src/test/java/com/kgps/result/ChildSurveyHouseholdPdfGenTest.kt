package com.kgps.result

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChildSurveyHouseholdPdfGenTest {

    private fun makeResolvedChild(
        id: String,
        householdId: String,
        name: String,
        gender: SurveyGender = SurveyGender.BOY,
        ageYears: Int = 6,
        status: SurveyEducationStatus = SurveyEducationStatus.OWN_SCHOOL,
        classLabel: String = "প্রথম",
        remarks: String = ""
    ): SurveyResolvedItem {
        val child = SurveyChildRecord(
            id = id,
            householdId = householdId,
            name = name,
            fatherName = "পিতা $id",
            motherName = "মাতা $id",
            gender = gender
        )
        val snap = SurveyYearSnapshot(
            snapshotId = "sn_$id",
            childId = id,
            surveyYear = 2027,
            ageYearsOverride = ageYears,
            educationStatus = status,
            classLabel = classLabel,
            remarks = remarks
        )
        return SurveyResolvedItem(
            child = child,
            snapshot = snap,
            household = null,
            resolvedAgeYears = ageYears,
            ageBucketLabel = "${ageYears}+"
        )
    }

    private fun makeHouseholds(count: Int, childrenPerHouse: Int = 1): List<SurveyHouseholdSummary> {
        return (1..count).map { hIdx ->
            val hh = SurveyHousehold(
                id = "hh_$hIdx",
                houseNo = hIdx.toString(),
                headName = "খানা প্রধান $hIdx",
                village = "কাজলা",
                mobile = "0171100000$hIdx"
            )
            val items = (1..childrenPerHouse).map { cIdx ->
                makeResolvedChild(
                    id = "c_${hIdx}_$cIdx",
                    householdId = hh.id,
                    name = "শিশু $hIdx-$cIdx",
                    gender = if (cIdx % 2 == 1) SurveyGender.BOY else SurveyGender.GIRL
                ).copy(household = hh)
            }
            SurveyHouseholdSummary(
                household = hh,
                items = items,
                ownSchoolCount = items.size,
                otherSchoolCount = 0,
                notEnrolledCount = 0,
                dropoutCount = 0,
                serialNumber = hIdx,
                serialLabel = bn(hIdx.toString())
            )
        }
    }

    @Test
    fun `page orientation and density follow Compact MiniCard and ContinuousTable modes`() {
        val households = makeHouseholds(count = 16, childrenPerHouse = 1)
        val compactPayload = ChildSurveyHouseholdPdfPayload(
            surveyYear = 2027,
            households = households,
            settings = DEFAULT_SETTINGS,
            layoutMode = SurveyHouseholdPdfLayoutMode.COMPACT
        )
        val miniPayload = compactPayload.copy(layoutMode = SurveyHouseholdPdfLayoutMode.ULTRA_MINI_CARD)
        val continuousPayload = compactPayload.copy(layoutMode = SurveyHouseholdPdfLayoutMode.ULTRA_CONTINUOUS_TABLE)

        assertEquals(ChildSurveyHouseholdPdfGen.PORTRAIT_W, ChildSurveyHouseholdPdfGen.pageWidth(compactPayload))
        assertEquals(ChildSurveyHouseholdPdfGen.PORTRAIT_H, ChildSurveyHouseholdPdfGen.pageHeight(compactPayload))
        assertEquals(ChildSurveyHouseholdPdfGen.LANDSCAPE_W, ChildSurveyHouseholdPdfGen.pageWidth(miniPayload))
        assertEquals(ChildSurveyHouseholdPdfGen.LANDSCAPE_H, ChildSurveyHouseholdPdfGen.pageHeight(miniPayload))
        assertEquals(ChildSurveyHouseholdPdfGen.LANDSCAPE_W, ChildSurveyHouseholdPdfGen.pageWidth(continuousPayload))

        val compactPages = ChildSurveyHouseholdPdfGen.planPages(compactPayload)
        val miniPages = ChildSurveyHouseholdPdfGen.planPages(miniPayload)
        val contPages = ChildSurveyHouseholdPdfGen.planPages(continuousPayload)

        assertTrue("Compact should fit multiple single-child households per page", compactPages.size <= 4)
        assertTrue("Ultra Mini-Card should pack >= 6 single-child households in 1-3 pages", miniPages.size <= 3)
        assertTrue("Ultra Continuous should use <= Ultra Mini-Card pages", contPages.size <= miniPages.size)
        assertEquals(16, compactPages.sumOf { p -> p.slices.sumOf { it.items.size } })
        assertEquals(16, miniPages.sumOf { p -> p.slices.sumOf { it.items.size } })
        assertEquals(16, contPages.sumOf { p -> p.slices.sumOf { it.items.size } })
    }

    @Test
    fun `resolveBlockLabelAndValue respects village custom block and blank modes`() {
        val sum = makeHouseholds(1).first()
        val villageMode = ChildSurveyHouseholdPdfPayload(
            surveyYear = 2027,
            households = listOf(sum),
            settings = DEFAULT_SETTINGS,
            blockFieldMode = SurveyHouseholdBlockFieldMode.VILLAGE_NAME
        )
        assertEquals("গ্রামের নাম" to "কাজলা", ChildSurveyHouseholdPdfGen.resolveBlockLabelAndValue(sum, villageMode))

        val blockFromVillageMode = villageMode.copy(
            blockFieldMode = SurveyHouseholdBlockFieldMode.VILLAGE_AS_BLOCK,
            customBlockLabel = ""
        )
        assertEquals("ব্লকের নাম" to "কাজলা", ChildSurveyHouseholdPdfGen.resolveBlockLabelAndValue(sum, blockFromVillageMode))

        val customBlockMode = villageMode.copy(
            blockFieldMode = SurveyHouseholdBlockFieldMode.CUSTOM_OR_BLANK,
            customBlockLabel = "ক"
        )
        assertEquals("ব্লকের নাম" to "ক", ChildSurveyHouseholdPdfGen.resolveBlockLabelAndValue(sum, customBlockMode))

        val blankBlockMode = villageMode.copy(
            blockFieldMode = SurveyHouseholdBlockFieldMode.CUSTOM_OR_BLANK,
            customBlockLabel = ""
        )
        assertEquals("ব্লকের নাম" to "", ChildSurveyHouseholdPdfGen.resolveBlockLabelAndValue(sum, blankBlockMode))
    }

    @Test
    fun `resolveChildRemark produces underage not enrolled note and respects explicit remark`() {
        val toddler = makeResolvedChild(
            id = "t1",
            householdId = "h1",
            name = "সুমাইয়া আক্তার",
            gender = SurveyGender.GIRL,
            ageYears = 3,
            status = SurveyEducationStatus.NOT_ENROLLED,
            classLabel = ""
        )
        assertEquals("ভর্তির বয়স হয়নি", ChildSurveyHouseholdPdfGen.resolveChildRemark(toddler))

        val explicit = toddler.copy(snapshot = toddler.snapshot.copy(remarks = "বয়স যাচাই"))
        assertEquals("বয়স যাচাই", ChildSurveyHouseholdPdfGen.resolveChildRemark(explicit))
    }

    @Test
    fun `large household splits cleanly with continuation flag and empty payload returns one template page`() {
        val bigHh = makeHouseholds(count = 1, childrenPerHouse = 38)
        val payload = ChildSurveyHouseholdPdfPayload(
            surveyYear = 2027,
            households = bigHh,
            settings = DEFAULT_SETTINGS,
            layoutMode = SurveyHouseholdPdfLayoutMode.COMPACT,
            addExtraBlankRowPerHousehold = true
        )
        val pages = ChildSurveyHouseholdPdfGen.planPages(payload)
        assertTrue("38-child household should span multiple pages", pages.size >= 2)
        assertFalse(pages.first().slices.first().isContinuation)
        assertTrue(pages[1].slices.first().isContinuation)
        assertEquals(38, pages.sumOf { p -> p.slices.sumOf { it.items.size } })

        val emptyPages = ChildSurveyHouseholdPdfGen.planPages(
            ChildSurveyHouseholdPdfPayload(
                surveyYear = 2027,
                households = emptyList(),
                settings = DEFAULT_SETTINGS
            )
        )
        assertEquals(1, emptyPages.size)
        assertTrue(emptyPages.first().slices.first().isEmptyTemplate)
    }
}
