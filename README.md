<div dir="rtl">

# گذر (GozarVpn)

**فارسی** | [English](#english)

برنامه‌ی رایگان و متن‌باز برای عبور از فیلترینگ، برای **ویندوز** و **اندروید**. چند موتور اتصال در یک برنامه‌ی ساده جمع شده‌اند تا اگر یکی در شبکه‌ی شما کار نکرد، با یک دکمه سراغ دیگری بروید.

<p align="center">
  <img src="docs/screenshots/android-home.jpg" width="200" alt="صفحه‌ی اصلی اندروید">
  <img src="docs/screenshots/android-v2ray.jpg" width="200" alt="افزودن کانفیگ در اندروید">
  <img src="docs/screenshots/android-tor.jpg" width="200" alt="تنظیمات Tor در اندروید">
  <img src="docs/screenshots/android-psiphon.jpg" width="200" alt="تنظیمات سایفون در اندروید">
</p>

<p align="center">
  <img src="docs/screenshots/windows-home.png" width="220" alt="صفحه‌ی اصلی ویندوز">
  <img src="docs/screenshots/windows-configs.png" width="220" alt="کانفیگ‌ها در ویندوز">
  <img src="docs/screenshots/windows-usage.png" width="220" alt="آمار مصرف داده در ویندوز">
  <img src="docs/screenshots/windows-settings.png" width="220" alt="مسیر ترافیک در ویندوز">
</p>

## تم‌ها

از نسخه‌ی ویندوز 1.25.0 و اندروید 0.16.0، برنامه چهار ظاهر دارد که همان لحظه روی همه‌ی صفحه‌ها اعمال می‌شوند. تم را در **اندروید** از تب «بیشتر» › کارت «تم» و در **ویندوز** از تب «تنظیمات» › کارت «تم» انتخاب کنید.

- **هاله‌ی تیره**: پس‌زمینه‌ی سرمه‌ای تیره و یک دکمه‌ی اتصال بزرگ گرد با هاله‌ی آبی
- **شیشه‌ی مایع**: پس‌زمینه‌ی رنگی و کارت‌های نیمه‌شفاف شیشه‌ای
- **نقشه و مسیر**: نقشه‌ی آفلاین که مسیر ترافیک را از ایران تا کشور خروجی، با اسم مبدأ و خروجی روی خود نقشه، نشان می‌دهد (برای نقشه هیچ درخواست اینترنتی فرستاده نمی‌شود). دور دکمه‌ی اتصال یک حاله هست: هنگام اتصال می‌چرخد، بعد از وصل شدن سبز و ثابت می‌شود و با خطا کوتاه قرمز چشمک می‌زند
- **کلاسیک**: همان ظاهر نسخه‌های قبل

<p align="center">
  <img src="docs/screenshots/windows-theme-halo.png" width="200" alt="تم هاله‌ی تیره">
  <img src="docs/screenshots/windows-theme-glass.png" width="200" alt="تم شیشه‌ی مایع">
  <img src="docs/screenshots/windows-theme-route.png" width="200" alt="تم نقشه و مسیر با اسم مبدأ و خروجی">
  <img src="docs/screenshots/windows-theme-classic.png" width="200" alt="تم کلاسیک">
</p>
<p align="center">
  <img src="docs/screenshots/windows-theme-picker.png" width="200" alt="انتخاب تم در تنظیمات">
</p>

در اندروید:

<p align="center">
  <img src="docs/screenshots/android-theme-halo.jpg" width="200" alt="تم هاله‌ی تیره در اندروید، وصل">
  <img src="docs/screenshots/android-theme-glass.jpg" width="200" alt="تم شیشه‌ی مایع در اندروید، وصل">
  <img src="docs/screenshots/android-theme-picker.jpg" width="200" alt="کارت تم در تب «بیشتر» اندروید">
</p>

## موتورهای اتصال

- **Aether**: اتصال WARP و MASQUE کلودفلر
- **V2ray / Xray**: لینک‌ها و سابسکریپشن‌های VLESS، VMess، Trojan، Shadowsocks و WireGuard، با هسته‌ی sing-box؛ فایل‌های JSON خود sing-box هم وارد می‌شوند
- **بدون سرور (Serverless)**: پروفایل‌های Serverless به شکل Hiddify / sing-box (JSON یا JSONC). سروری لازم ندارد؛ اتصال مستقیم است با تکه‌تکه کردن TLS و DNS امن (توضیح بیشتر در پرسش‌های رایج)
- **AmneziaWG**: فایل‌های ‎.conf
- **Clash / mihomo**: پروفایل‌ها و لینک‌های اشتراک
- **Tor**: با پل‌های obfs4، webtunnel و snowflake، پل‌های خودتان، یا از طریق WARP
- **سایفون**: از طریق Aether یا به‌تنهایی، با انتخاب کشور خروجی
- **OpenVPN**: فایل‌های ‎.ovpn

## امکانات

- **پیدا کردن بهترین آدرس WARP** (ویندوز و اندروید): آدرس‌های WARP کلودفلر را با AmneziaWG روی اینترنت خود شما امتحان می‌کند و بهترینشان را با یک دکمه به پروفایل AmneziaWG آماده‌ی اتصال تبدیل می‌کند. ده آدرس بهتر ذخیره می‌ماند و اگر یکی از کار افتاد، «آدرس بعدی» بدون اسکن دوباره سراغ بعدی می‌رود (توضیح بیشتر در پرسش‌های رایج)
- **تنظیمات Aether 2.5** (کارت «خروجی و دست‌دادن»؛ اندروید در صفحه‌ی Aether، ویندوز در تب «پروتکل»): انتخاب کشور خروجی WARP×2 از راه NAT64 (فقط با پروتکل WARP×2)، دست‌دادن از کشور دیگر برای گرفتن آی‌پی خارجی با سرعت کامل، و Opener برای رد شدن HTTP/3 از فیلتر
- **ایران مستقیم**: سایت‌ها و آی‌پی‌های ایرانی بدون VPN باز می‌شوند و بقیه از VPN. لیست «همیشه مستقیم» و «همیشه از VPN» خودتان را هم می‌توانید بنویسید.
- تست پینگ واقعی و نمایش زنده‌ی سرعت دانلود و آپلود، پینگ و آی‌پی خروجی
- **آمار مصرف داده**: ساعتی، روزانه، هفتگی، ماهانه یا هر بازه‌ی دلخواه، با نمودار و تفکیک هر موتور
- مرتب‌سازی کانفیگ‌ها بر اساس پینگ، بخش «سریع‌ترین‌ها» از همه‌ی گروه‌ها، «فقط سالم‌ها» و «حذف ناموفق‌ها» برای لیست‌های بزرگ (ویندوز)
- ضد DPI هوشمند برای سرورهای TLS
- انتخاب خودکار سرور سالم، و رفتن سراغ سرور بعدی اگر اتصال قطع شد
- **کیل‌سوییچ**: اگر VPN قطع شد، اینترنت هم بسته می‌شود تا چیزی بیرون از تونل نرود
- اندروید: تونل‌سازی انتخابی (فقط برنامه‌هایی که می‌خواهید از VPN بروند یا بیرون از آن بمانند)
- اندروید: توقف خودکار VPN وقتی برنامه‌هایی مثل اپ‌های بانکی باز می‌شوند، و توقف موقت ۵ یا ۱۵ دقیقه‌ای
- ویندوز: حالت پراکسی سیستم یا حالت TUN (همه‌ی برنامه‌ها، حتی آن‌هایی که تنظیم پراکسی ندارند)
- ویندوز: گزینه‌ی «همیشه با دسترسی مدیر اجرا شود»، تا ویندوز هر بار اجازه نپرسد. فقط در نسخه‌ی نصبی (برای نسخه‌ی پرتابل نیست)
- به‌روزرسانی از داخل خود برنامه، از بخش Releases همین صفحه و با بررسی هش فایل. وقتی برنامه را باز می‌کنید، اگر نسخه‌ی جدیدی آمده باشد خبر می‌دهد (پنجره، نقطه روی «بیشتر» و یک اعلان)
- بعد از هر به‌روزرسانی، یک بار پنجره‌ای کوتاه تازه‌های همان نسخه را نشان می‌دهد (در نصب تازه نمی‌آید)

## دانلود

از بخش [**Releases**](../../releases/latest) همین صفحه:

| فایل | برای |
|---|---|
| `GozarVpn-Setup-x.y.z.exe` | ویندوز، نسخه‌ی نصبی |
| `GozarVpn-Portable-x.y.z.exe` | ویندوز، بدون نصب |
| `GozarVpn-x.y.z-arm64-v8a-release.apk` | اندروید، تقریباً همه‌ی گوشی‌های بعد از ۲۰۱۷ (پیشنهادی) |
| `GozarVpn-x.y.z-armeabi-v7a-release.apk` | اندروید، گوشی‌های قدیمی ۳۲ بیتی |
| `GozarVpn-x.y.z-universal-release.apk` | اندروید، روی هر دو کار می‌کند ولی حجمش بیشتر است |

اگر نمی‌دانید کدام فایل اندروید را بگیرید، `arm64-v8a` را نصب کنید. اگر نصب نشد، `universal` را امتحان کنید.

نسخه‌ی اندروید فقط برای گوشی‌ها و تبلت‌های ARM است. شبیه‌سازهای اندروید روی کامپیوتر (مثل BlueStacks، LDPlayer و MEmu) پردازنده‌ی x86 دارند، هر مدل گوشی هم که انتخاب کنید؛ برنامه رویشان باز می‌شود ولی موتورهای اتصال اجرا نمی‌شوند. روی کامپیوتر از نسخه‌ی ویندوز استفاده کنید.

هش SHA-256 همه‌ی فایل‌ها در `SHA256SUMS.txt` هر نسخه هست.

## به‌روزرسانی

هر دو نسخه خودشان بررسی می‌کنند نسخه‌ی جدیدی آمده یا نه (ویندوز: بیشتر › به‌روزرسانی، اندروید: بیشتر › به‌روزرسانی برنامه). فایل از همین صفحه دانلود می‌شود و قبل از نصب، هشش با `SHA256SUMS.txt` همان نسخه مقایسه می‌شود. اگر GitHub مستقیم باز نشود، از طریق اتصال فعلی VPN دانلود می‌شود. بررسی خودکار را می‌توانید خاموش کنید.

## حریم خصوصی

- برنامه هیچ اطلاعاتی از شما جمع نمی‌کند و جایی نمی‌فرستد. حساب کاربری، تبلیغ و ابزار ردیابی ندارد.
- کانفیگ‌ها، تنظیمات و آمار مصرف داده فقط روی دستگاه خودتان می‌ماند.
- خود برنامه فقط به این‌ها وصل می‌شود: سرورهایی که خودتان انتخاب کرده‌اید، GitHub برای پرسیدن شماره‌ی آخرین نسخه، در ویندوز صفحه‌ی رسمی انتشار موتورها برای دانلودشان، و وقتی خودتان اسکن WARP را می‌زنید، سرویس WARP کلودفلر. نتیجه‌ی اسکن فقط روی دستگاه خودتان می‌ماند.
- کد کامل برنامه همین‌جاست و هر کسی می‌تواند بررسی‌اش کند.

## حمایت

برنامه رایگان است و رایگان می‌ماند. اگر دوست داشتید از ساخت و نگه‌داری‌اش حمایت کنید:

| ارز · شبکه | آدرس | حداقل |
|---|---|---|
| USDT · Tron (TRC20) | `TJr5FR59kid592JvbpNQEWZEDzmbLXpoWH` | 7 USDT |
| ETH · Ethereum (ERC20) | `0x00101F7efb7665037f92b0503d506746511a66f3` | 0.004 ETH |
| BTC · Bitcoin (SegWit) | `bc1qh3fyje87gdxqgpfacmcygwrrdqg9dt4qt4lnax` | 0.0001 BTC |
| TRX · Tron (TRC20) | `TJr5FR59kid592JvbpNQEWZEDzmbLXpoWH` | 5 TRX |
| SOL · Solana | `5iYTmnPudcBvh4qwzL22QtUg6jjE2yWP1R7W2hgqNMF2` | 0.01 SOL |
| GRAM (TON) · TON | `EQDu7zFxNer-m7noUaiFfsnSG0df4n3PfqBZEfynKOPKXqBQ` — **Memo: `181709`** (بدون Memo نفرستید) | 0.13 GRAM |

این آدرس‌ها در خود برنامه هم هست (دکمه‌ی «حمایت» در صفحه‌ی اصلی).

## پرسش‌های رایج

**سپینو یا اپ بانکی با VPN روشن باز نمی‌شود. چه کنم؟**
بعضی اپ‌های بانکی تا وقتی هر VPNی روشن باشد باز نمی‌شوند، حتی اگر خودشان بیرون از تونل باشند. در اندروید، «توقف خودکار VPN برای برنامه‌های خاص» را روشن کنید و با «افزودن برنامه‌های بانکی پیدا شده» آن‌ها را به لیست اضافه کنید. وقتی یکی از این برنامه‌ها باز شود، VPN خودش متوقف می‌شود و چند ثانیه بعد از بستنش دوباره وصل می‌شود.

**«ایران مستقیم» یعنی چه؟**
سایت‌های ‎.ir، سایت‌های ایرانی و آی‌پی‌های ایران بدون VPN باز می‌شوند. هم سریع‌ترند و هم حجم VPN را هدر نمی‌دهند. اگر خواستید همه از VPN برود، در «مسیر ترافیک» گزینه‌ی «همه از VPN» را انتخاب کنید.

**کدام موتور را انتخاب کنم؟**
اگر کانفیگ V2ray یا ساب دارید، V2ray. اگر ندارید، اول Aether و سایفون را امتحان کنید و اگر وصل نشد، Tor. بالا آمدن Tor ممکن است چند دقیقه طول بکشد.

**کانفیگ «بدون سرور» (Serverless) چیست و کجا جواب می‌دهد؟**
سروری در کار نیست و آی‌پی شما عوض نمی‌شود. اتصال مستقیم است، ولی اولین پیام TLS (که اسم سایت در آن است) تکه‌تکه فرستاده می‌شود و DNS از راه امن (DoH) گرفته می‌شود. برای سایت‌هایی جواب می‌دهد که فقط اسمشان فیلتر شده، مثل ویکی‌پدیا، ردیت و گیت‌هاب. سایت‌هایی که آی‌پی‌شان بسته شده (مثل X، اینستاگرام و تلگرام) با آن باز نمی‌شوند. صفحه‌ی یوتیوب باز می‌شود، ولی روی بیشتر اینترنت‌های ایران سرورهای ویدیوی آن (googlevideo) بسته‌اند و ویدیو پخش نمی‌شود. فایل‌های Serverless به شکل Hiddify / sing-box وارد می‌شوند. ترفندهای مخصوص Hiddify (merge، oob، mirage و نویز UDP) در هسته‌ی sing-box نیستند و نادیده گرفته می‌شوند. در ویندوز تست شده است؛ نسخه‌ی اندروید هم آن را دارد ولی هنوز روی گوشی تست نشده است.

**«پیدا کردن بهترین آدرس WARP» چه می‌کند؟**
بسته به اینترنت شما، بعضی آدرس‌ها و پورت‌های WARP باز هستند و بعضی نه. این دکمه آدرس‌های WARP کلودفلر را با پروتکل AmneziaWG و با کلیدهای WARP خود برنامه امتحان می‌کند (حدود یک دقیقه)، آن‌هایی را که واقعاً جواب می‌دهند به ترتیب افت بسته و پینگ نشان می‌دهد و با «استفاده» یک پروفایل AmneziaWG در گروه Cloudflare WARP می‌سازد. نتیجه فقط درباره‌ی همان شبکه و همان لحظه است: روی اینترنت دیگری (مثلاً از وای‌فای به اینترنت همراه) یا چند ساعت بعد ممکن است فرق کند، و هیچ آدرسی تضمینی نیست. اسکن را با VPN خاموش بزنید (اندروید تا VPN روشن است اسکن را شروع نمی‌کند؛ در ویندوز اگر در حالت TUN وصل هستید، اول قطع کنید). ده آدرس بهتر با زمان اسکن ذخیره می‌ماند؛ بعد از ۲۴ ساعت «قدیمی» نوشته می‌شود و بهتر است دوباره اسکن کنید. در اندروید، اسکنر فقط در نسخه‌های arm64-v8a و universal هست.
حساب کلودفلر لازم نیست و ایمیل یا ثبت‌نامی نمی‌خواهد. اگر از قبل کانفیگ WARP در برنامه دارید، اسکن با همان انجام می‌شود. اگر ندارید، بار اول برنامه خودش یک WARP رایگان و بی‌نام از کلودفلر می‌گیرد و در گروه Cloudflare WARP ذخیره می‌کند. برای همین بار اول باید به سرور ثبت WARP کلودفلر دسترسی باشد. اگر روی شبکه‌ی شما بسته بود، یک بار با «ساخت و افزودن WARP» کانفیگ بسازید (در ویندوز با یک اتصال روشن هم می‌شود) و بعد اسکن کنید.

**حالت TUN در ویندوز چه فرقی دارد؟**
در حالت پراکسی سیستم فقط برنامه‌هایی که از تنظیم پراکسی ویندوز پیروی می‌کنند (مثل مرورگرها) از VPN می‌روند. در حالت TUN همه‌ی برنامه‌ها، مثل بازی‌ها و تلگرام دسکتاپ، از VPN می‌روند. حالت TUN دسترسی Administrator لازم دارد. اگر نمی‌خواهید هر بار ویندوز اجازه بپرسد، در تنظیمات تیک «همیشه با دسترسی مدیر اجرا شود» را بزنید؛ یک بار اجازه می‌خواهد و یک کار زمان‌بندی‌شده‌ی ویندوز می‌سازد که با برداشتن تیک پاک می‌شود. این گزینه فقط در نسخه‌ی نصبی است.

**ویندوز هشدار SmartScreen می‌دهد.**
فایل‌ها امضای تجاری ندارند و ویندوز برای برنامه‌های کم‌شناخته این هشدار را نشان می‌دهد. اگر می‌خواهید مطمئن شوید فایل دست‌کاری نشده، هش آن را با `SHA256SUMS.txt` همان نسخه مقایسه کنید.

## گزارش مشکل

مشکل یا پیشنهاد را در بخش [**Issues**](../../issues) بنویسید. نسخه‌ی برنامه، ویندوز یا اندروید، موتور و متن لاگ (تب «لاگ») را هم بگذارید. قبل از فرستادن لاگ، آی‌پی و آدرس سرورهایتان را از آن پاک کنید.

برای تماس: تلگرام [@falconf2](https://t.me/falconf2) یا ایمیل blackidea09@gmail.com

## گزارش مشکل امنیتی

مشکلات امنیتی را عمومی منتشر نکنید. از بخش **Security › Report a vulnerability** همین مخزن خصوصی گزارش دهید. جزئیات: [SECURITY.md](SECURITY.md)

## مجوز و سازنده

این برنامه را Ali (hermoso) ساخته و نگه‌داری می‌کند و با مجوز **GNU AGPL-3.0** منتشر می‌شود ([LICENSE](LICENSE)). موتورهای اتصال پروژه‌های متن‌باز جداگانه‌ای هستند و مجوز خودشان را دارند. منبع دقیق هر فایل اجرایی (پروژه، نسخه یا commit، هش و روش ساخت) در [BINARIES.md](BINARIES.md) آمده است. نام‌های Aether، OpenVPN، Tor و سایفون فقط برای معرفی موتور آمده‌اند و GozarVpn وابسته به آن پروژه‌ها نیست.

</div>

---

<a id="english"></a>

# GozarVpn (English)

[فارسی](#گذر-gozarvpn) | **English**

A free, open-source censorship-circumvention client for **Windows** and **Android**, with several engines behind one simple interface:

- **Aether** (Cloudflare WARP / MASQUE)
- **V2ray / Xray** links and subscriptions (VLESS, VMess, Trojan, Shadowsocks, WireGuard) via sing-box, and sing-box's own JSON outbounds
- **Serverless** profiles (Hiddify / sing-box JSON or JSONC): no server; a direct connection whose TLS ClientHello is split into several records, with names resolved over DoH. It helps with sites blocked by name (SNI), not with sites whose IPs are blocked; the YouTube page opens, but its video servers are blocked on most Iranian lines, so videos do not play. Hiddify-only tricks (merge, OOB, mirage, UDP noise) are ignored. Tested on Windows; included on Android but not yet tested on a phone.
- **AmneziaWG** `.conf` files (via wireproxy-awg), and a **"Find the best WARP address"** scan (Windows and Android): it tries Cloudflare WARP endpoints over AmneziaWG with the app's own WARP keys on your connection, lists the ones that really answer by loss and ping, and turns the one you pick into a ready AmneziaWG profile. The 10 best are kept, and "Next address" moves to another without scanning again. Results only describe your network at that moment (another network, or a few hours later, can differ) and no address is guaranteed. Scan with the VPN off. On Android the scanner is in the arm64-v8a and universal APKs only. No Cloudflare account, email or sign-up is needed: the scan uses the app's WARP config, and if there is none yet, the first scan gets a free anonymous WARP device from Cloudflare and keeps it in the Cloudflare WARP group. That first time needs Cloudflare's WARP registration to be reachable; if it is blocked on your network, make a WARP config once with "Create and add WARP" (on Windows this also works while connected) and then scan.
- **Clash / mihomo** profiles
- **Tor** (bridges, your own bridges, or Tor over WARP)
- **Psiphon** (via Aether or on its own)
- **OpenVPN** `.ovpn` files (the official OpenVPN client, run as a separate program)

Themes (Windows 1.25.0, Android 0.16.0 and later): **Dark Halo**, **Liquid Glass**, **Map & Route**
(an offline map of your traffic's path from Iran to the exit country with both names on it, and a
halo round the connect button that sweeps while connecting, turns green when connected and flashes
red on an error) and **Classic** (the old look). Pick one on Android under More › Theme and on
Windows under Settings › Theme; it applies at once. Screenshots (Windows and Android) are in the Persian section above.

Aether 2.5 settings ("Exit and handshake" card): WARP×2 exit country through NAT64, handshake
through another country for a foreign IP at full speed, and Opener to get HTTP/3 past the filter.

Features: real ping test, live speed/ping/exit-IP stats, a data-usage history (hourly, daily,
weekly, monthly or any date range), sorting by ping with a "fastest" list across all groups,
"only working" and "delete failed" for big config lists (Windows), smart anti-DPI for TLS servers, automatic server choice with
failover, **Iran-direct routing** (Iranian sites and IPs skip the tunnel), per-app split tunnelling
and auto-pause for apps that refuse to run with a VPN, such as banking apps (Android), a
**kill switch** (blackhole TUN on Android, Windows Firewall rules on Windows), system proxy or TUN
mode (Windows), an "Always run as administrator" option so Windows stops asking every time
(Windows, installed version only), and in-app updates from this repository's Releases (checked against
`SHA256SUMS.txt`), announced when you open the app (a dialog, a dot on More and a notification).
After an update the app shows a short "What's new" window once (not on a fresh install).

**Privacy:** no accounts, no ads, no analytics. Configs, settings and usage history stay on your
device. The app itself only connects to the servers you choose, to GitHub for the latest version
number, (Windows) to the engines' official release pages to download them, and, when you start a
WARP scan, to Cloudflare's WARP service. Scan results stay on your device.

| Folder | What |
|---|---|
| `desktop/` | Windows app (Electron) |
| `android/` | Android app (Kotlin, Jetpack Compose, VpnService) |

## Download

See [**Releases**](../../releases/latest). Windows: `GozarVpn-Setup-x.y.z.exe` (installer) or
`GozarVpn-Portable-x.y.z.exe`. Android APKs come per CPU: `arm64-v8a` (ARMv8 64-bit, almost every
phone since ~2017, recommended), `armeabi-v7a` (ARMv7 32-bit, old phones) and `universal` (both,
largest). Every release has a `SHA256SUMS.txt`.

The Android app is for ARM phones and tablets only. PC Android emulators (BlueStacks, LDPlayer, MEmu…) run on
an x86 CPU whatever phone model they show: the app opens there, but its connection engines cannot run. On a PC,
use the Windows version.

## Building

- **Windows:** Node.js 20+, then in `desktop/`: `npm ci` and `npx electron-builder --win`.
  The Windows app downloads the engines it needs from their official releases at run time.
- **Android:** JDK 21, Android SDK 36 and NDK 28.2, then in `android/`: `gradle assembleDebug`.
  Release signing reads a `keystore.properties` file you point `GOZAR_KEYSTORE_PROPS` at (not part of
  this repository). The engine binaries are not stored in git: put them in
  `android/app/src/main/jniLibs/<abi>/` and `android/app/libs/` as listed, with their SHA-256 and
  build scripts, in [BINARIES.md](BINARIES.md).

## Support the project

The app is free and stays free. Donation addresses (USDT and TRX on Tron TRC20, ETH, BTC, SOL, GRAM on TON with a memo), each with its minimum amount, are in
the table in the Persian section above and in the app (the Support button on the home screen).

## Issues and contact

Bugs and ideas: [**Issues**](../../issues). Include the app version, Windows or Android, the engine
and the log, with your server addresses removed. Contact: Telegram
[@falconf2](https://t.me/falconf2) or blackidea09@gmail.com.

## License and sources

GozarVpn is made and maintained by Ali (hermoso) and released under the **GNU AGPL-3.0**
([LICENSE](LICENSE)), because it bundles Aether (AGPL-3.0). The engines are separate open-source
programs with their own licenses (GPL-2.0, GPL-3.0, AGPL-3.0, BSD-3-Clause, ISC, MIT…); the license texts
ship inside the apps (`android/app/src/main/assets/licenses/`, `desktop/resources/*/LICENSE.txt`).

**Corresponding source:** [BINARIES.md](BINARIES.md) names, for every bundled binary, the exact
upstream project, version or commit and SHA-256, and how it was built. The complete source of each
is available from that upstream project at that version; if any of it ever becomes unavailable,
open an issue and we will provide it.

"Aether", "OpenVPN", "Tor" and "Psiphon" are names of the upstream projects, used only to say
which engine is running; GozarVpn is not affiliated with them.

## Security

Please report vulnerabilities privately. See [SECURITY.md](SECURITY.md).
