# ALTOPRINT — Feasibility Report: Epson EcoTank L3210 over USB OTG

Version: 1.0 — Phase 1 deliverable
Project owner: ALTOMEDIA INDONESIA
Target: Android 8.0+ (API 26), Kotlin / Jetpack Compose, USB OTG only

This report records the technical and legal feasibility of the two hardware
functions requested in the master brief: printing and scanning on an Epson
EcoTank L3210 through Android USB Host (OTG). It separates confirmed facts from
hypotheses and states clearly what has NOT been verified on hardware.

---

## 1. Device identity (confirmed)

- USB Vendor ID: 0x04B8 (Seiko Epson).
- Product ID for "L3210 Series": **0x1188**.
  Source: sane-backends `doc/descriptions/epson2.desc` and
  `backend/epson2_usb.c` (`0x1188, /* L3210 Series */`), which sit next to the
  sibling entries 0x1141 (L3100), 0x1142 (L3110), 0x1189 (L3200).

## 2. Printing feasibility

### 2.1 Protocol family
Epson consumer inkjets of this generation use **ESC/P-R (ESC/P Raster)**, a
raster page-description language in the ESC/P family. Epson's own Linux driver
(ESC/P-R / "Epson Inkjet Printer Driver 2") only works with printers that
support the ESC/P-R language. The command stream has a documented shape:

    ESC + group letter + little-endian uint32 payload length + 4-byte command name

known commands include `setq`, `setj`, `sttp`, `setn`, `dsnd`, `endp`, `endj`.
Pixels are sent as 8-bit samples (this project uses 8-bit RGB) and may be
run-length compressed.

Evidence:
- Wikipedia ESC/P, "Variants": ESC/P-R is used by many Epson inkjets.
- Epson-published `epson-inkjet-printer-escpr2` README: the driver only works
  with printers supporting the Epson ESC/P-R language.
- `github.com/rya112/epson-l3150-plus` — clean-room, **MIT-licensed** Kotlin
  encoder; prints to an L3150 (same EcoTank family) over USB OTG. The author
  states the stream was obtained by observing the packaged Linux driver output
  and that no driver source was copied.
- `github.com/Ghermin/impression-locale` — Java ESC/P-R writer used in an
  Android PrintService plugin, **GPL-2.0-or-later**.

### 2.2 Is the L3210 specifically confirmed to accept the ESC/P-R stream?
**Not confirmed.** Evidence is mixed:
- Sibling models L3100/L3110/L3150/L3160/L3200/L3250 etc. appear in Epson's
  ESC/P-R model lists.
- A community report shows an L3210 printing on Linux through CUPS with an
  Epson "escpr" driver, and Epson ships an `EPSON_L3210_Series.ppd` in its
  universal Linux driver package.
- The L3210/L3200 names are absent from some extracted model lists, so the
  exact variant is unconfirmed until a hardware test is performed.

### 2.3 Legal position — chosen approach
Porting the Epson GPL/LGPL drivers or SANE into the app would force the whole
application under GPL, or create contested combined works. The brief requires a
professional, maintainable, closed-brand application.

**Decision:** implement a **clean-room ESC/P-R raster encoder** in Kotlin, based
only on the publicly documented command framing and the MIT-licensed reference
behaviour, with no copying of GPL driver source. The encoder is isolated behind
a `PrinterBackend` interface so it can be replaced by an Epson partner SDK if
the owner later obtains one.

Status: implemented, unit-tested at the byte level, **not yet verified on a
physical L3210**. See `docs/HARDWARE_TEST_PLAN.md`.

### 2.4 Official Epson Android SDK
No public Epson Android SDK for consumer inkjets was found. Epson's public
Android SDKs (ePOS SDK, TM library) target TM-series POS receipt printers and
the L3210 is not an ESC/POS device. Epson's consumer path is apps/plugins
(Epson Print Enabler, Smart Panel, iPrint), not a linkable library. This report
does not claim an SDK exists.

## 3. Scanning feasibility

### 3.1 Protocol
- The L3210 is a flatbed CIS scanner using the Epson **ESC/I-2** command family
  over a vendor-specific USB interface (not the USB scanner class).
- SANE's `epson2` backend explicitly lists:
  - `:model "L3210 Series"`, `:interface "USB"`, `:usbid "0x04b8" "0x1188"`.
- No open-source Android implementation of ESC/I-2 was found. SANE
  `sane-backends` is GPL-2+ and Linux/libusb oriented, not an Android library.

### 3.2 Legal/effort assessment
A correct ESC/I-2 implementation requires the proprietary command set; the only
practical reference is the GPL `epson2` source. A clean-room implementation
without documentation is high-risk and large.

**Decision for v1.0:** the scanner module, USB detection, job manager, UI,
storage, crop/rotate/editor and PDF output are implemented, but the protocol
engine is delivered as a **gated experimental backend** that is disabled by
default and reports "backend not verified" instead of returning fake scans.
The app never fabricates scan output. A concrete, legal path to enable real
scanning is documented for the owner (see section 5).

## 4. USB transport notes
- Android USB Host API provides transport only: detection, permission, claim
  interface, bulk transfer, close. It is not a printer or scanner driver.
- Print path uses the bulk-OUT endpoint of the printer interface. Endpoints and
  interfaces are discovered dynamically from descriptors, never hard-coded.
- The scanner path uses a vendor-specific interface; interface/endpoint numbers
  must be discovered at runtime and validated before any transfer.
- Permission is requested through `UsbManager.requestPermission` with a
  `PendingIntent`; denial, detach, cable pull, timeout, and busy states are
  handled and surfaced to the UI.
- No aggressive polling: device attach/detach is driven by broadcasts, and
  status refresh is throttled.

## 5. Recommended next steps for the owner (hardware)
1. `lsusb -v -d 04b8:1188` on a Linux host to dump interfaces/endpoints for
   print and scan.
2. Print a one-page ESC/P-R test stream from this app on a physical L3210 to
   settle the ESC/P-R variant question.
3. For scanning: obtain a licence for an Epson scanning SDK if one is offered to
   partners, or approve a GPL-licensed out-of-process scanner component, or use
   Epson Smart Panel via a share/export hand-off. eSCL/WSD scanning was not
   confirmed for this USB-only model.

## 6. Honesty statement
This project does not claim that printing or scanning has been verified on a
physical Epson L3210 unless `docs/HARDWARE_TEST_PLAN.md` records a completed
test with device model, cable, Android version, and result. Until then, the
corresponding screens state that hardware verification is pending.
