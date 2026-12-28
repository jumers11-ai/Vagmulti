# Changelog

## 0.2.0

- Interfejs w całości po polsku (ok. 380 fraz; silniki obliczeniowe nietknięte).
- Nowy motyw AMOLED: czysta czerń, bursztynowy akcent, cele dotykowe 44 px,
  przewijany pasek zakładek, obsługa safe-area — ten sam arkusz działa
  na telefonie i na desktopie.
- Nowa zakładka **Wsad**: identyfikacja wielu plików naraz z eksportem CSV
  oraz wsadowe operacje (immo, SVRL, głęboki bieg jałowy, turbo choo,
  masa powietrza, usunięcie weryfikacji startowej) z pobraniem wyniku jako ZIP.
  Odpowiednik komend `index` i `batch` z CLI. Zapis ZIP własny, bez zależności.
- Edytor map: skalowanie wartości osi i komórek o procent (`scaleAxis`
  był w silniku, ale nie miał interfejsu).
- Nowe narzędzie **Kąt wtrysku (SOI)** — mapy udostępniane przez `soiMaps`,
  wcześniej nieosiągalne z UI.
- Kontrola przed wgraniem daje teraz jednoznaczny werdykt
  (GOTOWY DO WGRANIA / NIE WGRYWAJ) wraz z powodem.
- Poprawna polska odmiana liczebników w komunikatach.
- Kopiowanie dziennika operacji do schowka.

## 0.1.0

First public release.

- EDC15P multimap (2/3 maps, gauge toggle, EEPROM persistence, VIN lock removal,
  codeblock clone) - byte-identical to the reference implementation.
  Stalk-less **brake+accelerator** trigger profile, a trigger-bit override for the full
  stub and brake/throttle address override for the brake profile.
- Pre-flash checklist on the File tab; batch/plan CLI; EDC16/EDC17 identification.
- Checksums: Edc15pV41 / V2, layout recovery from the trailer tag, boot
  checksum-verify delete/restore.
- Maps: catalog + structural detection, editable cells and axes.
- Stage ladder: Stage 1 / 2 / 3, Measured (medians from 289 real tune pairs),
  Max, Custom, Smoky; rpm-aware fuel target, air/lambda model, turbo-fit check.
- DTC: captured tables for three SWs, value-located generic scan, disable.
- Tools: smoke limiters, EGR off, MAP sensor 3/4/6 bar, rev limiter (SVRL),
  deep idle, turbo choo,
  MAF/airmass scaling, codeblock sync, immobiliser off/restore, calculators.
- Compare and undo/redo.
- Defs tab for .edcdef definition packs (checksums external).
- CLI with the same engines (info/maps/stage1/dtc/immo/ckverify/airmass/sync/
  axisscale/deepidle/flutter/idlevnt/index/install).
- 86 suite + 31 CLI + 56 Python checks, browser test.
