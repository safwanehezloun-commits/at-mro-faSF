# FormStudio

تطبيق Android عربي (يدعم RTL وLTR) لتحويل روابط **Google Forms** العامة إلى نماذج مستقلة قابلة للتعديل والتصميم والنشر عبر **Google Apps Script + Google Sheets + Google Drive** الخاصة بك مجاناً — **Spreadsheet مستقل ومجلد Drive مستقل لكل نموذج**.

![Android](https://img.shields.io/badge/Android-API%2024%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Version](https://img.shields.io/badge/Version-1.0.0%20(code%203)-0F766E)
[![Build APK](../../actions/workflows/build-apk.yml/badge.svg)](../../actions/workflows/build-apk.yml)

---

## 📥 تحميل التطبيق (APK) من GitHub

المستودع مهيأ بسير عمل **GitHub Actions** (`.github/workflows/build-apk.yml`) يقوم تلقائياً بتشغيل اختبارات الوحدة وبناء ملف APK قابل للتثبيت وحساب بصمة `SHA256SUMS.txt`.

### الطريقة 1: من صفحة Releases (موصى بها)
1. افتح تبويب **Releases** في المستودع.
2. اختر أحدث إصدار (مثل `v1.0.0`).
3. حمّل ملف APK المرفق:
   - `FormStudio-v1.0.0-release.apk` (يُبنى عند إضافة أسرار التوقيع الدائم في GitHub Secrets).
   - `FormStudio-v1.0.0-debug.apk` (جاهز للتثبيت مباشرة دون أي إعدادات إضافية).
4. ثبّت الملف على هاتف Android (الإصدار **7.0 / API 24** أو أحدث).

> **إنشاء Release جديد:** ادفع وسماً (Tag) يبدأ بـ `v`:
> ```bash
> git tag v1.0.0
> git push origin v1.0.0
> ```
> أو شغّل **Actions → Build APK → Run workflow** مع تفعيل خيار **`Publish APK as a GitHub Release`**.

### الطريقة 2: من Artifacts في GitHub Actions
مع كل `push` إلى فرع `main` أو `master`:
1. افتح تبويب **Actions** ثم اختر آخر تشغيل لسير العمل **Build APK**.
2. انزل إلى قسم **Artifacts** وحمّل الحزمة المضغوطة **`FormStudio-APK`**.
3. فك الضغط وستجد ملف `.apk` بجانب `SHA256SUMS.txt`.

### التحقق من سلامة الملف (SHA-256)
```bash
sha256sum -c SHA256SUMS.txt
```

> عند التثبيت اليدوي خارج المتجر قد يطلب Android السماح بـ **«تثبيت التطبيقات من مصادر غير معروفة»** للمتصفح أو مدير الملفات.

---

## ✨ أبرز المزايا

- **استيراد Google Forms:** استخراج الأسئلة والخيارات والأقسام من الروابط العامة (`docs.google.com/forms` و`forms.gle`) إلى `FormSchema` مستقل مع تقرير دقة الاستيراد والتحذيرات.
- **محرر مرئي متكامل:** إضافة وتعديل وحذف وتكرار وإعادة ترتيب الأسئلة والأقسام، تراجع/إعادة (**Undo/Redo**)، وحفظ تلقائي في **Room**.
- **50 ثيماً بصرياً (`Engine v3.0.0` / `ThemeManifest v3`):** كتالوج متنوّع يشمل أنماطاً كلاسيكية وحديثة وتقنية ومشاهد متقدمة مع دعم **RTL/LTR** ووضعين للعرض (كل الأسئلة دفعة واحدة أو خطوة بخطوة).
- **معاينة آمنة وتصدير HTML:** معاينة أصلية متجاوبة داخل التطبيق بدون WebView مدمج (لتفادي أعطال محرك Chromium)، مع إمكانية تصدير صفحة HTML الجاهزة.
- **نشر مجاني ومستقل لكل نموذج:** عبر **Google Apps Script Web App** على حسابك؛ كل نموذج يُنشئ تلقائياً:
  - ملف **Google Sheet** مستقلاً (`Responses` + `Uploads` + `_columns` + `_raw`)،
  - مجلد **Google Drive** مستقلاً لحفظ المرفقات ومخطط `schema.json`،
  - رابطاً مباشراً (`/exec`) ورابطاً مختصراً اختيارياً (`is.gd`) ورمز **QR**.
- **شاشة الردود والتصدير:** عرض عدد الردود والملفات، بحث وتصفية، عرض تفاصيل كل رد متضمناً نصوص خيار **«أخرى»** (`answers_other_json`)، وتصدير **CSV** بترميز `UTF-8 BOM` مناسب للعربية.
- **نسخ احتياطي محلي:** تصدير واستيراد المشاريع بصيغة `.formstudio.json` بدون الحاجة لصلاحيات تخزين واسعة (`OpenDocument` / `CreateDocument`).
- **حماية الأسرار:** حفظ `ADMIN_TOKEN` مشفّراً محلياً عبر **Android Keystore (AES-GCM)**.

---

## 🛡️ أبرز تحسينات سلامة البيانات والأمان (المرحلة 1)

- **حفظ أسماء الملفات العربية والأجنبية** عند الرفع دون مسح الحروف غير الإنجليزية (`E01`).
- **تخزين JSON الخام دون فساد القيم** في عمود `_raw` وتطبيق تعقيم Formula Injection فقط على الخلايا النصية المرئية (`E02`).
- **أعمدة مقروءة لكل سؤال** في ورقة `Responses` مع فهرس `_columns` وتوافق عكسي مع الردود القديمة (`E03`).
- **قائمة سماح للمخطط العام** (`buildPublicSchema_`) تمنع تسريب البيانات الداخلية أو تحذيرات الاستيراد إلى المستجيب (`E04`, `E18`).
- **حماية دوال الإدارة والصيانة** (`setupProject` و`cleanupPendingUploads`) عبر فحص سياق المالك و`triggerUid` (`E05`).
- **حدود حجم الحمولة ومعدل الإرسال** (100 KB، حد أقصى للإجابة، حدود دقيقة/يوم لكل نموذج) لمنع الإساءة (`E06`).
- **ذاكرة رفع مؤقتة ودالة `releaseUpload`** لتقليل تكرار رفع الملفات ومعالجة الملفات المحذوفة قبل الإرسال (`E16`).
- **التحقق وفق المسار الفعلي** للنماذج المتفرعة بحيث لا تُفرض الأسئلة المخفية غير المُزارة (`E17`).
- **مزامنة احتياطية للردود وعرض إجابة «أخرى»** بدقة داخل القائمة والبحث وتفاصيل الرد (`E37`, `E38`).

---

## ⚙️ إعداد خلفية Google Apps Script

يعمل التطبيق دون أي API Key مدفوع، بالاعتماد على مشروع **Google Apps Script** خاص بك:

1. أنشئ مشروعاً جديداً على [script.google.com](https://script.google.com).
2. انسخ الملفات المولّدة من داخل شاشة الإعدادات في التطبيق:
   - `Code.gs`
   - `Index.html`
   - `appsscript.json`
3. من **Project Settings → Script Properties** أضف المفتاح `ADMIN_TOKEN` بقيمة عشوائية قوية (تُخزّن في السكربت وفي التطبيق فقط).
4. شغّل الدالة `setupProject` مرة واحدة من محرر Apps Script ووافق على صلاحيات **Drive** و**Sheets** (تُحفظ `ROOT_FOLDER_ID` و`REGISTRY_SHEET_ID` تلقائياً).
5. من **Deploy → New deployment → Web app**:
   - **Execute as:** `Me` (`USER_DEPLOYING`)
   - **Who has access:** `Anyone` (`ANYONE_ANONYMOUS`)
6. انسخ رابط **`/exec`** الناتج والصقه مع `ADMIN_TOKEN` داخل شاشة **الإعدادات** في التطبيق ثم اضغط **اختبار الاتصال**.

> عند تحديث التطبيق إلى نسخة تتضمن تعديلات على `Code.gs` أو `Index.html`، انسخ النسخة الجديدة إلى Apps Script واعمل **Deploy → Manage deployments → Edit → New version**.

---

## 🛠️ البناء المحلي واختبارات الوحدة

### المتطلبات
- **JDK 21** (Temurin أو ما يعادله)
- **Android SDK** مع منصة **API 37** (`platforms;android-37.0`)
- لا يتطلب ملف `local.properties` أو `google-services.json` أو `.env`.

### خطوات البناء
```bash
# 1) تجهيز debug.keystore (من الملف المرفق أو بإنشاء مفتاح محلي)
base64 -d debug.keystore.base64 > debug.keystore

# 2) تشغيل اختبارات الوحدة (Robolectric / JUnit)
./gradlew :app:testDebugUnitTest

# 3) بناء ملف APK (Debug)
./gradlew :app:assembleDebug
```
ستجد الملف الناتج في:
```text
app/build/outputs/apk/debug/app-debug.apk
```

### تفعيل بناء Release الموقّع في GitHub Actions (اختياري)
إذا أردت أن يولّد GitHub Actions نسخة `release` موقّعة بمفتاحك الدائم، أضف هذه الأسرار من **Settings → Secrets and variables → Actions**:
| الاسم | الوصف |
|---|---|
| `KEYSTORE_BASE64` | محتوى ملف `my-upload-key.jks` مرمّزاً بصيغة Base64 (مع `keyAlias = upload`) |
| `STORE_PASSWORD` | كلمة مرور الـ keystore |
| `KEY_PASSWORD` | كلمة مرور المفتاح |

عند غياب هذه الأسرار، يكتفي سير العمل تلقائياً ببناء ونشر نسخة `debug` الجاهزة للتثبيت دون فشل.

---

## 🧱 التقنيات والهيكل المعماري

| البند | التفاصيل |
|---|---|
| **معرّف التطبيق** | `com.aistudio.formstudio.qvxkmp` (`namespace: com.example`) |
| **الإصدار** | `1.0.0` (`versionCode = 3`) |
| **التوافق** | `minSdk = 24` / `targetSdk = 37` / `compileSdk = 37` |
| **أدوات البناء** | AGP `9.1.1` • Gradle `9.3.1` • Kotlin `2.4.21` • KSP `2.3.14` |
| **الواجهة** | Jetpack Compose + Material Design 3 + Navigation Compose |
| **التخزين المحلي** | Room `2.7.0` + DataStore + Android Keystore |
| **الشبكة والتحليل** | OkHttp `4.10.0` • Moshi `1.15.2` • Jsoup `1.18.3` • ZXing `3.5.3` |
| **الاختبارات** | JUnit + Robolectric `4.16.1` |

```text
app/src/main/java/com/example/
├── data/
│   ├── local/        # Room entities, DAOs, DataStore, SecureTokenCrypto
│   ├── model/        # FormSchema, FormTheme, ThemeManifest v3
│   ├── parser/       # GoogleFormsParser
│   ├── remote/       # AppsScriptClient, AppsScriptTemplates, UrlShortener
│   ├── renderer/     # FormHtmlRenderer (Engine v3.0.0)
│   └── repository/   # FormStudioRepository
├── ui/
│   ├── screens/      # Home, Import, Editor, Design, Preview, Publish, Responses, Settings
│   ├── theme/        # Material 3 theming & typography
│   └── viewmodel/    # FormStudioViewModel
└── MainActivity.kt
```

---

## ⚠️ قيود معروفة وخصوصية

- لا يحتوي التطبيق على مفاتيح API مضمّنة أو اتصال فعّال بـ Firebase / Gemini.
- استيراد Google Forms يعمل مع **الروابط العامة فقط**؛ الردود والملفات الجديدة تُحفظ في **Sheet وDrive الخاصين بك** وليس في نموذج Google الأصلي.
- تعتمد الخلفية على **حصص Google Apps Script / Sheets / Drive المجانية**، ولا تتضمن فحص فيروسات متقدماً للملفات المرفوعة.
- خدمة اختصار الروابط `is.gd` اختيارية؛ عند تعذّرها يبقى رابط `/exec` المباشر فعالاً.
- ملاحظة للمطورين: لا تُدرَج ملفات `debug.keystore` أو `my-upload-key.jks` أو `.env` داخل Git؛ تأكد من بقاء `ADMIN_TOKEN` خارج الشيفرة المصدرية دائماً.

---

## English Overview

**FormStudio** is an Arabic-first (RTL/LTR) Android application built with Kotlin, Jetpack Compose, Room, and Material 3. It imports public Google Forms into an independent `FormSchema`, provides a visual editor with 50 themes (`Engine v3.0.0` / `ThemeManifest v3`), and publishes forms to your own free **Google Apps Script Web App**, creating a dedicated **Google Sheet** and **Google Drive folder** per form.

### Download APK
- **GitHub Releases**: Push a tag like `v1.0.0` (or trigger **Build APK** manually with *Publish APK as a GitHub Release* enabled) to attach installable `.apk` files and `SHA256SUMS.txt`.
- **GitHub Actions Artifacts**: Every push to `main`/`master` runs unit tests (`./gradlew :app:testDebugUnitTest`), builds `FormStudio-v1.0.0-debug.apk` (and `release` if `KEYSTORE_BASE64`, `STORE_PASSWORD`, and `KEY_PASSWORD` secrets are configured), and uploads **`FormStudio-APK`**.

### Local Build
```bash
base64 -d debug.keystore.base64 > debug.keystore
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```
