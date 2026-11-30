# Installation and updates

Requires HMG-API >=1.1.0 and a checked vehicle hook map. Use the owner-signed internal candidate from the exact source in [SIGNING_HANDOFF.md](../SIGNING_HANDOFF.md).

1. Remove the original Phone Projection TBT (wired-carplay-tbt-lx2pe) through its installation manager, apply changes and restart. Do not install both.
2. Disable integrated guidance in legacy WCP or Korea Projection, if present. With NWP 1.0, STBT remains independent.
3. Back up settings/logs; if the installed standalone-tbt has a different author, remove it normally, apply and restart.
4. Place the unopened signed standalone-tbt-1.0.0.zip in HMGAPI/updates on USB, use HMG-API Updates, apply and restart. Verify checksum and signer first.

The NEMESIS application wrapper is a separate artifact; not an outer USB installer. Never extract the inner signed mod or bypass signer checks. One opt-in diagnostic setting, default off, restart required. No public release or vehicle acceptance of this candidate yet.
