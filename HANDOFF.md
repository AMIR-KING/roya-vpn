vc174 2.5.13.144: icons exact vc95, UI vc101, RoyaTG layer probe+rotation, Proton/URnetwork isolated modules, UR REST guest fallback. Phone proof owed.
Delivery vc101: run 212 success commit e57c17f; APK 200496480 bytes SHA256 cb6f12e874db1ff85b856870b866a85e500a655e9c4870e2e9936f90dad36947; GitHub release v2.5.13.71-vc101; Drive https://drive.google.com/uc?id=1AGX5p_YdeBfRm_z4EUuGgjmOarsGLXwf&export=download. Phone proof owed.
Latest: 2.5.13.71/vc101 final combined + Hysteria2 root fix (Xray pin normalization/verifyPeerCertByName/no TCP sockopt on QUIC/info log/redacted stage log; sing-box invalid certificate_sha256 removed). AWG/3x-ui AWG+MASQUE/sing-box WG, Windscribe deleted, URnetwork identity+personal login, Proton DoH-by-IP. Mihomo/ProTUN cores not bundled. Phone proof owed.
Latest: 2.5.13.71/vc101 final combined (AWG/3x-ui AWG+MASQUE/sing-box WG, Windscribe deleted, URnetwork identity+personal login, Proton DoH-by-IP). Mihomo/ProTUN cores not bundled. Phone proof owed.

Latest: 2.5.13.70/vc100 final combined: AWG .conf/3x-ui AWG+MASQUE, Windscribe deleted, URnetwork identity/personal login, Proton DoH-by-IP. Mihomo/ProTUN cores not bundled. Phone proof owed.

Latest: 2.5.13.69/vc99 final: AWG .conf/3x-ui + Windscribe deleted + URnetwork identity/personal login + Proton DoH-by-IP login fallback. Mihomo/ProTUN cores not bundled (separate). Phone proof owed.

Latest: 2.5.13.68/vc98 Windscribe deleted completely; URnetwork stable identity + quota/locations cache; includes vc97 AWG .conf/3x-ui fixes. Phone proof owed.

Latest: 2.5.13.67/vc97 AWG .conf fix (Reserved preserved in parseConf, full Mihomo amnezia-wg-option fields, AwgService generation/replace); phone proof owed: import the same .conf again, handshake + rx/tx > 0 + exit IP. Core amneziawg-go v3.1.20261221 libwg-go.so; no Mihomo binary (Clash/Mihomo YAML parser only); AmneziaVPN vpn:// parser present; no dedicated 3x-ui import/export. vc97 also: 3x-ui/Xray JSON protocol=amneziawg (array/bare/outbounds) imports losslessly to official AWG core, never Xray unknown config id. Mihomo: YAML format import only (ClashYaml -> existing cores); NO Mihomo binary in vc97 - real core needs GPL-3.0 arm64 build + TUN fd integration + UI entry, separate version, not faked.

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


## Mozilla (Foxhole) — functional / phone-confirmed (2026-12-31)

- Status: **اعمال شده (تأییدشده)** — functional and phone-confirmed.
- Official Mozilla sign-in page, without captcha/SRP friction, with secure session storage.
- Pair another device by QR or a 4-word code.
- Shows active account, remaining quota, city count, and a server-list refresh button.
- Fastest-city selection and full tunnel settings: HTTP/3 QUIC, Cloudflare DNS, IPv4/IPv6 mode, MTU, test address, automatic relay.
- Personal Cloudflare Worker relay with a 4-step guide and copyable Worker code.
- Other engine statuses are unchanged by this update; each still needs completion or real phone testing as recorded in PROJECT_STATUS.md.

## Reference pattern for account-based engines

Use Mozilla (Foxhole) as the reference UX/architecture pattern — **official login + session + device pairing + personal relay** — when completing other account-based engines (Windscribe, Proton, URnetwork): prefer the provider's official sign-in flow and a securely stored session, device pairing (QR / short code) where the provider supports it, and an optional personal relay (e.g. the user's own Cloudflare Worker) with a short guided setup, instead of fighting captcha/token/SRP flows directly in-app. Keep the same simple, smooth experience: active account, remaining quota, server/city count, refresh, fastest-server pick, and full tunnel settings. This is a pattern to follow where each provider's official flow allows it; it does not change any other engine's current status, and each still needs completion and real phone testing before it can be marked confirmed.

## UI/UX standard for account-based engines — Mozilla (Foxhole) pattern (2026-12-31)

The successful Mozilla/Foxhole engine is the reference UI/UX standard for Roya VPN account-based engines. Pattern elements to reuse:

1. Sign in through the service's official page (WebView or external browser + a fixed return banner) instead of fighting captcha/SRP directly in-app.
2. A "use without account" option next to account sign-in.
3. Illustrated step-by-step guide + a sign-in progress modal.
4. Device pairing by QR / short code.
5. Optional personal relay (Cloudflare Worker) with a 4-step guide and copyable code.
6. Simple tunnel settings with safe defaults.

This pattern is the reference for simplifying the Windscribe and Proton engines in future versions, wherever each provider's official flow allows it. Recording this standard does not mark any untested capability as confirmed and does not change any engine's current status; each still needs completion or real phone testing as recorded in PROJECT_STATUS.md.

## vc102 (2026-12-31)
Proton anon-session UID+token together (401 root fix) + api.protonvpn.ch transport fallback; URnetwork client re-registration on "Client does not exist" preserving account/quota; country filter panel scrolls + real flag per row. All کد هست ولی تست/اتصال ندارد until Amir phone-tests. ProTUN/Mihomo/Windscribe not in APK.

vc102 Mihomo YAML AWG dns preservation + redacted parser test; phone proof owed.
vc102 .vpn/.yaml Open With + decryptor extraction; phone proof owed.
vc102 WARP account JSON MASQUE DNS inside tunnel; phone proof owed.
vc102 MASQUE JSON duplicate-import fix + test.
vc102 plain WG official core routing; sing-box WG branch removed.
vc102 Xray WG JSON official core + exit geo unverified without SOCKS.
vc102 Lantern sequential probing.
vc103 delivered 2026-12-31: GitHub release v2.5.13.73-vc103 + Drive same APK (200,497,575 bytes, SHA-256 e8fae22b...). Phone proof owed for all vc102/vc103 items; Mihomo/ProTUN cores not in APK.

## vc104 Mihomo (2026-12-31)
- کد هست ولی تست/اتصال ندارد: official Mihomo v1.19.36 `libmihomo.so`, complete YAML profile, config test + controller readiness, Roya TUN/hev/front to loopback mixed port. Not embedded Mihomo TUN fd; DOMAIN-rule limit recorded in PROJECT_STATUS.md. Phone proof owed with Amir YAML sample.
- Proton ProTUN/Stealth اصلاً پیاده نشده در vc104: upstream execution-risk gate stopped build; needs renewed explicit Amir approval after notice, then sequential version. No fake core.
vc104 delivered 2026-12-31: GitHub release v2.5.13.74-vc104 + Drive id 17sLsV7Z3AJPNQ0177drIuhwN3Rs49Qma same APK (224,514,164 bytes, SHA-256 e52eb370...). Mihomo کد هست ولی تست/اتصال ندارد; Proton ProTUN اصلاً پیاده نشده در vc104 due upstream execution-risk gate, sequential version after renewed Amir approval. Phone proof owed.

## vc105 Proton ProTUN / Stealth (2026-12-31)
- کد هست ولی تست/اتصال ندارد: official Proton `vpn-core-internal:6.0.2-1.0.64`, NoLocalAgent persistent certificate, Stealth TCP443 only, ProTUN-owned TUN, Roya DNS/IPv6/per-app mapping, connected only after Connected + receivedBytes>0. Native APK library is `libandroidvpnrust.so` containing libpvpnclient/ProTUN. Phone proof owed. Mihomo vc104 preserved; Windscribe deleted.
- vc105 UI/Settings exact pick implemented in app appearance (square cards, wrapped chips, sublink capsule/2-col, top48, clean server card/details, Settings quick cards + all sections collapsed/search/values no truncation); minSdk25 required by official Proton core. Phone visual proof owed.
vc105 delivered 2026-12-31: GitHub v2.5.13.75-vc105 + Drive id 1KcQ_-mNoQKLF8VoDkXLA6OqQH1kjT0qR same APK 233,939,275 bytes SHA-256 ce40b9a8...; Proton Stealth/UI/Settings/Home/engine/card-animation کد هست ولی تست/اتصال ندارد, phone proof owed.

## vc106 Country Sunrise (2026-12-31)
- کد هست ولی تست/اتصال ندارد: country sunrise system in NoirHeroScenes/NoirTunnel/NoirHome, 10 landmark countries + generic fallback, real server-city sky hour, country letters + small city. Preserve function/speed/dock/animations. Phone proof owed.

vc106 2.5.13.76 delivered Drive+GitHub, run241 success, phone proof owed. Next stages: armeabi-v7a inventory, Universal arm64+armeabi, Windows x64 then ARM64 installer/portable. No x86.
vc107: Proton same-host session/apiBase + expiry/session fix; Roya-only update.json updater, Carbon source removed. Build/phone proof pending. Next ABI armeabi inventory, Universal, Windows x64/ARM64 installer+portable. No x86.
