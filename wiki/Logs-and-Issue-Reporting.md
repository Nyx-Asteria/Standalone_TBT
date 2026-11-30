# Logs and issue reporting

Basic session lifecycle and USB export remain automatic. Insert USB; enable diagnostic logging and restart only for detailed reproduction. Collect TBT-LOGS after export completes; include vehicle, firmware, HMG-API/NWP/STBT versions, navigation app, wired/wireless transport and symptom time.

- Session and third-party bundles: completed session/error evidence, opt-in category traces, completion markers.
- phone-projection-tbt.log, stock-guidance.log, export-status.txt: bounded snapshots, installed metadata and export state.
- aa-input.log and output logs: optional metadata; old files may contain historical payload text.
- aa-raw-packets.log and carplay-input.log: historical snapshots only; new active raw packet and legacy synchronous input capture retired.
- junction-match.log and aa-junction-match.log: optional new metadata, historical files may include coordinates and geometry.
- stock-road-graph.log and api-result.txt: optional stock research, may contain topology; old files retained.

Existing snapshot exporter can include historical files even with diagnostics off; this is intentional retention, not proof that new diagnostics ran. The local bounded HMG-API logcat spool is filtered for STBT at export; retained historical/shared log data and opt-in traces should be reviewed before sharing. A completed marker is proof of exported bytes, not functional success. No proprietary binaries or signing keys in reports.
