# Standalone Turn By Turn 1.0.0 — testing prerelease

Independent turn-by-turn navigation from Apple CarPlay and Android Auto on supported Hyundai/Kia Gen5W instrument clusters and head-up displays. Based on ch0iiih's Phone Projection TBT, forked by Nyx-Asteria.

**Testing only:** host CI and permanent signing passed for the pinned source; vehicle acceptance is pending. Android Auto and Waze compatibility are not established for this candidate. Experimental stock-map geometry requires verified engine hashes.

Requires HMG-API >=1.1.0. Remove the conflicting original wired-carplay-tbt-lx2pe package and disable legacy WCP integrated TBT if present. NWP is not required. Back up settings and logs; use supported package management if changing signer. Do not bypass signature verification.

## Downloads

- `standalone-tbt-1.0.0.zip`: original permanent-signed HMG-API update, also the preferred SPARK distribution.
- `standalone-tbt-1.0.0-hmgapi-usb.zip`: identical signed ZIP under `HMGAPI/updates/`.
- `standalone-tbt-1.0.0-nemesis-package.zip`: original NEMESIS application package containing the same signed ZIP.
- `SHA256SUMS` and `BUILD-PROVENANCE.txt`: release checksums and original signing provenance.

See [full changelog and vehicle validation plan](https://github.com/Nyx-Asteria/Standalone_TBT/blob/1.0/RELEASE-v1.0.0.md). In SPARK, add https://github.com/Nyx-Asteria/Standalone_TBT and select Latest Prerelease.

The runtime package ID remains `standalone-tbt`. No runtime rebuild or re-signing was performed for this promotion.
