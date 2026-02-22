# ✈️ MSW Type B Parser

A high-performance, pure **Java 21** parser for aviation **Type B** (SITA/AFTN) messages. Supports both the real **SITA wire format** (with ASCII control characters SOH/STX/ETX) and plain-text messages. Extracts envelope, origin, body, and all standard fields into a structured DTO — with zero external runtime dependencies.

---

## 📋 Table of Contents

- [Overview](#overview)
- [Type B Message Format](#type-b-message-format)
- [Extracted Fields](#extracted-fields)
- [Quick Start](#quick-start)
- [Usage](#usage)
- [Project Structure](#project-structure)
- [Build & Test](#build--test)
- [Code Coverage](#code-coverage)
- [Design Decisions](#design-decisions)
- [Requirements](#requirements)

---

## Overview

Type B messages are the industry-standard text-based format used in aviation telecommunications (SITA, AFTN). They carry operational data such as **Load Distribution Messages (LDM)**, **Movement Messages (MVT)**, **Availability Messages (AVS)**, **Passenger Service Messages (PSM)**, and more.

This library parses a raw Type B message string and returns a fully populated `TypeBData` object containing:

- **Envelope**: priority code and recipient address list
- **Origin**: sender address and message identity (timestamp)
- **Body**: full text, SMI, version, RYT/RMT references, boolean flags, part info, and double signature

---

## Type B Message Format

### SITA Wire Format (Primary)

Real SITA messages use ASCII control characters to delimit the envelope and body:

```
\r\n
<SOH>                                         ← Start of Heading (0x01)
QD ISTXDTK                                    ← Priority (QD) + Address list
.ISTTEPK080100                                ← Origin (dot-prefixed) + timestamp
<STX>                                         ← Start of Text (0x02)
AVS                                           ← SMI (Standard Message Identifier)
.PK0300M02SEPASKHIISB                         ← Message body / text
PK0300L02SEPASKHIISB
PK0300K02SEPASKHIISB
<ETX>                                         ← End of Text (0x03)
```

| Control Char | Hex  | Purpose                                |
|-------------|------|----------------------------------------|
| **SOH**     | 0x01 | Start of Heading — begins the envelope |
| **STX**     | 0x02 | Start of Text — separates envelope from body |
| **ETX**     | 0x03 | End of Text — marks end of message     |

### Plain-Text Format (Legacy Fallback)

Messages without control characters are also supported:

```
QU JFKDLXY LONAACY              ← Priority (QU) + Address list (7-char SITA addresses)
.ISTTKXX 120800                  ← Origin (dot-prefixed sender address + timestamp)
LDM                              ← SMI (Standard Message Identifier)
1/TK0012/12DEC ISTJFK            ← Message body / text
-NIL-
SI PAX/0
RYT MYREF01                      ← Reference to Your Text
RMT YOURREF02                    ← Reference to My Text
ISTTKXX JFKDLXY                  ← Double signature (sender + first recipient)
```

### Envelope Line(s)

| Token     | Description                                         |
|-----------|-----------------------------------------------------|
| `QU`      | 2-letter priority code (`QU`, `QN`, `QK`, `QD`, `QX`, `SS`, `DD`, `FF`) |
| `JFKDLXY` | 7-character SITA/AFTN address (multiple allowed)   |

Address continuation lines (containing only 7-char addresses) are supported.

### Origin Line

Starts with a **dot** (`.`), followed by a 7-char sender address and an optional 6-digit timestamp (`DDHHMI`). The timestamp may be directly concatenated (e.g., `.ISTTEPK080100`) or space-separated (e.g., `.ISTTKXX 120800`).

### Body

In wire format: everything between **STX** and **ETX**.  
In plain-text format: everything after the origin line.

---

## Extracted Fields

| Field              | Type                | Description                                          |
|--------------------|---------------------|------------------------------------------------------|
| `priority`         | `String`            | 2-letter priority code (e.g., `QU`, `QN`)            |
| `addressList`      | `List<String>`      | Recipient 7-char SITA addresses                      |
| `shortAddressList` | `List<List<String>>` | Addresses grouped by routing indicator (first 3 chars)|
| `routingIndicator` | `String`            | First 3 chars of the first address                   |
| `origin`           | `String`            | 7-char sender address                                |
| `messageIdentity`  | `String`            | 6-digit timestamp from origin line (DDHHMI)          |
| `text`             | `String`            | Full body text                                       |
| `smi`              | `String`            | Standard Message Identifier (e.g., `LDM`, `MVT`)    |
| `smiVersion`       | `String`            | Version number after SMI (e.g., `2` from `MVT/2`)   |
| `ryt`              | `String`            | Reference to Your Text value                         |
| `rmt`              | `String`            | Reference to My Text value                           |
| `doubleSignature`  | `String`            | Double signature line (two 7-char addresses)         |
| `cor`              | `boolean`           | `true` if body contains `COR` (correction)           |
| `dupeToFollow`     | `boolean`           | `true` if body contains `DUPE` (duplicate to follow) |
| `pdm`              | `boolean`           | `true` if body contains `PDM`                        |
| `parted`           | `boolean`           | `true` if message is multi-part                      |
| `partNo`           | `String`            | Part number (e.g., `2` from `PART 2 OF 3`)          |

---

## Quick Start

### Parsing a SITA Wire Format Message

```java
TypeBParser parser = new TypeBParser();

// Real SITA wire format with SOH/STX/ETX control characters
String rawMessage = "\r\n" + (char) 0x01 +            // SOH
        "QD ISTXDTK\r\n" +
        ".ISTTEPK080100\r\n" +
        (char) 0x02 +                                   // STX
        "AVS\r\n" +
        ".PK0300M02SEPASKHIISB\r\n" +
        "PK0300L02SEPASKHIISB\r\n" +
        (char) 0x03;                                     // ETX

TypeBData data = parser.parse(rawMessage);

System.out.println(data.getPriority());        // QD
System.out.println(data.getOrigin());          // ISTTEPK
System.out.println(data.getMessageIdentity()); // 080100
System.out.println(data.getSmi());             // AVS
System.out.println(data.getAddressList());     // [ISTXDTK]
```

### Parsing a Plain-Text Message (Legacy)

```java
TypeBParser parser = new TypeBParser();

String rawMessage = """
        QU JFKDLXY LONAACY
        .ISTTKXX 120800
        LDM
        1/TK0012/12DEC ISTJFK
        -NIL-
        SI PAX/0
        RYT MYREF01
        RMT YOURREF02
        ISTTKXX JFKDLXY
        """;

TypeBData data = parser.parse(rawMessage);

System.out.println(data.getPriority());        // QU
System.out.println(data.getOrigin());          // ISTTKXX
System.out.println(data.getMessageIdentity()); // 120800
System.out.println(data.getSmi());             // LDM
System.out.println(data.getAddressList());     // [JFKDLXY, LONAACY]
System.out.println(data.getRyt());             // MYREF01
System.out.println(data.getRmt());             // YOURREF02
System.out.println(data.getDoubleSignature()); // ISTTKXX JFKDLXY
```

---

## Usage

### As a Library

Add the parser to your project and use the single entry point:

```java
TypeBParser parser = new TypeBParser();
TypeBData result = parser.parse(rawMessageString);
```

The parser is:
- **Dual-format**: auto-detects SITA wire format (SOH/STX/ETX) vs plain-text
- **Thread-safe**: all regex patterns are pre-compiled as `static final` constants
- **Null-safe**: `null`, empty, or blank inputs return an empty `TypeBData` (never throws)
- **Tolerant**: malformed messages are parsed on a best-effort basis

### Parsing Logic

1. **Auto-detection**: If the message contains an STX (0x02) character, it's treated as SITA wire format. Otherwise, plain-text parsing is used.
2. **Wire format**: The envelope (between SOH and STX) is parsed for priority, addresses, and origin. The body (between STX and ETX) is parsed for SMI, flags, references, etc.
3. **Plain-text format**: Line-by-line heuristic parsing identifies priority, addresses, origin, and body.

### Demo Main Class

A built-in demo can be run with:

```bash
mvn compile exec:java -Dexec.mainClass=org.thy.Main
```

---

## Project Structure

```
msw-typeb-parser/
├── pom.xml                                    # Maven build (Java 21, Lombok, JUnit 5, JaCoCo)
├── README.md
└── src/
    ├── main/java/org/thy/
    │   ├── Main.java                          # Demo / smoke-test entry point
    │   ├── TypeBData.java                     # DTO (Lombok @Data)
    │   └── TypeBParser.java                   # Core parser (pure Java, no external deps)
    └── test/java/org/thy/
        └── TypeBParserTest.java               # Comprehensive JUnit 5 test suite (120 tests)
```

---

## Build & Test

### Prerequisites

- **Java 21+** (JDK)
- **Maven 3.9+**

### Build

```bash
mvn clean compile
```

### Run Tests

```bash
mvn clean test
```

### Generate Coverage Report

```bash
mvn clean test
```

The HTML report will be available at:

```
target/site/jacoco/index.html
```

---

## Code Coverage

The test suite achieves **98% instruction coverage** and **92% branch coverage** across the parser and DTO, with **120 tests** across 18 nested test classes.

| Test Category                  | # Tests | Focus                                          |
|--------------------------------|---------|------------------------------------------------|
| `TypeBDataTests`               | 10      | DTO getters/setters, equals, hashCode, toString|
| `NullEmptyBlankTests`          | 6       | Null, empty, blank input → early return        |
| `PriorityTests`                | 9       | All valid priority codes + missing priority    |
| `AddressListTests`             | 7       | Single/multi address, continuation, edge cases |
| `ShortAddressListTests`        | 2       | Routing indicator grouping                     |
| `OriginTests`                  | 5       | Standard origin, missing, invalid, no-space    |
| `BodyTextTests`                | 3       | Body join, empty body, envelope-only           |
| `SmiTests`                     | 7       | SMI extraction, versions, edge patterns        |
| `RytRmtTests`                  | 4       | RYT/RMT presence & absence                     |
| `FlagTests`                    | 6       | COR/DUPE/PDM flags, case-insensitive           |
| `DoubleSignatureTests`         | 4       | Signature detection & scan window              |
| `PartTests`                    | 4       | PART N OF M, PART N/M, no part                 |
| `EdgeCaseTests`                | 14      | Wire format, legacy, MESSAGE1, all flags       |
| `OriginCursorGuardTests`       | 1       | Cursor boundary in origin parsing              |
| `BodyCursorGuardTests`         | 1       | Cursor boundary in body parsing                |
| `DoubleSigBoundaryTests`       | 2       | Scan window boundary conditions                |
| `MiscBranchTests`              | 35      | Wire/plain-text branches, control chars, tabs  |

### Per-Class Coverage

| Class          | Instructions | Branches | Lines | Methods |
|----------------|-------------|----------|-------|---------|
| `TypeBParser`  | 99%         | 94%      | 100%  | 100%    |
| `TypeBData`    | 97%         | 91%      | 100%  | 100%    |

> The remaining missed branches are in Lombok-generated `equals()`/`hashCode()` null-check cascades and JaCoCo-internal `||` condition decomposition in control-character stripping loops.

---

## Design Decisions

| Decision                          | Rationale                                                  |
|-----------------------------------|------------------------------------------------------------|
| **SOH/STX/ETX wire format support** | Handles real SITA messages as they arrive on the wire    |
| **Auto-detect format**            | Transparently supports both wire and plain-text messages   |
| **Pure Java 21, no external deps**| Minimal footprint, no transitive dependency risk           |
| **Pre-compiled `Pattern` constants** | Thread-safe, compiled once, maximum regex performance   |
| **Structured + heuristic parsing**| Wire format uses STX delimiter; plain-text uses cursor     |
| **Lombok for DTO only**          | Reduces boilerplate on the data class; parser is plain Java|
| **Best-effort parsing**          | Malformed messages produce partial results, never exceptions|
| **`Optional` for SMI extraction** | Clean null-safe flow for conditional extraction            |
| **Case-insensitive flag matching**| Tolerates mixed-case real-world messages                   |
| **Control char stripping**       | Cleanly removes SOH/STX/ETX/NUL while preserving CR/LF/HT|

---

## Requirements

| Component    | Version   |
|--------------|-----------|
| Java (JDK)   | 21+       |
| Maven        | 3.9+      |
| Lombok       | 1.18.30   |
| JUnit 5      | 5.10.2    |
| JaCoCo       | 0.8.11    |

> **Note:** Lombok and JUnit are compile/test-time only. The parser itself has **zero runtime dependencies** beyond the Java standard library.

---

## License

This project is for internal use. Contact the repository owner for licensing details.
