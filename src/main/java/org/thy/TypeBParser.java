package org.thy;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * High-performance parser for aviation Type B (SITA/AFTN) messages.
 * <p>
 * Supports the real SITA wire format with ASCII control characters:
 * <pre>
 *   \r\n SOH                                ← start of heading
 *   QU JFKDLXY LONAACY                     ← priority + address list
 *   .ABOROXX 120800                         ← origin (dot-prefixed)
 *   STX                                     ← start of text
 *   LDM                                     ← SMI (Standard Message Identifier)
 *   1/TK0012/12DEC ISTJFK                   ← message body / text
 *   ...
 *   ETX                                     ← end of text
 * </pre>
 * Also supports plain-text messages without control characters (legacy format).
 * <p>
 * Pure Java 21 – no external dependencies.
 */
public final class TypeBParser {

    // ── ASCII control characters ────────────────────────────────────────
    private static final char SOH = 0x01;  // Start of Heading
    private static final char STX = 0x02;  // Start of Text
    private static final char ETX = 0x03;  // End of Text

    // ── Pre-compiled patterns (thread-safe, compiled once) ──────────────

    /** 7-character SITA-style address: 7 uppercase letters/digits. */
    private static final Pattern ADDRESS_PATTERN = Pattern.compile("[A-Z0-9]{7}");

    /** 2-letter priority code at the very start of the line (QU, QN, QK, QD, QX, SS, DD, FF). */
    private static final Pattern PRIORITY_PATTERN = Pattern.compile("^(QU|QN|QK|QD|QX|SS|DD|FF)\\b");

    /** Origin line: starts with a dot followed by a 7-char address, then optional timestamp. */
    private static final Pattern ORIGIN_PATTERN = Pattern.compile("^\\.([A-Z0-9]{7})");

    /** SMI: 3-letter code at the very beginning of the text block (e.g. LDM, MVT, PSM, ASM …). */
    private static final Pattern SMI_PATTERN = Pattern.compile("^([A-Z]{3})(?:\\s|/|$)");

    /** SMI version: e.g. "LDM/2" or "MVT/13". */
    private static final Pattern SMI_VERSION_PATTERN = Pattern.compile("^[A-Z]{3}/?(\\d+)");

    /** RYT (Reference to Your Text): "RYT <value>". */
    private static final Pattern RYT_PATTERN = Pattern.compile("\\bRYT\\s+([^\\s/]+)");

    /** RMT (Reference to My Text): "RMT <value>". */
    private static final Pattern RMT_PATTERN = Pattern.compile("\\bRMT\\s+([^\\s/]+)");

    /** PART indicator: e.g. "PART 1 OF 3", "PART1/3", "PART 2". */
    private static final Pattern PART_PATTERN = Pattern.compile("\\bPART\\s*(\\d+)(?:\\s*(?:OF|/)\\s*\\d+)?\\b");

    /** Double-signature line: e.g. two 7-char addresses separated by whitespace at message end. */
    private static final Pattern DOUBLE_SIG_PATTERN = Pattern.compile("^([A-Z0-9]{7})\\s+([A-Z0-9]{7})$");

    /** Message identity: pattern like "120800" (DDHHMI) on the origin line. */
    private static final Pattern MSG_IDENTITY_PATTERN = Pattern.compile("\\.([A-Z0-9]{7})\\s*(\\d{6})");

    // ── Public API ──────────────────────────────────────────────────────

    /**
     * Parses a raw Type B message string into a populated {@link TypeBData}.
     * <p>
     * Handles both the real SITA wire format (with SOH/STX/ETX control chars)
     * and plain-text messages without control characters.
     *
     * @param rawMessage the full Type B message payload (may be null or blank)
     * @return a fully-populated (best-effort) {@link TypeBData}; never null
     */
    public TypeBData parse(String rawMessage) {
        TypeBData data = new TypeBData();

        if (rawMessage == null || rawMessage.isBlank()) {
            return data;
        }

        // ── Strip control-character envelope and split by STX/ETX ───
        String cleaned = stripControlEnvelope(rawMessage);

        if (cleaned.isBlank()) {
            return data;
        }

        // Check if STX delimiter is present → structured format
        int stxIndex = rawMessage.indexOf(STX);
        if (stxIndex >= 0) {
            return parseStructured(rawMessage, data);
        }

        // ── Legacy plain-text format (no control chars) ─────────────
        return parsePlainText(cleaned, data);
    }

    /**
     * Parses a message that contains SOH/STX/ETX control characters.
     * The envelope (priority, addresses, origin) is between SOH and STX.
     * The body/text is between STX and ETX.
     */
    private TypeBData parseStructured(String rawMessage, TypeBData data) {
        int sohIndex = rawMessage.indexOf(SOH);
        int stxIndex = rawMessage.indexOf(STX);
        int etxIndex = rawMessage.indexOf(ETX);

        // ── Extract envelope section (between SOH and STX) ──────────
        String envelopeSection;
        if (sohIndex >= 0 && stxIndex > sohIndex) {
            envelopeSection = rawMessage.substring(sohIndex + 1, stxIndex);
        } else {
            envelopeSection = rawMessage.substring(0, stxIndex);
        }

        // ── Extract body section (between STX and ETX) ──────────────
        String bodySection;
        if (etxIndex > stxIndex) {
            bodySection = rawMessage.substring(stxIndex + 1, etxIndex);
        } else {
            bodySection = rawMessage.substring(stxIndex + 1);
        }

        // Clean control chars from both sections
        envelopeSection = stripAllControlChars(envelopeSection).strip();
        bodySection = stripAllControlChars(bodySection).strip();

        // ── Parse envelope lines ────────────────────────────────────
        if (!envelopeSection.isEmpty()) {
            List<String> envLines = envelopeSection.lines()
                    .map(String::strip)
                    .filter(l -> !l.isEmpty())
                    .toList();

            int cursor = 0;
            cursor = parseEnvelope(envLines, cursor, data);
            parseOrigin(envLines, cursor, data);
        }

        // ── Parse body lines ────────────────────────────────────────
        if (!bodySection.isEmpty()) {
            List<String> bodyLines = bodySection.lines().toList();
            data.setText(bodySection);

            // First non-blank body line for SMI extraction
            String firstBodyLine = bodyLines.stream()
                    .map(String::strip)
                    .filter(l -> !l.isEmpty())
                    .findFirst()
                    .orElse("");

            extractSmi(firstBodyLine, data);
            extractRyt(bodySection, data);
            extractRmt(bodySection, data);
            extractFlags(bodySection, data);
            extractDoubleSignature(bodyLines, data);
            extractPartInfo(bodySection, data);
        } else {
            data.setText("");
        }

        return data;
    }

    /**
     * Parses a plain-text message (no SOH/STX/ETX control characters).
     * Falls back to line-by-line heuristic parsing.
     */
    private TypeBData parsePlainText(String cleaned, TypeBData data) {
        List<String> lines = cleaned.strip().lines().toList();
        if (lines.isEmpty()) {
            return data;
        }

        int cursor = 0;

        // ── 1. Parse envelope: priority & address lines ─────────────
        cursor = parseEnvelope(lines, cursor, data);

        // ── 2. Parse origin line ────────────────────────────────────
        cursor = parseOrigin(lines, cursor, data);

        // ── 3. Everything remaining is the body / text ──────────────
        parseBody(lines, cursor, data);

        return data;
    }

    // ── Control character handling ───────────────────────────────────────

    /**
     * Strips leading/trailing control characters (SOH, STX, ETX, EOT) and
     * whitespace from the raw message, but preserves internal structure.
     */
    private String stripControlEnvelope(String raw) {
        // Remove all ASCII control chars (0x00-0x1F) except LF, CR, HT
        StringBuilder sb = new StringBuilder(raw.length());
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c >= 0x20 || c == '\n' || c == '\r' || c == '\t') {
                sb.append(c);
            }
        }
        return sb.toString().strip();
    }

    /**
     * Strips ALL ASCII control characters (0x00-0x1F) except LF, CR, HT
     * from the given string.
     */
    private String stripAllControlChars(String input) {
        StringBuilder sb = new StringBuilder(input.length());
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c >= 0x20 || c == '\n' || c == '\r' || c == '\t') {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    // ── Envelope parsing ────────────────────────────────────────────────

    /**
     * Extracts priority code and 7-char address list from the envelope header.
     * Handles multi-line address continuation (lines starting with whitespace or
     * additional addresses).
     *
     * @return the index of the first non-envelope line
     */
    private int parseEnvelope(List<String> lines, int cursor, TypeBData data) {
        if (cursor >= lines.size()) return cursor;

        String firstLine = lines.get(cursor).strip();

        // Extract priority
        Matcher priorityMatcher = PRIORITY_PATTERN.matcher(firstLine);
        if (priorityMatcher.find()) {
            data.setPriority(priorityMatcher.group(1));
        }

        // Collect addresses from the first line and any continuation lines
        List<String> addresses = new ArrayList<>();
        extractAddresses(firstLine, addresses);

        cursor++;

        // Continuation lines: lines that contain only addresses (no dot prefix, no known markers)
        while (cursor < lines.size()) {
            String line = lines.get(cursor).strip();
            if (line.startsWith(".") || line.isEmpty()) break;

            // If the line looks like address continuation (only 7-char tokens)
            String[] tokens = line.split("\\s+");
            boolean allAddresses = tokens.length > 0
                    && Arrays.stream(tokens).allMatch(t -> ADDRESS_PATTERN.matcher(t).matches());

            if (allAddresses) {
                extractAddresses(line, addresses);
                cursor++;
            } else {
                break;
            }
        }

        data.setAddressList(addresses);
        buildShortAddressList(addresses, data);

        return cursor;
    }

    /**
     * Extracts 7-char addresses from a single line and appends them to the list.
     */
    private void extractAddresses(String line, List<String> addresses) {
        Matcher m = ADDRESS_PATTERN.matcher(line);
        while (m.find()) {
            addresses.add(m.group());
        }
    }

    /**
     * Groups addresses by their routing indicator (first 3 chars) to build shortAddressList.
     */
    private void buildShortAddressList(List<String> addresses, TypeBData data) {
        if (addresses.isEmpty()) return;

        // Set the routing indicator from the first address
        data.setRoutingIndicator(addresses.getFirst().substring(0, Math.min(3, addresses.getFirst().length())));

        List<List<String>> grouped = new ArrayList<>();
        List<String> currentGroup = null;
        String currentPrefix = null;

        for (String addr : addresses) {
            String prefix = addr.substring(0, Math.min(3, addr.length()));
            if (!prefix.equals(currentPrefix)) {
                currentGroup = new ArrayList<>();
                currentGroup.add(addr);
                grouped.add(currentGroup);
                currentPrefix = prefix;
            } else {
                currentGroup.add(addr);
            }
        }

        data.setShortAddressList(grouped);
    }

    // ── Origin parsing ──────────────────────────────────────────────────

    /**
     * Extracts the origin address and optional message identity (timestamp) from the
     * dot-prefixed origin line.
     *
     * @return the index of the first line after the origin
     */
    private int parseOrigin(List<String> lines, int cursor, TypeBData data) {
        if (cursor >= lines.size()) return cursor;

        String line = lines.get(cursor).strip();

        if (!line.startsWith(".")) {
            // No origin line found — gracefully skip
            return cursor;
        }

        // Origin address
        Matcher originMatcher = ORIGIN_PATTERN.matcher(line);
        if (originMatcher.find()) {
            data.setOrigin(originMatcher.group(1));
        }

        // Message identity / timestamp
        Matcher idMatcher = MSG_IDENTITY_PATTERN.matcher(line);
        if (idMatcher.find()) {
            data.setMessageIdentity(idMatcher.group(2));
        }

        return cursor + 1;
    }

    // ── Body / text parsing ─────────────────────────────────────────────

    /**
     * Joins remaining lines into the text body and extracts SMI, RYT, RMT, and boolean flags.
     */
    private void parseBody(List<String> lines, int cursor, TypeBData data) {
        if (cursor >= lines.size()) {
            data.setText("");
            return;
        }

        // Join body lines
        StringBuilder sb = new StringBuilder();
        for (int i = cursor; i < lines.size(); i++) {
            if (i > cursor) sb.append('\n');
            sb.append(lines.get(i));
        }
        String bodyText = sb.toString();
        data.setText(bodyText.strip());

        // The first non-blank line of the body for SMI extraction
        String firstBodyLine = lines.get(cursor).strip();

        extractSmi(firstBodyLine, data);
        extractRyt(bodyText, data);
        extractRmt(bodyText, data);
        extractFlags(bodyText, data);
        extractDoubleSignature(lines, data);
        extractPartInfo(bodyText, data);
    }

    /** Extracts the 3-letter Standard Message Identifier and optional version. */
    private void extractSmi(String firstBodyLine, TypeBData data) {
        Optional.of(firstBodyLine)
                .filter(l -> !l.isEmpty())
                .ifPresent(l -> {
                    Matcher smiMatcher = SMI_PATTERN.matcher(l);
                    if (smiMatcher.find()) {
                        data.setSmi(smiMatcher.group(1));
                    }
                    Matcher verMatcher = SMI_VERSION_PATTERN.matcher(l);
                    if (verMatcher.find()) {
                        data.setSmiVersion(verMatcher.group(1));
                    }
                });
    }

    /** Extracts Reference to Your Text value. */
    private void extractRyt(String bodyText, TypeBData data) {
        Matcher m = RYT_PATTERN.matcher(bodyText);
        if (m.find()) {
            data.setRyt(m.group(1));
        }
    }

    /** Extracts Reference to My Text value. */
    private void extractRmt(String bodyText, TypeBData data) {
        Matcher m = RMT_PATTERN.matcher(bodyText);
        if (m.find()) {
            data.setRmt(m.group(1));
        }
    }

    /** Sets boolean flags based on keyword presence in the full body text. */
    private void extractFlags(String bodyText, TypeBData data) {
        String upper = bodyText.toUpperCase();
        data.setCor(upper.contains("COR"));
        data.setDupeToFollow(upper.contains("DUPE"));
        data.setPdm(upper.contains("PDM"));
    }

    /** Checks the last few lines for a double-signature pattern. */
    private void extractDoubleSignature(List<String> lines, TypeBData data) {
        // Walk backwards from the end to find a double-signature line
        for (int i = lines.size() - 1; i >= Math.max(0, lines.size() - 3); i--) {
            String line = lines.get(i).strip();
            Matcher m = DOUBLE_SIG_PATTERN.matcher(line);
            if (m.matches()) {
                data.setDoubleSignature(m.group(1) + " " + m.group(2));
                break;
            }
        }
    }

    /** Extracts PART information for multi-part messages. */
    private void extractPartInfo(String bodyText, TypeBData data) {
        Matcher m = PART_PATTERN.matcher(bodyText.toUpperCase());
        if (m.find()) {
            data.setParted(true);
            data.setPartNo(m.group(1));
        }
    }
}

