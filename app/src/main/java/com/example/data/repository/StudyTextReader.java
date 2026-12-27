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
        SlideOrder order = new SlideOrder();
        int count = 0, left = MAX_EXPANDED, chars = 0;
        try (ZipInputStream zip = new ZipInputStream(input)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (++count > 1500) throw new IOException("Too many entries");
                String path = entry.getName();
                boolean include = slides ? path.matches("ppt/slides/slide[1-9][0-9]{0,4}\\.xml")
                                         : path.equals("word/document.xml");
                boolean manifest = slides && path.equals("ppt/presentation.xml");
                boolean relationships = slides && path.equals("ppt/_rels/presentation.xml.rels");
                if (!include && !manifest && !relationships) {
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
                if (manifest || relationships) {
                    order.parse(decodeXml(xml), manifest);
                    continue;
                }
                int page = slides ? Integer.parseInt(path.substring("ppt/slides/slide".length(), path.length() - 4)) : 1;
                String text = extractXml(decodeXml(xml), slides ? DRAWING : WORD);
                chars += text.length() + (parts.isEmpty() ? 0 : 1);
                if (chars > MAX_TEXT || parts.put(page, text) != null) throw new IOException("Invalid or oversized document");
            }
        }
        StringBuilder result = new StringBuilder();
        for (String part : order.arrange(parts)) result.append(part).append('\n');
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

    private static void parseXml(String xml, PartHandler handler) throws Exception {
        // Parse the exact decoded characters inspected here. No document type or external entities.
        if (xml.contains("<!DOCTYPE") || xml.contains("<!ENTITY")) throw new IOException("Unexpected DTD");
        SAXParserFactory factory = SAXParserFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.newSAXParser().parse(new InputSource(new StringReader(xml)), handler);
    }

    private static class PartHandler extends DefaultHandler {
        int depth;
        @Override public InputSource resolveEntity(String publicId, String systemId) throws SAXException {
            throw new SAXException("External references are not supported");
        }
        @Override public void startElement(String uri, String name, String q, Attributes attrs) throws SAXException {
            if (++depth > 128) throw new SAXException("Too deeply nested");
        }
        @Override public void endElement(String uri, String name, String q) throws SAXException {
            depth--;
        }
    }

    // Slide filenames survive reordering. Resolve the presentation's main slide list
    // against internal slide relationships only, regardless of ZIP entry order.
    private static final class SlideOrder {
        private static final String P = "http://schemas.openxmlformats.org/presentationml/2006/main";
        private static final String R = "http://schemas.openxmlformats.org/officeDocument/2006/relationships";
        private static final String PKG = "http://schemas.openxmlformats.org/package/2006/relationships";
        private static final java.util.regex.Pattern SLIDE_PATH =
                java.util.regex.Pattern.compile("(?:/ppt/|\\./)?slides/slide([1-9][0-9]{0,4})\\.xml");
        private final Set<String> ids = new LinkedHashSet<>();
        private final Map<String, Integer> targets = new HashMap<>();
        private boolean manifestSeen, relationshipsSeen;

        void parse(String xml, boolean manifest) throws Exception {
            if (manifest ? manifestSeen : relationshipsSeen) throw new IOException("Duplicate presentation metadata");
            if (manifest) manifestSeen = true;
            else relationshipsSeen = true;
            parseXml(xml, new PartHandler() {
                boolean inList;
                @Override public void startElement(String uri, String name, String q, Attributes attrs) throws SAXException {
                    super.startElement(uri, name, q, attrs);
                    if (manifest) {
                        if (depth == 2) inList = P.equals(uri) && "sldIdLst".equals(name);
                        if (inList && depth == 3 && P.equals(uri) && "sldId".equals(name)) {
                            String id = attrs.getValue(R, "id");
                            if (id == null || id.isEmpty() || ids.size() >= 1500 || !ids.add(id))
                                throw new SAXException("Invalid presentation order");
                        }
                    } else if (depth == 2 && PKG.equals(uri) && "Relationship".equals(name)
                            && (R + "/slide").equals(attrs.getValue("", "Type"))) {
                        String mode = attrs.getValue("", "TargetMode");
                        String target = attrs.getValue("", "Target");
                        String id = attrs.getValue("", "Id");
                        if (mode != null && !"Internal".equals(mode)) return;
                        if (target == null) return;
                        java.util.regex.Matcher path = SLIDE_PATH.matcher(target);
                        if (!path.matches()) return;
                        int number = Integer.parseInt(path.group(1));
                        if (id == null || id.isEmpty() || targets.size() >= 1500 || targets.put(id, number) != null)
                            throw new SAXException("Invalid slide relationship");
                    }
                }
            });
        }

        Collection<String> arrange(TreeMap<Integer, String> parts) throws IOException {
            // Keep numeric ordering for older slide-only archives with no metadata.
            if (!manifestSeen && !relationshipsSeen) return parts.values();
            if (!manifestSeen || !relationshipsSeen || ids.isEmpty()) throw new IOException("Missing slide order");
            List<String> ordered = new ArrayList<>();
            for (String id : ids) {
                Integer key = targets.get(id);
                String text = key == null ? null : parts.remove(key);
                if (text == null) throw new IOException("Missing or repeated slide");
                ordered.add(text);
            }
            return ordered;
        }
    }

    private static String extractXml(String xml, String namespace) throws Exception {
        StringBuilder text = new StringBuilder();
        parseXml(xml, new PartHandler() {
            boolean inText;
            @Override public void startElement(String uri, String name, String q, Attributes attrs) throws SAXException {
                super.startElement(uri, name, q, attrs);
                if (!namespace.equals(uri)) return;
                if ("t".equals(name)) inText = true;
                if ("tab".equals(name)) text.append('\t');
                if ("br".equals(name)) text.append('\n');
            }
            @Override public void characters(char[] value, int start, int length) {
                if (inText) text.append(value, start, length);
            }
            @Override public void endElement(String uri, String name, String q) throws SAXException {
                super.endElement(uri, name, q);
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
