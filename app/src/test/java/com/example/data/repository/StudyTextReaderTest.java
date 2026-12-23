package com.example.data.repository;

import static org.junit.Assert.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.zip.*;
import org.junit.Test;

public class StudyTextReaderTest {
    private static ByteArrayInputStream archive(String... parts) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            for (int i = 0; i < parts.length; i += 2) {
                zip.putNextEntry(new ZipEntry(parts[i]));
                zip.write(parts[i + 1].getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        }
        return new ByteArrayInputStream(bytes.toByteArray());
    }

    private static String slide(String value) {
        return "<a:p xmlns:a=\"http://schemas.openxmlformats.org/drawingml/2006/main\"><a:t>" + value + "</a:t></a:p>";
    }

    @Test public void keepsUnicodeAndIgnoresMetadata() throws Exception {
        String doc = "<w:p xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:r><w:t>தமிழ் &amp; math</w:t></w:r></w:p>";
        assertEquals("தமிழ் & math", StudyTextReader.read("a.DOCX",
            archive("docProps/core.xml", "unrelated", "word/document.xml", doc)));
    }

    @Test public void sortsNumericSlidesAndExcludesNotes() throws Exception {
        assertEquals("two\nten", StudyTextReader.read("a.pptx", archive(
            "ppt/slides/slide10.xml", slide("ten"), "ppt/notesSlides/notesSlide2.xml", slide("private"),
            "ppt/slides/slide2.xml", slide("two"))));
    }

    @Test(expected = IOException.class) public void rejectsDoctype() throws Exception {
        StudyTextReader.read("a.docx", archive("word/document.xml", "<!DOCTYPE foo><foo/>"));
    }

    @Test(expected = IOException.class) public void rejectsOversizedTextWithoutTruncation() throws Exception {
        byte[] data = new byte[20_001];
        java.util.Arrays.fill(data, (byte) 'x');
        StudyTextReader.read("a.txt", new ByteArrayInputStream(data));
    }

    @Test public void unsupportedFormatsDoNotProduceStudyText() throws Exception {
        assertEquals("", StudyTextReader.read("a.pdf", new ByteArrayInputStream(new byte[]{1, 2, 3})));
    }
}
