package com.example.data.repository;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import javax.xml.parsers.SAXParserFactory;
import org.xml.sax.*;
import org.xml.sax.helpers.DefaultHandler;

/** Bounded local text extraction. Never treats binary documents as text. */
public final class StudyTextReader {
    private StudyTextReader() {}
    private static final int MAX_TEXT = 20_000;
    private static final int MAX_EXPANDED = 16 * 1024 * 1024;
    private static final String WORD = "http://schemas.openxmlformats.org/wordprocessingml/2006/main";
    private static final String DRAWING = "http://schemas.openxmlformats.org/drawingml/2006/main";

    public static String read(String name, InputStream input) throws Exception {
        String lower = name.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".txt")) {
            String text = decode(readPart(input, MAX_TEXT * 4));
            if (text.indexOf('\0') >= 0 || text.length() > MAX_TEXT) throw new IOException("Invalid or oversized text");
            return text.trim();
        }
        boolean slides = lower.endsWith(".pptx");
        if (!slides && !lower.endsWith(".docx")) return "";

        TreeMap<Integer, String> parts = new TreeMap<>();
        int count = 0, left = MAX_EXPANDED, chars = 0;
        try (ZipInputStream zip = new ZipInputStream(input)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (++count > 1500) throw new IOException("Too many entries");
                String path = entry.getName();
                boolean include = slides ? path.matches("ppt/slides/slide[1-9][0-9]{0,4}\\.xml")
                                         : path.equals("word/document.xml");
                if (!include) {
                    byte[] buffer = new byte[8192];
                    int n;
                    while ((n = zip.read(buffer)) != -1) {
                        left -= n;
                        if (left < 0) throw new IOException("Archive too large");
                    }
                    continue;
                }
                byte[] xml = readPart(zip, Math.min(left, 2 * 1024 * 1024));
                left -= xml.length;
                int page = slides ? Integer.parseInt(path.substring("ppt/slides/slide".length(), path.length() - 4)) : 1;
                String text = extractXml(decodeXml(xml), slides ? DRAWING : WORD);
                chars += text.length() + (parts.isEmpty() ? 0 : 1);
                if (chars > MAX_TEXT || parts.put(page, text) != null) throw new IOException("Invalid or oversized document");
            }
        }
        StringBuilder result = new StringBuilder();
        for (String part : parts.values()) result.append(part).append('\n');
        return result.toString().trim();
    }

    private static String decode(byte[] bytes) throws IOException {
        String value = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
        return value.startsWith("\uFEFF") ? value.substring(1) : value;
    }

    private static String decodeXml(byte[] bytes) throws IOException {
        // OOXML parts can legally be UTF-16 with a byte-order mark. Keep TXT UTF-8-only.
        if (bytes.length >= 2 && ((bytes[0] == (byte) 0xFF && bytes[1] == (byte) 0xFE)
                || (bytes[0] == (byte) 0xFE && bytes[1] == (byte) 0xFF))) {
            return StandardCharsets.UTF_16.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
        }
        return decode(bytes);
    }

    private static byte[] readPart(InputStream in, int limit) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int n;
        while ((n = in.read(buffer)) != -1) {
            if (n > limit - out.size()) throw new IOException("File too large");
            out.write(buffer, 0, n);
        }
        return out.toByteArray();
    }

    private static String extractXml(String xml, String namespace) throws Exception {
        // Parse the exact decoded characters inspected here. No document type or external entities.
        if (xml.contains("<!DOCTYPE") || xml.contains("<!ENTITY")) throw new IOException("Unexpected DTD");
        SAXParserFactory factory = SAXParserFactory.newInstance();
        factory.setNamespaceAware(true);
        StringBuilder text = new StringBuilder();
        factory.newSAXParser().parse(new InputSource(new StringReader(xml)), new DefaultHandler() {
            boolean inText;
            int depth;
            @Override public InputSource resolveEntity(String publicId, String systemId) throws SAXException {
                throw new SAXException("External references are not supported");
            }
            @Override public void startElement(String uri, String name, String q, Attributes attrs) throws SAXException {
                if (++depth > 128) throw new SAXException("Too deeply nested");
                if (!namespace.equals(uri)) return;
                if ("t".equals(name)) inText = true;
                if ("tab".equals(name)) text.append('\t');
                if ("br".equals(name)) text.append('\n');
            }
            @Override public void characters(char[] value, int start, int length) {
                if (inText) text.append(value, start, length);
            }
            @Override public void endElement(String uri, String name, String q) throws SAXException {
                depth--;
                if (!namespace.equals(uri)) return;
                if ("t".equals(name)) inText = false;
                if ("p".equals(name)) text.append('\n');
                // The XML part is already byte-bounded. Allow structural trailing whitespace
                // until the final trim, without accepting oversized extracted text.
                if (text.length() > 2 * 1024 * 1024) throw new SAXException("Too much text");
            }
        });
        String extracted = text.toString().trim();
        if (extracted.length() > MAX_TEXT) throw new IOException("Too much text");
        return extracted;
    }
}
