package com.shixu.pickwords.data.importer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImportParserTest {

    private fun ready(result: ImportParseResult): ImportPreview {
        assertTrue("Expected Ready but got $result", result is ImportParseResult.Ready)
        return (result as ImportParseResult.Ready).preview
    }

    @Test
    fun csvHandlesBomQuotedCommasEscapedQuotesAndHeader() {
        val csv = "\uFEFFterm,meaning,phonetic,tags\n" +
            "apple,\"苹果,苹果树\",/ˈæpəl/,\"水果,常见\"\n" +
            "\"say \"\"hi\"\"\",打招呼,,\n"
        val preview = ready(ImportParser.parse("words.csv", csv, ImportFormat.CSV))
        assertEquals(2, preview.validRows.size)
        assertEquals("苹果,苹果树", preview.validRows[0].meaning)
        assertEquals("水果,常见", preview.validRows[0].tags)
        assertEquals("say \"hi\"", preview.validRows[1].term)
        assertTrue(preview.errors.isEmpty())
    }

    @Test
    fun csvDeduplicatesTermMeaningPairsWithinFile() {
        val csv = "term,meaning\napple,苹果\napple,苹果\napple,苹果树\n"
        val preview = ready(ImportParser.parse("dupes.csv", csv, ImportFormat.CSV))
        assertEquals(2, preview.validRows.size)
        assertEquals(1, preview.duplicates.size)
        assertEquals(3, preview.duplicates.first().line)
    }

    @Test
    fun csvReportsMalformedRowsInsteadOfSilentlyImportingThem() {
        val csv = "term,meaning\napple,\"苹果\nbanana,香蕉\n"
        val preview = ready(ImportParser.parse("broken.csv", csv, ImportFormat.CSV))
        assertTrue(preview.errors.isNotEmpty())
        assertEquals(0, preview.validRows.size)
    }

    @Test
    fun csvRejectsMissingTermOrMeaning() {
        val csv = "term,meaning,phonetic,tags\n,苹果,,\napple,,,\npear,梨,,\n"
        val preview = ready(ImportParser.parse("missing.csv", csv, ImportFormat.CSV))
        assertEquals(1, preview.validRows.size)
        assertEquals("pear", preview.validRows.first().term)
        assertEquals(2, preview.errors.size)
        assertEquals(3, preview.totalRows)
    }

    @Test
    fun txtAutoDetectsEqualsAndSkipsHeader() {
        val txt = "word = meaning\napple = 苹果\nbanana = 香蕉\n"
        val preview = ready(ImportParser.parse("words.txt", txt, ImportFormat.TXT))
        assertEquals(TxtDelimiter.EQUALS, preview.txtDelimiter)
        assertEquals(2, preview.validRows.size)
        assertEquals("苹果", preview.validRows.first().meaning)
    }

    @Test
    fun txtAutoDetectsPipeAndTab() {
        val pipe = ready(ImportParser.parse("p.txt", "apple | 苹果\npear | 梨\n", ImportFormat.TXT))
        assertEquals(TxtDelimiter.PIPE, pipe.txtDelimiter)
        val tab = ready(ImportParser.parse("t.txt", "apple\t苹果\npear\t梨\n", ImportFormat.TXT))
        assertEquals(TxtDelimiter.TAB, tab.txtDelimiter)
    }

    @Test
    fun txtDoesNotGuessAmbiguousDelimiter() {
        val result = ImportParser.parse("plain.txt", "apple\nbanana\n", ImportFormat.TXT)
        assertTrue(result is ImportParseResult.NeedsTxtDelimiter)
    }

    @Test
    fun txtUsesUserChosenDelimiterWhenAutoDetectionFails() {
        val result = ImportParser.parse("manual.txt", "apple   苹果\npear   梨\n", ImportFormat.TXT, TxtDelimiter.SPACES)
        val preview = ready(result)
        assertEquals(2, preview.validRows.size)
        assertEquals("苹果", preview.validRows.first().meaning)
    }

    @Test
    fun jsonParsesObjectArrayAndReportsInvalidRows() {
        val json = """
            [
              {"term":"apple","meaning":"苹果","phonetic":"/ˈæpəl/","tags":["水果","基础"]},
              {"term":"book","meaning":"书"},
              {"term":"","meaning":"空"},
              {"meaning":"没有英文"}
            ]
        """.trimIndent()
        val preview = ready(ImportParser.parse("words.json", json, ImportFormat.JSON))
        assertEquals(2, preview.validRows.size)
        assertEquals("水果,基础", preview.validRows.first().tags)
        assertEquals(2, preview.errors.size)
        assertEquals(4, preview.totalRows)
    }

    @Test
    fun jsonRejectsWrongRootAndInvalidPhonetic() {
        val failed = ImportParser.parse("bad.json", "{}", ImportFormat.JSON)
        assertTrue(failed is ImportParseResult.Failed)
        val preview = ready(
            ImportParser.parse(
                "phonetic.json",
                "[{\"term\":\"a\",\"meaning\":\"一\",\"phonetic\":12}]",
                ImportFormat.JSON
            )
        )
        assertEquals(0, preview.validRows.size)
        assertEquals(1, preview.errors.size)
    }

    @Test
    fun jsonAcceptsDictionaryAliasesAndKeepsCountExact() {
        val json = """
            [
              {"word":"feel","phonetic":"[fiːl]","pos":"n","meaning":"v. 感觉","meaning_simple":"感觉","frq":444014.0},
              {"word":"lab","meaning_simple":"实验室"},
              {"word":"pear","meaning":"梨"}
            ]
        """.trimIndent()
        val preview = ready(ImportParser.parse("zhongkao.json", json, ImportFormat.JSON))
        assertEquals(3, preview.validRows.size)
        assertEquals(3, preview.totalRows)
        assertEquals(0, preview.errors.size)
        assertEquals("feel", preview.validRows[0].term)
        assertEquals("n", preview.validRows[0].tags)
        assertEquals("v. 感觉", preview.validRows[0].meaning)
        assertEquals("实验室", preview.validRows[1].meaning)
        assertEquals("梨", preview.validRows[2].meaning)
    }

    @Test
    fun jsonRowCountIsNotInflatedWhenEveryRowIsInvalid() {
        val json = """[{"word":"a"},{"word":"b"}]"""
        val preview = ready(ImportParser.parse("bad.json", json, ImportFormat.JSON))
        assertEquals(0, preview.validRows.size)
        assertEquals(2, preview.errors.size)
        assertEquals(2, preview.totalRows)
    }

    @Test
    fun zhongkaoAttachmentParsesAll2820UniqueWords() {
        val text = javaClass.classLoader!!.getResource("zhongkao_vocab.json")!!.readText()
        val preview = ready(ImportParser.parse("zhongkao_vocab.json", text, ImportFormat.JSON))
        assertEquals(2820, preview.totalRows)
        assertEquals(2820, preview.validRows.size)
        assertEquals(0, preview.duplicates.size)
        assertEquals(0, preview.errors.size)
        assertEquals("feel", preview.validRows.first().term)
        assertEquals("n", preview.validRows.first().tags)
        assertTrue(preview.validRows.first().meaning.contains("感觉"))
        assertEquals(2820, preview.validRows.map { it.term to it.meaning }.distinct().size)
    }

    @Test
    fun csvAndTxtTotalsCountRowsOnce() {
        val csv = "term,meaning\napple,苹果\n,空\napple,苹果\n"
        val csvPreview = ready(ImportParser.parse("once.csv", csv, ImportFormat.CSV))
        assertEquals(3, csvPreview.totalRows)
        assertEquals(1, csvPreview.validRows.size)
        assertEquals(1, csvPreview.duplicates.size)
        assertEquals(1, csvPreview.errors.size)

        val txt = "apple = 苹果\npear = 梨\napple = 苹果\n"
        val txtPreview = ready(ImportParser.parse("once.txt", txt, ImportFormat.TXT))
        assertEquals(3, txtPreview.totalRows)
        assertEquals(2, txtPreview.validRows.size)
        assertEquals(1, txtPreview.duplicates.size)
        assertEquals(0, txtPreview.errors.size)
    }

    @Test
    fun formatDetectionUsesExtensionThenContent() {
        assertEquals(ImportFormat.CSV, ImportParser.detectFormat("a.csv", null, ""))
        assertEquals(ImportFormat.JSON, ImportParser.detectFormat("a.data", null, "[{}]"))
        assertEquals(ImportFormat.TXT, ImportParser.detectFormat("a.data", null, "apple = 苹果"))
    }
}