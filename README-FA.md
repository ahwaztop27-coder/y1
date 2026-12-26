# اپلیکیشن یادهرمز – WebView امن و سبک

## مشخصات
- Android minSdk 21 (Android 5.0)، targetSdk 35، compileSdk 35.
- یک APK Universal برای ARMv7، ARM64 و سایر ABIهای پشتیبانی‌شده توسط Android؛ ABI split غیرفعال است.
- WebView با HTTPS اجباری، رد گواهی TLS نامعتبر، عدم دسترسی فایل محلی، عدم پذیرش محتوای mixed، Safe Browsing و allowlist دامنه یادهرمز.
- صفحه آغازین مشکی/طلایی با لوگوی ارسالی و نشانگر بارگذاری.
- انتخاب فایل، دانلود امن از دامنه خود سایت، حفظ کوکی‌ها، بازگشت و صفحه عدم اتصال.
- خروجی Workflow فقط Release امضاشده است؛ هیچ کلید تست/Debug برای انتشار استفاده نمی‌شود.

## ساخت و امضای انتشار
در GitHub مخزن، از Settings > Secrets and variables > Actions، این چهار Secret را اضافه کنید:
1. `BAZAAR_KEYSTORE_BASE64`: محتوای فایل keystore به صورت Base64.
2. `BAZAAR_KEYSTORE_PASSWORD`: رمز keystore.
3. `BAZAAR_KEY_ALIAS`: نام alias کلید.
4. `BAZAAR_KEY_PASSWORD`: رمز کلید.

برای ساخت keystore اختصاصی ناشر، روی سیستم امن خود اجرا کنید:

```bash
keytool -genkeypair -v -keystore yadhormoz-release.jks -alias yadhormoz -keyalg RSA -keysize 2048 -validity 10000
```

تبدیل به Base64:
- Linux/macOS: `base64 -w 0 yadhormoz-release.jks`
- PowerShell: `[Convert]::ToBase64String([IO.File]::ReadAllBytes('yadhormoz-release.jks'))`

فایل keystore و رمزها را در مخزن یا چت عمومی قرار ندهید. نسخه‌های بعدی باید با همین کلید امضا شوند؛ گم‌شدن کلید می‌تواند به‌روزرسانی برنامه منتشرشده را مختل کند.

سپس Actions > Build YadHormoz Release APK را اجرا کنید. تنها یک فایل `YadHormoz-Universal-Release.apk` ساخته می‌شود.

## توجه
- حداقل نسخه Android 5.0/API 21 برای پوشش گسترده دستگاه‌های قدیمی انتخاب شده است؛ نصب روی همه مدل‌ها بدون استثنا قابل تضمین نیست.
- `targetSdk 35` برای سطح API جدیدتر و سازگاری با الزامات جدید Android است.
- این سورس به‌تنهایی تضمین تأیید کافه‌بازار نیست. قبل از انتشار باید روی چند دستگاه واقعی، ورود، پرداخت/درگاه، آپلود، دانلود، چرخش صفحه و بازگشت آزمایش شود.
- اگر سایت یا درگاه پرداخت مقصد از دامنه دیگری استفاده می‌کند، آن دامنه باید پس از بررسی دقیق به allowlist افزوده شود؛ اکنون لینک خارجی در مرورگر/برنامه مربوط باز می‌شود.
