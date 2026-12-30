<div dir="rtl">

<p align="center">
  <img src="roya-vpn-icon-preview.png" width="112" alt="Roya VPN">
</p>

<h1 align="center">Roya VPN</h1>

<p align="center"><b>اینترنت برای همه، بدون محدودیت</b></p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-7%2B-0A84FF?style=flat-square&labelColor=0B0F17&logo=android&logoColor=white" alt="Android 7 or newer">
  <img src="https://img.shields.io/badge/architecture-arm64--v8a-0A84FF?style=flat-square&labelColor=0B0F17" alt="arm64-v8a">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-AGPL--3.0-0A84FF?style=flat-square&labelColor=0B0F17" alt="AGPL-3.0"></a>
</p>

Roya VPN یک برنامه VPN اندرویدی با رابط کاربری فارسی و راست‌چین است که برای شبکه‌های محدودشده ساخته شده. این ریپو خصوصی است و نسخه‌های برنامه از بخش Releases همین ریپو منتشر می‌شوند.

## قابلیت‌ها

- چند موتور اتصال در یک برنامه؛ از جمله Lantern، Geph، Psiphon و WebTunnel که اتصال و عبور ترافیکشان روی گوشی واقعی ثابت شده است.
- افزودن سرور و اشتراک، وارد کردن کانفیگ و لینک‌های رایج پروکسی و VPN، جستجو، مرتب‌سازی و تست پینگ سرورها.
- انتخاب برنامه‌ها برای عبور از VPN یا مستثنا کردن آن‌ها (per-app / split tunneling).
- پروکسی‌های تلگرام، ویجت و کاشی تنظیمات سریع (Quick Settings).
- تغییر آیکون لانچر، تم تیره و روشن و تم Noir.
- رابط فارسی RTL با اعداد لاتین و طراحی یکدست در همه صفحه‌ها.

بعضی موتورها و قابلیت‌های تازه هنوز در مرحله تست روی گوشی واقعی هستند؛ وضعیت دقیق و صادقانه هر قابلیت، با فایل و تابع مربوط، در [PROJECT_STATUS.md](PROJECT_STATUS.md) ثبت می‌شود و هیچ قابلیتی پیش از اثبات روی گوشی «تأییدشده» اعلام نمی‌شود.

## دانلود

آخرین نسخه از [Releases همین ریپو](https://github.com/AMIR-KING/roya-vpn/releases) در دسترس است. برنامه برای گوشی‌های اندرویدی arm64-v8a با اندروید 7 یا جدیدتر ساخته می‌شود و نام پکیج آن `com.royavpn.android` است.

## ساخت از سورس

برای ساخت به JDK 17 و Android SDK نیاز است:

```bash
./gradlew :app:assembleRelease
```

کلید امضا و سکرت‌های انتشار در این ریپو نیستند و فقط به‌صورت GitHub Secrets نگهداری می‌شوند.

## مجوز و اعتبار قانونی

این برنامه نسخه تغییر‌یافته‌ای از یک پروژه متن‌باز با مجوز GNU Affero General Public License v3.0 است و تحت همان مجوز منتشر می‌شود. متن کامل مجوز در [LICENSE](LICENSE)، اطلاعات کپی‌رایت در [COPYRIGHT](COPYRIGHT) و اعتبار و مجوز همه اجزای متن‌باز استفاده‌شده در [NOTICE](NOTICE) آمده است.

</div>
