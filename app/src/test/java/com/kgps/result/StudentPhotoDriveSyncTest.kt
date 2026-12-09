package com.kgps.result

import com.kgps.result.backup.DrivePhotoAsset
import com.kgps.result.backup.PhotoArchiveFilter
import com.kgps.result.backup.PhotoDriveIndex
import com.kgps.result.backup.StudentPhotoDriveSyncManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StudentPhotoDriveSyncTest {

    @Test
    fun indexEncodeAndDecodeRoundTripsLosslessly() {
        val st1 = Student(id = "stu-1", cls = 1, roll = 3, name = "সাদিয়া ইসলাম", guardian = "কামরুল ইসলাম")
        val settings = DEFAULT_SETTINGS.copy(school = "উদয়ন প্রাঃ বিঃ", year = "২০২৬")
        val asset = DrivePhotoAsset(
            sha256 = "hash-111",
            driveFileId = "drive-file-1",
            fileName = "03_সাদিয়া_ইসলাম_stu-1.jpg",
            folderYear = "২০২৬",
            folderClass = "প্রথম",
            sizeBytes = 14_200L,
            uploadedAtMs = 1_700_000_000_000L
        )
        val index = StudentPhotoDriveSyncManager.reconcilePhotoIndex(
            remoteIndex = null,
            schoolCode = "UDAY01",
            settings = settings,
            allActiveStudents = listOf(st1),
            syncedLocalHashes = mapOf("stu-1" to "hash-111"),
            newlyUploadedAssets = mapOf("hash-111" to asset),
            nowMs = 1_700_000_000_000L
        )

        val encoded = StudentPhotoDriveSyncManager.encodeIndex(index)
        val decoded = StudentPhotoDriveSyncManager.decodeIndex(encoded)
        assertNotNull(decoded)
        assertEquals(index, decoded)
    }

    @Test
    fun multiYearPromotionReusesOriginalDriveFileWithoutDuplicatingAndSupportsNewPhotoLater() {
        val st2026 = Student(id = "stu-1", cls = 1, roll = 5, name = "তানভীর হাসান", guardian = "মামুন")
        val settings2026 = DEFAULT_SETTINGS.copy(school = "নবীনগর প্রাঃ বিঃ", year = "২০২৬")
        val hash1 = "sha-old-photo"

        // 2026 Class 1: 1st upload plans binary upload into 2026/প্রথম
        val plan2026 = StudentPhotoDriveSyncManager.planMissingBinaryUploads(
            remoteIndex = null,
            settings = settings2026,
            targetStudents = listOf(st2026),
            localPhotoHashes = mapOf("stu-1" to hash1)
        )
        assertEquals(1, plan2026.size)
        assertEquals("২০২৬", plan2026.single().yearFolder)
        assertEquals("প্রথম", plan2026.single().classFolder)

        val asset2026 = DrivePhotoAsset(
            sha256 = hash1,
            driveFileId = "file-2026-c1",
            fileName = plan2026.single().fileName,
            folderYear = "২০২৬",
            folderClass = "প্রথম",
            sizeBytes = 12_500L,
            uploadedAtMs = 1_000L
        )
        val index2026 = StudentPhotoDriveSyncManager.reconcilePhotoIndex(
            remoteIndex = null,
            schoolCode = "NABI",
            settings = settings2026,
            allActiveStudents = listOf(st2026),
            syncedLocalHashes = mapOf("stu-1" to hash1),
            newlyUploadedAssets = mapOf(hash1 to asset2026),
            nowMs = 1_000L
        )

        // 2027 Class 2 Promotion with SAME photo: ZERO binary upload!
        val st2027 = st2026.copy(cls = 2, roll = 4)
        val settings2027 = settings2026.copy(year = "২০২৭")
        val plan2027 = StudentPhotoDriveSyncManager.planMissingBinaryUploads(
            remoteIndex = index2026,
            settings = settings2027,
            targetStudents = listOf(st2027),
            localPhotoHashes = mapOf("stu-1" to hash1)
        )
        assertTrue(plan2027.isEmpty())

        val index2027 = StudentPhotoDriveSyncManager.reconcilePhotoIndex(
            remoteIndex = index2026,
            schoolCode = "NABI",
            settings = settings2027,
            allActiveStudents = listOf(st2027),
            syncedLocalHashes = mapOf("stu-1" to hash1),
            newlyUploadedAssets = emptyMap(),
            nowMs = 2_000L
        )

        // 2028 Class 3 Promotion: same photo at start -> still ZERO upload & 1 unique Drive asset
        val st2028 = st2027.copy(cls = 3, roll = 2)
        val settings2028 = settings2027.copy(year = "২০২৮")
        val plan2028Same = StudentPhotoDriveSyncManager.planMissingBinaryUploads(
            remoteIndex = index2027,
            settings = settings2028,
            targetStudents = listOf(st2028),
            localPhotoHashes = mapOf("stu-1" to hash1)
        )
        assertTrue(plan2028Same.isEmpty())

        val index2028Same = StudentPhotoDriveSyncManager.reconcilePhotoIndex(
            remoteIndex = index2027,
            schoolCode = "NABI",
            settings = settings2028,
            allActiveStudents = listOf(st2028),
            syncedLocalHashes = mapOf("stu-1" to hash1),
            newlyUploadedAssets = emptyMap(),
            nowMs = 3_000L
        )
        assertEquals(1, index2028Same.assetsByHash.size)
        val entryAfter3Years = index2028Same.students["stu-1"]!!
        assertEquals(3, entryAfter3Years.appearances.size)
        assertTrue(entryAfter3Years.appearances.all { it.sha256 == hash1 })

        // Verify filtering in 2028 Class 3 still shows photo pointing to original 2026 / প্রথম Drive file
        val itemsIn2028 = StudentPhotoDriveSyncManager.filterArchiveItems(
            index = index2028Same,
            yearKey = "2028",
            cls = 3
        )
        assertEquals(1, itemsIn2028.size)
        assertEquals("২০২৬ / প্রথম", itemsIn2028.single().asset.driveFolderLocationLabel)

        // Later in 2028, teacher takes a NEW portrait -> ONLY the new hash uploads to 2028/তৃতীয়; old 2026 asset stays!
        val hash2 = "sha-new-2028-photo"
        val plan2028New = StudentPhotoDriveSyncManager.planMissingBinaryUploads(
            remoteIndex = index2028Same,
            settings = settings2028,
            targetStudents = listOf(st2028),
            localPhotoHashes = mapOf("stu-1" to hash2)
        )
        assertEquals(1, plan2028New.size)
        assertEquals("২০২৮", plan2028New.single().yearFolder)
        assertEquals("তৃতীয়", plan2028New.single().classFolder)

        val asset2028 = DrivePhotoAsset(
            sha256 = hash2,
            driveFileId = "file-2028-c3",
            fileName = plan2028New.single().fileName,
            folderYear = "২০২৮",
            folderClass = "তৃতীয়",
            sizeBytes = 15_100L,
            uploadedAtMs = 4_000L
        )
        val index2028New = StudentPhotoDriveSyncManager.reconcilePhotoIndex(
            remoteIndex = index2028Same,
            schoolCode = "NABI",
            settings = settings2028,
            allActiveStudents = listOf(st2028),
            syncedLocalHashes = mapOf("stu-1" to hash2),
            newlyUploadedAssets = mapOf(hash2 to asset2028),
            targetStudentId = "stu-1",
            nowMs = 4_000L
        )
        assertEquals(2, index2028New.assetsByHash.size)
        assertEquals(hash2, index2028New.students["stu-1"]?.currentSha256)
        assertEquals(hash1, StudentPhotoDriveSyncManager.filterArchiveItems(index2028New, yearKey = "2026", cls = 1).single().sha256)
        assertEquals(hash1, StudentPhotoDriveSyncManager.filterArchiveItems(index2028New, yearKey = "2027", cls = 2).single().sha256)
        assertEquals(hash2, StudentPhotoDriveSyncManager.filterArchiveItems(index2028New, yearKey = "2028", cls = 3).single().sha256)
    }

    @Test
    fun singleStudentSyncArchivePreservationAndExplicitClearBehaveCleanly() {
        val stA = Student(id = "stu-a", cls = 5, roll = 1, name = "আরিফ", guardian = "রহমান")
        val stB = Student(id = "stu-b", cls = 5, roll = 2, name = "মীম", guardian = "জাহিদ")
        val settings2026 = DEFAULT_SETTINGS.copy(year = "২০২৬")

        val assetA = DrivePhotoAsset("sha-a", "fid-a", "01_a.jpg", "২০২৬", "পঞ্চম", 10_000L, 1_000L)
        val assetB = DrivePhotoAsset("sha-b", "fid-b", "02_b.jpg", "২০২৬", "পঞ্চম", 11_000L, 1_000L)

        // Sync ONLY stA incrementally -> stB not added yet
        val afterOnlyA = StudentPhotoDriveSyncManager.reconcilePhotoIndex(
            remoteIndex = null,
            schoolCode = "SCH",
            settings = settings2026,
            allActiveStudents = listOf(stA, stB),
            syncedLocalHashes = mapOf("stu-a" to "sha-a"),
            newlyUploadedAssets = mapOf("sha-a" to assetA),
            targetStudentId = "stu-a",
            nowMs = 1_000L
        )
        assertEquals(setOf("stu-a"), afterOnlyA.students.keys)

        // Now stB uploads separately as a single-photo sync
        val afterB = StudentPhotoDriveSyncManager.reconcilePhotoIndex(
            remoteIndex = afterOnlyA,
            schoolCode = "SCH",
            settings = settings2026,
            allActiveStudents = listOf(stA, stB),
            syncedLocalHashes = mapOf("stu-b" to "sha-b"),
            newlyUploadedAssets = mapOf("sha-b" to assetB),
            targetStudentId = "stu-b",
            nowMs = 2_000L
        )
        assertEquals(setOf("stu-a", "stu-b"), afterB.students.keys)

        // Suppose stA passes out (removed from active list) in 2027
        val afterGrad = StudentPhotoDriveSyncManager.reconcilePhotoIndex(
            remoteIndex = afterB,
            schoolCode = "SCH",
            settings = settings2026.copy(year = "২০২৭"),
            allActiveStudents = listOf(stB),
            syncedLocalHashes = mapOf("stu-b" to "sha-b"),
            newlyUploadedAssets = emptyMap(),
            nowMs = 3_000L
        )
        val archivedA = afterGrad.students["stu-a"]!!
        assertTrue(archivedA.archived)
        assertEquals("sha-a", archivedA.currentSha256)
        assertTrue(afterGrad.assetsByHash.containsKey("sha-a"))

        val archivedOnly = StudentPhotoDriveSyncManager.filterArchiveItems(
            index = afterGrad,
            filter = PhotoArchiveFilter.ARCHIVED_ONLY
        )
        assertEquals(listOf("stu-a"), archivedOnly.map { it.studentId })

        val activeOnly = StudentPhotoDriveSyncManager.filterArchiveItems(
            index = afterGrad,
            filter = PhotoArchiveFilter.ACTIVE_ONLY
        )
        assertEquals(listOf("stu-b"), activeOnly.map { it.studentId })

        // Search by Bengali roll number ("২") or guardian ("রহমান")
        assertEquals(
            listOf("stu-b"),
            StudentPhotoDriveSyncManager.filterArchiveItems(afterGrad, query = "২").map { it.studentId }
        )
        assertEquals(
            listOf("stu-a"),
            StudentPhotoDriveSyncManager.filterArchiveItems(afterGrad, query = "রহমান").map { it.studentId }
        )

        // Explicit card clear on active stB clears currentSha256 (so new devices won't download removed photo)
        // while keeping historical appearance visible in Archive!
        val afterClearB = StudentPhotoDriveSyncManager.reconcilePhotoIndex(
            remoteIndex = afterGrad,
            schoolCode = "SCH",
            settings = settings2026.copy(year = "২০২৭"),
            allActiveStudents = listOf(stB),
            syncedLocalHashes = emptyMap(),
            newlyUploadedAssets = emptyMap(),
            targetStudentId = "stu-b",
            explicitlyClearedStudentId = "stu-b",
            nowMs = 4_000L
        )
        assertEquals("", afterClearB.students["stu-b"]?.currentSha256)
        assertFalse(afterClearB.students["stu-b"]!!.appearances.isEmpty())
    }
}
