package com.gexetr.laneset.ui.export

import android.content.Intent
import com.gexetr.laneset.domain.Focus
import com.gexetr.laneset.domain.Gear
import com.gexetr.laneset.domain.SectionKind
import com.gexetr.laneset.domain.Session
import com.gexetr.laneset.domain.SessionConstraints
import com.gexetr.laneset.domain.SessionSection
import com.gexetr.laneset.domain.SetBlock
import com.gexetr.laneset.domain.Stroke
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionExportTest {

    @Test
    fun setListCarriesEverySectionAndEveryIntervalDetail() {
        val exported = SessionExport.buildSetListText(sampleSession())

        assertTrue(exported.contains("Warm up"))
        assertTrue(exported.contains("Main set"))
        assertTrue(exported.contains("Cool down"))
        assertTrue(exported.contains("2 x 100 m freestyle @ 1:25, rest 0:15"))
        assertTrue(exported.contains("4 x 50 m backstroke fins + kickboard @ 0:42, rest 0:18"))
        assertTrue(exported.contains("1 x 200 m breaststroke @ 2:58, rest 0:20"))
    }

    @Test
    fun shareIntentUsesPlainTextAndTheCompleteSetList() {
        val chooser = SessionExport.shareIntent(sampleSession(), "Take this set")
        val send = requireNotNull(chooser.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java))

        assertTrue(chooser.action == Intent.ACTION_CHOOSER)
        assertTrue(send.action == Intent.ACTION_SEND)
        assertTrue(send.type == "text/plain")
        assertTrue(requireNotNull(send.getStringExtra(Intent.EXTRA_TEXT)).contains("4 x 50 m backstroke fins + kickboard @ 0:42, rest 0:18"))
    }

    @Test
    fun printIntentUsesTheSystemDocumentPickerForAPdf() {
        val intent = SessionExport.createDocumentIntent("laneset-workout.pdf")

        assertTrue(intent.action == Intent.ACTION_CREATE_DOCUMENT)
        assertTrue(intent.type == "application/pdf")
        assertTrue(intent.categories?.contains(Intent.CATEGORY_OPENABLE) == true)
        assertTrue(intent.getStringExtra(Intent.EXTRA_TITLE) == "laneset-workout.pdf")
    }

    private fun sampleSession(): Session = Session(
        constraints = SessionConstraints(
            poolLengthMeters = 25,
            minutesAvailable = 30,
            focus = Focus.ENDURANCE,
            strokesToAvoid = emptySet(),
            gearOnDeck = setOf(Gear.KICKBOARD, Gear.FINS),
        ),
        pacePer100Seconds = 85.0,
        sections = listOf(
            SessionSection(
                SectionKind.WARM_UP,
                listOf(SetBlock(100, 2, Stroke.FREESTYLE, 85, 15)),
            ),
            SessionSection(
                SectionKind.MAIN_SET,
                listOf(SetBlock(50, 4, Stroke.BACKSTROKE, 42, 18, setOf(Gear.FINS, Gear.KICKBOARD))),
            ),
            SessionSection(
                SectionKind.COOL_DOWN,
                listOf(SetBlock(200, 1, Stroke.BREASTSTROKE, 178, 20)),
            ),
        ),
        estimatedTotalSeconds = 1_800,
        totalDistanceMeters = 600,
    )
}
