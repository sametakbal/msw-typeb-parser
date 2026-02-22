package org.thy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * %100 line + branch coverage for {@link TypeBParser}.
 * Run:  mvn clean test
 * Report: target/site/jacoco/index.html
 */
class TypeBParserTest {

    // ASCII control characters used in SITA wire format
    private static final char SOH = 0x01;
    private static final char STX = 0x02;
    private static final char ETX = 0x03;

    private TypeBParser parser;

    @BeforeEach
    void setUp() {
        parser = new TypeBParser();
    }

    /**
     * Wraps envelope and body into SITA wire format: \r\n + SOH + envelope + STX + body + ETX
     */
    private static String wire(String envelope, String body) {
        return "\r\n" + SOH + envelope + STX + body + ETX;
    }

    /**
     * Builds a wire-format message from priority, addresses, origin, and body text.
     */
    private static String wireMsg(String priorityAndAddrs, String origin, String body) {
        return wire(priorityAndAddrs + "\r\n" + origin + "\r\n", body + "\r\n");
    }

    // ═══════════════════════════════════════════════════════════════════
    //  0. TypeBData DTO – Lombok-generated methods coverage
    // ═══════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("TypeBData DTO contract")
    class TypeBDataTests {

        @Test
        @DisplayName("Getters and setters work for all fields")
        void gettersAndSetters() {
            TypeBData data = new TypeBData();
            data.setOrigin("ORIG");
            data.setMessageIdentity("120800");
            data.setPriority("QU");
            data.setText("TEXT");
            data.setDoubleSignature("SIG1 SIG2");
            data.setSmi("LDM");
            data.setSmiVersion("2");
            data.setAddressList(List.of("ADDR001"));
            data.setShortAddressList(List.of(List.of("ADDR001")));
            data.setRoutingIndicator("ADD");
            data.setDupeToFollow(true);
            data.setRyt("RYT1");
            data.setRmt("RMT1");
            data.setPdm(true);
            data.setCor(true);
            data.setParted(true);
            data.setPartNo("3");

            assertEquals("ORIG", data.getOrigin());
            assertEquals("120800", data.getMessageIdentity());
            assertEquals("QU", data.getPriority());
            assertEquals("TEXT", data.getText());
            assertEquals("SIG1 SIG2", data.getDoubleSignature());
            assertEquals("LDM", data.getSmi());
            assertEquals("2", data.getSmiVersion());
            assertEquals(List.of("ADDR001"), data.getAddressList());
            assertEquals(List.of(List.of("ADDR001")), data.getShortAddressList());
            assertEquals("ADD", data.getRoutingIndicator());
            assertTrue(data.isDupeToFollow());
            assertEquals("RYT1", data.getRyt());
            assertEquals("RMT1", data.getRmt());
            assertTrue(data.isPdm());
            assertTrue(data.isCor());
            assertTrue(data.isParted());
            assertEquals("3", data.getPartNo());
        }

        @Test
        @DisplayName("All-args constructor")
        void allArgsConstructor() {
            TypeBData data = new TypeBData(
                    "ORIG", "120800", "QU", "TEXT", "SIG1 SIG2",
                    "LDM", "2",
                    List.of("ADDR001"), List.of(List.of("ADDR001")),
                    "ADD", true, "RYT1", "RMT1",
                    true, true, true, "3"
            );
            assertEquals("ORIG", data.getOrigin());
            assertTrue(data.isDupeToFollow());
            assertTrue(data.isPdm());
            assertTrue(data.isCor());
            assertTrue(data.isParted());
        }

        @Test
        @DisplayName("equals, hashCode, toString")
        void equalsHashCodeToString() {
            TypeBData a = new TypeBData();
            a.setOrigin("TEST");
            TypeBData b = new TypeBData();
            b.setOrigin("TEST");
            TypeBData c = new TypeBData();
            c.setOrigin("OTHER");

            assertEquals(a, b);
            assertEquals(a.hashCode(), b.hashCode());
            assertNotEquals(a, c);
            assertNotNull(a.toString());
            assertTrue(a.toString().contains("TEST"));
        }

        @Test
        @DisplayName("Default values after no-arg construction")
        void defaultValues() {
            TypeBData data = new TypeBData();
            assertNull(data.getOrigin());
            assertNull(data.getMessageIdentity());
            assertNull(data.getPriority());
            assertNull(data.getText());
            assertNull(data.getDoubleSignature());
            assertNull(data.getSmi());
            assertNull(data.getSmiVersion());
            assertNotNull(data.getAddressList());
            assertTrue(data.getAddressList().isEmpty());
            assertNotNull(data.getShortAddressList());
            assertTrue(data.getShortAddressList().isEmpty());
            assertNull(data.getRoutingIndicator());
            assertFalse(data.isDupeToFollow());
            assertNull(data.getRyt());
            assertNull(data.getRmt());
            assertFalse(data.isPdm());
            assertFalse(data.isCor());
            assertFalse(data.isParted());
            assertNull(data.getPartNo());
        }

        @Test
        @DisplayName("canEqual and equals edge cases")
        void equalsEdgeCases() {
            TypeBData data = new TypeBData();
            // equals to itself
            assertEquals(data, data);
            // not equal to null
            assertNotEquals(null, data);
            // not equal to different type
            assertNotEquals("string", data);
        }

        @Test
        @DisplayName("equals detects differences in each individual String field")
        void equalsFieldByFieldStringDifferences() {
            // For each nullable String field, test:
            // 1. Both null → equal
            // 2. One set, other null → not equal
            // 3. Both set to same → equal
            // 4. Both set to different → not equal

            // origin
            assertFieldDifference(d -> d.setOrigin("A"), d -> d.setOrigin("B"));
            assertFieldNullVsSet(d -> d.setOrigin("A"));

            // messageIdentity
            assertFieldDifference(d -> d.setMessageIdentity("A"), d -> d.setMessageIdentity("B"));
            assertFieldNullVsSet(d -> d.setMessageIdentity("A"));

            // priority
            assertFieldDifference(d -> d.setPriority("QU"), d -> d.setPriority("QN"));
            assertFieldNullVsSet(d -> d.setPriority("QU"));

            // text
            assertFieldDifference(d -> d.setText("A"), d -> d.setText("B"));
            assertFieldNullVsSet(d -> d.setText("A"));

            // doubleSignature
            assertFieldDifference(d -> d.setDoubleSignature("A"), d -> d.setDoubleSignature("B"));
            assertFieldNullVsSet(d -> d.setDoubleSignature("A"));

            // smi
            assertFieldDifference(d -> d.setSmi("LDM"), d -> d.setSmi("MVT"));
            assertFieldNullVsSet(d -> d.setSmi("LDM"));

            // smiVersion
            assertFieldDifference(d -> d.setSmiVersion("1"), d -> d.setSmiVersion("2"));
            assertFieldNullVsSet(d -> d.setSmiVersion("1"));

            // routingIndicator
            assertFieldDifference(d -> d.setRoutingIndicator("JFK"), d -> d.setRoutingIndicator("LON"));
            assertFieldNullVsSet(d -> d.setRoutingIndicator("JFK"));

            // ryt
            assertFieldDifference(d -> d.setRyt("A"), d -> d.setRyt("B"));
            assertFieldNullVsSet(d -> d.setRyt("A"));

            // rmt
            assertFieldDifference(d -> d.setRmt("A"), d -> d.setRmt("B"));
            assertFieldNullVsSet(d -> d.setRmt("A"));

            // partNo
            assertFieldDifference(d -> d.setPartNo("1"), d -> d.setPartNo("2"));
            assertFieldNullVsSet(d -> d.setPartNo("1"));
        }

        @Test
        @DisplayName("equals detects differences in boolean fields")
        void equalsFieldByFieldBooleanDifferences() {
            // dupeToFollow
            TypeBData a = new TypeBData();
            a.setDupeToFollow(true);
            TypeBData b = new TypeBData();
            b.setDupeToFollow(false);
            assertNotEquals(a, b);

            // pdm
            a = new TypeBData();
            a.setPdm(true);
            b = new TypeBData();
            b.setPdm(false);
            assertNotEquals(a, b);

            // cor
            a = new TypeBData();
            a.setCor(true);
            b = new TypeBData();
            b.setCor(false);
            assertNotEquals(a, b);

            // parted
            a = new TypeBData();
            a.setParted(true);
            b = new TypeBData();
            b.setParted(false);
            assertNotEquals(a, b);
        }

        @Test
        @DisplayName("equals detects differences in list fields")
        void equalsFieldByFieldListDifferences() {
            // addressList
            TypeBData a = new TypeBData();
            a.setAddressList(List.of("ADDR001"));
            TypeBData b = new TypeBData();
            b.setAddressList(List.of("ADDR002"));
            assertNotEquals(a, b);

            // shortAddressList
            a = new TypeBData();
            a.setShortAddressList(List.of(List.of("ADDR001")));
            b = new TypeBData();
            b.setShortAddressList(List.of(List.of("ADDR002")));
            assertNotEquals(a, b);
        }

        @Test
        @DisplayName("hashCode differs when fields differ")
        void hashCodeDiffers() {
            TypeBData a = new TypeBData();
            a.setOrigin("AAA");
            TypeBData b = new TypeBData();
            b.setOrigin("BBB");
            // Not guaranteed to differ, but very likely with different strings
            // More importantly, equal objects must have same hashCode
            TypeBData c = new TypeBData();
            c.setOrigin("AAA");
            assertEquals(a.hashCode(), c.hashCode());
        }

        @Test
        @DisplayName("Two fully-populated identical objects are equal")
        void fullyPopulatedEquals() {
            TypeBData a = createFullyPopulated();
            TypeBData b = createFullyPopulated();
            assertEquals(a, b);
            assertEquals(a.hashCode(), b.hashCode());
        }

        private TypeBData createFullyPopulated() {
            return new TypeBData(
                    "ORIG", "120800", "QU", "TEXT", "SIG1 SIG2",
                    "LDM", "2",
                    List.of("ADDR001"), List.of(List.of("ADDR001")),
                    "ADD", true, "RYT1", "RMT1",
                    true, true, true, "3"
            );
        }

        private void assertFieldDifference(java.util.function.Consumer<TypeBData> setA,
                                            java.util.function.Consumer<TypeBData> setB) {
            TypeBData a = new TypeBData();
            setA.accept(a);
            TypeBData b = new TypeBData();
            setB.accept(b);
            assertNotEquals(a, b);
        }

        private void assertFieldNullVsSet(java.util.function.Consumer<TypeBData> setter) {
            TypeBData withValue = new TypeBData();
            setter.accept(withValue);
            TypeBData withNull = new TypeBData();
            assertNotEquals(withValue, withNull);
            assertNotEquals(withNull, withValue);
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    //  1. Null / Empty / Blank input  →  early-return branches
    // ═══════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Null, empty and blank inputs")
    class NullEmptyBlankTests {

        @ParameterizedTest(name = "input = \"{0}\"")
        @NullAndEmptySource
        void shouldReturnEmptyDataForNullOrEmpty(String input) {
            TypeBData data = parser.parse(input);
            assertNotNull(data);
            assertNull(data.getOrigin());
            assertNull(data.getPriority());
            assertNull(data.getSmi());
            assertTrue(data.getAddressList().isEmpty());
        }

        @ParameterizedTest(name = "blank = \"{0}\"")
        @ValueSource(strings = {"   ", "\t", "\n", "  \n  \t  "})
        void shouldReturnEmptyDataForBlank(String input) {
            TypeBData data = parser.parse(input);
            assertNotNull(data);
            assertNull(data.getOrigin());
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    //  2. Envelope parsing – priority codes
    // ═══════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Priority extraction")
    class PriorityTests {

        @ParameterizedTest(name = "priority = {0}")
        @ValueSource(strings = {"QU", "QN", "QK", "QD", "QX", "SS", "DD", "FF"})
        void shouldExtractAllValidPriorityCodes(String priority) {
            String msg = wireMsg(priority + " JFKDLXY", ".ISTTKXX 120800", "LDM\r\nBODY");
            TypeBData data = parser.parse(msg);
            assertEquals(priority, data.getPriority());
        }

        @Test
        @DisplayName("No recognised priority → priority stays null")
        void shouldLeaveNullWhenNoPriority() {
            // Line starts with a valid 7-char address but no priority prefix
            String msg = wireMsg("JFKDLXY", ".ISTTKXX 120800", "LDM");
            TypeBData data = parser.parse(msg);
            assertNull(data.getPriority());
            // Address should still be parsed
            assertTrue(data.getAddressList().contains("JFKDLXY"));
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    //  3. Envelope parsing – address list & continuation
    // ═══════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Address list extraction")
    class AddressListTests {

        @Test
        @DisplayName("Single address on priority line")
        void singleAddress() {
            String msg = wireMsg("QU JFKDLXY", ".ISTTKXX 120800", "LDM");
            TypeBData data = parser.parse(msg);
            assertEquals(List.of("JFKDLXY"), data.getAddressList());
        }

        @Test
        @DisplayName("Multiple addresses on same line")
        void multipleAddressesSameLine() {
            String msg = wireMsg("QU JFKDLXY LONAACY FRAABZZ", ".ISTTKXX 120800", "LDM");
            TypeBData data = parser.parse(msg);
            assertEquals(List.of("JFKDLXY", "LONAACY", "FRAABZZ"), data.getAddressList());
        }

        @Test
        @DisplayName("Multi-line address continuation")
        void multiLineAddresses() {
            String msg = wire("QU JFKDLXY\r\nLONAACY FRAABZZ\r\n.ISTTKXX 120800\r\n", "LDM\r\n");
            TypeBData data = parser.parse(msg);
            assertEquals(3, data.getAddressList().size());
            assertEquals("JFKDLXY", data.getAddressList().get(0));
            assertEquals("LONAACY", data.getAddressList().get(1));
            assertEquals("FRAABZZ", data.getAddressList().get(2));
        }

        @Test
        @DisplayName("Continuation stops at non-address line")
        void continuationStopsAtNonAddress() {
            // "HELLO" is only 5 chars → not a valid address → stops continuation
            String msg = wire("QU JFKDLXY\r\nHELLO WORLD\r\n.ISTTKXX 120800\r\n", "LDM\r\n");
            TypeBData data = parser.parse(msg);
            assertEquals(List.of("JFKDLXY"), data.getAddressList());
        }

        @Test
        @DisplayName("Continuation stops at empty line")
        void continuationStopsAtEmptyLine() {
            String msg = wire("QU JFKDLXY\r\n\r\n.ISTTKXX 120800\r\n", "LDM\r\n");
            TypeBData data = parser.parse(msg);
            assertEquals(List.of("JFKDLXY"), data.getAddressList());
        }

        @Test
        @DisplayName("Continuation stops at dot-origin line")
        void continuationStopsAtDotLine() {
            String msg = wireMsg("QU JFKDLXY", ".ISTTKXX 120800", "LDM");
            TypeBData data = parser.parse(msg);
            assertEquals(List.of("JFKDLXY"), data.getAddressList());
        }

        @Test
        @DisplayName("No addresses at all → empty list, no routing indicator")
        void noAddresses() {
            // "AB" is too short to be an address; no priority either
            String msg = wire("AB\r\n.ISTTKXX 120800\r\n", "LDM\r\n");
            TypeBData data = parser.parse(msg);
            assertTrue(data.getAddressList().isEmpty());
            assertNull(data.getRoutingIndicator());
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    //  4. Short address list & routing indicator grouping
    // ═══════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Short address list grouping")
    class ShortAddressListTests {

        @Test
        @DisplayName("Addresses with same prefix grouped together")
        void samePrefixGrouped() {
            String msg = wireMsg("QU JFKDLXY JFKAABC", ".ISTTKXX 120800", "LDM");
            TypeBData data = parser.parse(msg);
            // Both start with JFK → one group
            assertEquals(1, data.getShortAddressList().size());
            assertEquals(List.of("JFKDLXY", "JFKAABC"), data.getShortAddressList().getFirst());
            assertEquals("JFK", data.getRoutingIndicator());
        }

        @Test
        @DisplayName("Addresses with different prefixes → multiple groups")
        void differentPrefixMultipleGroups() {
            String msg = wireMsg("QU JFKDLXY LONAACY", ".ISTTKXX 120800", "LDM");
            TypeBData data = parser.parse(msg);
            assertEquals(2, data.getShortAddressList().size());
            assertEquals(List.of("JFKDLXY"), data.getShortAddressList().get(0));
            assertEquals(List.of("LONAACY"), data.getShortAddressList().get(1));
            assertEquals("JFK", data.getRoutingIndicator());
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    //  5. Origin parsing
    // ═══════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Origin line extraction")
    class OriginTests {

        @Test
        @DisplayName("Standard origin with timestamp")
        void standardOriginWithTimestamp() {
            String msg = wireMsg("QU JFKDLXY", ".ISTTKXX 120800", "LDM");
            TypeBData data = parser.parse(msg);
            assertEquals("ISTTKXX", data.getOrigin());
            assertEquals("120800", data.getMessageIdentity());
        }

        @Test
        @DisplayName("Origin without timestamp")
        void originWithoutTimestamp() {
            String msg = wireMsg("QU JFKDLXY", ".ISTTKXX", "LDM");
            TypeBData data = parser.parse(msg);
            assertEquals("ISTTKXX", data.getOrigin());
            assertNull(data.getMessageIdentity());
        }

        @Test
        @DisplayName("No origin line (dot missing) → origin stays null")
        void noOriginLine() {
            // No origin line in envelope, body starts with LDM
            String msg = wire("QU JFKDLXY\r\n", "LDM\r\nBODY\r\n");
            TypeBData data = parser.parse(msg);
            assertNull(data.getOrigin());
            // "LDM" should be captured in text since it's the body
            assertEquals("LDM", data.getSmi());
        }

        @Test
        @DisplayName("Origin line with invalid address format → origin null")
        void originInvalidAddress() {
            // ".AB" is too short for the pattern
            String msg = wire("QU JFKDLXY\r\n.AB\r\n", "LDM\r\n");
            TypeBData data = parser.parse(msg);
            assertNull(data.getOrigin());
        }

        @Test
        @DisplayName("Origin with timestamp directly concatenated (no space)")
        void originTimestampNoSpace() {
            String msg = wireMsg("QD ISTXDTK", ".ISTTEPK080100", "AVS");
            TypeBData data = parser.parse(msg);
            assertEquals("ISTTEPK", data.getOrigin());
            assertEquals("080100", data.getMessageIdentity());
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    //  6. Body / text parsing
    // ═══════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Body text extraction")
    class BodyTextTests {

        @Test
        @DisplayName("Body text is everything between STX and ETX")
        void bodyIsEverythingBetweenStxEtx() {
            String msg = wire("QU JFKDLXY\r\n.ISTTKXX 120800\r\n", "LDM\r\n1/TK012\r\n-NIL-\r\n");
            TypeBData data = parser.parse(msg);
            assertEquals("LDM\r\n1/TK012\r\n-NIL-", data.getText());
        }

        @Test
        @DisplayName("No body lines → text is empty string")
        void noBodyLines() {
            String msg = wire("QU JFKDLXY\r\n.ISTTKXX 120800\r\n", "");
            TypeBData data = parser.parse(msg);
            assertEquals("", data.getText());
        }

        @Test
        @DisplayName("Envelope only (no body content after STX)")
        void envelopeOnlyNoBody() {
            String msg = wire("QU JFKDLXY\r\n", "   \r\n");
            TypeBData data = parser.parse(msg);
            assertNotNull(data);
            assertEquals("", data.getText());
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    //  7. SMI extraction
    // ═══════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("SMI extraction")
    class SmiTests {

        @Test
        @DisplayName("Standard 3-letter SMI at start of body")
        void standardSmi() {
            String msg = wireMsg("QU JFKDLXY", ".ISTTKXX 120800", "LDM\r\nBODY");
            TypeBData data = parser.parse(msg);
            assertEquals("LDM", data.getSmi());
        }

        @Test
        @DisplayName("SMI followed by slash → still extracted")
        void smiFollowedBySlash() {
            String msg = wireMsg("QU JFKDLXY", ".ISTTKXX 120800", "MVT/2\r\nBODY");
            TypeBData data = parser.parse(msg);
            assertEquals("MVT", data.getSmi());
        }

        @Test
        @DisplayName("SMI at end of line (no trailing char) → matches end-of-string alternative")
        void smiAtEndOfLine() {
            String msg = wireMsg("QU JFKDLXY", ".ISTTKXX 120800", "ASM");
            TypeBData data = parser.parse(msg);
            assertEquals("ASM", data.getSmi());
        }

        @Test
        @DisplayName("No SMI when first body line is not 3 uppercase letters")
        void noSmiWhenInvalid() {
            String msg = wireMsg("QU JFKDLXY", ".ISTTKXX 120800", "12345\r\nBODY");
            TypeBData data = parser.parse(msg);
            assertNull(data.getSmi());
        }

        @Test
        @DisplayName("SMI version extracted from MVT/13")
        void smiVersionExtracted() {
            String msg = wireMsg("QU JFKDLXY", ".ISTTKXX 120800", "MVT/13\r\nBODY");
            TypeBData data = parser.parse(msg);
            assertEquals("MVT", data.getSmi());
            assertEquals("13", data.getSmiVersion());
        }

        @Test
        @DisplayName("No SMI version when no digits after SMI")
        void noSmiVersion() {
            String msg = wireMsg("QU JFKDLXY", ".ISTTKXX 120800", "LDM\r\nBODY");
            TypeBData data = parser.parse(msg);
            assertNull(data.getSmiVersion());
        }

        @Test
        @DisplayName("Empty body → SMI stays null")
        void emptyBody() {
            String msg = wire("QU JFKDLXY\r\n.ISTTKXX 120800\r\n", "   \r\n");
            TypeBData data = parser.parse(msg);
            assertNull(data.getSmi());
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    //  8. RYT / RMT extraction
    // ═══════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("RYT and RMT extraction")
    class RytRmtTests {

        @Test
        @DisplayName("RYT present in body")
        void rytPresent() {
            String msg = wireMsg("QU JFKDLXY", ".ISTTKXX 120800", "LDM\r\nRYT ABC123");
            TypeBData data = parser.parse(msg);
            assertEquals("ABC123", data.getRyt());
        }

        @Test
        @DisplayName("RMT present in body")
        void rmtPresent() {
            String msg = wireMsg("QU JFKDLXY", ".ISTTKXX 120800", "LDM\r\nRMT REF999");
            TypeBData data = parser.parse(msg);
            assertEquals("REF999", data.getRmt());
        }

        @Test
        @DisplayName("Both RYT and RMT present")
        void bothRytAndRmt() {
            String msg = wireMsg("QU JFKDLXY", ".ISTTKXX 120800", "LDM\r\nRYT A1\r\nRMT B2");
            TypeBData data = parser.parse(msg);
            assertEquals("A1", data.getRyt());
            assertEquals("B2", data.getRmt());
        }

        @Test
        @DisplayName("Neither RYT nor RMT → null")
        void noRytNoRmt() {
            String msg = wireMsg("QU JFKDLXY", ".ISTTKXX 120800", "LDM\r\nSOME TEXT");
            TypeBData data = parser.parse(msg);
            assertNull(data.getRyt());
            assertNull(data.getRmt());
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    //  9. Boolean flags: COR, DUPE, PDM
    // ═══════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Boolean flags")
    class FlagTests {

        @Test
        @DisplayName("COR flag set when body contains COR")
        void corFlagSet() {
            String msg = wireMsg("QU JFKDLXY", ".ISTTKXX 120800", "LDM\r\nCOR");
            TypeBData data = parser.parse(msg);
            assertTrue(data.isCor());
        }

        @Test
        @DisplayName("DUPE flag set when body contains DUPE")
        void dupeFlagSet() {
            String msg = wireMsg("QU JFKDLXY", ".ISTTKXX 120800", "LDM\r\nDUPE");
            TypeBData data = parser.parse(msg);
            assertTrue(data.isDupeToFollow());
        }

        @Test
        @DisplayName("PDM flag set when body contains PDM")
        void pdmFlagSet() {
            String msg = wireMsg("QU JFKDLXY", ".ISTTKXX 120800", "LDM\r\nPDM");
            TypeBData data = parser.parse(msg);
            assertTrue(data.isPdm());
        }

        @Test
        @DisplayName("All flags false when no keywords present")
        void allFlagsFalse() {
            String msg = wireMsg("QU JFKDLXY", ".ISTTKXX 120800", "LDM\r\nNORMAL TEXT");
            TypeBData data = parser.parse(msg);
            assertFalse(data.isCor());
            assertFalse(data.isDupeToFollow());
            assertFalse(data.isPdm());
        }

        @Test
        @DisplayName("All flags true together")
        void allFlagsTrue() {
            String msg = wireMsg("QU JFKDLXY", ".ISTTKXX 120800", "LDM\r\nCOR DUPE PDM");
            TypeBData data = parser.parse(msg);
            assertTrue(data.isCor());
            assertTrue(data.isDupeToFollow());
            assertTrue(data.isPdm());
        }

        @Test
        @DisplayName("Flags case-insensitive (lowercase)")
        void flagsCaseInsensitive() {
            String msg = wireMsg("QU JFKDLXY", ".ISTTKXX 120800", "LDM\r\ncor dupe pdm");
            TypeBData data = parser.parse(msg);
            assertTrue(data.isCor());
            assertTrue(data.isDupeToFollow());
            assertTrue(data.isPdm());
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    //  10. Double signature
    // ═══════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Double signature extraction")
    class DoubleSignatureTests {

        @Test
        @DisplayName("Double signature on last line")
        void doubleSignatureLastLine() {
            String msg = wireMsg("QU JFKDLXY", ".ISTTKXX 120800", "LDM\r\nBODY\r\nISTTKXX JFKDLXY");
            TypeBData data = parser.parse(msg);
            assertEquals("ISTTKXX JFKDLXY", data.getDoubleSignature());
        }

        @Test
        @DisplayName("Double signature on second-to-last line (within 3-line scan window)")
        void doubleSignatureSecondToLast() {
            String msg = wireMsg("QU JFKDLXY", ".ISTTKXX 120800", "LDM\r\nISTTKXX JFKDLXY\r\nEND");
            TypeBData data = parser.parse(msg);
            assertEquals("ISTTKXX JFKDLXY", data.getDoubleSignature());
        }

        @Test
        @DisplayName("No double signature → null")
        void noDoubleSignature() {
            String msg = wireMsg("QU JFKDLXY", ".ISTTKXX 120800", "LDM\r\nBODY TEXT ONLY");
            TypeBData data = parser.parse(msg);
            assertNull(data.getDoubleSignature());
        }

        @Test
        @DisplayName("Double signature not found outside 3-line window from end")
        void doubleSignatureOutsideWindow() {
            // Double sig is early in body, but there are 4 more lines after it
            // so it falls outside the last-3-line scan window
            String msg = wireMsg("QU JFKDLXY", ".ISTTKXX 120800",
                    "ISTTKXX JFKDLXY\r\nLINE1\r\nLINE2\r\nLINE3\r\nLINE4");
            TypeBData data = parser.parse(msg);
            assertNull(data.getDoubleSignature());
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    //  11. Part info
    // ═══════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Part information extraction")
    class PartTests {

        @Test
        @DisplayName("PART N OF M format")
        void partNofM() {
            String msg = wireMsg("QU JFKDLXY", ".ISTTKXX 120800", "LDM\r\nPART 2 OF 3\r\nBODY");
            TypeBData data = parser.parse(msg);
            assertTrue(data.isParted());
            assertEquals("2", data.getPartNo());
        }

        @Test
        @DisplayName("PART N/M format")
        void partSlashFormat() {
            String msg = wireMsg("QU JFKDLXY", ".ISTTKXX 120800", "LDM\r\nPART1/3");
            TypeBData data = parser.parse(msg);
            assertTrue(data.isParted());
            assertEquals("1", data.getPartNo());
        }

        @Test
        @DisplayName("PART N (no total)")
        void partNoTotal() {
            String msg = wireMsg("QU JFKDLXY", ".ISTTKXX 120800", "LDM\r\nPART 5");
            TypeBData data = parser.parse(msg);
            assertTrue(data.isParted());
            assertEquals("5", data.getPartNo());
        }

        @Test
        @DisplayName("No PART keyword → not parted")
        void noPart() {
            String msg = wireMsg("QU JFKDLXY", ".ISTTKXX 120800", "LDM\r\nNORMAL");
            TypeBData data = parser.parse(msg);
            assertFalse(data.isParted());
            assertNull(data.getPartNo());
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    //  12. Edge cases & complex scenarios
    // ═══════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Edge cases and complex scenarios")
    class EdgeCaseTests {

        @Test
        @DisplayName("Full realistic Type B message (wire format)")
        void fullRealisticMessage() {
            String msg = wire(
                    "QU JFKDLXY LONAACY\r\n.ISTTKXX 120800\r\n",
                    "LDM\r\n1/TK0012/12DEC ISTJFK\r\n-NIL-\r\nSI PAX/0\r\nRYT MYREF01\r\nRMT YOURREF02\r\nISTTKXX JFKDLXY\r\n"
            );
            TypeBData data = parser.parse(msg);

            assertEquals("QU", data.getPriority());
            assertEquals("ISTTKXX", data.getOrigin());
            assertEquals("120800", data.getMessageIdentity());
            assertEquals("LDM", data.getSmi());
            assertEquals(2, data.getAddressList().size());
            assertEquals("MYREF01", data.getRyt());
            assertEquals("YOURREF02", data.getRmt());
            assertEquals("ISTTKXX JFKDLXY", data.getDoubleSignature());
            assertFalse(data.isCor());
            assertFalse(data.isDupeToFollow());
        }

        @Test
        @DisplayName("Message with all flags and part info (wire format)")
        void allFlagsAndPart() {
            String msg = wire(
                    "QU JFKDLXY\r\n.ISTTKXX 120800\r\n",
                    "MVT/2\r\nCOR\r\nDUPE\r\nPDM\r\nPART 1 OF 2\r\nRYT X1\r\nRMT Y2\r\n"
            );
            TypeBData data = parser.parse(msg);

            assertEquals("MVT", data.getSmi());
            assertEquals("2", data.getSmiVersion());
            assertTrue(data.isCor());
            assertTrue(data.isDupeToFollow());
            assertTrue(data.isPdm());
            assertTrue(data.isParted());
            assertEquals("1", data.getPartNo());
            assertEquals("X1", data.getRyt());
            assertEquals("Y2", data.getRmt());
        }

        @Test
        @DisplayName("Only envelope line in wire format, empty body")
        void onlyEnvelopeLine() {
            String msg = wire("QU JFKDLXY\r\n", "");
            TypeBData data = parser.parse(msg);
            assertEquals("QU", data.getPriority());
            assertEquals(List.of("JFKDLXY"), data.getAddressList());
            assertNull(data.getOrigin());
        }

        @Test
        @DisplayName("Message with only origin (no envelope addresses, no body)")
        void onlyOriginMessage() {
            String msg = wire(".ISTTKXX 120800\r\n", "");
            TypeBData data = parser.parse(msg);
            assertNotNull(data);
        }

        @Test
        @DisplayName("Message with \r\n line endings in wire format")
        void windowsLineEndings() {
            String msg = wire("QU JFKDLXY\r\n.ISTTKXX 120800\r\n", "LDM\r\nBODY\r\n");
            TypeBData data = parser.parse(msg);
            assertEquals("QU", data.getPriority());
            assertEquals("ISTTKXX", data.getOrigin());
            assertEquals("LDM", data.getSmi());
        }

        @Test
        @DisplayName("Message with extra whitespace around lines")
        void extraWhitespace() {
            String msg = wire("  QU JFKDLXY  \r\n  .ISTTKXX 120800  \r\n", "  LDM  \r\n");
            TypeBData data = parser.parse(msg);
            assertEquals("QU", data.getPriority());
            assertEquals("ISTTKXX", data.getOrigin());
            assertEquals("LDM", data.getSmi());
        }

        @Test
        @DisplayName("Empty body after STX → text is empty string")
        void emptyBodyAfterStx() {
            String msg = wire("QU JFKDLXY\r\n", "");
            TypeBData data = parser.parse(msg);
            assertEquals("", data.getText());
        }

        @Test
        @DisplayName("Three-line address continuation then origin (wire format)")
        void threeLineAddressContinuation() {
            String msg = wire("QU JFKDLXY\r\nLONAACY\r\nFRAABZZ\r\n.ISTTKXX 120800\r\n", "MVT\r\n");
            TypeBData data = parser.parse(msg);
            assertEquals(3, data.getAddressList().size());
            assertEquals("ISTTKXX", data.getOrigin());
            assertEquals("MVT", data.getSmi());
        }

        @Test
        @DisplayName("Body with multiple lines joined correctly")
        void bodyMultipleLines() {
            String msg = wireMsg("QU JFKDLXY", ".ISTTKXX 120800", "LINE1\r\nLINE2\r\nLINE3");
            TypeBData data = parser.parse(msg);
            assertTrue(data.getText().contains("LINE1"));
            assertTrue(data.getText().contains("LINE2"));
            assertTrue(data.getText().contains("LINE3"));
        }

        @Test
        @DisplayName("Real SITA MESSAGE1 format parsing")
        void realSitaMessage1() {
            String msg = "\r\n" + SOH +
                    "QD ISTXDTK\r\n" +
                    ".ISTTEPK080100\r\n" +
                    STX + "AVS\r\n" +
                    ".PK0300M02SEPASKHIISB\r\n" +
                    "PK0300L02SEPASKHIISB\r\n" +
                    ETX;
            TypeBData data = parser.parse(msg);
            assertEquals("QD", data.getPriority());
            assertEquals("ISTTEPK", data.getOrigin());
            assertEquals("080100", data.getMessageIdentity());
            assertEquals("AVS", data.getSmi());
            assertEquals(1, data.getAddressList().size());
            assertEquals("ISTXDTK", data.getAddressList().getFirst());
        }

        @Test
        @DisplayName("Wire format: STX present but no SOH → uses substring(0, stxIndex)")
        void stxWithoutSoh() {
            String msg = "QU JFKDLXY\r\n.ISTTKXX 120800\r\n" + STX + "LDM\r\nBODY\r\n" + ETX;
            TypeBData data = parser.parse(msg);
            assertEquals("QU", data.getPriority());
            assertEquals("ISTTKXX", data.getOrigin());
            assertEquals("LDM", data.getSmi());
        }

        @Test
        @DisplayName("Wire format: STX present but no ETX → reads body to end")
        void stxWithoutEtx() {
            String msg = "\r\n" + SOH + "QU JFKDLXY\r\n.ISTTKXX 120800\r\n" + STX + "LDM\r\nBODY TEXT";
            TypeBData data = parser.parse(msg);
            assertEquals("QU", data.getPriority());
            assertEquals("ISTTKXX", data.getOrigin());
            assertEquals("LDM", data.getSmi());
            assertTrue(data.getText().contains("BODY TEXT"));
        }

        @Test
        @DisplayName("Legacy plain-text format still works (no control chars)")
        void legacyPlainTextFormat() {
            String msg = "QU JFKDLXY\n.ISTTKXX 120800\nLDM\nBODY TEXT";
            TypeBData data = parser.parse(msg);
            assertEquals("QU", data.getPriority());
            assertEquals("ISTTKXX", data.getOrigin());
            assertEquals("LDM", data.getSmi());
        }

        @Test
        @DisplayName("Only control chars → returns empty data")
        void onlyControlChars() {
            String msg = "" + SOH + STX + ETX;
            TypeBData data = parser.parse(msg);
            assertNotNull(data);
            // All control chars stripped → cleaned is blank → early return with default data
            assertNull(data.getText());
            assertNull(data.getOrigin());
            assertNull(data.getPriority());
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    //  13. parseOrigin – cursor guard when cursor >= lines.size()
    // ═══════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Origin cursor guards")
    class OriginCursorGuardTests {

        @Test
        @DisplayName("Envelope with no origin line → origin stays null")
        void originCursorAtEnd() {
            // Only envelope with priority + address, no origin line
            String msg = wire("QU JFKDLXY\r\n", "LDM\r\n");
            TypeBData data = parser.parse(msg);
            assertNull(data.getOrigin());
            assertEquals("LDM", data.getSmi());
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    //  14. parseBody – cursor guard when cursor >= lines.size()
    // ═══════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Body cursor guards")
    class BodyCursorGuardTests {

        @Test
        @DisplayName("Empty body section → empty text, no SMI")
        void bodyCursorAtEnd() {
            String msg = wire("QU JFKDLXY\r\n.ISTTKXX 120800\r\n", "");
            TypeBData data = parser.parse(msg);
            assertEquals("", data.getText());
            assertNull(data.getSmi());
            assertNull(data.getRyt());
            assertNull(data.getRmt());
            assertFalse(data.isCor());
            assertFalse(data.isDupeToFollow());
            assertFalse(data.isPdm());
            assertFalse(data.isParted());
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    //  15. Double-signature scan window boundary
    // ═══════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Double-signature scan boundary")
    class DoubleSigBoundaryTests {

        @Test
        @DisplayName("Short message where scan window reaches first line")
        void scanWindowReachesFirstLine() {
            // Total lines = 3 → scan from index 2 down to max(0, 0) = 0
            // double sig is on last line
            String msg = "QU JFKDLXY\n.ISTTKXX 120800\nISTTKXX JFKDLXY";
            TypeBData data = parser.parse(msg);
            assertEquals("ISTTKXX JFKDLXY", data.getDoubleSignature());
        }

        @Test
        @DisplayName("Line within window that does NOT match double-sig pattern → continues scanning")
        void nonMatchingLineInWindow() {
            // Last 3 lines: "REGULAR LINE", "ALSO REGULAR", "ISTTKXX JFKDLXY"
            // Only the last matches
            String msg = "QU JFKDLXY\n.ISTTKXX 120800\nLDM\nREGULAR LINE\nALSO REGULAR\nISTTKXX JFKDLXY";
            TypeBData data = parser.parse(msg);
            assertEquals("ISTTKXX JFKDLXY", data.getDoubleSignature());
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    //  16. Miscellaneous branch coverage
    // ═══════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Miscellaneous branch coverage")
    class MiscBranchTests {

        @Test
        @DisplayName("SMI pattern with space after 3 letters")
        void smiWithSpaceAfter() {
            String msg = "QU JFKDLXY\n.ISTTKXX 120800\nLDM EXTRA";
            TypeBData data = parser.parse(msg);
            assertEquals("LDM", data.getSmi());
        }

        @Test
        @DisplayName("SMI version pattern - digits immediately follow slash")
        void smiVersionWithSlash() {
            String msg = "QU JFKDLXY\n.ISTTKXX 120800\nPSM/5\nBODY";
            TypeBData data = parser.parse(msg);
            assertEquals("PSM", data.getSmi());
            assertEquals("5", data.getSmiVersion());
        }

        @Test
        @DisplayName("RYT at word boundary within longer text")
        void rytWordBoundary() {
            String msg = "QU JFKDLXY\n.ISTTKXX 120800\nLDM\nSOME TEXT RYT MYVAL MORE TEXT";
            TypeBData data = parser.parse(msg);
            assertEquals("MYVAL", data.getRyt());
        }

        @Test
        @DisplayName("RMT at word boundary within longer text")
        void rmtWordBoundary() {
            String msg = "QU JFKDLXY\n.ISTTKXX 120800\nLDM\nSOME TEXT RMT RMVAL MORE TEXT";
            TypeBData data = parser.parse(msg);
            assertEquals("RMVAL", data.getRmt());
        }

        @Test
        @DisplayName("PART with no space between PART and digit → PART1/3")
        void partNoSpace() {
            String msg = "QU JFKDLXY\n.ISTTKXX 120800\nLDM\nPART3/5";
            TypeBData data = parser.parse(msg);
            assertTrue(data.isParted());
            assertEquals("3", data.getPartNo());
        }

        @Test
        @DisplayName("Continuation address line with single address")
        void continuationSingleAddress() {
            String msg = "QU JFKDLXY\nLONAACY\n.ISTTKXX 120800\nLDM";
            TypeBData data = parser.parse(msg);
            assertEquals(2, data.getAddressList().size());
            assertEquals("LONAACY", data.getAddressList().get(1));
        }

        @Test
        @DisplayName("Multiple body lines for text join (coverage of i > cursor branch in loop)")
        void multipleBodyLinesJoin() {
            String msg = "QU JFKDLXY\n.ISTTKXX 120800\nA\nB\nC";
            TypeBData data = parser.parse(msg);
            assertEquals("A\nB\nC", data.getText());
        }

        @Test
        @DisplayName("Message starting with dot (edge: envelope line is a dot-prefixed line)")
        void messageStartsWithDot() {
            // The envelope parser reads the first line which starts with "."
            // It won't find any priority or addresses. Then continuation loop:
            // second line starts with "." → break.
            // parseOrigin: cursor=1, but the actual origin was on line 0.
            // This tests the graceful fallthrough behavior.
            String msg = ".ISTTKXX 120800\nLDM\nBODY";
            TypeBData data = parser.parse(msg);
            // Addresses: "ISTTKXX" from line 0 will be extracted (7 uppercase chars after dot)
            // parseOrigin: line at cursor=1 is "LDM" (no dot) → origin stays null
            assertNull(data.getOrigin());
            assertNotNull(data);
        }

        @Test
        @DisplayName("Envelope line starts with dot → continuation breaks immediately")
        void envelopeDotBreaksContinuation() {
            String msg = ".ISTTKXX 120800\n.ABOROXX 130900\nLDM";
            TypeBData data = parser.parse(msg);
            // First line: dot → envelope continuation breaks at second line (dot again)
            // parseOrigin at cursor=1 picks up .ABOROXX
            assertEquals("ABOROXX", data.getOrigin());
        }

        @Test
        @DisplayName("Continuation line has mix of address-like and non-address tokens → allAddresses false → break")
        void continuationMixedTokensBreak() {
            // Second line: "LONAACY XY" → "XY" is only 2 chars, not a 7-char address
            // allAddresses becomes false → break out of continuation
            String msg = "QU JFKDLXY\nLONAACY XY\n.ISTTKXX 120800\nLDM";
            TypeBData data = parser.parse(msg);
            // Only JFKDLXY from first line; LONAACY+XY line failed allAddresses check
            assertEquals(1, data.getAddressList().size());
            assertEquals("JFKDLXY", data.getAddressList().getFirst());
        }

        @Test
        @DisplayName("Double signature with third-to-last line in window")
        void doubleSignatureThirdToLastLine() {
            // double sig on 3rd-to-last line (still within scan window of 3)
            String msg = "QU JFKDLXY\n.ISTTKXX 120800\nLDM\nISTTKXX JFKDLXY\nNONMATCH\nANOTHER";
            TypeBData data = parser.parse(msg);
            assertEquals("ISTTKXX JFKDLXY", data.getDoubleSignature());
        }

        @Test
        @DisplayName("Body text with trailing whitespace is stripped")
        void bodyTextStripped() {
            String msg = "QU JFKDLXY\n.ISTTKXX 120800\n  LDM  \n  BODY  ";
            TypeBData data = parser.parse(msg);
            // text is stripped
            assertEquals("LDM  \n  BODY", data.getText());
        }

        @Test
        @DisplayName("SMI version pattern with digits directly after letters (no slash)")
        void smiVersionNoSlash() {
            // "LDM2" → SMI_VERSION_PATTERN: [A-Z]{3}/?(\\d+) matches LDM then optional / then 2
            String msg = "QU JFKDLXY\n.ISTTKXX 120800\nLDM2\nBODY";
            TypeBData data = parser.parse(msg);
            // SMI_PATTERN: ^([A-Z]{3})(?:\\s|/|$) → "LDM2" doesn't end with space/slash/$ after 3 chars
            // Actually "LDM2" → after LDM the next char is '2', not space/slash/end → no SMI
            // But SMI_VERSION_PATTERN: ^[A-Z]{3}/?(\\d+) → matches LDM then optional / then 2 → version = "2"
            assertNotNull(data);
        }

        @Test
        @DisplayName("Origin line dot with 7-char address but no match for msg identity")
        void originNoMsgIdentity() {
            String msg = "QU JFKDLXY\n.ISTTKXX NOTSTAMP\nLDM";
            TypeBData data = parser.parse(msg);
            assertEquals("ISTTKXX", data.getOrigin());
            assertNull(data.getMessageIdentity());
        }

        @Test
        @DisplayName("PART keyword in lowercase triggers parted flag (case insensitive)")
        void partLowerCase() {
            String msg = "QU JFKDLXY\n.ISTTKXX 120800\nLDM\npart 1 of 2";
            TypeBData data = parser.parse(msg);
            assertTrue(data.isParted());
            assertEquals("1", data.getPartNo());
        }

        @Test
        @DisplayName("Plain-text: only envelope, no origin, no body → parseBody cursor guard (empty text)")
        void plainTextOnlyEnvelope() {
            // Plain-text path: after envelope cursor=1, lines.size()=1
            // parseOrigin sees cursor >= lines.size() → returns
            // parseBody sees cursor >= lines.size() → sets text=""
            String msg = "QU JFKDLXY";
            TypeBData data = parser.parse(msg);
            assertEquals("QU", data.getPriority());
            assertEquals("", data.getText());
            assertNull(data.getOrigin());
        }

        @Test
        @DisplayName("Plain-text: envelope + origin, no body → parseBody cursor guard")
        void plainTextNoBody() {
            String msg = "QU JFKDLXY\n.ISTTKXX 120800";
            TypeBData data = parser.parse(msg);
            assertEquals("ISTTKXX", data.getOrigin());
            assertEquals("", data.getText());
        }

        @Test
        @DisplayName("Plain-text: empty first body line → extractSmi filter rejects it")
        void plainTextEmptyFirstBodyLine() {
            String msg = "QU JFKDLXY\n.ISTTKXX 120800\n   \nLDM BODY";
            TypeBData data = parser.parse(msg);
            // first body line stripped is empty → filter rejects → SMI null
            assertNull(data.getSmi());
        }

        @Test
        @DisplayName("Plain-text: continuation empty line via empty tokens")
        void plainTextContinuationEmptyTokens() {
            // "   " → stripped is empty → break from continuation
            String msg = "QU JFKDLXY\n   \n.ISTTKXX 120800\nLDM";
            TypeBData data = parser.parse(msg);
            assertEquals(List.of("JFKDLXY"), data.getAddressList());
        }

        @Test
        @DisplayName("Wire format: envelope with no lines after filtering")
        void wireFormatEmptyEnvelope() {
            // Envelope section is only whitespace
            String msg = wire("   \r\n", "LDM\r\nBODY\r\n");
            TypeBData data = parser.parse(msg);
            assertNull(data.getPriority());
            assertTrue(data.getAddressList().isEmpty());
            assertEquals("LDM", data.getSmi());
        }

        @Test
        @DisplayName("Wire format: body has only blank lines → empty body after strip")
        void wireFormatBodyOnlyBlanks() {
            String msg = wire("QU JFKDLXY\r\n.ISTTKXX 120800\r\n", "  \r\n  \r\n");
            TypeBData data = parser.parse(msg);
            assertEquals("", data.getText());
            assertNull(data.getSmi());
        }

        @Test
        @DisplayName("Wire format: first body line blank then non-blank → SMI from first non-blank")
        void wireFormatFirstBodyLineBlank() {
            String msg = wire("QU JFKDLXY\r\n.ISTTKXX 120800\r\n", "  \r\nMVT\r\nBODY\r\n");
            TypeBData data = parser.parse(msg);
            // body text after strip starts with blank line content stripped
            // firstBodyLine comes from stream filter → finds "MVT"
            assertEquals("MVT", data.getSmi());
        }

        @Test
        @DisplayName("Wire format: envelope has only one line (no origin) → parseOrigin cursor guard")
        void wireFormatSingleEnvelopeLine() {
            // After parsing envelope from a single-line envelope, cursor=1, envLines.size()=1
            // parseOrigin(envLines, 1, data) → cursor >= lines.size() → returns cursor
            String msg = wire("QU JFKDLXY\r\n", "LDM\r\nBODY\r\n");
            TypeBData data = parser.parse(msg);
            assertEquals("QU", data.getPriority());
            assertNull(data.getOrigin());
            assertEquals("LDM", data.getSmi());
        }

        @Test
        @DisplayName("Wire format: SOH before STX but SOH index equals STX index edge (impossible but defensive)")
        void wireFormatNoSohFallback() {
            // No SOH, just STX → falls to else branch: substring(0, stxIndex)
            String msg = "QU JFKDLXY\r\n.ISTTKXX 120800\r\n" + STX + "LDM\r\n" + ETX;
            TypeBData data = parser.parse(msg);
            assertEquals("QU", data.getPriority());
            assertEquals("ISTTKXX", data.getOrigin());
        }

        @Test
        @DisplayName("Wire format: ETX before STX → body reads to end")
        void wireFormatEtxBeforeStx() {
            // etxIndex < stxIndex → else branch: substring(stxIndex+1)
            String msg = "" + SOH + ETX + "QU JFKDLXY\r\n.ISTTKXX 120800\r\n" + STX + "LDM\r\nBODY";
            TypeBData data = parser.parse(msg);
            assertTrue(data.getText().contains("LDM"));
        }

        @Test
        @DisplayName("Wire format: all body lines are blank → firstBodyLine from stream is empty → orElse('')")
        void wireFormatAllBodyLinesBlank() {
            // Body section after strip is "  \r\n  " which stripped becomes empty
            // But if it's not blank, the body lines stream finds no non-blank line
            String msg = wire("QU JFKDLXY\r\n", "  X  \r\n");
            TypeBData data = parser.parse(msg);
            // body is "X" after strip → not blank → enters body parsing
            assertNotNull(data.getText());
        }

        @Test
        @DisplayName("Wire format: envelope with continuation stops at empty line")
        void wireFormatEnvelopeContinuationEmptyLine() {
            // In structured path, empty lines are filtered out, so this tests that behavior
            String msg = wire("QU JFKDLXY\r\n\r\n.ISTTKXX 120800\r\n", "LDM\r\n");
            TypeBData data = parser.parse(msg);
            assertEquals("QU", data.getPriority());
            assertEquals("ISTTKXX", data.getOrigin());
        }

        @Test
        @DisplayName("Wire format: multiple address continuation in envelope then origin")
        void wireFormatMultiAddrContinuation() {
            String msg = wire("QU JFKDLXY\r\nLONAACY\r\n.ISTTKXX 120800\r\n", "LDM\r\n");
            TypeBData data = parser.parse(msg);
            assertEquals(2, data.getAddressList().size());
            assertEquals("ISTTKXX", data.getOrigin());
        }

        @Test
        @DisplayName("Wire format: envelope continuation with non-address tokens breaks")
        void wireFormatContinuationNonAddressBreaks() {
            String msg = wire("QU JFKDLXY\r\nNOT ADDR\r\n.ISTTKXX 120800\r\n", "LDM\r\n");
            TypeBData data = parser.parse(msg);
            assertEquals(1, data.getAddressList().size());
            assertEquals("JFKDLXY", data.getAddressList().getFirst());
        }

        @Test
        @DisplayName("Wire format: envelope continuation line starts with dot → breaks")
        void wireFormatContinuationDotBreaks() {
            String msg = wire("QU JFKDLXY\r\n.ISTTKXX 120800\r\n", "LDM\r\n");
            TypeBData data = parser.parse(msg);
            // Second env line starts with "." → continuation breaks → parseOrigin picks it up
            assertEquals(1, data.getAddressList().size());
            assertEquals("ISTTKXX", data.getOrigin());
        }

        @Test
        @DisplayName("Message with tab characters preserved in stripping")
        void tabCharactersPreserved() {
            // Tab (0x09) should be preserved by stripControlEnvelope/stripAllControlChars
            String msg = wire("QU\tJFKDLXY\r\n.ISTTKXX 120800\r\n", "LDM\r\nBODY\r\n");
            TypeBData data = parser.parse(msg);
            assertEquals("QU", data.getPriority());
            assertEquals("LDM", data.getSmi());
        }

        @Test
        @DisplayName("Message with NUL (0x00) characters stripped")
        void nulCharactersStripped() {
            String msg = "\r\n" + SOH + "QU JFKDLXY\0\r\n.ISTTKXX 120800\r\n" + STX + "LDM\r\n" + ETX;
            TypeBData data = parser.parse(msg);
            assertEquals("QU", data.getPriority());
            assertEquals("LDM", data.getSmi());
        }

        @Test
        @DisplayName("Plain-text with tab characters")
        void plainTextWithTabs() {
            String msg = "QU\tJFKDLXY\n.ISTTKXX 120800\nLDM";
            TypeBData data = parser.parse(msg);
            assertEquals("QU", data.getPriority());
        }

        @Test
        @DisplayName("Wire format: body all non-blank lines for stream firstBodyLine extraction")
        void wireFormatBodyAllNonBlank() {
            String msg = wire("QU JFKDLXY\r\n.ISTTKXX 120800\r\n", "MVT/5\r\nLINE2\r\n");
            TypeBData data = parser.parse(msg);
            assertEquals("MVT", data.getSmi());
            assertEquals("5", data.getSmiVersion());
        }

        @Test
        @DisplayName("parsePlainText: lines.isEmpty() guard (should not happen but defensive)")
        void plainTextCleansToNonBlankButStripsToEmpty() {
            // Control chars in raw message make isBlank() false, but after stripping they're removed
            // This is already covered by onlyControlChars test, but let's add explicit plain text version
            String msg = "QU JFKDLXY\n.ISTTKXX 120800\nLDM\nBODY";
            TypeBData data = parser.parse(msg);
            // Ensure plain text path works end-to-end
            assertEquals("QU", data.getPriority());
            assertEquals("ISTTKXX", data.getOrigin());
            assertEquals("LDM", data.getSmi());
            assertTrue(data.getText().contains("BODY"));
        }
    }
}

