<p align="center"><img src="artwork/tile.png" alt="Standalone Turn By Turn" width="600"></p>

Phone navigation on Hyundai/Kia Gen5W instrument clusters and HUDs, independent of the wireless connection mod. Based on [ch0iiih's Phone Projection TBT 1.0.5](https://github.com/ch0iiih/HMG_Phone_Projection_TBT), with English settings and a separate package identity.

[Features](wiki/Features.md) · [Installation](wiki/Installation.md) · [Compatibility](COMPATIBILITY.md) · [Troubleshooting](wiki/Troubleshooting.md) · [Build](BUILD.md) · [Releases](https://github.com/Nyx-Asteria/Standalone_TBT/releases)

## SPARK support

Add [this repository](https://github.com/Nyx-Asteria/Standalone_TBT) in [SPARK](https://github.com/Nyx-Asteria/HMG-API-Utilities), or download and import [Spark-Manifest.json](Spark-Manifest.json). Manual installation remains supported. Display branding does not change the signed standalone-tbt package identity.

## Features

- Wired and wireless Apple CarPlay and Android Auto guidance: current and upcoming maneuvers, road names, distance, destination distance, estimated arrival time and received lane guidance.
- OEM cluster and HUD output via NavigationCluster; availability depends on vehicle hardware and received data.
- Experimental stock-map intersection enlargement, including highway ramps and roundabouts when geometry is verified. Normal guidance remains the fallback.
- Road-type enlargement distance thresholds, toll plaza display, and 12-hour arrival-time formatting.
- Composite lane arrows, per-direction recommendation colors and guarded stock pocket-lane hints.
- Android Auto transient-notification distance filtering and dedicated USB diagnostic exports.

## Installation and coexistence

Requires HMG-API >=1.1.0 and a checked vehicle hook map. Remove the original Phone Projection TBT package before installing this fork. Its new ID is `standalone-tbt`; the NEMESIS ID is `hmgapi.standalone-tbt`. This is a separate installation, not an update to the original signer or ID.

With legacy Wireless CarPlay + Android Auto (WCP), disable WCP's **Integrated turn-by-turn** setting, apply and restart. Existing saved true values survive the default change, so explicitly check this setting after upgrading. Keep WCP's Wireless CarPlay master control enabled for wireless operation. The original standalone implementation has been reported working in that configuration on the US K5; the current candidate passes host build and policy CI; vehicle validation remains pending. Do not enable two navigation senders. This mod does not establish wireless connections.

See [installation](wiki/Installation.md) for package types. Version 1.0.0 is a permanently signed testing candidate; check the [Releases page](https://github.com/Nyx-Asteria/Standalone_TBT/releases) for the public prerelease. In SPARK, select Latest Prerelease. Vehicle acceptance is pending. With Nyx Wireless Projection 1.0, the standalone guidance sender remains independent; no integrated TBT setting or watchdog dependency is required.

## Compatibility and development

Basic guidance does not require native stock-map queries. The latter are restricted to exact verified engine hashes; US K5 engine compatibility remains to be established. See [compatibility](COMPATIBILITY.md) and [development](wiki/Development.md).

Upstream 1.0.5 reported 39 Java and 10 Python tests, recorded-input replays, D8 conversion, signing and ZIP validation. These are upstream results, not results of this fork.

## Diagnostics and license

Basic session logs and USB export are automatic. Enable the single diagnostic setting and restart before reproducing a detailed issue. Historical snapshots and opt-in stock-map research may contain route data. Collect the entire folder; review location and route information before sharing. See [log guide](wiki/Logs-and-Issue-Reporting.md).

AGPL-3.0; see [LICENSE](LICENSE) and [NOTICE.txt](NOTICE.txt). Original authorship and third-party notices are retained. Proprietary engines, firmware, private captures and signing keys are not distributed.

## Candidate testing

See [upgrade and vehicle-test instructions](UPDATE.md) and [previous RC2 release notes](RELEASE-v1.0.0-rc.2.md). See [RC4 candidate release notes](RELEASE-v1.0.0-rc.4.md) for changes and remaining validation. The 1.0 development branch disables experimental Waze subscription recovery entirely, including stale RC4 settings. Native Waze compatibility remains unverified. Extended diagnostic logging is optional and disabled by default; basic session evidence and automatic USB export remain available.
