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

    private static ByteArrayInputStream archiveBytes(String part, byte[] xml) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            zip.putNextEntry(new ZipEntry(part));
            zip.write(xml);
            zip.closeEntry();
        }
        return new ByteArrayInputStream(bytes.toByteArray());
    }

    @Test public void importsUtf16WordXmlWithBom() throws Exception {
        String xml = "<?xml version=\"1.0\" encoding=\"UTF-16\"?><w:p xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:t>தமிழ் study</w:t></w:p>";
        assertEquals("தமிழ் study", StudyTextReader.read("a.docx", archiveBytes("word/document.xml", xml.getBytes(StandardCharsets.UTF_16))));
    }

    @Test public void importsLittleEndianUtf16SlideWithBom() throws Exception {
        byte[] le = ("<?xml version=\"1.0\" encoding=\"UTF-16\"?>" + slide("Equation 2")).getBytes(StandardCharsets.UTF_16LE);
        byte[] xml = new byte[le.length + 2];
        xml[0] = (byte) 0xFF;
        xml[1] = (byte) 0xFE;
        System.arraycopy(le, 0, xml, 2, le.length);
        assertEquals("Equation 2", StudyTextReader.read("a.pptx", archiveBytes("ppt/slides/slide1.xml", xml)));
    }

    @Test(expected = IOException.class) public void stillRejectsUtf16Doctype() throws Exception {
        StudyTextReader.read("a.docx", archiveBytes("word/document.xml", "<!DOCTYPE foo><foo/>".getBytes(StandardCharsets.UTF_16)));
    }

    private static String slide(String value) {
        return "<a:p xmlns:a=\"http://schemas.openxmlformats.org/drawingml/2006/main\"><a:t>" + value + "</a:t></a:p>";
    }

    @Test public void keepsUnicodeAndIgnoresMetadata() throws Exception {
        String doc = "<w:p xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:r><w:t>தமிழ் &amp; math</w:t></w:r></w:p>";
        assertEquals("தமிழ் & math", StudyTextReader.read("a.DOCX",
            archive("docProps/core.xml", "unrelated", "word/document.xml", doc)));
    }

    private static final String REL = "http://schemas.openxmlformats.org/officeDocument/2006/relationships";
    private static final String ORDER = "<p:presentation xmlns:p='http://schemas.openxmlformats.org/presentationml/2006/main' xmlns:r='" + REL + "'>"
            + "<p:sldIdLst><p:sldId id='267' r:id='intro'/><p:sldId id='256' r:id='end'/></p:sldIdLst></p:presentation>";

    private static String relationships(String intro) {
        return "<Relationships xmlns='http://schemas.openxmlformats.org/package/2006/relationships'>"
                + "<Relationship Id='end' Type='" + REL + "/slide' Target='/ppt/slides/slide1.xml'/>"
                + "<Relationship Id='intro' Type='" + REL + "/slide' Target='" + intro + "'/>"
                + "</Relationships>";
    }

    private static ByteArrayInputStream deck(String rels) throws IOException {
        return archive("ppt/slides/slide1.xml", slide("Last"),
                "ppt/slides/slide2.xml", slide("Unlisted"),
                "ppt/_rels/presentation.xml.rels", rels,
                "ppt/notesSlides/notesSlide1.xml", slide("Private notes"),
                "ppt/presentation.xml", ORDER,
                "ppt/slides/slide10.xml", slide("தமிழ் first"));
    }

    @Test public void followsPresentationOrderAndSkipsUnlistedSlides() throws Exception {
        assertEquals("தமிழ் first\nLast", StudyTextReader.read("deck.pptx", deck(relationships("slides/slide10.xml"))));
    }

    @Test(expected = IOException.class) public void missingReferencedSlideCannotBecomePartialNotes() throws Exception {
        StudyTextReader.read("deck.pptx", deck(relationships("slides/slide3.xml")));
    }

    @Test(expected = IOException.class) public void externalSlideCannotReadLocalPart() throws Exception {
        String external = relationships("slides/slide10.xml").replace("Id='intro'", "Id='intro' TargetMode='External'");
        StudyTextReader.read("deck.pptx", deck(external));
    }

    @Test(expected = IOException.class) public void repeatedSlideTargetCannotDuplicateContent() throws Exception {
        StudyTextReader.read("deck.pptx", deck(relationships("slides/slide1.xml")));
    }

    @Test(expected = IOException.class) public void rejectsDoctypeInRelationships() throws Exception {
        StudyTextReader.read("deck.pptx", deck("<!DOCTYPE Relationships>" + relationships("slides/slide10.xml")));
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

    @Test public void acceptsDocumentAtAdvertisedTextLimit() throws Exception {
        String text = new String(new char[20_000]).replace('\0', 'x');
        String doc = "<w:p xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:t>" + text + "</w:t></w:p>";
        assertEquals(text, StudyTextReader.read("limit.docx", archive("word/document.xml", doc)));
    }

    @Test public void countsOnlyActualSeparatorsBetweenSlides() throws Exception {
        String text = new String(new char[19_998]).replace('\0', 'x');
        assertEquals(text + "\ny", StudyTextReader.read("limit.pptx", archive(
            "ppt/slides/slide1.xml", slide(text), "ppt/slides/slide2.xml", slide("y"))));
    }

    @Test(expected = IOException.class) public void stillRejectsOversizedDocument() throws Exception {
        String text = new String(new char[20_001]).replace('\0', 'x');
        String doc = "<w:p xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:t>" + text + "</w:t></w:p>";
        StudyTextReader.read("oversized.docx", archive("word/document.xml", doc));
    }

    @Test public void unsupportedFormatsDoNotProduceStudyText() throws Exception {
        assertEquals("", StudyTextReader.read("a.pdf", new ByteArrayInputStream(new byte[]{1, 2, 3})));
    }
}
