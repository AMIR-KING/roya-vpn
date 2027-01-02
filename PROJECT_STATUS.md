# PROJECT_STATUS — Roya VPN

> حافظه فنی دائمی پروژه. بعد از هر تغییر به‌روز می‌شود.
> وضعیت هر قابلیت فقط یکی از این چهار حالت است:
> **اعمال شده (تأییدشده)** = روی گوشی کاربر ثابت شده ·
> **نصفه پیاده شده** = بخشی هست، بخشی نیست ·
> **اصلاً پیاده نشده** = در کد نیست ·
> **کد هست ولی تست/اتصال ندارد** = کد و بیلد هست، اثبات گوشی/ترافیک واقعی نیست.
> «بیلد موفق» یا «grep» به‌تنهایی تأییدشده نیست.

- نسخه فعلی: **2.5.13.45/vc75** · پکیج `com.royavpn.android` · arm64-v8a
- سورس و بیلد: ریپوی خصوصی `AMIR-KING/roya-vpn`، GitHub Actions
  (`.github/workflows/roya-vpn-release.yml`)، امضای v2+v3 با کلید همیشگی
  (گواهی با `9435e9af` شروع می‌شود)، تحویل فقط دو لینک Drive + GitHub خصوصی.
- قانون‌ها: تک‌منبع حقیقت، بدون کد قدیمی/تکراری/mock/جعلی؛ پیش‌نمایش با کد و
  تم واقعی پروژه؛ تغییر UI با جایگزینی کامل Composable/فایل، نه وصله‌پینه روی
  فایل بزرگ؛ «انجام شد» فقط بعد از BUILD SUCCESSFUL؛ پایان هر کار: فایل‌های
  تغییر/حذف‌شده، مسیر نهایی رندر/اتصال، خروجی بیلد، بخش به‌روز همین فایل.

## جدول قابلیت‌ها

| قابلیت | وضعیت | فایل / تابع | دلیل / باقی‌مانده |
|---|---|---|---|
| Lantern | اعمال شده (تأییدشده) | هسته Carbon (`liblantern.so`)، `CarbonEngineController.kt` | روی گوشی وصل شد و ترافیک رد شد (2026-12-27) |
| Geph (رایگان) | اعمال شده (تأییدشده) | `libgeph.so`، `CarbonEngineController.kt` | خروجی لیتوانی و ترافیک روی گوشی ثابت شد |
| Psiphon | اعمال شده (تأییدشده) | `PsiphonController.kt` | آلمان، حدود 39MB ترافیک روی گوشی |
| WebTunnel | اعمال شده (تأییدشده) | هسته Tor/obfs4، `tor/TorController.kt` | اولین بریج تازه روی گوشی وصل شد (2026-12-28) |
| MASQUE Turbo/Python/MAX (قدیمی) | اعمال شده (تأییدشده) | `WarpMasque.kt` | قبل از 2.5.10 روی گوشی ثابت شد |
| تم Noir | اعمال شده (تأییدشده) | تم‌های برنامه | کاربر پسندید («خیلی قشنگ») |
| تغییر آیکون لانچر | اعمال شده (تأییدشده) | `AppIcons.kt` | روی گوشی عالی کار کرد؛ آیکون اصلی R پیش‌فرض است |
| نصب vc46 | اعمال شده (تأییدشده) | workflow امضا v2+v3 | «اوکی شده»؛ vc45/vc50 اولیه نصب‌نشدنی بودند، گیت نصب دائمی شد |
| Windscribe ورود/کپچا/2FA/لیست سرور | کد هست ولی تست/اتصال ندارد | `data/net/Windscribe.kt` (`requestAuth`/`createSession`/`servers`)، `ui/servers/WindscribePage.kt` (`WindscribePage`) | vc61–vc65؛ ورود و لیست روی گوشی vc65 ثابت نشده |
| Windscribe WireGuard واقعی | کد هست ولی تست/اتصال ندارد | `Windscribe.kt` (`wireguardConfig`: `serverlist/mob-v2` با `wg_pubkey`، `WgConfigs/init`، `WgConfigs/connect`) → `WireGuardConfigBuilder.json` | vc64؛ ترافیک واقعی/تغییر IP روی گوشی ثابت نشده |
| `WireGuardConfigBuilder` جدا | کد هست ولی تست/اتصال ندارد | `domain/config/WireGuardConfigBuilder.kt` (`build`/`json`/`parseJson`/`parseConf`/`singBoxEndpoint`) | vc65؛ JSON دقیق `type/server/port/local_address/private_key/peer_public_key/mtu/dns`؛ تست گوشی لازم |
| فایل `.conf` کاربر | کد هست ولی تست/اتصال ندارد | `ConfigParser.parseWireguardConf` → `WireGuardConfigBuilder.parseConf` | vc65 از همان بیلدر؛ وارد کردن و اتصال روی گوشی ثابت نشده |
| endpoint WireGuard در sing-box | کد هست ولی تست/اتصال ندارد | `SingBoxConvert.outbound` → `WireGuardConfigBuilder.singBoxEndpoint` | آدرس داخلی حدسی حذف شد؛ هندشیک واقعی ثابت نشده |
| لینک‌های vless/vmess/trojan/ss | کد هست ولی تست/اتصال ندارد | `ConfigParser.kt`، `SingBoxConvert.kt` | مسیر جدا از WireGuard؛ اثبات هر پروتکل روی گوشی جداگانه لازم |
| MASQUE/WARP فعلی (H2/H3) | نصفه پیاده شده | `WarpMasque.kt` (`registerPair`/`serverFrom`)، `XrayJsonBuilder.masqueStreamSettings`، `CarbonEngineController.UDP_TO_TCP` | H3 timeout به H2/TCP برمی‌گردد؛ ترافیک واقعی CONNECT-IP روی گوشی هنوز ثابت نشده |
| DNS جدا از MASQUE + دامنه اتصال سیستم | کد هست ولی تست/اتصال ندارد | `XrayJsonBuilder.build` (قانون direct برای `mcc.intl.inf.miui.com` و `connectivitycheck.gstatic.com`، قانون udp:53 به DNS/direct، DoH مستقیم 1.1.1.1) | vc66؛ روی گوشی ثابت نشده که Wi-Fi دیگر «بدون اینترنت» نمی‌شود |
| WebView | اصلاً پیاده نشده | — | در کل برنامه هیچ WebView نیست (جستجوی سورس)؛ کرش Renderer از این برنامه نیست و چیزی برای بازیابی وجود ندارد |
| AmneziaWG / AWG 3.1 | کد هست ولی تست/اتصال ندارد | `AwgEngine.kt` (GoBackend رسمی، amneziawg-go v3.1.20261221، `libwg-go.so`)، `WireGuardConfigBuilder.parseConf`، `ClashYaml.kt` | vc97: `Reserved` فایل `.conf` و همه فیلدهای Mihomo `amnezia-wg-option` حفظ می‌شوند و کانفیگ جدید در AwgService جای قبلی را می‌گیرد؛ اثبات گوشی برای `.conf` بدهکار است؛ هرگز به sing-box/Xray داده نمی‌شود |
| Aether | نصفه پیاده شده | `libaether.so`، `CarbonEngineController.kt` | وصل و قطع می‌شود، OFFLINE و 0B روی گوشی |
| Mozilla/Foxy | نصفه پیاده شده | `foxy/FoxyManager.kt`، `foxy/FoxyServerListClient.kt` | چندحسابی ادعا شد؛ اتصال و ترافیک روی گوشی ثابت نشده |
| Telegram proxies | نصفه پیاده شده | بخش پروکسی تلگرام در برنامه | دریافت زنده در بعضی مسیرها fallback داخلی دیده شد |
| AI assistant داخل برنامه | نصفه پیاده شده | کلید Gemini خود کاربر، رمزنگاری روی گوشی | تست مدل موفق، چت واقعی ثابت نشده |
| عنوان خانه Roya 40 / VPN 20 | کد هست ولی تست/اتصال ندارد | Composable عنوان خانه | vc63 علت ریشه‌ای رفع شد؛ اثبات گوشی لازم |
| انیمیشن کارت‌های سرورها/تنظیمات | کد هست ولی تست/اتصال ندارد | صفحات سرورها/تنظیمات | vc63 بدون روح/چشمک سایه ادعا شد؛ اثبات گوشی لازم |
| نوتیفیکیشن موتور واقعی | کد هست ولی تست/اتصال ندارد | `core/VpnNotifications.kt` | vc63؛ موتور واقعی یا خالی، هرگز Roya؛ اثبات گوشی لازم |
| انتخاب برنامه‌ها (per-app) | کد هست ولی تست/اتصال ندارد | صفحه انتخاب برنامه‌ها | vc62/vc63 جمع‌وجور و مات ادعا شد؛ اثبات گوشی لازم |
| داک لیکوئید گلس اپل‌موزیک | اصلاً پیاده نشده | فقط پیش‌نمایش Space | منتظر انتخاب/تنظیمات کاربر؛ در vc63–vc65 وارد نشد |
| URnetwork SDK رسمی | کد هست ولی تست/اتصال ندارد | `UrnetworkRemote/UrnetworkService (:urnetwork)`، `UrnetworkController.handle/startTunnel`، `UrnetworkPage`، `GoSeqLoader.load` | vc72 کرش صفحه: جداسازی پروسه vc71 کافی نبود چون `go.Seq.<clinit>` همیشه `libgojni.so` (zedcore) را هم در پروسه `:urnetwork` لود می‌کرد؛ حالا در بیلد آن فراخوانی به `GoSeqLoader.load()` بازنویسی می‌شود تا در `:urnetwork` فقط `liburnetwork.so` و در بقیه پروسه‌ها فقط `libgojni.so` لود شود، `CarbonApp` در `:urnetwork` هیچ init پروسه اصلی (از جمله Xray warm-up) را اجرا نمی‌کند، لود نیتیو تنبل/قابل‌تلاش‌مجدد است و refresh صفحه تک‌اجرا با خطای جداگانه هر بخش است؛ UI تغییر نکرد؛ SDK رسمی MPL-2.0 v2026.12.30؛ اثبات گوشی لازم (باز شدن صفحه بدون حساب و با حساب فعال)؛ پینگ سرور در SDK نیست، تأخیر API نمایش داده می‌شود |
| Proton SRP/WireGuard | کد هست ولی تست/اتصال ندارد | `Proton.signIn/refresh/authed/servers/wireguardConfig`، `ProtonPage` | vc70 مدیریت توکن: انقضا/refresh خودکار/401 retry یک‌بار/ذخیره چرخشی/برگشت به ورود؛ اثبات گوشی لازم؛ Stealth غیرفعال (بدون ProTUN) |
| انتقال صفحه Mozilla به EngineFlowScaffold | کد هست ولی تست/اتصال ندارد | `ui/EngineFlowScaffold.kt` (`EngineFlowScaffold`)، `ui/carbon/CarbonGlobal.kt` (`CarbonGlobalPage`) | 2026-12-31 کاربر انتقال موفق را گزارش کرد؛ اثبات روی گوشی (ورود/حساب/تنظیمات تونل و رله) هنوز ثبت نشده؛ نقاشی‌های MozillaPreview حذف و رنگ Scaffold ثابت تیره است |
| انتقال صفحه URnetwork به EngineFlowScaffold | کد هست ولی تست/اتصال ندارد | `ui/servers/UrnetworkPage.kt` (`UrnetworkPage` → `EngineFlowScaffold` + `extraContent`) | 2026-12-31 قاب صفحه منتقل شد، فرم حساب/بازیابی/سوییچ‌های هسته/لیست سرورها دست‌نخورده در extraContent؛ بیلد و اثبات گوشی لازم، کرش باز شدن صفحه هنوز جداگانه بدهکار است |
| انتقال صفحه Proton به EngineFlowScaffold | کد هست ولی تست/اتصال ندارد | `ui/servers/ProtonPage.kt` (`ProtonPage` → `EngineFlowScaffold` + `extraContent`) | 2026-12-31 قاب صفحه منتقل شد، فرم SRP/2FA/لیست سرورها دست‌نخورده در extraContent؛ بدون حساب جعلی و Stealth همچنان غیرفعال صادقانه؛ بیلد و اثبات گوشی لازم |
| انتقال صفحه Windscribe به EngineFlowScaffold | کد هست ولی تست/اتصال ندارد | `ui/servers/WindscribePage.kt` (`WindscribePage` → `EngineFlowScaffold` + `extraContent`) | 2026-12-31 قاب صفحه منتقل شد، فرم ورود/کپچا/2FA/لیست سرورها دست‌نخورده در extraContent؛ بدون حساب جعلی؛ بیلد و اثبات گوشی لازم |
| انتقال صفحه Telegram Proxy به EngineFlowScaffold | کد هست ولی تست/اتصال ندارد | `ui/servers/TelegramProxyPage.kt` (`TelegramProxyPage` → `EngineFlowScaffold` + `extraContent`) | 2026-12-31 قاب صفحه منتقل شد، دریافت/تست/مرتب‌سازی/اتصال در تلگرام دست‌نخورده در extraContent؛ بیلد و اثبات گوشی لازم |
| انتقال بقیه صفحه‌های موتورها به EngineFlowScaffold | اصلاً پیاده نشده | Psiphon/Aether/DNS Tunnel/MasterDns/OpenConnect/IKEv2/SSH/OvpnCredential/ProxySystem/ProxyChain/CrossChain/ManualConfig/Subscriptions/ProfileEditor | کاربر 2026-12-31 گفت «اینا رو نه مرسی»؛ منتقل نشوند مگر خودش دوباره بخواهد |
| armeabi-v7a | کد هست ولی تست/اتصال ندارد | vc161 splits + هسته‌های Carbon/Mihomo/URnetwork/Proton/AWG | Lantern/Geph/Aether/Roya WARP هسته arm64 فقط؛ کارتشان روی دستگاه غیر-arm64 مخفی است؛ اثبات دستگاه لازم |
| URnetwork/Proton قدیمی | اصلاً پیاده نشده | حذف‌شده در vc45 | کد قدیمی برگردانده نمی‌شود؛ فقط پیاده‌سازی رسمی جدید |

## مسیرهای نهایی (تک‌منبع)

- Windscribe: `WindscribePage.connect` → `Windscribe.wireguardConfig`
  (ورود → `serverlist/mob-v2` → ثبت کلید `WgConfigs/init` →
  `WgConfigs/connect`) → `WireGuardConfigBuilder.json` →
  `ConfigRepository.importText` → `WireGuardConfigBuilder.parseJson` →
  پروفایل فعال → `SingBoxConvert.outbound` →
  `WireGuardConfigBuilder.singBoxEndpoint` → sing-box → `CarbonVpnService`.
- فایل کاربر: `.conf` → `ConfigParser.parseWireguardConf` →
  `WireGuardConfigBuilder.parseConf` → همان مسیر پروفایل و sing-box.
- هیچ مسیر دومی برای ساخت WireGuard نیست؛ پروکسی HTTPS قدیمی Windscribe
  در vc64 حذف و با WireGuard جایگزین شد.

## آخرین بیلد

- vc66: GitHub Actions ‏52821830414 موفق (BUILD SUCCESSFUL)، کامیت `682bf7e9`،
  APK ‏174,630,006 بایت، SHA-256 با `628d21b1`، zipalign سالم، v2+v3 همان کلید،
  نشانگر `connectivitycheck.gstatic.com` داخل dex نهایی. اثبات گوشی لازم:
  MASQUE واقعی، Wi-Fi بدون «بدون اینترنت»، Windscribe و `.conf`.

## باقی‌مانده‌ها (به ترتیب)

1. اثبات گوشی vc65: Windscribe WireGuard (ترافیک/IP) و `.conf` واقعی.
2. URnetwork با SDK رسمی: حساب فوری، JWT/Recovery امن، موقعیت‌ها، TUN/IoLoop، سهمیه.
3. Proton vc67: SRP/2FA/refresh، logicals و گواهی WireGuard پیاده شد (کد هست، اثبات گوشی لازم)؛ Stealth غیرفعال و صادقانه اعلام شده، چون هسته ProTUN داخل برنامه نیست.
4. MASQUE/WARP: ترافیک واقعی CONNECT-IP روی گوشی.
5. AmneziaWG 3.1 با کانفیگ واقعی کاربر روی گوشی.
6. داک اپل‌موزیک بعد از انتخاب کاربر از پیش‌نمایش.


## vc67 Proton (2026-12-30)

- وضعیت: کد هست ولی تست/اتصال ندارد — اثبات گوشی لازم است.
- ورود واقعی SRP: `Proton.signIn` (auth/info + auth، 2FA، بررسی ServerProof)،
  توکن‌ها رمزنگاری‌شده در `roya_proton`؛ رمز ذخیره نمی‌شود.
- سرورها: `Proton.servers` از `/vpn/v1/logicals`؛ گواهی WireGuard:
  `Proton.wireguardConfig` از `/vpn/v1/certificate` با Mode=persistent
  (standalone UDP؛ گواهی session بدون Local Agent ترافیک نمی‌دهد).
- UI: `ProtonPage` با همان کامپوننت‌های Carbon؛ Stealth غیرفعال با پیام واضح.
- URnetwork: Blocked / متوقف، بدون کد جعلی.

- vc67 build: GitHub Actions 52831664816 موفق (BUILD SUCCESSFUL)، کامیت `9335506b`، APK ‏174,665,241 بایت، SHA-256 با `c3e4bd70`، zipalign سالم، v2+v3 همان کلید `9435e9af`، نشانگرهای Proton داخل dex نهایی. اثبات گوشی لازم: ورود SRP/2FA، سرور رایگان، ترافیک واقعی WireGuard.

## Verification 2026-12-31 00:05 Tehran
- Workspace source verified vc67 / 2.5.13.37; vc66 DNS/connectivity/MASQUE fallback + Windscribe WireGuard + Proton SRP code present (see HANDOFF.md).
- Build successful via GitHub Actions; APK SHA re-verified. Phone traffic proof still owed for Proton/MASQUE/Windscribe; statuses unchanged.

## vc68 local build attempt 2026-12-31
- Source: vc67 snapshot; URnetwork SDK AAR at app/libs/URnetworkSdk.aar (official v2026.12.30, MPL-2.0), go/ classes stripped locally to avoid duplicate gomobile Seq with zedcore.
- Local assembleRelease blocked: Gradle daemon dies on start ("first result from the daemon was empty") with JDK21/Gradle9.7.1 and JDK17/Gradle8.10 in this sandbox. No local APK produced; nothing marked verified.
- Manual publish prep: fix UrnetworkController networkName compile error is in local source; CI build needs that fix pushed (user said do not push, GitHub read-only) or a working local Gradle.

## vc68 URnetwork — built 2026-12-31
- Status: کد هست ولی تست/اتصال ندارد (phone proof owed: guest account, quota, locations, connect automatic + selected, real traffic/IP, disconnect/reconnect).
- Official URnetwork SDK v2026.12.30 (MPL-2.0) AAR fetched by CI from urnetwork/build, SHA-256 verified e2977a23…, go/ classes stripped, native lib renamed liburnetwork.so at build time (Gradle renameUrnetworkLib) so it coexists with zedcore libgojni.so; UrnetworkController loads it explicitly. Final APK contains both libs (119,073,808 + 84,849,608 bytes).
- Local assembleRelease BUILD SUCCESSFUL; GitHub Actions private release v2.5.13.38-vc68 asset 200,419,060 bytes; Drive id 1Vbk7vUMu0FlCtoxgihRhY2PIGH5wJmeh; local APK 200,419,018 bytes SHA-256 94833b47…, zipalign OK, v2+v3 same key 9435e9af, package com.royavpn.android vc68.
- Honest limit: displayed ms is API response time, not server ping (SDK exposes no server address).

## vc69 — decryptor + Proton 5003 + Windscribe captcha + engine sections
- Status: کد هست ولی تست/اتصال ندارد for all four (phone proof owed).
- ConfigDecryptor.kt: locked formats .slip/.ehi/.dark/.hat/.npvt/.npvs/.nm/.happ/.bpf/.tls/.v2box/.zsx/.sip/.rkt + subscription/Base64/JSON; extracts standard links/WireGuard/sing-box/Xray JSON on-device, imports via ConfigRepository; account-bound/private-key files show clear error, no fake server. Share/Open With via AndroidManifest + MainActivity.offerLockedConfig fallback.
- Proton.kt APP_VERSION AndroidVPN_5.22.38.0 (was 5.10.31.0, phone code 5003).
- WindscribePage captcha root cause: solution sent in image pixels while trail in 221 units; now pieceX.roundToInt(), horizontal-only drag, slider aligned under piece, 75s expiry auto-refresh, fresh captcha on Invalid solution, fields preserved.
- Engine servers tagged engine:windscribe / engine:proton (URnetwork/Geph already engineId), never in Xray subscription/manual sections.

- vc69 build fixed 2026-12-31: root cause `return` prohibited in signIn lambda (WindscribePage.kt:147) after forward-reference fix; restructured to if/else, UI unchanged. GitHub Actions run 52881519489 success, commit 4658b130, private release v2.5.13.39-vc69, APK 200,423,521 bytes SHA-256 2d97fac8…, zipalign OK, v2+v3 same key 9435e9af, markers AndroidVPN_5.22.38.0/engine:windscribe/engine:proton/ConfigDecryptor in final dex. Drive id 15Hk02IdMGbKJy67tdbiuSwzI--vKLSeX. Phone proof owed: decryptor samples, Proton login, Windscribe captcha, engine sections.

## vc70 — Proton auth token management
- Status: کد هست ولی تست/اتصال ندارد (phone proof owed: sign in, wait/force access expiry or invalid access token, servers/certificate recover by refresh without re-login; invalid refresh returns to sign-in).
- `Proton.Session` stores UID + AccessToken + RefreshToken + `accessExpiresAt` (from `ExpiresIn`) in the existing encrypted `roya_proton` EncryptedSharedPreferences; legacy sessions without expiry refresh once before the first authed request.
- `Proton.authed` is the repository auth interceptor: expiry check before request, proactive refresh, rotated tokens saved via `onRefreshed`, 401 refresh + original request retry exactly once, second 401 -> `SessionExpiredException`.
- Refresh sends `x-pm-uid` + RefreshToken/UID body without the expired Authorization/Cookie; authed calls send `Authorization: Bearer`, `x-pm-uid`, and `Cookie: AUTH-<uid>=<access>`.
- Refresh 400/401/403 or missing rotated tokens -> `SessionExpiredException`; `ProtonPage` clears encrypted session/servers and shows sign-in again. Network refresh errors remain retryable.
- Root-cause fix: `wireguardConfig` keeps tokens from the session that served certificate request, so saving cert seed/expiry cannot overwrite rotated tokens with stale ones. UI unchanged.


## Mozilla (Foxhole) — کارکردی / تأییدشده روی گوشی (2026-12-31)

- وضعیت: **اعمال شده (تأییدشده)**؛ کارکردی و تأییدشده روی گوشی.
- ورود از طریق صفحه رسمی Mozilla، بدون درگیری کپچا/SRP، با ذخیره امن نشست.
- جفت‌سازی دستگاه دیگر با QR یا کد 4کلمه‌ای.
- نمایش حساب فعال، حجم باقی‌مانده، تعداد شهرها و دکمه به‌روزرسانی فهرست سرورها.
- انتخاب سریع‌ترین شهر و تنظیمات کامل تونل: HTTP/3 QUIC، DNS کلادفلر، حالت IPv4/IPv6، MTU، آدرس تست و رله خودکار.
- رله شخصی Cloudflare Worker با راهنمای 4مرحله‌ای و کپی کد ورکر.
- وضعیت بقیه موتورها در این به‌روزرسانی دست نخورده است؛ هرکدام طبق ردیف خودش در جدول بالا هنوز به تکمیل یا تست واقعی روی گوشی نیاز دارد و هیچ‌کدام با این ثبت «تأییدشده» نمی‌شود.


## استاندارد UI/UX موتورهای حساب‌محور — الگوی Mozilla (Foxhole) (2026-12-31)

الگوی موفق موتور Mozilla/Foxhole استاندارد مرجع UI/UX موتورهای حساب‌محور Roya VPN است. موارد قابل‌الگوگیری:

1. ورود از طریق صفحه رسمی سرویس (WebView یا مرورگر بیرونی + بنر ثابت بازگشت) به‌جای درگیری مستقیم با کپچا/SRP.
2. گزینه «استفاده بدون حساب» در کنار ورود با حساب.
3. راهنمای گام‌به‌گام تصویری + مودال پیشرفت مراحل ورود.
4. جفت‌سازی دستگاه با QR/کد کوتاه.
5. رله شخصی اختیاری (Cloudflare Worker) با راهنمای 4مرحله‌ای و کپی کد.
6. تنظیمات ساده تونل با پیش‌فرض‌های امن.

این الگو برای ساده‌سازی موتورهای Windscribe و Proton در نسخه‌های بعدی مرجع است، هرجا جریان رسمی هر ارائه‌دهنده اجازه دهد. ثبت این استاندارد هیچ قابلیت تست‌نشده‌ای را تأییدشده اعلام نمی‌کند و وضعیت فعلی هیچ موتوری را تغییر نمی‌دهد؛ هر موتور طبق ردیف خودش در جدول بالا هنوز به تکمیل یا تست واقعی روی گوشی نیاز دارد.

## vc71 — unified engine pages + URnetwork crash isolation
- Status: کد هست ولی تست/اتصال ندارد (phone proof owed for every engine page and URnetwork account/quota/locations/traffic).
- Unified Mozilla structure: shared `EnginePageScaffold` in `EngineGuidePage.kt` (ready/status only from real state, why, account, activate, guide steps, help, footnote), preserving `EnginePageShell` Carbon motion/back/dock behaviour. `EngineGuidePage` delegates to it and now renders guide steps instead of accepting and hiding them. Windscribe, Proton, URnetwork, Telegram proxies, SOCKS5/HTTP, Aether and OpenVPN credentials migrated; DNS/Serverless/SNI Spoof reordered to ready → why → activate → options/custom → footnote. Profile/JSON editors remain editors, not engine pages.
- URnetwork crash root cause: URnetwork and zedcore/libbox are both gomobile libraries with identical Java `go.Seq` and native `Java_go_Seq_*` symbols. Stripping URnetwork `go/` classes and loading `liburnetwork.so` in the main process could bind URnetwork refnums to libbox's Go runtime if `libgojni.so` loaded first, causing a native process crash on page open.
- Fix: SDK runs only in `:urnetwork` process via `UrnetworkService`/`UrnetworkRemote` Binder; main/UI/VPN processes never load URnetwork SDK. `liburnetwork.so` loads before `Sdk`/`go.Seq`, `go.Seq.setContext` + `NetworkSpaceManager`/`NetworkSpace` init is synchronized and lazy, page state/settings/reveal do not init native SDK, callbacks resume only while active.
- TUN ownership: Binder duplicates the TUN descriptor; remote controller detachFd exactly once, IoLoop owns raw fd, failure after detach closes raw fd exactly once, stop clears fields before IoLoop.close then DeviceLocal.close. Caller closes only its original descriptor.
- AAR/resources: official AAR has empty `res/`/`R.txt`, manifest minSdk 24; Gradle rename task preserves manifest/classes/proguard/res and only selects arm64 native lib renamed to `liburnetwork.so`. No SDK localization resources are dropped; page strings remain Persian/English in app.
- Includes vc70 Proton token management. Build/delivery facts appended after GitHub Actions verification.
- vc71 build status (2026-12-31): **بیلد ناموفق/منتشرنشده** — کد vc71 در فایل‌های پروژه ذخیره شده (versionCode 71 / 2.5.13.41)؛ بیلد فقط به دلیل کمبود RAM در محیط AI (حدود 390MiB آزاد، مرگ Gradle daemon) ناموفق بود و باید لوکال یا با GitHub Actions انجام شود. هیچ APK یا لینک vc71 ساخته/منتشر نشده است. جزئیات و لیست فایل‌ها: `BUILD_LOCAL.md`. دستور بیلد: `./gradlew assembleRelease --no-daemon --stacktrace`

## vc72 — URnetwork page crash root fix (process-aware go.Seq)
- Status: کد هست ولی تست/اتصال ندارد (phone proof owed: open URnetwork page without account, then with active account where quota/locations/settings init the SDK).
- Root cause completed: vc71 process isolation alone was not enough. The shared gomobile bridge `go.Seq` (kept from zedcore, stripped from URnetwork AAR) has a static initializer that always calls `System.loadLibrary("gojni")` and then native `init()`, so inside `:urnetwork` zedcore's Go runtime was loaded and initialized next to URnetwork's `liburnetwork.so`; both export `Java_go_Seq_*`, so refnums/native callbacks could bind to the wrong runtime and kill the process natively on page open. `CarbonApp.onCreate` also ran main-process startup (including `XrayController.warmUp`) inside `:urnetwork`.
- Fix: Gradle task `patchZedcoreSeq` (app/build.gradle.kts) rewrites the single `System.loadLibrary("gojni")` call in `go/Seq.class` inside zedcore's classes.jar to `GoSeqLoader.load()` and fails the build if that call is not found exactly once. `GoSeqLoader` (core/GoSeqLoader.java) loads `liburnetwork.so` only in `:urnetwork`, `libgojni.so` in every other process, and logs the choice under `Roya/URnetwork`. `CarbonApp` returns early in `:urnetwork` (no storage trim/Foxy/Xray warm-up/VpnShare/notification/IKEv2). `UrnetworkController` no longer loads the native library from object init; `ensureNativeLoaded` is lazy, synchronized, process- and file-checked, retryable, and runs before any `Sdk`/`go.Seq` touch; a half-created `NetworkSpaceManager` is closed on init failure. `UrnetworkPage.refresh` is single-flight with per-section failure isolation into the existing error area; UI unchanged. ProGuard keeps `com.bringyour.**` and `GoSeqLoader` for any future minified build (release minify is currently off, so ProGuard was not the crash cause).
- Changed files: `app/build.gradle.kts`, `app/proguard-rules.pro`, `app/src/main/java/com/carbonvpn/app/CarbonApp.kt`, `app/src/main/java/com/carbonvpn/app/core/GoSeqLoader.java` (new), `app/src/main/java/com/carbonvpn/app/core/UrnetworkController.kt`, `shared/src/commonMain/kotlin/com/carbonvpn/app/ui/servers/UrnetworkPage.kt`, `gradle.properties` (2.5.13.42/vc72), `PROJECT_STATUS.md`. Deleted: none.
- Final path: `UrnetworkPage.refresh` → `LocalPlatform.urnetwork` → `UrnetworkRemote` Binder → `UrnetworkService` in `:urnetwork` → `UrnetworkController.handle` → `ensureNativeLoaded` → `go.Seq.setContext` (clinit loads only `liburnetwork.so` via `GoSeqLoader`) → `Sdk.newNetworkSpaceManager/NetworkSpace`.
- Build/delivery facts appended after GitHub Actions verification.
- vc72 build/delivery (2026-12-31): GitHub Actions run 52924114284 BUILD SUCCESSFUL (assembleRelease), verify step passed (package com.royavpn.android, versionCode 72, versionName 2.5.13.42, arm64-v8a, zipalign, v2+v3 signing cert 9435e9af), release tag v2.5.13.42-vc72 published with RoyaVPN-2.5.13.42-vc72.apk (200,441,141 bytes, SHA-256 3b259f216d80df2671ad7fbc60986050d561d0af0efaa1a1a2af2af53dbaa2f0, matches release .sha256). Final APK checked locally: lib/arm64-v8a/libgojni.so (119,073,808) and liburnetwork.so (84,849,608) both present; GoSeqLoader present in dex and referenced from the dex containing go.Seq. Two build failures fixed on the way: Gradle script fully-qualified java.io/java.util names shadowed by the `java` extension (imports added), and pre-existing vc71 WindscribePage.kt:147 `return` inside signIn lambda (converted to if/else, behavior unchanged). Phone proof still owed; URnetwork status remains کد هست ولی تست/اتصال ندارد until Amir opens the page without account and with active account.

## گزارش اتصال ۵ صفحه EngineFlowScaffold (2026-12-31، بدون تغییر کد/بیلد)

- vc73 (2.5.13.43) با کامیت `30a7dcc` روی main ریپوی AMIR-KING/roya-vpn پوش شد؛
  ورک‌فلو roya-vpn-release با پوش gradle.properties تریگر می‌شود. تا لحظه این
  گزارش Release تگ `v2.5.13.43-vc73` هنوز ساخته نشده بود (404)؛ نتیجه بیلد
  GitHub Actions و وجود APK/.so در خروجی هنوز تأیید نشده است.
- Mozilla: دکمه‌ها واقعی‌اند (openSignIn/useFree/refresh/signOut/switchAccount/
  addAccount/useAuto و تنظیمات تونل/رله در extraContent)؛ فقط «مرحله بعد» و
  تصویر قدم (🦊) UI هستند. داده حساب/حجم/شهر از CarbonGlobal.state واقعی است.
  مودال سه‌مرحله‌ای Scaffold استفاده نشده (ورود در صفحه خود Mozilla است) و
  QR/کد دستگاه دیگر صادقانه غیرفعال/توضیح داده شده. بدهی گوشی: ورود، تعویض
  حساب، حجم/شهرها، تنظیمات تونل، رله Worker و ترافیک واقعی.
- URnetwork: ساخت حساب مهمان/بازیابی/نمایش و کپی عبارت/تغییر حساب/سوییچ‌های
  هسته/انتخاب سرور واقعی و به SDK رسمی (پروسه :urnetwork) وصل‌اند؛ فقط
  «مرحله بعد» و تصویر قدم (🌐) UI هستند. ms تأخیر API است نه پینگ سرور.
  بدهی گوشی: باز شدن صفحه بدون کرش (با و بدون حساب)، ساخت حساب، سهمیه،
  لیست سرورها و ترافیک واقعی با تغییر IP.
- Proton: ورود SRP/2FA، لیست سرور از API حساب، پینگ، ساخت کانفیگ WireGuard،
  به‌روزرسانی و خروج واقعی‌اند؛ فقط «مرحله بعد» و تصویر قدم (🛡️) UI هستند.
  Stealth غیرفعال است (بدون ProTUN)، حساب مشترک/QR/Google/Apple وجود ندارد.
  بدهی گوشی: ورود بدون خطای 401، refresh توکن، لیست سرور و ترافیک WireGuard.
- Windscribe: ورود/کپچای لغزنده/2FA، نوع حساب و لیست سرور از API، پینگ،
  ساخت کانفیگ WireGuard، به‌روزرسانی و خروج واقعی‌اند؛ فقط «مرحله بعد» و
  تصویر قدم (🌬️) UI هستند. اتصال رسمی Windscribe نیست. بدهی گوشی: کپچا،
  ورود، لیست سرور و ترافیک واقعی WireGuard با تغییر IP.
- Telegram Proxy: دریافت از کانال‌ها، تست پینگ، مرتب‌سازی، کپی و اتصال در
  تلگرام واقعی‌اند؛ فقط «مرحله بعد» و تصویر قدم (✈️) UI هستند و دکمه اصلی
  جعلی وجود ندارد. فقط داخل تلگرام کار می‌کند، نه کل گوشی؛ در خطای دریافت
  زنده، کش یا لیست داخلی نشان داده می‌شود. بدهی گوشی: دریافت زنده، جواب
  دادن پروکسی‌ها و اتصال واقعی داخل تلگرام.
- نتیجه: Release تگ `v2.5.13.43-vc73` در 2026-12-31T08:10:27Z منتشر شد؛
  APK `RoyaVPN-2.5.13.43-vc73.apk` حجم 200,479,667 بایت، SHA-256 با
  `a2a18566` شروع می‌شود. مرحله Verify ورک‌فلو (zipalign، badging
  com.royavpn.android/vc73/arm64، امضای v2+v3 با همان کلید 9435e9af)
  قبل از انتشار پاس شده است. اثبات روی گوشی هنوز بدهکار است.
- تم خودکار ۵ صفحه EngineFlowScaffold (2026-12-31): رنگ ثابت تیره Scaffold
  حذف شد؛ پالت از LocalAppDarkTheme + MaterialTheme.colorScheme می‌آید
  (روشن/تاریک/خودکار و Material You). تاریک دقیقاً همان Carbon قبلی، روشن
  پس‌زمینه تم برنامه + کارت سفید + حاشیه آبی + متن تیره خوانا. فرم‌های
  extraContent هر ۵ موتور از قبل seated/seatedTextFieldColors و theme-aware
  بودند (علت فرم سفید Proton روی زمینه تیره، Scaffold ثابت تیره بود)؛ فقط
  پس‌زمینه کپچای Windscribe هم theme-aware شد. بدون بیلد/پوش؛ اثبات گوشی
  در هر سه حالت تم بدهکار است.
- vc74 (2.5.13.44) با کامیت `6b6353e` روی main پوش و Release تگ
  `v2.5.13.44-vc74` در 2026-12-31T08:23:16Z منتشر شد؛ APK حجم
  200,480,725 بایت، SHA-256 با `d4b0b3f4` شروع می‌شود؛ Verify ورک‌فلو
  (zipalign/badging vc74/arm64/امضای v2+v3 همان کلید) پاس شده. اثبات
  گوشی تم روشن/تاریک/خودکار در هر ۵ صفحه هنوز بدهکار است.
- پیش‌نمایش اختصاصی هر مرحله (2026-12-31): اسلات stepIllustration وابسته به
  شماره مرحله شد (@Composable (Int) -> Unit) و برای هر ۵ موتور × ۳ مرحله
  مینی‌پیش‌نمایش Compose اختصاصی و theme-aware ساخته شد (Mozilla ورود/کد/
  سرور و رله، URnetwork حساب مهمان و عبارت بازیابی/لوکیشن/سهمیه، Proton
  SRP/2FA/WireGuard، Windscribe ورود و کپچا/2FA و نوع حساب/WireGuard،
  Telegram Proxy دریافت/تست و مرتب‌سازی/اتصال در تلگرام). پیش‌نمایش‌ها فقط
  راهنمای بصری‌اند، ادعای اتصال ندارند و فرم/دکمه واقعی را تغییر نمی‌دهند.
  بدون بیلد/پوش؛ اثبات گوشی در هر سه تم بدهکار است.
- vc75 (2.5.13.45) با کامیت `938db55` روی main پوش و Release تگ
  `v2.5.13.45-vc75` در 2026-12-31T08:38:36Z منتشر شد؛ Verify ورک‌فلو
  (zipalign/badging vc75/arm64/امضای v2+v3 همان کلید) پاس شده. اثبات
  گوشی پیش‌نمایش‌ها و تم در هر سه حالت هنوز بدهکار است.
- جریان «ورود یا ساخت حساب» مثل Mozilla در ۴ موتور (2026-12-31): دکمه اصلی
  آبی «ورود یا ساخت حساب» + «مرحله بعد» در کارت قدم‌به‌قدم URnetwork/Proton/
  Windscribe مودال ورود همان موتور را باز می‌کند (عنوان، بستن، نوار ۳مرحله‌ای
  با برچسب واقعی، راهنمای شماره‌دار، فرم واقعی وصل به همان State: SRP/2FA،
  کپچای لغزنده/2FA، حساب مهمان/عبارت بازیابی؛ ساخت حساب فقط از سایت رسمی و
  بدون Google جعلی؛ خطا با «تلاش دوباره» و حفظ فیلدها). Telegram Proxy دکمه
  صادقانه «بدون حساب کار می‌کند» و مودال توضیح مسیر واقعی دارد، بدون حساب
  جعلی. اسلات modalContent به EngineFlowScaffold اضافه شد؛ تم خودکار و RTL
  حفظ شده. بدون بیلد/پوش؛ اثبات گوشی بدهکار است.
- vc76 / 2.5.13.46: انتشار مودال ورود ۴ موتور روی main (پوش 2026-12-31)؛
  نتیجه Actions/Release در ادامه همین بخش ثبت می‌شود.
- vc76 نتیجه: کامیت 4926969 روی main، GitHub Actions بیلد و Release
  v2.5.13.46-vc76 منتشر شد (2026-12-31T08:51Z)، APK
  RoyaVPN-2.5.13.46-vc76.apk با حجم 200,503,988 بایت؛ چک‌های ورک‌فلو
  (zipalign/badging vc76/arm64/امضای v2+v3/کتابخانه‌های .so) پاس شدند چون
  Release فقط بعد از آن‌ها ساخته می‌شود. اثبات گوشی بدهکار است.
- مودال مرورگر + بنر بازگشت مثل Mozilla (2026-12-31): اسکفولد دکمه سفید
  «صفحه رسمی در مرورگر»، دکمه آبی «باز کردن مرورگر»، لینک «ورود با روش
  داخلی» و بنر ثابت پایین «بازگشت به Roya VPN» با آیکون R گرفت. Proton و
  Windscribe به صفحه رسمی ثبت‌نام وصل‌اند و با برگشت سرورها رفرش می‌شوند؛
  Google/Apple جعلی نیست. URnetwork مرورگر ندارد (حساب مهمان اصلی ماند).
  Telegram Proxy ساختار یکسان با محتوای صادقانه بدون حساب. بقیه موتورها روی
  اسکفولد قدیمی‌اند و طبق «اینا رو نه مرسی» منتقل نشدند. بدون بیلد/پوش؛
  اثبات گوشی بدهکار است.
- vc77 / 2.5.13.47: انتشار مودال مرورگر + بنر بازگشت روی main
  (پوش 2026-12-31)؛ نتیجه Actions/Release در ادامه ثبت می‌شود.
- vc77 نتیجه: کامیت fdacbb9 روی main، GitHub Actions بیلد و Release
  v2.5.13.47-vc77 منتشر شد (2026-12-31T09:10Z)، APK حجم 200,514,652
  بایت؛ چک‌های ورک‌فلو (.so/zipalign/badging vc77/arm64/امضای v2+v3)
  پاس شدند. اثبات گوشی بدهکار است.
- Proton 401 روی vc77 (اسکرین‌شات 2026-12-31): ریشه محتمل توکن نشست
  ناشناس ردشده در auth/info بود. فیکس: اگر auth/info با نشست ناشناس 401
  داد، یک بار بدون هیچ هدر Authorization/UID تکرار می‌شود؛ UID نشست از
  نشست ناشناس هم گرفته می‌شود؛ قبل از ورود نشست ذخیره‌شده قدیمی پاک
  می‌شود. اثبات گوشی بدهکار است.
- vc78 / 2.5.13.48: انتشار فیکس Proton 401 روی main (پوش 2026-12-31)؛
  نتیجه Actions/Release در ادامه ثبت می‌شود.
- Windscribe کپچا روی گوشی (ویدیو 2026-12-31): قطعه از راست شروع می‌شد و
  کشیدن به چپ جواب را صفر نگه می‌داشت؛ ریشه RTL بودن چیدمان کپچا بود.
  فیکس: کپچا داخل LayoutDirection.Ltr رندر می‌شود تا قطعه از چپ شروع و
  مختصات 221 واحدی درست ارسال شود. اثبات گوشی بدهکار است.
- vc79 / 2.5.13.49: انتشار فیکس RTL کپچای Windscribe روی main
  (پوش 2026-12-31)؛ نتیجه Actions/Release در ادامه ثبت می‌شود.
- vc79 نتیجه: کامیت d17fbf3 روی main، Release v2.5.13.49-vc79 منتشر شد
  (2026-12-31T09:31Z)، APK حجم 200,515,107 بایت، چک‌های ورک‌فلو پاس
  شدند. شامل فیکس Proton 401 vc78 هم هست. اثبات گوشی بدهکار است.
- یکدست‌سازی ظاهر با اسکرین‌شات سایفون (2026-12-31): هدر EngineFlowScaffold
  مثل صفحه «افزودن سایفون» شد (برگشت دایره‌ای بالا-راست، عنوان وسط 27sp
  بولد، زیرعنوان وسط 15.5sp خاکستری)، عنوان بخش‌ها 21sp بولد با نقطه آبی،
  شماره مراحل مودال دایره با حاشیه آبی؛ کارت‌ها گردی 28 و حاشیه آبی ملایم
  و padding 20 از قبل هم‌اندازه اسکرین‌شات بودند. هر ۵ موتور از اسکفولد
  ارث می‌برند؛ صفحه سایفون خودش مرجع است و دست نخورد. منطق/تم/RTL ثابت.
  بدون بیلد/پوش؛ اثبات گوشی بدهکار است.
- vc80 / 2.5.13.50: انتشار یکدست‌سازی ظاهر سایفون روی main
  (پوش 2026-12-31)؛ نتیجه Actions/Release در ادامه ثبت می‌شود.
- فیکس حلقه کپچای Windscribe (2026-12-31، بدون بیلد/پوش): علت‌های پیدا
  شده در کد — (۱) دو نمونه کپچا (مودال + فرم) هرکدام موقعیت مستقل داشتند
  و جواب مشترک را بازنویسی می‌کردند؛ حالا هر دو با یک جواب مشترک همگام‌اند.
  (۲) مسیر حرکت Y ثابت بود (شبیه ربات)؛ حالا Y واقعی اشاره‌گر در واحد
  کپچا فرستاده می‌شود، X تکراری حذف و آخرین نقطه = جواب است. (۳) ورود با
  جواب صفر/خالی دیگر ارسال نمی‌شود. (۴) هر خطا هنگام نمایش کپچا، چالش
  تازه می‌گیرد و فیلدها می‌مانند. لاگ دیباگ بدون رمز/توکن اضافه شد.
  وضعیت: کد هست ولی تست/اتصال ندارد؛ اثبات گوشی بدهکار است.
- رابط صفحات موتور مثل صفحه گف (2026-12-31، اسکرین‌شات امیر): کارت مراحل
  EngineFlowScaffold از اسلایدر با باکس پیش‌نمایش بزرگ به فهرست شماره‌دار
  مثل Geph تبدیل شد (دایره شماره با حاشیه آبی، عنوان بولد، توضیح، خط
  جداکننده)؛ رابط و فرم واقعی هر موتور حفظ شد. بدون بیلد/پوش؛ اثبات گوشی
  بدهکار است. vc80 روی گوشی امیر «اصلا اعمال نشده» گزارش شد.
- vc81 / 2.5.13.51: انتشار رابط مثل گف + فیکس حلقه کپچای Windscribe
  روی main (پوش 2026-12-31)؛ نتیجه Actions/Release در ادامه ثبت می‌شود.
- vc81 APK در Release آپلود نشد (فقط sha256 رسید؛ اسکرین‌شات امیر).
  ورک‌فلو اصلاح شد: آپلود APK و sha256 جدا + چک نهایی وجود APK در
  Assets. vc82 / 2.5.13.52 برای بیلد دوباره پوش شد.
- علت واقعی کپچای Windscribe (2026-12-31، مقایسه با WindBro): سرور جواب
  را در پیکسل تصویر اصلی می‌خواهد (x در واحد 221 تقسیم بر scale)، ولی
  برنامه همان واحد 221 را می‌فرستاد و جواب تقریباً نصف می‌شد؛ مسیر حرکت
  در واحد 221 می‌ماند. اصلاح شد؛ اثبات گوشی بدهکار است.
- علت ریشه‌ای 401 پروتون (2026-12-31): توکن نشست ناشناس به‌صورت Bearer
  روی auth/info و auth فرستاده می‌شد و پروتون ردش می‌کرد؛ در کلاینت
  رسمی تا قبل از ورود فقط x-pm-uid می‌رود. هر دو درخواست uidOnly شدند.
  اثبات گوشی بدهکار است.
- URnetwork: سرور مسیر find-locations را حذف کرده (978e15eb) و لیست
  سرورها صفر بود؛ حالا FindProviders2 با مشخصات best-available صدا زده
  می‌شود و لیست مکان‌ها از ارائه‌دهنده‌های برگشتی ساخته می‌شود.
  اثبات گوشی بدهکار است.

- vc86 (2026-12-31): vc85 build failed (URnetwork ProviderLocation fields); fixed mapping to city/country ids + provider counts, bumped vc86. Phone proof owed.

- vc88 (2026-12-31): Mahsa-style features (own implementation, no MahsaNG code): rotating configs on failure/timeout (MainActivity.watchRotating), HTTP/WS fake Host + random subdomain (SingBoxTuning.transport + XrayJsonBuilder streamSettings, SNI untouched), WireGuard noise via AWG jc/jmin/jmax on wireguard endpoints only. Persian toggles in Settings. Status: کد هست ولی تست/اتصال ندارد — phone proof owed.

- vc88: Proton stage logging (route/uidOnly/http/code, no secrets) after vc87 phone 401.

- vc89: URnetwork client JWT via authNetworkClientSync before DeviceLocal (vc87 phone: list 22 OK, connect byJwt client_id error). Proton stage logging from vc88 included.

- vc90: Windscribe captcha piece disappearing fixed (sharedSolution pixels -> 221 units sync).

- vc91: Windscribe captcha/sign-in stage logging (ROYA-LOG Windscribe).

- vc92: duplicate AuthNetworkClientArgs import removed (vc89-vc91 build failure root).

- vc93: URnetwork connect/tunnel/offline stage logging (vc92 phone: connected Sundsvall then 6s engine timeout).

- vc94: Windscribe WG config stage logging (host/keys/endpoint).

- vc95 (2.5.13.65): چهار فیکس ریشه‌ای — (۱) «متصل» فقط بعد از رد شدن داده واقعی
  اعلام می‌شود: CarbonVpnService.finishConnected اول اعتبارسنجی HTTP از SOCKS
  تونل (با timeout/retry) یا اثبات بایت خود موتور (AWG handshake+rx،
  URnetwork connect+tunnel+remote-ingress bytes) را می‌خواهد و در شکست هسته و
  سرویس را کامل می‌بندد و حالت failed می‌شود؛ کارت خطا کنار ONLINE در هر چهار
  تم خانه حذف شد (خطای health فقط لاگ می‌شود). علت قبلی: Connected قبل از
  اعتبارسنجی پس‌زمینه‌ای ست می‌شد. (۲) URnetwork: توکن با refreshJwtSync رسمی
  SDK رفرش و ذخیره می‌شود (listener هم)، روی 401 یک بار رفرش + یک بار retry،
  بعد پیام فارسی ورود دوباره بدون پاک کردن حساب/عبارت بازیابی؛ client JWT هر
  شروع تازه گرفته می‌شود؛ علت «engine did not respond» این بود که حلقه آمار
  URnetwork/AWG را نداشت و به چک Xray (false) می‌افتاد و بعد از ۶ تیک موتور را
  مرده اعلام می‌کرد — حالا binder زنده بودن و ترافیک uid چک می‌شود و مرگ پروسه
  SDK (native crash/killed) لاگ می‌شود. (۳) Proton/Windscribe: API وقتی VPN
  وصل است فقط از تونل (SOCKS خام با DNS راه دور، TLS verification روشن) می‌رود
  و bypass مستقیم ساکت حذف شد؛ بدون SOCKS پیام «اول با سایفون وصل شو»؛ هر خطا
  با کلاس exception، پیام، host، route و مرحله DNS/TCP/TLS/HTTP لاگ می‌شود؛
  لیست سرور قبلی در شکست refresh می‌ماند. (۴) دکمه «تست و به‌روزرسانی»
  تمام‌عرض شد تا بریده نشود؛ «اتصال ناموفق بود» تکراری حذف شد (fault_unknown
  فارسی و عنوان کارت). وضعیت همه: کد هست ولی تست/اتصال ندارد — اثبات گوشی
  بدهکار است.

- vc96 (2.5.13.66): AmneziaWG + Windscribe WG + IKEv2 — (۱) اسکیمای AWG:
  WireGuardConfigBuilder.json/parseJson همه فیلدهای AWG از جمله 3.1 را نگه
  می‌دارد (قبلاً کامل حذف می‌شدند)، ListenPort در parseConf/ShareLink/
  StartPlanner حفظ می‌شود، مقدار I1-I5 با # یا ; بریده نمی‌شود، چند [Peer]
  خطای صادقانه می‌دهد. هسته باندل‌شده amneziawg-go v3.1.20261221 است و UAPI
  آن همه فیلدهای 3.1 را دارد. (۲) Windscribe: کلید عمومی مشتق از خصوصی با
  کلید ثبت‌شده مقایسه می‌شود، Endpoint از همان پاسخ WgConfigs/connect
  خوانده می‌شود (قبلاً پورت 443 هاردکد بود)، junk کلاینتی Jc/Jmin/Jmax با
  S=0 و H پیش‌فرض از هسته AWG، پورت‌ها یکی‌یکی هر کدام 15 ثانیه با لاگ
  پورت/نتیجه و پیام فارسی «هندشیک جوابی نگرفت». (۳) IKEv2 فقط بعد از HTTP
  واقعی روی شبکه VPN و افزایش بایت دریافتی متصل اعلام می‌شود. وضعیت همه:
  کد هست ولی تست/اتصال ندارد — اثبات گوشی بدهکار است.
- vc96 login fallback: درخواست API حساب‌ها اول از تونل SOCKS (اگر وصل باشد)،
  بعد مستقیم و در شکست DNS/TLS از IP حل‌شده با DoH (Cloudflare/Google) با
  SNI و اعتبارسنجی کامل گواهی؛ فقط hostهای api.windscribe.com و
  assets.windscribe.com و vpn-api.proton.me. نمایش/مخفی رمز و کیبورد رمز در
  هر دو صفحه ورود. تکه‌تکه کردن ClientHello روی این استک ممکن نیست و Worker
  تلگرام رله HTTP عمومی نیست. وضعیت: کد هست ولی تست/اتصال ندارد.

- vc97 (2.5.13.67): فیکس `.conf` AmneziaWG — علت ریشه‌ای: `WireGuardConfigBuilder.parseConf`
  فیلد `Reserved` (client_id وارپ) را نمی‌خواند و در ShareLink/پروفایل گم می‌شد، درحالی‌که
  هسته (UAPI `reserved=`) و `StartPlanner` آن را پشتیبانی می‌کردند؛ لینک‌های `vpn://`
  (بدون Reserved) سالم کار می‌کردند و `.conf` روی CONNECTING با 0 B/s می‌ماند.
  همچنین Mihomo/Clash `amnezia-wg-option` فقط ۹ فیلد کلاسیک را می‌گرفت (حالا همه فیلدهای
  AWG 3.1) و `AwgService` هنگام running کانفیگ جدید را نادیده می‌گرفت (حالا generation
  guard + جایگزینی تونل). هسته: amneziawg-go v3.1.20261221 (`libwg-go.so`)؛ باینری Mihomo
  در APK نیست (فقط parser فرمت Clash/Mihomo YAML)؛ parser `vpn://` AmneziaVPN هست،
  import/export اختصاصی 3x-ui نیست (لینک/JSON استاندارد Xray خوانده می‌شود).
  وضعیت: کد هست ولی تست/اتصال ندارد — اثبات گوشی vc97 بدهکار است.


## vc97 3x-ui AWG JSON + Mihomo inventory (2026-12-31)
- 3x-ui/Xray `protocol=amneziawg` JSON (array/bare outbound/outbounds): کد هست ولی تست/اتصال ندارد — `XrayJsonBuilder.awgServersOf` + `ConfigRepository.importTextInner` convert losslessly (address/secretKey/peers endpoint/publicKey/allowedIPs/keepAlive/reserved/mtu/dns + all AWG 3.1 fields) to official AWG core profile; never sent to Xray core. Phone proof owed.
- Mihomo core: اصلاً پیاده نشده — no Mihomo/Clash Meta binary/library in APK; only Mihomo/Clash YAML format import (`ClashYaml.kt`) converting proxies to existing cores (AWG fields incl. 3.1 now preserved). Real Mihomo core = separate version: GPL-3.0 arm64 build, licence/NOTICE, VpnService TUN fd/DNS/routes/per-app/kill-switch, Carbon UI entry, traffic proof; size impact est. +30-40MB on ~200MB APK. Not faked/display-only in vc97.


## vc98 (2026-12-31)
- Windscribe: اصلاً پیاده نشده (حذف کامل به دستور کاربر) — card/page/engine/login/captcha/session store deleted (`Windscribe.kt`, `WindscribePage.kt` removed; ServersScreen/ServerSheets/Platform/AndroidPlatform refs removed). No display-only remnant.
- URnetwork identity: کد هست ولی تست/اتصال ندارد — `UrnetworkController.identityPair` creates clientId+instanceId once in encrypted prefs, auth carries clientId, old corrupt pair regenerated once preserving guest/recovery; quota/locations cache last healthy. Phone proof owed.
- Includes vc97 AWG .conf Reserved/AwgService generation/Mihomo AWG 3.1 fields/3x-ui amneziawg JSON. Mihomo core still اصلاً پیاده نشده (format import only).
- URnetwork personal login: کد هست ولی تست/اتصال ندارد — official SDK `authLoginWithPassword` (userAuth/password/OTP), guest backup/restore on logout, password never stored. Phone proof owed.

## vc99 Proton (2026-12-31)
- Proton login TLS: کد هست ولی تست/اتصال ندارد — DoH fallback now queries 1.1.1.1/8.8.8.8/9.9.9.9 by IP (no SNI, cert verified vs IP SAN), then Proton API IP with SNI+verification for vpn-api.proton.me. Not phone-proven.
- Proton ProTUN/Stealth core: اصلاً پیاده نشده — libpvpnclient not bundled; building official core + TUN integration is a separate version. Stealth stays honestly disabled, WireGuard path unchanged. No fake claim.

## vc100 MASQUE import (2026-12-31)
- 3x-ui MASQUE JSON: کد هست ولی تست/اتصال ندارد — `XrayJsonBuilder.masqueServersOf` converts protocol=masque array/bare/outbounds to MASQUE profile (SNI/ALPN/remoteDNS/warp keys/address preserved, key normalized PKCS8 at build, network=masque + WARP authority default). WARP account JSON already routed H2/H3 via WarpMasque. Phone proof owed.

## vc101 sing-box WG (2026-12-31)
- sing-box WireGuard endpoint JSON: کد هست ولی تست/اتصال ندارد — converts to WG/AWG profile on official core, DNS 1.1.1.1/1.0.0.1 inside tunnel when export has none, MTU/keepalive/allowed_ips/reserved/AWG preserved, handshake+rx proof required. Note: WARP WG without reserved/client_id may still not answer; phone proof owed.

## vc101 Hysteria2 root fix (2026-12-31)
- Hysteria2: کد هست ولی تست/اتصال ندارد — Tokyo link tunnel-up/no-data on vc96; vc101 Xray path now logs at info, normalizes pinSHA256 to Xray hex pinnedPeerCertSha256, emits verifyPeerCertByName with SNI for insecure+pin links, and no longer forces TCP keepalive/user-timeout sockopts onto UDP/QUIC underlay. sing-box path no longer emits invalid certificate_sha256 (DER pin cannot become SPKI pin), keeps insecure + ALPN h3. Redacted stage log: auth length/pin presence+length/vcn/sockopt keys/finalmask keys/log level, never auth/pin/endpoint. Behavioral parser/config test added (`HysteriaConfigTest`) and one redacted structure check passed. Phone proof owed: same Tokyo Hysteria2 link passes data/DNS/UDP and exit IP changes.
- Build errors fixed for vc101 delivery: AwgEngine backend declared outside synchronized block; URnetwork OTP SDK types (`verifyOtpNumeric` Boolean + `authVerify`). GitHub Actions run 211 success before Hysteria rebuild; final vc101 rebuild/release verification recorded in delivery report.
- Mihomo core: اصلاً پیاده نشده. Proton ProTUN/Stealth core: اصلاً پیاده نشده. Windscribe: اصلاً پیاده نشده (deleted completely, card included).
- vc101 final delivery: GitHub Actions run 212 (52992049788) success, commit e57c17f05bf4c449936f0c62e3b7f9bbcc3c1a24; release v2.5.13.71-vc101 APK 200,496,480 bytes SHA-256 cb6f12e874db1ff85b856870b866a85e500a655e9c4870e2e9936f90dad36947; workflow verify passed package/version/arm64/zipalign/v2+v3 cert 9435e9af; local unzip OK, core libs present (xray/lantern/geph/tor/hev/wg-go/urnetwork/aether/openconnect/snispoof), dex marker hy2 authLen present, no Windscribe/certificate_sha256/Mihomo/libpvpnclient strings. Drive id 1AGX5p_YdeBfRm_z4EUuGgjmOarsGLXwf. Phone proof owed for all vc97-vc101 claims.

## vc102 Proton/URnetwork/country panel (2026-12-31)
- Proton sign-in: کد هست ولی تست/اتصال ندارد — root cause of 401: anonymous session UID was sent without its access token (uidOnly), Proton rejected as Invalid access token. Now anon UID+token+AUTH cookie sent together to auth/info and auth (same UID SRP flow), 401 falls back to no-session once; transport failure falls back to legacy official host api.protonvpn.ch with full TLS verification. Stale stored session already cleared before sign-in in ProtonPage. ProTUN/Stealth: اصلاً پیاده نشده.
- URnetwork connect: کد هست ولی تست/اتصال ندارد — quota 32.2GB/22 servers phone-seen on vc101, connect failed "Client does not exist" because locally invented clientId was never registered. Now on that error re-register once without clientId, persist server-minted client_id from client JWT claim + fresh instanceId; guest/personal account/quota/seed preserved. Phone proof owed.
- Servers country filter panel: کد هست ولی تست/اتصال ندارد — 34-country panel now scrolls itself (max 340dp, verticalScroll) and every row shows real FlagBadge SVG flag instead of globe icon (CarbonMenuItem/NoirMenuItem flagCode). Phone proof owed.
- Windscribe: اصلاً پیاده نشده (deleted). Mihomo core: اصلاً پیاده نشده.

- Mihomo/Clash YAML AWG: کد هست ولی تست/اتصال ندارد — vc102 dns/remote-dns-resolve preserved into AWG profile (was dropped, hostname endpoint never resolved, CONNECTING 0 B/s); all AWG 3.1 fields incl i1/content-padding-addition/random-trailers, reserved/MTU/allowed-ips/keepalive preserved; 45s handshake timeout with honest error already in CarbonVpnService. Mihomo core still اصلاً پیاده نشده (format import only). Phone proof owed.
- .vpn file import: کد هست ولی تست/اتصال ندارد — vc102 .vpn (Amnezia vpn:// in file) added to ConfigDecryptor extensions + link extraction and AndroidManifest Open With pathPatterns (.vpn/.yaml/.yml); import routes to AmneziaLink parser/official AWG. Phone proof owed.
- WARP account JSON MASQUE: کد هست ولی تست/اتصال ندارد — vc102 dnsServers 1.1.1.1/1.0.0.1 inside tunnel (was none, tunnel-up/no-data DNS stage); H2/H3 endpoint+ALPN pairing, SEC1->PKCS8 key normalization unchanged. Phone proof owed.
- 3x-ui MASQUE JSON array: کد هست ولی تست/اتصال ندارد — vc102 duplicate import counts as success instead of invalid; parser roundtrip test added. Phone proof owed.
- Plain WireGuard vpn://: کد هست ولی تست/اتصال ندارد — vc102 routed to official GoBackend (no obfuscation when user keeps), never sing-box; handshake+rx proof, 45s honest timeout. Second .vpn variant amnezia-wireguard container same path. Phone proof owed.
- Xray WireGuard JSON: کد هست ولی تست/اتصال ندارد — vc102 protocol=wireguard converts to official WG profile (reserved/DNS remoteDNS/MTU/allowedIPs/keepalive preserved), never Xray core. Exit geo: connected without SOCKS reports exit-unverified, never origin Tehran. Phone proof owed.
- Lantern delay probing: کد هست ولی تست/اتصال ندارد — vc102 sequential single-exit probing, non-active country failure = unknown not بی‌پاسخ, progress counts completed. Phone proof owed.
- vc102/vc103 delivery (2026-12-31): vc102 release v2.5.13.72-vc102 and vc103 release v2.5.13.73-vc103 (Lantern sequential probing) published by GitHub Actions with workflow verify gate (package/version/arm64/zipalign/v2+v3 cert 9435e9af). vc103 final APK 200,497,575 bytes SHA-256 e8fae22b4e06cbc19acb1bf3991f8da935f89b8ebcd6405c3a3f782b7286df27; Drive and GitHub assets verified identical (size+md5). Dex markers: Client does not exist/api.protonvpn.ch/flagCode present; Windscribe/Mihomo/libpvpnclient absent. Mihomo core: اصلاً پیاده نشده. Proton ProTUN/Stealth: اصلاً پیاده نشده. All vc102/vc103 claims کد هست ولی تست/اتصال ندارد until Amir phone-tests.

## vc104 Mihomo core (2026-12-31)
- Mihomo: کد هست ولی تست/اتصال ندارد — official MetaCubeX Mihomo v1.19.36 arm64 binary (GPL-3.0, pinned SHA-256) fetched by CI as `libmihomo.so`; complete Clash/Mihomo YAML imports as one `ProfileSource.MihomoConfig`, `MihomoConfigBuilder` preserves proxies/proxy-groups/rules/providers and overrides only loopback mixed/controller/DNS safety fields with Mihomo TUN disabled; `MihomoController` runs config test (`-t`) then core process, waits for authenticated controller `/version`, and existing Roya VpnService TUN + hev/front bridge carries traffic to loopback mixed port, preserving per-app/DNS/routing/UI/animations/speed numbers. Honest limit: this is not embedded Mihomo TUN fd/protect integration; Xray front may resolve domains before Mihomo, so DOMAIN rules may not match while IP/GEOIP rules should. Phone proof owed: same YAML imports as Mihomo, connects, data/DNS/exit IP/per-app/disconnect-reconnect.
- Proton ProTUN/Stealth: اصلاً پیاده نشده در vc104 — official upstream content failed an execution-risk check during this run; no fake/display-only core added and Stealth remains honestly disabled until Amir renews explicit approval after that notice and a sequential version builds it. Existing Proton SRP/WireGuard path untouched.
- Windscribe: اصلاً پیاده نشده (deleted completely, card included). Lantern/UI/animations/speed numbers untouched.
- vc104 delivery (2026-12-31): GitHub Actions run 224 (53016710340) success; release v2.5.13.74-vc104 APK 224,514,164 bytes SHA-256 e52eb370fe66889eff4280f834cfd636f65ce492a968c11a7ccd0aa212e38b2b; workflow verify passed package/version/arm64/libmihomo.so/zipalign/v2+v3 cert 9435e9af; downloaded asset unzip OK, libmihomo.so 70,420,856 bytes, dex markers MihomoController/MihomoConfigBuilder/libmihomo.so/official core v1.19.36 present, Windscribe/libpvpnclient absent; Drive id 17sLsV7Z3AJPNQ0177drIuhwN3Rs49Qma size+md5 identical. Targeted MihomoConfigBuilderTest added but CI desktopTest could not run due pre-existing desktop Compose Slider compile errors; no test pass claimed. Phone proof owed.

## vc105 Proton ProTUN / Stealth (2026-12-31)
- Proton Stealth: کد هست ولی تست/اتصال ندارد — هسته رسمی `me.proton.vpn:vpn-core-internal:6.0.2-1.0.64` (GPL-3.0) + `android-vpn-rust:1.0.64`; کتابخانه بومی داخل APK `libandroidvpnrust.so` است و libpvpnclient/ProTUN داخل آن قرار دارد. `ProtonProTunController.start()` با همان نشست رمزنگاری‌شده و گواهی پایدار حساب، `ConnectionMode.NoLocalAgent`، فقط `VpnProtocol.Stealth` روی TCP 443، `SniStrategy.Random` و TUN خود ProTUN کار می‌کند. DNS/IPv6/per-app از تنظیمات Roya به `InterfaceConfig` نگاشت می‌شود؛ کلید خصوصی فقط در حافظه است و در پروفایل/لاگ نیست. متصل فقط بعد از `VpnConnectionState.Connected` + `connectionStats.receivedBytes > 0` اعلام می‌شود؛ مهلت 45 ثانیه و خطای مرحله‌ای فارسی دارد. اگر LocalAgent/fork selector برای داده لازم شود، خطا صادقانه اعلام می‌شود و قرارداد حدس زده نشده است. اثبات گوشی بدهکار است: ورود، انتخاب Stealth، اتصال، داده/DNS/IP خروجی/per-app، قطع و وصل دوباره.
- Mihomo vc104 حفظ شده و Windscribe همچنان حذف است؛ UI/انیمیشن/عدد سرعت/Lantern دست نخورده‌اند.
- vc105 UI pick + Settings: کد هست ولی تست/اتصال ندارد — square import/engine cards 3 columns/10dp/112dp max/radius24/icon46-r14-27/name14 ExtraBold/status11/star (`ServerSheets.kt`); group chips FlowRow wrap height48 radius24, sublink capsule64/r32 and subscriptions 2 columns (`ServersScreen.kt`, `SubscriptionsSheet.kt`, `NoirKit.kt`); top buttons48; clean server card radius30/min84/flag54/name17/subtitle13/ping pill/connect44/favorite44/details44, expanded collapsed with summary/traffic/masked endpoint/protocol/actions/delete separated (`NoirServers.kt`). Settings quick square cards رابط کاربری/حالت/مسیریابی/تست سرعت/هوش مصنوعی/به‌روزرسانی, sections شخصی‌سازی/مسیریابی/تونل‌ها/هسته و پروکسی محلی/ابزارها/درباره all collapsed default, search filters all entries, current values visible without truncation (`NoirSettingsRoot.kt`). All use Roya/Carbon seated/Noir colors, typography, icons and existing animations in light/dark; dock untouched. Official Proton core declares minSdk25, so app minSdk is 25 (Android 7.1+); Amir Android14 unaffected.
- vc105 EngineSetupScreen: کد هست ولی تست/اتصال ندارد — Proton/URnetwork/Telegram (`EngineFlowScaffold.kt`) and every EngineGuide/EnginePageScaffold engine page (`EngineGuidePage.kt`) now compact header/status/action first, account/quota/servers/login/settings next, explanations/steps/help collapsed expandable by default, no huge text cards/truncation, Roya/Carbon seated/Noir colors and existing animations light/dark; functionality preserved. Settings quick cards open their section; search finds collapsed options.
- vc105 Home preview: کد هست ولی تست/اتصال ندارد — existing dotted flag/city/status/ping hero, server capsule64/r32 with flag/full name/engine-detail, connect, speed graph/session volume, quick connect and subscription preserved in Roya design system only; Home key texts no ellipsis truncation, speed numbers/animations/dock/functionality untouched (`NoirHome.kt`).
- vc105 delivery (2026-12-31): GitHub Actions run 236 (53029444227) success, head 762becb; release v2.5.13.75-vc105 APK 233,939,275 bytes SHA-256 ce40b9a8b0841a4a9fcbe8dfedb850798adfd4f49ff8076688c4eac9cfcdb1e2 MD5 9eecb9b20248aef4839c60687ba0649f; workflow verify package/version/arm64/zipalign/v2+v3 cert 9435e9af/libmihomo/libandroidvpnrust; downloaded unzip OK, arm64 only, dex markers ProtonProTunController/ProtonStealthProfile/vpn-core-internal 6.0.2-1.0.64/Roya-Proton/Mihomo present, Windscribe absent, libpvpnclient filename absent because native file is libandroidvpnrust.so containing ProTUN. Drive id 1KcQ_-mNoQKLF8VoDkXLA6OqQH1kjT0qR size+MD5 identical. All vc105 features کد هست ولی تست/اتصال ندارد; phone proof owed.

## vc106 Country Sunrise (2026-12-31)
- سیستم طلوع کشورها: کد هست ولی تست/اتصال ندارد — `NoirHeroScenes.drawCountrySunrise/drawCountryLandmark` + `NoirTunnel.countrySkyHour` + `NoirHome` country letters/city small. 10 کشور پیش‌نمایش نشانه مخصوص دارند، بقیه کشورها طلوع + خط شهر عمومی؛ آسمان صبح/ظهر/غروب/شب از ساعت واقعی شهر سرور، پرچم نقطه‌ای و رنگ پرچم، حرکت سینمایی/پارالاکس تمیز با سیستم طراحی Roya. داک/سرعت/عملکرد/انیمیشن‌های دیگر دست نخورده‌اند. اثبات گوشی لازم.

## vc106 delivered 2027-01-01
- 2.5.13.76/vc106, GitHub run 241 success, size 233943174, SHA256 36d466fc6f5d24faf0dfde923bcb4ab19353f1f497c0072bfed92c7bd38d7fb1, MD5 f36688ff079a46da8feda41840aae89f, Drive id 1lAy5NyMml--tRzhHs6l2-VZEhgzxthqs identical size/MD5.
- Country Sunrise + vc105 screenshot geometry fixes + iOS27 colorful equal dock. Status: کد هست ولی تست/اتصال ندارد. No emulator available for live render screenshots.

## vc107 Proton 401 + Roya-only updater (2027-01-01)
- Proton: کد هست ولی تست/اتصال ندارد. Session stores apiBase from anonymous/auth response; authed calls stay on same Proton host, unknown expiry no longer forces refresh, server list uses latest saved session. Phone proof owed: fresh sign-in, servers, Stealth data.
- Updater: کد هست ولی تست/اتصال ندارد. Carbon update source removed; only https://raw.githubusercontent.com/AMIR-KING/roya-vpn/main/update.json, package com.royavpn.android and Roya release URL validated, versionCode comparison. Phone proof owed.
- ABI/Windows stages: armeabi-v7a اصلاً پیاده نشده (native bundle arm64 only), Universal اصلاً پیاده نشده, Windows اصلاً پیاده نشده as Roya release; desktop code exists upstream but Roya branding/engines/installer-portable x64+ARM64 not proven. No x86.

## vc108 UI geometry/font (2027-01-01)
- کد هست ولی تست/اتصال ندارد — one sublink capsule (subscription chips removed from filter row, URL name sanitized), compact chips42/capsule56/search so server list gets most height; server name row freed (state tag + ping pill moved to detail row) so name/protocol full, France not split, متصل badge full; dock indicator inset, equal weight(1f) buttons, previous 16dp margins/64dp height, bottom reserve + navigation-bar inset; square-card icons/text center-aligned whole app (Add Server + Settings quick cards, only two square grids); NoirType font sizes respected with per-role clamps whole app; settings entry value capped 104dp so نوار ناوبری title not vertical-broken. Phone proof owed.
- vc109: کد هست ولی تست/اتصال ندارد — all country sunrise cards: sun+landmark foreground over dotted flag (NL windmill/buildings visible), stronger sky color (less flat grey), country letters + city small overlay on Home hero. Includes vc108 geometry/font/square-center fixes. Phone proof owed.
- vc110: کد هست ولی تست/اتصال ندارد — notification settings section deleted completely (live notification/capsule/style/speed options gone, defaults off); uiFontScale now applied whole app via LocalDensity fontScale in MainScaffold. Includes vc108/vc109 fixes. Phone proof owed.
- vc111: vc110 build failed (DensityPadding bad import from patch); import fixed. Screenshot rule: after ANY change real screenshot of actual running app via device/emulator adb screencap, never mockup/preview, send via Telegram bridge with caption; if cannot, honest blocker + APK + steps, never fabricate. Current blocker: no adb/emulator/device in this environment, so no real screenshot captured for vc108-vc111; phone proof owed.

## vc112 (2.5.13.82)

| قابلیت | وضعیت | فایل / تابع | دلیل |
|---|---|---|---|
| منوی کپسولی سابلینک‌ها ۲/۳ در هر ردیف، تم روشن/تاریک | کد هست ولی تست/اتصال ندارد | `ServersScreen.kt` | اثبات گوشی لازم |
| حذف نوار جستجوی سرورها | کد هست ولی تست/اتصال ندارد | `ServersScreen.kt` | اثبات گوشی لازم |
| سه دکمه بالای سرورها در کپسول شیشه‌ای با برچسب | کد هست ولی تست/اتصال ندارد | `NoirServers.kt` `NoirServersTopBar` | اثبات گوشی لازم |
| سابسکریپشن خلوت: یک کپسول افزودن سابلینک + کارت ساده + سه‌نقطه | کد هست ولی تست/اتصال ندارد | `SubscriptionsSheet.kt` `SubscriptionsPanel`/`SubscriptionCard` | اثبات گوشی لازم |
| حذف اسم کشور/شهر تکراری داخل کارت طلوع خانه | کد هست ولی تست/اتصال ندارد | `NoirHome.kt` `HeroOverlay` | حروف کپسولی زیر کارت ماندند؛ اثبات گوشی لازم |
- vc113: دانلود آپدیت داخل خود برنامه با درصد و نصب سیستمی، بدون مرورگر/گیت‌هاب؛ مانیفست آپدیت فقط بعد از آماده شدن فایل نسخه جدید به آن اشاره می‌کند تا 404 ندهد. کد هست ولی تست/اتصال ندارد.
- vc114: کارت سرور تمیز (پرچم/اسم/پینگ/سوییچ)، جزئیات بسته، پین/اشتراک/QR/ویرایش/تغییر نام/علاقه‌مندی در سه‌نقطه، حذف قرمز جدا پایین منو. کد هست ولی تست/اتصال ندارد.
- vc115: کارت‌های افزودن سرور مربعی هم‌اندازه، آیکن رنگی وسط + فقط اسم، بدون توضیح، ستاره کوچک گوشه، دسته‌ها در هر ورود بسته. کد هست ولی تست/اتصال ندارد.
- vc116: خانه با سیستم طراحی خود Roya VPN/Carbon: ترافیک یک کارت آبی دانلود/نارنجی آپلود سرعت بزرگ گراف جدا ۳ کپسول حجم؛ اتصال سریع فقط بهترین کارت بزرگ + بیشتر؛ سابلینک نام یک‌خط باقی‌مانده بزرگ نوار تمیز کپسول روز؛ داک آیکن سپر/مکعب/ابر/چرخ‌دنده رنگی iOS دکمه‌های برابر. کد هست ولی تست/اتصال ندارد.
- vc117: داک Liquid Glass شفاف سبک با برق و حاشیه روشن، کپسول تب فعال + نقطه، دکمه‌های برابر، آیکن‌های رنگی iOS. بلور واقعی پس‌زمینه در Compose بدون کتابخانه نیست؛ شفافیت سبک جای آن. کد هست ولی تست/اتصال ندارد.
- vc118: آیکن داک سابلینک کارت سفید نوار سهمیه + نشان ساعت؛ تنظیمات چرخ‌دنده دایره شیشه‌ای + نقطه آبی. کد هست ولی تست/اتصال ندارد.
- vc119: صفحه پروکسی تلگرام دقیق اسکرین‌شات: عنوان/زیرعنوان + دکمه فشرده دریافت پروکسی فقط؛ مرحله بعد/بدون حساب/راهنما حذف. کد هست ولی تست/اتصال ندارد.
- vc120: گوشه‌های داک گرد هر چهار طرف؛ کارت پروکسی فشرده هاست/پینگ کپسولی سبز قرمز/اتصال/کپی دقیق اسکرین‌شات. کد هست ولی تست/اتصال ندارد.
- vc121: طراحی تمیز صفحه موتور در همه صفحه‌های مشابه؛ کارت راهنما و مرحله بعد از همه حذف؛ Proton دقیق اسکرین‌شات عنوان/زیرعنوان/فرم ورود. کد هست ولی تست/اتصال ندارد.
- vc122: URnetwork دقیق اسکرین‌شات؛ ورود شخصی و تنظیمات هسته کارت جمع‌شونده بسته، کارت‌های پایین یکدست اندازه/شعاع/حاشیه آبی/فاصله، بدون راهنما و ردیف خالی. کد هست ولی تست/اتصال ندارد.
- vc123: شیت آپدیت دقیق اسکرین‌شات؛ هر تغییر کارت آیکن جدا اسکرول‌پذیر؛ کارت دانلود داخل برنامه پیشرفت/حجم/سرعت/لغو/نصب. کد هست ولی تست/اتصال ندارد.
- vc124: سیستم آپدیت خودکار: مانیفست latest.json با fallback update.json، فیلدهای sha256/apkUrls/critical/minSupported/sizeBytes، بررسی خودکار ۶ساعته پیش‌زمینه، دانلودر داخلی ادامه‌دار Range + fallback + تلاش دوباره، بررسی sha256/امضا/نسخه/فضا، پاکسازی، بدون شناسه. WorkManager پس‌زمینه اضافه نشد (وابستگی جدید نیست). کد هست ولی تست/اتصال ندارد.
- vc125: تصویر کارت خانه کل کارت را بالا تا پایین پر می‌کند، نوار خالی بالا حذف، کپسول‌ها داخل کارت دیده می‌شوند. کد هست ولی تست/اتصال ندارد.
- vc126: رفع خطای کامپایل vc120-vc125 (آکولاد اضافه EngineFlowScaffold). کد هست ولی تست/اتصال ندارد.
- vc127: پینگ TCP واقعی سریع همه سرورها + تأخیر واقعی هسته، موازی محدود ۳۲، تایم‌اوت، لغو، پیشرفت تدریجی، شکست صادقانه، مرتب‌سازی تأخیر واقعی. کد هست ولی تست/اتصال ندارد.
- vc128: دکمه‌های بالای سرورها بریده/هم‌پوشان نیستند، برچسب‌ها کامل، زیرنویس سرور پروتکل/کشور کامل بدون ... . کد هست ولی تست/اتصال ندارد.
- vc129: دکمه‌های بالای سرورها فاصله‌دار برچسب با فاصله از لبه کپسول؛ کپسول‌های پینگ/وضعیت خانه کامل دیده می‌شوند، تصویر کارت را پر می‌کند. کد هست ولی تست/اتصال ندارد.
- vc130: داک تکراری قدیمی از مسیر رندر حذف، فقط RoyaDock؛ ایمپورت aether:// با حفظ protocol/scan/ip/psiphon/region. کد هست ولی تست/اتصال ندارد.


## vc136 (2.5.13.106) — کد هست ولی تست/اتصال ندارد
- Subscription: کارت تمیز اسم یک‌خطی بدون URL خام، حجم باقی‌مانده بزرگ، کپسول روز، منوی سه‌نقطه واقعی (پشتیبانی/وب‌سایت/کپی لینک/تغییر نام/ویرایش/QR/حذف)، لینک کامل فقط جزئیات (`SubscriptionsSheet.kt`).
- Add Server کل صفحه: ردیف متوازن بدون کارت تنها/فضای خالی، ستاره کوچک، فلش بسته=پایین/باز=بالا، فاصله امن پایین (`ServerSheets.kt`).
- موتورها: راهنما از قالب مشترک همه صفحه‌ها حذف (`EngineGuidePage.kt`)؛ Proton/URnetwork/Telegram/Mozilla روی EngineFlowScaffold.
- آپدیت: علت «بررسی ناموفق» وقتی نسخه برابر آخرین بود رفع؛ مسیر مستقیم+SOCKS، changelog آرایه‌ای (`UpdateChecker.kt`).
- تنظیمات: کارت سریع هم‌ارتفاع، هدر بخش آیکون+فلش واضح (`NoirSettingsRoot.kt`).
- داک: علت نیامدن RoyaDock شرط `roya=false` بود؛ NoirDockChrome/CarbonNavBar از مسیر رندر حذف، فقط RoyaDock (`MainScaffold.kt`).
- اثبات گوشی همه موارد بدهکار است.
- vc136 same one version also: expanded server card clean details/no duplicates/equal actions/delete separated (`NoirServers.kt`), Home quick/subscription clean names + change-server pill (`NoirHome.kt`), Add Sublink advanced User-Agent collapsed + group separate (`SubscriptionsSheet.kt`), AI privacy collapsed + key redacted from errors/never logged (`AiAssistantPage.kt`), Interface icon grid no horizontal scroll (`SettingsScreen.kt`). UI appearance preserved, only confirmed fixes.
- vc136 same one version also: Navigation Bar preview = real RoyaDock only, 48dp targets (`NavBarSettings.kt`); ten settings pages + nine pages (TLS/sing-box/Mozilla/AutoSelect/TestStartup/SpeedTest/Map/ShareVPN/TermsPrivacy) shared-row truncation removed, PerApp buttons 48dp/full names, Speed/Map text wraps (`NoirSettingsKit.kt`, `SettingsItem.kt`, `PerAppProxyScreen.kt`, `NoirToolsSpeedTest.kt`, `NoirToolsMap.kt`). Appearance preserved.


## vc137 — 2027-01-01
- وضعیت: کد هست ولی تست/اتصال ندارد؛ اثبات گوشی لازم است.
- کارت سابسکریپشن: سه‌نقطه حذف شد، فلش باز/بسته‌شدن با `Chevron` و `ExpandableCardContent` آمد، پیش‌فرض بسته است؛ پشتیبانی/وب‌سایت/کپی لینک/تغییر نام و ویرایش/QR داخل کارت با برچسب کامل و هم‌اندازه‌اند و حذف جدا و قرمز است (`SubscriptionsSheet.kt`، `SubscriptionCard`/`SubTool`).
- منوی سابلینک‌ها: با `Popup` شناور روی صفحه باز می‌شود و کارت‌ها را هل نمی‌دهد؛ اسکرول داخلی ارتفاع کامل ردیف‌ها دارد و «مدیریت سابلینک‌ها» پایین منو ثابت است (`ServersScreen.kt`).
- کارت بازشده سرور: اکشن‌ها ستون‌های هم‌اندازه با برچسب کامل وسط‌چین‌اند، قطع اتصال 48dp و حذف جدا است (`NoirServers.kt`، `ServersDetails`/`ServersUse`/`ServersToolCell`).
- ظاهر فعلی حفظ شد؛ بیلد و بررسی فایل نهایی در همین نسخه انجام می‌شود.

- vc138 داک: دکمه‌ها دقیقاً هم‌اندازه، کپسول فعال فقط داخل همان سلول، پس‌زمینه solid بدون دیده‌شدن محتوا از پشت، آیکون‌ها سپر/مکعب/کارت سابسکریپشن/چرخ‌دنده شیشه‌ای، برچسب کامل وسط‌چین، فاصله پایین محتوا حفظ شد؛ `NoirDock.kt` و `NavBar.kt` قدیمی حذف شدند و فقط `RoyaDock` در `MainScaffold` رندر می‌شود. کد هست ولی تست/اتصال ندارد.

- vc139 Aether: علت CONNECTING/0 این بود که Psiphon جدا از هسته و region به‌صورت `--exit-loc` اجرا می‌شد؛ حالا مثل PattNG داخل libaether با `--psiphon --psiphon-mode direct --psiphon-region US` است، host اختیاری و اسکن WG balanced IPv4 حفظ شد، fragment/SNI فقط MASQUE، لاگ کانفیگ/endpoint ندارد و CONNECTED فقط با بایت واقعی است. کد هست ولی تست/اتصال ندارد؛ یک تست واقعی گوشی لازم است.

## vc140 — twenty engine pages (2027-01-01)
- Status: کد هست ولی تست/اتصال ندارد — phone proof owed.
- Pages: Aether, Geph, Lantern, TelegramProxies, URnetwork, Proton, ManualAdd, WebTunnel, Outline, JSON, SSH, Tor, Psiphon, SOCKS, HTTP, MasterDNS, DNSTunnel, IKEv2, OpenConnect.
- Shared fixes: EngineFlowScaffold bottom dock clearance 104dp + full InfoRow/settings text; TelegramProxyPage theme background + 104dp bottom + full proxy host; ProxySystem/Proton/URnetwork full names/hosts (no ellipsis); EngineServerListSection full title/subtitle + exact 8-row 432dp internal list; Aether Psiphon mode/region pickers wired to core flags + full log; JSON hint/error full text. Guide/next/no-account cards remain deleted in shared scaffolds. UI preserved.

## vc141 — Roya logo
- Status: کد هست ولی تست/اتصال ندارد. All-blue faceted R white inside, no orange; launcher all densities + foreground/background/monochrome + in-app/splash/notification logos replaced in workflow from tools/roya-logo.png.b64; old ic_launcher_ice deleted.

## vc142 — final Roya logo reference
- Status: کد هست ولی تست/اتصال ندارد. Reference media-generation-edit-the-first-image-keep-ever-0-6f3f9ffb-ec54-4c1d-98ff-03207ce3b753.webp copied exactly: white inside, orange tip in own color family, all-blue R; launcher + in-app replaced, old deleted.

## vc160 (2.5.13.130) — one combined version, phone proof owed
- Logo: exact all-blue faceted R on white everywhere (launcher densities, adaptive fg/bg/mono, splash, notification, in-app ic_origami); orange tip deleted from source artwork. کد هست ولی تست/اتصال ندارد.
- App-icon picker: own 12-icon system/order preserved, white inside every tile, orange tip recolored to each icon family (blue/green/purple/red/gold/black-gray/pink/turquoise/orange/white-gray/mask-blue/bird-blue) at build time in app/build.gradle.kts applyRoyaLogo. کد هست ولی تست/اتصال ندارد.
- Roya TG: top of ready engines, real MTProto/FakeTLS/SOCKS5 Telegram proxy page + own Cloudflare Worker, opens Telegram, no VPN permission. کد هست ولی تست/اتصال ندارد.
- Roya WARP: ready-engine entry on the real Aether/WARP core (MASQUE H2/H3, WireGuard, WARP-in-WARP, Psiphon over WARP, balanced scan). کد هست ولی تست/اتصال ندارد.
- Roya Free / Roya Guest / Roya Inspect: اصلاً پیاده نشده — guest APIs of the friend app/VeePN/Proton-guest are proprietary endpoints with no available credentials/protocol; MITM needs a TLS-interception core + CA trust flow that does not exist in the app. No fake/display-only cards added.
- Includes vc137-vc159: subscription expand arrow, floating sublink menu, expanded server actions, solid equal RoyaDock only, Aether Psiphon inside libaether + decoded name + real-byte gate, twenty engine pages full text. All کد هست ولی تست/اتصال ندارد until Amir phone-tests.

## vc161 architecture variants (2027-01-01)
- کد هست ولی تست/اتصال ندارد — splits arm64-v8a/armeabi-v7a/x86/x86_64 + universal (arm64+armeabi merge, re-signed v2+v3 same key). Filenames exactly RoyaVPN-<abi>.apk / RoyaVPN-universal.apk, no version, no clean.
- Real cores per ABI: zedcore sing-box + tor/bridges/hev/openconnect/snispoof/zedscan/zeptun (get-cores.sh), Mihomo official per ABI, Proton/Mozilla android-vpn-rust per ABI, AmneziaWG built per ABI, URnetwork arm64/armeabi/x86_64 (no x86 core, card hidden on x86-only).
- Arm64-only cores: Lantern/Geph/Aether/Roya WARP + conjure/dnstt bridges; their cards hidden on non-arm64 devices (ServerSheets deviceAbis gate). No fake files/cards.
- Device proof owed per variant; Windows still اصلاً پیاده نشده.
- vc161 pages/dock/scroll: Aether/Geph/Lantern/Telegram/URnetwork/Proton/Manual/JSON/SSH/Tor/Psiphon/SOCKS5-HTTP/MasterDNS/DNS/IKEv2/OpenConnect/WebTunnel/Outline compact collapsed full-label fixes, Subscription arrow+real delay buttons, sublink floating menu, expanded server actions, RoyaDock only equal distinct solid (hidden Settings, fixed Home/Subscription, Servers scroll hide/show), full-page scroll no nested trapping except true menus, Settings compact equal collapsed, icon picker original system white-inside only, Home quick circular buttons no card, status-bar frosted blur on scroll. کد هست ولی تست/اتصال ندارد — phone proof owed.

- vc162: Mihomo engine/core deleted completely (card/page/controller/config builder/YAML profile type removed; Clash YAML now imports as individual Xray/sing-box profiles, old Mihomo profiles are dropped by salvage on load); macOS darwin-aarch64 libandroidvpnrust.dylib excluded from Android packaging, Proton/Mozilla Android libandroidvpnrust.so preserved. Status: کد هست ولی تست/اتصال ندارد until final APK proof + Amir phone test.

- vc162 Proton 401: anonymous-session token rejected at auth stage now retries whole SRP once clean unauthenticated (no UID/Authorization), Cookie header removed, masked diagnostics endpoint/method/status/Code/Error/header-presence/host only. Real login/server proof owed on Amir phone.

- vc162 icon picker: original icon system/order/size restored, only inside whitened and orange tip recolored to own color family, black icon intact, no redraw. Phone proof owed.

- vc162 status bar: icons follow actual page ground (white on dark, dark on light) in every design, frosted blur tint strengthened for readability, safe inset preserved. Light/dark screenshot proof owed (emulator اجرا نشد if unavailable).

- vc162 capsule circular buttons: Home quick (one capsule, side by side, one-line labels below), Servers top (one capsule, larger colored circles), expanded server + subscription actions inside one capsule with colored circles/labels below. Engine pages keep their scaffold (activate flow untouched) — partial, phone proof owed.

- vc162 card system: country sunrise gradient preserved, selection menus preserved, expandable server/subscription/settings cards collapsed by default with animated chevron (server chevron now animated 280ms). Phone proof owed.

- vc162 blue dock exact approved tokens: equal buttons, height 72, radius 24, padding 8, icon 24, label 12, dot 4; light active #E6F0FF/#2563EB, dark active #256FFB->#1D4ED8 white, inactive gray, behavior preserved. Phone proof owed.

- vc162 solid status bar title system: status band solid theme ground (no transparency), readable icons, safe inset, page titles preserved. Phone proof owed.

- vc162 quota/traffic: SubscriptionUsage whole composable replaced (not layered) with bold colorful data-driven card, real remaining/used/total/percent/days only. Replace-not-layer applied to Home capsule, expanded actions, quota; old UI deleted in those paths. Phone proof owed.

- vc162 Aurora Soft blue inputs/switches: shared seatedTextFieldColors and NoirSwitch replaced tokens (blue #2563EB focus/cursor/icons/switch-on, white thumb, gray off, soft light/dark containers), not layered. Phone proof owed.

- vc162 error card Minimal Outline: FaultBanner no shadow, thin blue outline, dark #12162A/light white, bold title, blue action. All architectures/future versions carry confirmed picks. Phone proof owed.

- vc162 engine log: blue #2563EB buttons, dark #0B1220, redaction via LogBus.clean preserved. All arch/future. Phone proof owed.

- vc162 country selector open/close: collapsed default, animated chevron, flag/country/city/ping preserved, all arch/future. Phone proof owed.

- vc162 empty state blue: NoirServersEmptyState blue accent add button, secondary paste, light/dark, all arch/future. Phone proof owed.

- vc162 square engine cards selected blue + Add Server primary bold blue confirmed pick, all arch/future. Phone proof owed.

- vc162 settings sections expandable collapsed default, dock hidden on Settings, all arch/future. Phone proof owed.

- vc162 Home country sunrise dotted flag/letters/city/status preserved, honest not pixel collage, all arch/future. Phone proof owed.

## vc163 — هسته‌های دانلودی شخصی (2027-01-01)
- وضعیت: کد هست ولی تست/اتصال ندارد — اثبات گوشی لازم است.
- هسته اصلی sing-box/Xray/WireGuard داخل APK پایه؛ بقیه هسته‌های سنگین
  (Lantern/Geph/Aether/URnetwork/Proton-Mozilla/Tor-WebTunnel/OpenConnect/
  SNI/ZedScan/Zeptun) پک split امضاشده دانلودی با مانیفست حجم دقیق و
  SHA-256 و ادامه دانلود و لغو و حذف و به‌روزرسانی و فضای اشغال‌شده.
- فایل‌ها: `core/CorePacks.kt` (`CorePacks`/`CorePackManager`)،
  `ui/platform/Platform.kt` (`CorePackUi`)، `ui/servers/ServerSheets.kt`
  (بخش هسته‌های دانلودی + وضعیت روی کارت مربعی)، `tools/make-core-packs.py`،
  workflow ساخت/گیت حجم زیر ۲۰۰ مگابایت و نبود هسته اختیاری در پایه.
- Geo از پایه حذف و دانلود درخواستی شد. نشانگر About:
  `ROYA-BUILD-MARKER-vc163-core-packs-essential`.
- اثبات گوشی لازم: نصب پک، اتصال واقعی هر موتور بعد از دانلود، حذف پک،
  آپدیت پایه با پک نصب‌شده، Proton/Aether ترافیک واقعی.

### vc163 زنجیره Aether + Proton (همین نسخه)
- وضعیت: کد هست ولی تست/اتصال ندارد. Aether carrier در زنجیره متقاطع قابل انتخاب شد
  (`VpnProfile.isAetherCarrier`، `canCarryChain`/`carrierRelaysUdp`)؛ اول Aether وصل و
  ترافیک واقعی SOCKS ثابت می‌شود، بعد exit (Proton WireGuard روی sing-box endpoint با
  dialer carrier SOCKS در `StartPlanner.buildCrossChainWrapper`) وصل می‌شود؛ خروجی نهایی Proton.
- اگر Aether ترافیک رد نکند: یک بار اسکن دوباره SNI/نقطه اتصال (scan=thorough، endpoint
  پین‌شده پاک) در `CarbonVpnService.startCrossOuter` KIND_CARBON؛ باز هم نشد، exit شروع
  نمی‌شود و خطای صادقانه. قطع: `stopEngines` هر دو لایه (carbon + Xray) را می‌بندد.
- Proton Stealth در زنجیره نمی‌آید (ProTUN تونل خودش را می‌سازد، upstream proxy ندارد)؛
  در UI زنجیره صریح نوشته شد. Windscribe همچنان کامل حذف است (grep خالی).
- اثبات گوشی بدهکار: زنجیره Aether→Proton ترافیک واقعی + IP/کشور خروجی Proton، اسکن
  دوباره، قطع هر دو لایه. مارکر: `ROYA-BUILD-MARKER-vc163-core-packs-aether-proton-chain`.

## vc164 (2.5.13.134) — capsule + original icons + Play Protect
- Capsule Home/Servers: کد هست ولی تست/اتصال ندارد — full-width equal circles, blue one-line labels, dividers; phone screenshot owed.
- App icons: کد هست ولی تست/اتصال ندارد — original vc111 facet PNGs restored byte-for-byte in CI with SHA gate, order blue/green/purple/red/gold/black/pink/turquoise/orange/white/mask/bird, 52dp, selected blue ring; phone proof owed.
- Play Protect: نصفه پیاده شده — vc162/vc163 same package/key/SDK/permissions; likely unknown hash + split install; official appeal https://support.google.com/android/answer/2992033?hl=en ; removal not guaranteed, no bypass/disable.
- Core packs + Aether→Proton chain preserved from vc163; real traffic phone proof owed.

## vc165 — همه هسته‌ها داخل برنامه، بدون split (2027-01-01)

| قابلیت | وضعیت | فایل / تابع | دلیل / باقی‌مانده |
|---|---|---|---|
| هسته‌های داخل APK پایه | کد هست ولی تست/اتصال ندارد | `app/build.gradle.kts` packaging، `BundledCores.kt` | پک‌های دانلودی split vc163 کامل حذف شدند (UI، PackageInstaller، manifest)؛ همه هسته‌ها داخل APK؛ حجم arm64 باید زیر ۲۰۰ مگابایت در گیت CI ثابت شود؛ تست گوشی بدهکار |
| نصب بدون اسکن Play Protect | کد هست ولی تست/اتصال ندارد | ساختار vc162 برگشت | vc162 بدون اسکن نصب شد، vc163 به بعد اسکن آمد؛ حذف اسکن تضمین نمی‌شود، فقط گوشی امیر ثابت می‌کند |
| کپسول جمع‌وجور خانه/سرورها | کد هست ولی تست/اتصال ندارد | `NoirHome.kt` QuickBlock 52dp، `NoirServers.kt` NoirServersTopBar 48dp | vc164 بزرگ بود؛ اسکرین‌شات واقعی بدهکار |
| اسم سرور یک‌خطی (Lantern سوئد) | کد هست ولی تست/اتصال ندارد | `NoirServers.kt` NoirFitTitle | پیچیدن اسم رفع شد؛ تست گوشی بدهکار |

## vc167 (2.5.13.137) — کارت بازشده سرورها مقادیر دقیق پیش‌نمایش
| قابلیت | وضعیت | فایل / تابع | دلیل / باقی‌مانده |
|---|---|---|---|
| دکمه‌های کارت بازشده سرورها | کد هست ولی تست/اتصال ندارد | `NoirServers.kt` `ServersDetails`/`ServersToolCell`/`NoirServersTopBar` | مقادیر دقیق انتخابی امیر: دایره 48dp، برچسب 12sp آبی جسورانه یک‌خطی بدون بریدگی، فاصله ردیف 6dp، گوشه کارت 22dp، فاصله بالای عنوان 14dp، شبکه برابر 3+2 ردیف دوم وسط‌چین؛ کپسول بالای سرورها هم مقادیر دقیق: دایره 40dp، برچسب 11sp آبی جسورانه یک‌خطی، پدینگ عمودی 6dp، فاصله 2dp، گوشه 26dp، ستون برابر و جداکننده؛ داک و عنوان دست‌نخورده؛ شبکه قبلی حذف و جایگزین شد؛ تست گوشی بدهکار |
| نصب vc166 بدون اسکن | اعمال شده (تأییدشده) | ساختار همه هسته‌ها داخل برنامه، بدون split | امیر 2027-01-01 گفت بدون اسکن نصب شد، مثل vc162 |


## vc168 (2.5.13.138) — سرورها یک‌ردیف + کشور کامل + سابلینک/خودکار دقیق
| قابلیت | وضعیت | فایل / تابع | دلیل / باقی‌مانده |
|---|---|---|---|
| شش دکمه کارت بازشده در یک ردیف | کد هست ولی تست/اتصال ندارد | `NoirServers.kt` `ServersDetails`/`ServersToolCell` | کد QR، اشتراک‌گذاری، سنجاق کردن، تغییر نام، ویرایش، حذف در یک کپسول جمع‌وجور برابر؛ شبکه 3+2 و حذف جداگانه حذف شدند؛ تست گوشی بدهکار |
| اسم کشور کامل | کد هست ولی تست/اتصال ندارد | `NoirServers.kt` `NoirServersRow`/`ServersDetailLine`، `ServersScreen.kt` country panel | اسم/جزئیات یک‌خطی بدون بریدگی و پیچش؛ تست گوشی بدهکار |
| نوار سابلینک‌ها دقیق | کد هست ولی تست/اتصال ندارد | `ServersScreen.kt` `ManageGroups` | پدینگ عمودی 8dp، عنوان 17sp، گردی 15dp، ابر 22dp، برچسب کوچک حذف؛ تست گوشی بدهکار |
| کارت خودکار دقیق | کد هست ولی تست/اتصال ندارد | `NoirServers.kt` `NoirServersAutoCard` | پدینگ عمودی 10dp، عنوان 16sp، توضیح 13sp، دایره 40dp، گردی 24dp، فاصله 10dp؛ تست گوشی بدهکار |

## vc169
- کد هست ولی تست/اتصال ندارد: توضیح کارت خودکار کامل، MiSans همه متن‌ها، کارت سابلینک و خودکار با محتوا اسکرول می‌شوند؛ تست گوشی بدهکار است.

## vc174 (2.5.13.144) — کد هست ولی تست/اتصال ندارد
- آیکون‌ها دقیق vc95: PNGهای facet داخل برنامه از vc95 برگشت، assets/app_icons اوریگامی حذف شد؛ لانچر/aliasها/انتخاب‌گر/نوتیفیکیشن/ویجت با vc95 diff خالی. UI بقیه vc101.
- Roya TG: قبل از شروع، لایه‌ها واقعی پروب می‌شوند (WsPool/Direct/Worker)، اولین سالم انتخاب و ذخیره می‌شود؛ Direct روی DC1-5 و پورت 443/80/5222 می‌چرخد؛ WsPool روی kws1-5؛ سکرت ee/dd و آدرس Worker اعتبارسنجی؛ هشدار VPN فعال (تونل دوتایی)؛ خطاها فارسی، بدون ECONNREFUSED خام.
- Proton به ماژول جدا `proton/ProtonEngine.kt` + `ProtonPage.kt` + `ProtonStealthController.kt` منتقل و نام‌های قدیمی حذف شد؛ SRP/2FA/refresh/مهمان/Stealth/WireGuard/زنجیره Aether حفظ شد؛ کش سرور مهمان اضافه شد.
- URnetwork به ماژول جدا `urnetwork/UrEngine.kt` + `UrRemote.kt` + `UrnetworkPage.kt` منتقل و نام‌های قدیمی حذف شد؛ ساخت مهمان REST رسمی `api.bringyour.com/auth/network-create` به‌عنوان fallback، خطای 429 فارسی بدون پاک شدن حساب.
- صادقانه: بازنویسی از صفر Proton/URnetwork انجام نشد؛ کد موجود به ماژول جدا منتقل و اصلاح شد تا موتورهای ثابت‌شده نشکنند. اثبات گوشی لازم است.
