package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.AssetDatabaseHelper
import com.example.data.MutashabihatRepository
import com.example.data.WordMeaning
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertTrue("Expected non-blank app_name", appName.isNotBlank())
    }

    @Test
    fun `bundled databases copy and load exact 1421 layout and tafsirs`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val helper = AssetDatabaseHelper.getInstance(context)
        helper.initializeAllDatabases()

        val page1 = helper.loadPageLayout(1)
        assertEquals(8, page1.lines.size)
        val page4 = helper.loadPageLayout(4)
        assertEquals(15, page4.lines.size)
        val page604 = helper.loadPageLayout(604)
        assertEquals(15, page604.lines.size)

        val fatihaWords = helper.getSurahWords(1, includeMarkers = false)
        assertEquals(29, fatihaWords.size)
        val ikhlasWords = helper.getSurahWords(112, includeMarkers = false)
        assertEquals(15, ikhlasWords.size)

        val muyassar = helper.loadTafsir("muyassar", 2, 23)
        assertNotNull(muyassar)
        assertTrue(muyassar!!.text.isNotBlank())
        assertFalse(muyassar.text.contains("<div"))

        val mukhtasar = helper.loadTafsir("mukhtasar", 1, 1)
        assertNotNull(mukhtasar)
        assertTrue(mukhtasar!!.text.isNotBlank())
    }

    @Test
    fun `mutashabihat repository reads phrases json accurately`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val helper = AssetDatabaseHelper.getInstance(context)
        val repo = MutashabihatRepository(context, helper)

        assertTrue(repo.getTotalPhraseCount() > 0)
        assertTrue(repo.hasMutashabihat(2, 23))
        assertFalse(repo.hasMutashabihat(1, 1))

        val entries223 = repo.getEntriesForAyah(2, 23)
        assertTrue(entries223.isNotEmpty())
        assertTrue(entries223.all { it.referenceSource.isNotBlank() && it.sourcePage > 0 })

        val meaning = WordMeaning.undocumented("بِسْمِ", "بسم")
        assertEquals("لا يوجد معنى موثق", meaning.meaning)
        assertNull(meaning.source)
    }
}
