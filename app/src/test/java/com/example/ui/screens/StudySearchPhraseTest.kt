package com.example.ui.screens

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StudySearchPhraseTest {
    @Test fun findsWrappedAndPastedPhrases() {
        val phrase = StudySearchPhrase("  machine   LEARNING  ")
        assertTrue(phrase.matches("Intro to Machine\r\n  learning"))
        assertTrue(phrase.matches("Machine\tlearning"))
        assertTrue(phrase.matches("Machine learning"))
        assertTrue(StudySearchPhrase("தரவு கட்டமைப்பு").matches("தரவு\u00a0கட்டமைப்பு"))
        assertTrue(StudySearchPhrase("Data\u202fScience").matches("Data\nScience"))
    }

    @Test fun preservesOrderWordSeparationAndLiteralSymbols() {
        val phrase = StudySearchPhrase("Machine learning")
        assertFalse(phrase.matches("machinelearning"))
        assertFalse(phrase.matches("learning machine"))
        assertFalse(phrase.matches("machine deep learning"))
        assertTrue(StudySearchPhrase("C++ [Lab]").matches("c++\n[lab]"))
        assertFalse(StudySearchPhrase("C++ [Lab]").matches("C Lab"))
        assertFalse(StudySearchPhrase(" \t\n").matches("anything"))
    }

    @Test fun matchesSingleWordsAndPhrasesNearTheEndOfALargeImport() {
        val body = "Header ".repeat(12_000) + "Binary\n  Search"
        assertTrue(StudySearchPhrase("binary").matches(body))
        assertTrue(StudySearchPhrase("binary search").matches(body))
    }
}
