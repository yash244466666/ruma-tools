# 0034 — Restore Internet Speed Meter in Tool Atlas

Accepted for GitHub tester builds on 2026-11-28. The owner requested the two-mode speed meter previously distributed in the separate #247 test APK. The 68-tool tester catalog exposes its original route under Sharing & utility. Its Android implementation comes from #246/#247 and uses the current application ID and tester source set.

The foreground live meter reads monotonic device-wide byte counters via Android TrafficStats and active connection details via ConnectivityManager. Backgrounding pauses sampling and cancels an active test. Opening the tool sends no test traffic. Tapping Start speed test makes five small latency requests and transfers up to 8 MiB down and 4 MiB up to speed.cloudflare.com. The request uses no credentials or referrer. Cloudflare receives ordinary connection metadata including the requesting IP. Measurements and local addresses stay in memory for the session.

Only the tester CSP adds the exact HTTPS provider origin. The production catalog, native plugin set and permission budget retain their approved scope. Revisit public inclusion, provider availability and real-device traffic measurements under #246 and #33. Cloudflare maintains the specification of the download and upload endpoints in its speed test client. [Cloudflare speed test client](https://github.com/cloudflare/speedtest)
