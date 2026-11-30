# Standalone TBT 1.0.0 (internal candidate)

## Changelog
- Independent CarPlay and Android Auto cluster guidance; no mandatory NWP watchdog or identity dependency.
- Preserve native guidance, lane recipes, distance policy and USB export from RC4.
- One opt-in diagnostics setting. Disable unverified experimental Waze retry even with persisted RC settings.
- Honor diagnostics toggle in session recorder; retire redundant synchronous CarPlay flat trace. Preserve basic lifecycle/error recording and verified USB export.
- Bounded asynchronous AA/Binder metadata diagnostics; no new raw S/P packet files. Retain prior captures.
- Serialize source-switch subscription recovery, invalidate superseded delayed refreshes, guard finalization recording and reset first-event diagnostics per session.
- Gate stock graph research captures and use bounded asynchronous junction metadata, while retaining live map guidance and historical exports.
- Stable HMG-API 1.1.0 floor and SDK; new signing identity by owner decision.

## Validation
Parked install, restart, CarPlay connect/reconnect, Apple Maps and Google Maps maneuver/distance/lanes, route stop and source switch, wired/wireless, Classic/Ultra, Waze unsupported behavior (not claimed supported), AA independently (unverified), stock guidance fallback, diagnostics off/on, USB complete markers and interrupted-session recovery. No vehicle validation for this candidate yet.
