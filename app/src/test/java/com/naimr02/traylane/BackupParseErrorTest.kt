package com.naimr02.traylane

import com.naimr02.traylane.data.BackupParseError
import com.naimr02.traylane.data.BackupParseResult
import com.naimr02.traylane.data.KanbanBackupJson
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Each rejected backup reports a distinct typed error. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackupParseErrorTest {

    private fun errorFor(rawJson: String): BackupParseError =
        (KanbanBackupJson.decode(rawJson) as BackupParseResult.Error).error

    @Test
    fun blankInput_reportsEmptyFile() {
        assertEquals(BackupParseError.EmptyFile, errorFor("   "))
    }

    @Test
    fun invalidJson_reportsInvalidJson() {
        assertEquals(BackupParseError.InvalidJson, errorFor("{ definitely not a board }"))
    }

    @Test
    fun foreignApp_reportsNotTraylaneBackup() {
        assertEquals(
            BackupParseError.NotTraylaneBackup,
            errorFor("""{"app":"Other","schemaVersion":1,"columns":[]}"""),
        )
    }

    @Test
    fun newerSchema_reportsUnsupportedVersionWithNumber() {
        assertEquals(
            BackupParseError.UnsupportedSchemaVersion(99),
            errorFor("""{"app":"Traylane","schemaVersion":99,"columns":[]}"""),
        )
    }

    @Test
    fun absentColumns_reportsMissingStages() {
        assertEquals(
            BackupParseError.MissingStages,
            errorFor("""{"app":"Traylane","schemaVersion":1}"""),
        )
    }

    @Test
    fun singleColumn_reportsTooFewStages() {
        assertEquals(
            BackupParseError.TooFewStages(2),
            errorFor("""{"app":"Traylane","schemaVersion":1,"columns":[{"id":1,"title":"Only"}]}"""),
        )
    }
}
