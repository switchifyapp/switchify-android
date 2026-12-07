package com.enaboapps.switchify.switches.profiles

import com.enaboapps.switchify.switches.SwitchAction
import com.enaboapps.switchify.switches.SwitchActionType
import com.enaboapps.switchify.switches.SwitchEvent
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SwitchProfileRepositoryTest {
    @Test
    fun eventUpdatesPreserveLatestHoldsAndOtherProfiles() = runBlocking {
        val original = event("62")
        val other = event("66")
        val persistence = FakePersistence(stored = SwitchProfileDocument(
            activeProfileId = "one",
            profiles = listOf(SwitchProfile("one", "One", listOf(original, other)),
                SwitchProfile("two", "Two", listOf(original)))
        ))
        val repository = repository(persistence)
        repository.initialize()
        val chrome = SwitchAction(19, "com.android.chrome")
        val settings = SwitchAction(19, "com.android.settings")
        val holdEdits = listOf(listOf(chrome), listOf(chrome, settings),
            listOf(settings, chrome), listOf(settings, SwitchAction(1)), listOf(settings), emptyList())
        for (holds in holdEdits) {
            assertTrue(repository.updateEvent("one", "62") { it.copy(holdActions = holds) })
            assertTrue(repository.updateEvent("one", "62") {
                it.copy(name = "Renamed", pressAction = chrome)
            })
            assertEquals(original.copy(name = "Renamed", pressAction = chrome, holdActions = holds),
                repository.events("one").first())
            assertEquals(other, repository.events("one")[1])
            assertEquals(listOf(original), repository.events("two"))
            assertEquals(repository.document.value, persistence.stored)
        }
    }

    @Test(timeout = 5000)
    fun eventUpdateReadsLatestStateAfterWaitingForPersistence() = runBlocking {
        val persistence = FakePersistence(legacy = listOf(event("62")))
        val repository = repository(persistence)
        repository.initialize()
        val profileId = repository.activeProfile().id
        val enteredWrite = CompletableDeferred<Unit>()
        val finishWrite = CompletableDeferred<Unit>()
        persistence.beforeWrite = { enteredWrite.complete(Unit); finishWrite.await() }
        val holds = listOf(SwitchAction(19, "com.android.settings"))
        val holding = async { repository.updateEvent(profileId, "62") { it.copy(holdActions = holds) } }
        enteredWrite.await()
        val editing = async(start = CoroutineStart.UNDISPATCHED) {
            repository.updateEvent(profileId, "62") { it.copy(name = "Edited") }
        }
        finishWrite.complete(Unit)
        assertTrue(holding.await())
        assertTrue(editing.await())
        assertEquals(event("62").copy(name = "Edited", holdActions = holds), repository.events().single())
    }

    @Test
    fun failedEventUpdatesPreserveStateAndCanBeRetried() = runBlocking {
        val original = event("62").copy(holdActions = listOf(SwitchAction(19, "com.android.chrome")))
        val persistence = FakePersistence(legacy = listOf(original))
        val repository = repository(persistence)
        repository.initialize()
        val profileId = repository.activeProfile().id
        val before = repository.document.value
        persistence.failWrites = true
        assertFalse(repository.updateEvent(profileId, "62") { it.copy(name = "Edited") })
        assertEquals(before, repository.document.value)
        assertEquals(before, persistence.stored)
        persistence.failWrites = false
        assertTrue(repository.updateEvent(profileId, "62") { it.copy(name = "Edited") })
        assertEquals(original.copy(name = "Edited"), repository.events().single())
        val writes = persistence.writeCount
        assertFalse(repository.updateEvent("missing", "62") { it.copy(name = "Lost") })
        assertFalse(repository.updateEvent(profileId, "missing") { it.copy(name = "Lost") })
        assertEquals(writes, persistence.writeCount)
    }

    @Test
    fun pcControlBindingsAreKeptAcrossAllProfilesAndImportedEvents() = runBlocking {
        val pc = event("remote").copy(
            pressAction = SwitchAction(SwitchActionType.OPEN_PC_MOUSE),
            holdActions = listOf(SwitchAction(SwitchActionType.OPEN_PC_FORWARDING))
        )
        val document = SwitchProfileDocument(activeProfileId = "one", profiles = listOf(
            SwitchProfile("one", "One", listOf(pc)), SwitchProfile("two", "Two", listOf(pc))))
        val persistence = FakePersistence(stored = document)
        val repository = repository(persistence)
        repository.initialize()
        repository.profiles().forEach { profile ->
            assertEquals(SwitchAction(17), profile.switches.single().pressAction)
            assertEquals(listOf(SwitchAction(18)), profile.switches.single().holdActions)
        }
        assertEquals(document, persistence.stored)
        repository.replaceEvents("one", listOf(pc))
        assertEquals(SwitchAction(17), repository.events("one").single().pressAction)
    }

    @Test
    fun retiredRemoteLaunchBindingsBecomeOpenPcMouseAcrossProfilesAndImports() = runBlocking {
        val remote = SwitchAction(SwitchActionType.LAUNCH_APP, "com.enaboapps.switchify.remote")
        val otherApp = SwitchAction(SwitchActionType.LAUNCH_APP, "com.example.notes")
        val old = event("remote").copy(pressAction = remote, holdActions = listOf(remote, otherApp))
        val document = SwitchProfileDocument(activeProfileId = "one", profiles = listOf(
            SwitchProfile("one", "One", listOf(old)), SwitchProfile("two", "Two", listOf(old))))
        val persistence = FakePersistence(stored = document)
        val repository = repository(persistence)
        repository.initialize()
        val mouse = SwitchAction(SwitchActionType.OPEN_PC_MOUSE)
        repository.profiles().forEach { profile ->
            assertEquals(mouse, profile.switches.single().pressAction)
            assertEquals(listOf(mouse, otherApp), profile.switches.single().holdActions)
        }
        assertEquals(repository.document.value, persistence.stored)
        repository.replaceEvents("one", listOf(old))
        assertEquals(mouse, repository.events("one").single().pressAction)
        assertEquals(mouse, SwitchAction.fromMap(mapOf("id" to 19, "package_name" to "com.enaboapps.switchify.remote")))
    }

    @Test
    fun legacyPcControlEventsAreKeptAndFailedWritesPreserveTheSource() = runBlocking {
        val old = event("remote").copy(pressAction = SwitchAction(18))
        val persistence = FakePersistence(legacy = listOf(old))
        val repository = repository(persistence)
        repository.initialize()
        assertEquals(SwitchAction(18), repository.events().single().pressAction)
        val document = SwitchProfileDocument(activeProfileId = "one", profiles = listOf(SwitchProfile("one", "One", listOf(old))))
        val failing = FakePersistence(stored = document, failWrites = true)
        repository(failing).initialize()
        assertEquals(document, failing.stored)
    }

    @Test
    fun migratesLegacyMappingsBeforeDeletingLegacyFile() = runBlocking {
        val legacy = listOf(event("1"))
        val persistence = FakePersistence(legacy = legacy)
        val repository = repository(persistence)

        repository.initialize()

        assertEquals("Default", repository.activeProfile().name)
        assertEquals(legacy, repository.events())
        assertEquals(repository.document.value, persistence.stored)
        assertTrue(persistence.legacyDeleted)
    }

    @Test
    fun failedMigrationWriteKeepsLegacyFile() = runBlocking {
        val persistence = FakePersistence(legacy = listOf(event("1")), failWrites = true)
        val repository = repository(persistence)

        repository.initialize()

        assertFalse(persistence.legacyDeleted)
        assertEquals(null, persistence.stored)
    }

    @Test
    fun malformedDocumentIsBackedUpBeforeWritingDefault() = runBlocking {
        val malformed = SwitchProfileDocument(activeProfileId = "missing", profiles = emptyList())
        val persistence = FakePersistence(stored = malformed, legacy = listOf(event("legacy")))
        val repository = repository(persistence)

        repository.initialize()

        assertEquals(listOf(malformed), persistence.profileBackups)
        assertEquals("Default", repository.activeProfile().name)
        assertEquals(listOf(event("legacy")), repository.events())
        assertEquals(repository.document.value, persistence.stored)
        assertTrue(persistence.legacyDeleted)
    }

    @Test
    fun newerDocumentVersionIsNotOverwritten() = runBlocking {
        val newer = SwitchProfileDocument(
            version = SwitchProfileDocument.CURRENT_VERSION + 1,
            activeProfileId = "missing",
            profiles = emptyList()
        )
        val persistence = FakePersistence(stored = newer)
        val repository = repository(persistence)

        repository.initialize()

        assertEquals(newer, persistence.stored)
        assertEquals(0, persistence.writeCount)
        assertTrue(persistence.profileBackups.isEmpty())
    }

    @Test
    fun corruptProfileFileIsBackedUpAndLegacyMappingsAreAdopted() = runBlocking {
        val persistence = FakePersistence(legacy = listOf(event("legacy")), corruptProfiles = true)
        val repository = repository(persistence)

        repository.initialize()

        assertEquals(1, persistence.profileBackups.size)
        assertEquals(listOf(event("legacy")), repository.events())
        assertEquals(repository.document.value, persistence.stored)
    }

    @Test
    fun corruptLegacyFileIsBackedUpAndDefaultIsWritten() = runBlocking {
        val persistence = FakePersistence(corruptLegacy = true)
        val repository = repository(persistence)

        repository.initialize()

        assertTrue(persistence.legacyBackedUp)
        assertFalse(persistence.legacyDeleted)
        assertEquals("Default", repository.activeProfile().name)
        assertEquals(repository.document.value, persistence.stored)
        assertTrue(repository.createEmpty("Second") is SwitchProfileMutationResult.Success)
    }

    @Test
    fun failedBackupDoesNotWriteDefault() = runBlocking {
        val persistence = FakePersistence(corruptProfiles = true, failBackups = true)
        val repository = repository(persistence)

        repository.initialize()

        assertEquals(0, persistence.writeCount)
        assertEquals(null, persistence.stored)
    }

    @Test
    fun profileReadFailureDoesNotWriteDefaultOrDeleteLegacy() = runBlocking {
        val persistence = FakePersistence(
            legacy = listOf(event("legacy")),
            failProfileReads = true
        )
        val repository = repository(persistence)

        repository.initialize()

        assertEquals(0, persistence.writeCount)
        assertFalse(persistence.legacyDeleted)
        assertEquals(null, persistence.stored)
    }

    @Test
    fun legacyReadFailureDoesNotWriteDefault() = runBlocking {
        val persistence = FakePersistence(failLegacyReads = true)
        val repository = repository(persistence)

        repository.initialize()

        assertEquals(0, persistence.writeCount)
        assertEquals(null, persistence.stored)
    }

    @Test
    fun adoptsLegacyMappingsThatArriveAfterEmptyInitialization() = runBlocking {
        val persistence = FakePersistence()
        val repository = repository(persistence)
        repository.initialize()
        val originalProfileId = repository.activeProfile().id
        persistence.legacy = listOf(event("late"))

        repository.initialize()

        assertEquals(originalProfileId, repository.activeProfile().id)
        assertEquals(listOf("late"), repository.events().map { it.code })
        assertEquals(2, persistence.writeCount)
        assertTrue(persistence.legacyDeleted)
    }

    @Test
    fun lateLegacyMappingsDoNotReplacePopulatedDocument() = runBlocking {
        val persistence = FakePersistence()
        val repository = repository(persistence)
        repository.initialize()
        repository.replaceEvents(repository.activeProfile().id, listOf(event("current")))
        persistence.legacy = listOf(event("late"))

        repository.refresh()

        assertEquals(listOf("current"), repository.events().map { it.code })
        assertFalse(persistence.legacyDeleted)
    }

    @Test
    fun createsAndDuplicatesProfilesWithIsolatedMappings() = runBlocking {
        val repository = repository(FakePersistence())
        repository.initialize()
        val activeId = repository.activeProfile().id
        repository.replaceEvents(activeId, listOf(event("shared")))

        val duplicated = repository.duplicate(activeId, "Driving") as SwitchProfileMutationResult.Success
        assertNotEquals(activeId, duplicated.profile.id)
        assertEquals(listOf("shared"), repository.events(duplicated.profile.id).map { it.code })

        repository.replaceEvents(duplicated.profile.id, listOf(event("shared"), event("other")))
        assertEquals(listOf("shared"), repository.events(activeId).map { it.code })
        assertEquals(2, repository.events(duplicated.profile.id).size)
    }

    @Test
    fun enforcesNamesAndDeletionRules() = runBlocking {
        val repository = repository(FakePersistence())
        repository.initialize()
        val activeId = repository.activeProfile().id

        assertTrue(repository.createEmpty(" ") is SwitchProfileMutationResult.InvalidName)
        assertTrue(repository.createEmpty("default") is SwitchProfileMutationResult.InvalidName)
        assertTrue(repository.delete(activeId) is SwitchProfileMutationResult.ActiveProfile)

        val second = repository.createEmpty("Second") as SwitchProfileMutationResult.Success
        assertTrue(repository.rename(second.profile.id, "DEFAULT") is SwitchProfileMutationResult.InvalidName)
        assertTrue(repository.delete(second.profile.id) is SwitchProfileMutationResult.Success)
    }

    @Test
    fun failedSavePreservesDocumentAndActiveProfile() = runBlocking {
        val persistence = FakePersistence()
        val repository = repository(persistence)
        repository.initialize()
        val before = repository.document.value
        persistence.failWrites = true

        val result = repository.createEmpty("Will fail")

        assertTrue(result is SwitchProfileMutationResult.StorageFailure)
        assertEquals(before, repository.document.value)
        assertEquals(before.activeProfileId, repository.activeProfile().id)
    }

    @Test
    fun persistsActiveProfileOnlyAfterCommit() = runBlocking {
        val persistence = FakePersistence()
        val repository = repository(persistence)
        repository.initialize()
        val oldActive = repository.activeProfile().id
        val next = repository.createEmpty("Next") as SwitchProfileMutationResult.Success

        assertEquals(oldActive, repository.activeProfile().id)
        assertTrue(repository.commitActiveProfile(next.profile.id))
        assertEquals(next.profile.id, repository.activeProfile().id)
        assertEquals(next.profile.id, persistence.stored?.activeProfileId)
    }

    @Test
    fun activationPreparationReceivesLatestProfileMappings() = runBlocking {
        val repository = repository(FakePersistence())
        repository.initialize()
        val next = repository.createEmpty("Next") as SwitchProfileMutationResult.Success
        repository.replaceEvents(next.profile.id, listOf(event("edited")))
        var preparedCodes = emptyList<String>()

        val activated = repository.commitActiveProfile(
            next.profile.id,
            prepare = { target, _ ->
                preparedCodes = target.switches.map { it.code }
                true
            },
            rollback = {}
        )

        assertEquals(listOf("edited"), preparedCodes)
        assertEquals(next.profile.id, activated?.id)
    }

    @Test
    fun failedActivationCommitRollsBackPreparedRuntimeState() = runBlocking {
        val persistence = FakePersistence()
        val repository = repository(persistence)
        repository.initialize()
        val previousId = repository.activeProfile().id
        val next = repository.createEmpty("Next") as SwitchProfileMutationResult.Success
        persistence.failWrites = true
        var rolledBackProfileId: String? = null

        val activated = repository.commitActiveProfile(
            next.profile.id,
            prepare = { _, _ -> true },
            rollback = { rolledBackProfileId = it.id }
        )

        assertEquals(null, activated)
        assertEquals(previousId, rolledBackProfileId)
        assertEquals(previousId, repository.activeProfile().id)
    }

    @Test
    fun rejectsDuplicateCodesInsideOneProfile() = runBlocking {
        val repository = repository(FakePersistence())
        repository.initialize()

        assertFalse(
            repository.replaceEvents(
                repository.activeProfile().id,
                listOf(event("same"), event("same"))
            )
        )
    }

    @Test
    fun addAndRemoveEditOnlyTheTargetProfile() = runBlocking {
        val persistence = FakePersistence(stored = SwitchProfileDocument(
            activeProfileId = "one",
            profiles = listOf(SwitchProfile("one", "One", listOf(event("62"))),
                SwitchProfile("two", "Two", listOf(event("62"))))
        ))
        val repository = repository(persistence)
        repository.initialize()

        assertEquals(SwitchEventEditResult.SAVED, repository.addEvent("one", event("66")))
        assertEquals(listOf(event("62"), event("66")), repository.events("one"))
        assertEquals(SwitchEventEditResult.SAVED, repository.removeEvent("one", "62"))
        assertEquals(listOf(event("66")), repository.events("one"))
        assertEquals(listOf(event("62")), repository.events("two"))
        assertEquals(repository.document.value, persistence.stored)
    }

    @Test
    fun rejectedAddsAndRemovesDoNotWrite() = runBlocking {
        val persistence = FakePersistence(legacy = listOf(event("62")))
        val repository = repository(persistence)
        repository.initialize()
        val profileId = repository.activeProfile().id
        val writes = persistence.writeCount

        assertEquals(SwitchEventEditResult.REJECTED, repository.addEvent(profileId, event("62").copy(name = "Copy")))
        assertEquals(SwitchEventEditResult.REJECTED, repository.removeEvent(profileId, "missing"))
        assertEquals(SwitchEventEditResult.REJECTED, repository.addEvent("missing", event("66")))
        assertEquals(SwitchEventEditResult.REJECTED, repository.removeEvent("missing", "62"))
        assertEquals(writes, persistence.writeCount)
        assertEquals(listOf(event("62")), repository.events())
    }

    @Test
    fun failedAddsAndRemovesPreserveState() = runBlocking {
        val persistence = FakePersistence(legacy = listOf(event("62")))
        val repository = repository(persistence)
        repository.initialize()
        val profileId = repository.activeProfile().id
        val before = repository.document.value
        persistence.failWrites = true

        assertEquals(SwitchEventEditResult.STORAGE_FAILURE, repository.addEvent(profileId, event("66")))
        assertEquals(SwitchEventEditResult.STORAGE_FAILURE, repository.removeEvent(profileId, "62"))
        assertEquals(before, repository.document.value)
        assertEquals(before, persistence.stored)
    }

    @Test
    fun addedEventsAreNormalized() = runBlocking {
        val persistence = FakePersistence(legacy = emptyList())
        val repository = repository(persistence)
        repository.initialize()
        val remote = SwitchAction(SwitchActionType.LAUNCH_APP, "com.enaboapps.switchify.remote")

        repository.addEvent(repository.activeProfile().id, event("62").copy(pressAction = remote))

        assertEquals(SwitchAction(SwitchActionType.OPEN_PC_MOUSE), repository.events().single().pressAction)
    }

    @Test(timeout = 5000)
    fun concurrentAddsAndRemovesReadLatestStateAfterWaitingForPersistence() = runBlocking {
        val persistence = FakePersistence(legacy = listOf(event("62")))
        val repository = repository(persistence)
        repository.initialize()
        val profileId = repository.activeProfile().id
        val enteredWrite = CompletableDeferred<Unit>()
        val finishWrite = CompletableDeferred<Unit>()
        persistence.beforeWrite = { enteredWrite.complete(Unit); finishWrite.await() }

        val adding = async { repository.addEvent(profileId, event("66")) }
        enteredWrite.await()
        val addingAnother = async(start = CoroutineStart.UNDISPATCHED) {
            repository.addEvent(profileId, event("70"))
        }
        val removing = async(start = CoroutineStart.UNDISPATCHED) {
            repository.removeEvent(profileId, "62")
        }
        finishWrite.complete(Unit)

        assertEquals(SwitchEventEditResult.SAVED, adding.await())
        assertEquals(SwitchEventEditResult.SAVED, addingAnother.await())
        assertEquals(SwitchEventEditResult.SAVED, removing.await())
        assertEquals(listOf(event("66"), event("70")), repository.events())
    }

    private fun repository(persistence: FakePersistence): SwitchProfileRepository {
        var id = 0
        return SwitchProfileRepository(persistence) { "profile-${++id}" }
    }

    private fun event(code: String) = SwitchEvent(
        name = code,
        code = code,
        pressAction = SwitchAction(SwitchActionType.SELECT),
        holdActions = emptyList()
    )

    private class FakePersistence(
        var stored: SwitchProfileDocument? = null,
        var legacy: List<SwitchEvent>? = null,
        var failWrites: Boolean = false,
        private val failProfileReads: Boolean = false,
        private val failLegacyReads: Boolean = false,
        private var corruptProfiles: Boolean = false,
        private var corruptLegacy: Boolean = false,
        private val failBackups: Boolean = false
    ) : SwitchProfilePersistence {
        var legacyDeleted = false
        var legacyBackedUp = false
        val profileBackups = mutableListOf<SwitchProfileDocument?>()
        var writeCount = 0
        var beforeWrite: suspend () -> Unit = {}

        override suspend fun readProfiles(): Result<SwitchProfileDocument?> {
            if (failProfileReads) return Result.failure(IllegalStateException("read failed"))
            if (corruptProfiles) return Result.failure(CorruptSwitchDataException(IllegalStateException("bad json")))
            return Result.success(stored)
        }

        override suspend fun writeProfiles(document: SwitchProfileDocument): Result<Unit> {
            beforeWrite()
            if (failWrites) return Result.failure(IllegalStateException("write failed"))
            writeCount += 1
            stored = document
            return Result.success(Unit)
        }

        override suspend fun readLegacyEvents(): Result<List<SwitchEvent>?> {
            if (failLegacyReads) return Result.failure(IllegalStateException("read failed"))
            if (corruptLegacy) return Result.failure(CorruptSwitchDataException(IllegalStateException("bad json")))
            return Result.success(legacy)
        }

        override suspend fun deleteLegacyEvents(): Result<Unit> {
            legacyDeleted = true
            return Result.success(Unit)
        }

        override suspend fun backUpCorruptProfiles(): Result<Unit> {
            if (failBackups) return Result.failure(IllegalStateException("backup failed"))
            profileBackups += stored
            stored = null
            corruptProfiles = false
            return Result.success(Unit)
        }

        override suspend fun backUpCorruptLegacyEvents(): Result<Unit> {
            if (failBackups) return Result.failure(IllegalStateException("backup failed"))
            legacyBackedUp = true
            legacy = null
            corruptLegacy = false
            return Result.success(Unit)
        }
    }
}
