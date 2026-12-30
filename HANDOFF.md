Latest: 2.5.13.38/vc68 URnetwork official SDK (guest account, quota, locations, TUN IoLoop); phone proof owed.
# Roya VPN Handoff

Latest version: 2.5.13.37/vc67 (Proton SRP + WireGuard; phone proof owed)
Previous: 2.5.13.36/vc66 (MASQUE/DNS/Windscribe code; phone proof owed)
Delivery: changelog + Drive link + private GitHub release link, exact format.
UI: Carbon components/animations/RTL preserved; no mock/fake data.

## Engine status
- Phone-proven: Lantern, Geph free, Psiphon, WebTunnel, Noir
- Code, phone proof owed: MASQUE, Windscribe WireGuard, Proton SRP/WireGuard (vc67)
- Proton Stealth: disabled honestly (no ProTUN core bundled)
- URnetwork: Blocked/stopped, needs official SDK/AAR + account/network

## Next
1. Phone-test vc67: Proton sign-in (2FA), free server, real WireGuard traffic/IP
2. Phone-test vc66 MASQUE/DNS/Wi-Fi and Windscribe WireGuard
3. URnetwork only when official SDK path is unblocked

Build vc67 verified: Actions 52831664816 success, commit 9335506b, APK 174665241 bytes, SHA c3e4bd70, v2+v3 same key, zipalign ok. Phone proof owed.

## Verification 2026-12-31 00:05 Tehran (workspace vc67 source)
- Source in workspace: roya-vpn-vc67 snapshot dad03d0; gradle.properties 2.5.13.37/vc67, app/build.gradle.kts reads versionCode/versionName from those properties.
- vc66/vc67 code present: direct connectivity domains (miui/xiaomi/connectivitycheck) + udp:53 DNS separated to direct DoH in XrayJsonBuilder; MASQUE h3->h2 via CarbonEngineController.UDP_TO_TCP and WarpMasque h2/h3 profiles; Windscribe wireguardConfig (WgConfigs/init+connect); Proton SRP signIn in Proton.kt.
- Build: GitHub Actions 52831664816 success (per handoff); artifact RoyaVPN-2.5.13.37-vc67.apk 174665241 bytes, SHA-256 c3e4bd70... re-verified locally against .sha256 file. No new local build run in this check.
- Phone proof still owed: Proton sign-in/traffic, MASQUE fallback traffic, DNS/Wi-Fi, Windscribe WireGuard traffic. Nothing marked phone-verified.
