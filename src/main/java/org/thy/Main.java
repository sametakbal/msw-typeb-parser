package org.thy;

/**
 * Demo / smoke-test for {@link TypeBParser}.
 * Run with: mvn compile exec:java -Dexec.mainClass=org.thy.Main
 */
public class Main {

    public static void main(String[] args) {
        final String MESSAGE1 = "\r\n" + ASCIIControlChar.SOH +
                "QD ISTXDTK\r\n" +
                ".ISTTEPK080100\r\n" +
                ASCIIControlChar.STX + "AVS\r\n" +
                ".PK0300M02SEPASKHIISB\r\n" +
                "PK0300L02SEPASKHIISB\r\n" +
                "PK0300K02SEPASKHIISB\r\n" +
                "PK0300I02SEPASKHIISB\r\n" +
                "PK0300H02SEPASKHIISB\r\n" +
                "PK0300P02SEPASKHIISB\r\n" +
                "PK0300Z02SEPASKHIISB\r\n" +
                "PK0300Y02SEPASKHIISB\r\n" +
                "PK0300X02SEPASKHIISB\r\n" +
                "PK0300W02SEPASKHIISB\r\n" +
                ASCIIControlChar.ETX;

        TypeBParser parser = new TypeBParser();

        // ── Test 0: Real SITA wire format (MESSAGE1) ────────────────
        System.out.println("═══ Test 0: SITA Wire Format (SOH/STX/ETX) ═══");
        TypeBData result0 = parser.parse(MESSAGE1);
        assertEq("Priority", "QD", result0.getPriority());
        assertEq("Origin", "ISTTEPK", result0.getOrigin());
        assertEq("MsgIdentity", "080100", result0.getMessageIdentity());
        assertEq("SMI", "AVS", result0.getSmi());
        assertEq("Addr count", "1", String.valueOf(result0.getAddressList().size()));
        assertEq("Addr[0]", "ISTXDTK", result0.getAddressList().get(0));
        System.out.println("Text:\n" + result0.getText());
        System.out.println();

        // ── Test 1: Standard LDM message (SOH/STX/ETX format) ──────
        String sample1 = "\r\n" + ASCIIControlChar.SOH +
                "QU JFKDLXY LONAACY\r\n" +
                ".ISTTKXX 120800\r\n" +
                ASCIIControlChar.STX + "LDM\r\n" +
                "1/TK0012/12DEC ISTJFK\r\n" +
                "-NIL-\r\n" +
                "SI PAX/0\r\n" +
                ASCIIControlChar.ETX;

        System.out.println("═══ Test 1: Standard LDM (wire format) ═══");
        TypeBData result1 = parser.parse(sample1);
        assertEq("Priority", "QU", result1.getPriority());
        assertEq("Origin", "ISTTKXX", result1.getOrigin());
        assertEq("MsgIdentity", "120800", result1.getMessageIdentity());
        assertEq("SMI", "LDM", result1.getSmi());
        assertEq("Addr count", "2", String.valueOf(result1.getAddressList().size()));
        assertEq("Addr[0]", "JFKDLXY", result1.getAddressList().get(0));
        assertEq("Addr[1]", "LONAACY", result1.getAddressList().get(1));
        assertEq("COR flag", "false", String.valueOf(result1.isCor()));
        assertEq("DUPE flag", "false", String.valueOf(result1.isDupeToFollow()));
        System.out.println("Text:\n" + result1.getText());
        System.out.println();

        // ── Test 2: MVT with COR flag and RYT (wire format) ────────
        String sample2 = "\r\n" + ASCIIControlChar.SOH +
                "QN FRAABXY\r\n" +
                ".ABOROXX 150930\r\n" +
                ASCIIControlChar.STX + "MVT/2\r\n" +
                "TK0045/15DEC ISTFRA\r\n" +
                "AD1500/1505\r\n" +
                "COR\r\n" +
                "RYT ABC123\r\n" +
                ASCIIControlChar.ETX;

        System.out.println("═══ Test 2: MVT with COR & RYT (wire format) ═══");
        TypeBData result2 = parser.parse(sample2);
        assertEq("Priority", "QN", result2.getPriority());
        assertEq("Origin", "ABOROXX", result2.getOrigin());
        assertEq("SMI", "MVT", result2.getSmi());
        assertEq("SMI version", "2", result2.getSmiVersion());
        assertEq("COR flag", "true", String.valueOf(result2.isCor()));
        assertEq("RYT", "ABC123", result2.getRyt());
        System.out.println();

        // ── Test 3: Multi-part message with DUPE (wire format) ──────
        String sample3 = "\r\n" + ASCIIControlChar.SOH +
                "QU JFKDLXY\r\n" +
                ".ISTTKXX 121000\r\n" +
                ASCIIControlChar.STX + "ASM\r\n" +
                "DUPE\r\n" +
                "PART 2 OF 3\r\n" +
                "SOME BODY TEXT\r\n" +
                "RMT REF999\r\n" +
                ASCIIControlChar.ETX;

        System.out.println("═══ Test 3: Multi-part + DUPE (wire format) ═══");
        TypeBData result3 = parser.parse(sample3);
        assertEq("DUPE flag", "true", String.valueOf(result3.isDupeToFollow()));
        assertEq("Parted", "true", String.valueOf(result3.isParted()));
        assertEq("PartNo", "2", result3.getPartNo());
        assertEq("RMT", "REF999", result3.getRmt());
        assertEq("SMI", "ASM", result3.getSmi());
        System.out.println();

        // ── Test 4: Null / empty input resilience ───────────────────
        System.out.println("═══ Test 4: Null & Empty ═══");
        TypeBData nullResult = parser.parse(null);
        TypeBData emptyResult = parser.parse("");
        TypeBData blankResult = parser.parse("   ");
        assertEq("Null origin", null, nullResult.getOrigin());
        assertEq("Empty origin", null, emptyResult.getOrigin());
        assertEq("Blank origin", null, blankResult.getOrigin());
        System.out.println();

        // ── Test 5: Double signature (wire format) ──────────────────
        String sample5 = "\r\n" + ASCIIControlChar.SOH +
                "QU JFKDLXY\r\n" +
                ".ISTTKXX 121000\r\n" +
                ASCIIControlChar.STX + "LDM\r\n" +
                "BODY TEXT\r\n" +
                "ISTTKXX JFKDLXY\r\n" +
                ASCIIControlChar.ETX;

        System.out.println("═══ Test 5: Double Signature (wire format) ═══");
        TypeBData result5 = parser.parse(sample5);
        assertEq("DoubleSig", "ISTTKXX JFKDLXY", result5.getDoubleSignature());
        System.out.println();

        System.out.println("✅ All tests passed!");
    }

    private static void assertEq(String label, String expected, String actual) {
        if (expected == null && actual == null) {
            System.out.printf("  ✓ %-14s = null%n", label);
            return;
        }
        if (expected != null && expected.equals(actual)) {
            System.out.printf("  ✓ %-14s = %s%n", label, actual);
            return;
        }
        System.err.printf("  ✗ %-14s  expected [%s] but got [%s]%n", label, expected, actual);
        throw new AssertionError(label + ": expected [" + expected + "] but got [" + actual + "]");
    }

    /**
     * Minimal assertion error to fail fast.
     */
    private static final class AssertionError extends RuntimeException {
        AssertionError(String message) {
            super(message);
        }
    }
}

class ASCIIControlChar {
    public static final char NUL = 0;
    public static final char SOH = 1;
    public static final char STX = 2;
    public static final char ETX = 3;
    public static final char EOT = 4;
    public static final char ENQ = 5;
    public static final char ACK = 6;
    public static final char BEL = 7;
    public static final char BS = 8;
    public static final char HT = 9;
    public static final char LF = 10;
    public static final char VT = 11;
    public static final char FF = 12;
    public static final char CR = 13;
    public static final char SO = 14;
    public static final char SI = 15;
    public static final char DLE = 16;
    public static final char DC1 = 17;
    public static final char DC2 = 18;
    public static final char DC3 = 19;
    public static final char DC4 = 20;
    public static final char NAK = 21;
    public static final char SYN = 22;
    public static final char ETB = 23;
    public static final char CAN = 24;
    public static final char EM = 25;
    public static final char SUB = 26;
    public static final char ESC = 27;
    public static final char FS = 28;
    public static final char GS = 29;
    public static final char RS = 30;
    public static final char US = 31;
}