# TribalRaiders (Paper 1.21.10 | Java 21)

## روش دریافت فایل آماده JAR بدون نصب هیچ برنامه‌ای (پیشنهادی - ۱ دقیقه)
1. یک Repository جدید (حتی Private) در GitHub بسازید.
2. تمام فایل‌های داخل این پوشه (شامل پوشه `.github`) را در آن آپلود کنید.
3. وارد تب **Actions** در گیت‌هاب شوید؛ ورک‌فلو `Build TribalRaiders JAR` به‌صورت خودکار اجرا می‌شود.
4. پس از پایان (حدود ۳۰ ثانیه)، روی **TribalRaiders-JAR** در بخش Artifacts کلیک کنید و فایل `TribalRaiders-1.0.0.jar` را دانلود کرده و در پوشه `plugins/` سرور Paper 1.21.10 قرار دهید.

## روش ساخت محلی (در صورت داشتن Java 21 و Gradle)
```bash
gradle build
```
فایل خروجی در مسیر `build/libs/TribalRaiders-1.0.0.jar` ساخته می‌شود.

## نصب Resource Pack
فایل `TribalRaiders-ResourcePack.zip` را روی هاست یا لینک مستقیم (مثل MCPacks / GitHub Release) آپلود کرده و آدرس آن را در `plugins/TribalRaiders/config.yml` بخش `resource-pack` قرار دهید (یا مستقیماً در پوشه `resourcepacks` کلاینت بگذارید).
