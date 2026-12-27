# متطلبات: تصدير كود Apps Script سليماً دائماً

## 1. المشكلة

عند لصق `Code.gs` في محرر Apps Script ظهرت رموز اتجاه مخفية (`U+202B`, `U+202C`) حول كلمات عربية داخل `assertOwnerContext_`، وفشل الحفظ.

**السبب لم يتأكد بعد.** النسخة القديمة من المشروع لا تحوي هذه الرموز ولا تحوي تلك الدالة. الاحتمالان: دخلت مع التعديل الأخير (نسخ من وثيقة أو محادثة)، أو أُضيفت أثناء نقل النص من الهاتف. المتطلبات أدناه تعالج الاثنين. ووجود الرموز قد لا يكون السبب الوحيد لفشل الحفظ، لذلك يلزم فحص الصياغة أيضاً.

## 2. المتطلبات

### R1 — كود الخلفية بلا نص عربي (P0)

- `Code.gs` و`appsscript.json` بأحرف ASCII فقط.
- الخادم يعيد رمز خطأ ورسالة إنجليزية، والترجمة في العميل:

```javascript
throw { code: 'FORBIDDEN', message: 'Owner context required' };
```

- نصوص `Index.html` العربية تبقى، لكن دون أي رمز اتجاه مخفي؛ الاتجاه يضبط بـ `dir="rtl"` و`<bdi>`.
- **القبول:** فحص آلي لا يجد أي حرف خارج ASCII في `Code.gs`.

### R2 — تنقية قبل كل تصدير (P0)

دالة واحدة تمر بها كل عمليات النسخ والمشاركة والحفظ:

```kotlin
object ExportSanitizer {
    private val hidden = Regex("[\\u061C\\u200B\\u200E\\u200F\\u202A-\\u202E\\u2066-\\u2069\\uFEFF]")
    fun clean(code: String): String =
        code.replace(hidden, "").replace("\r\n", "\n")
}
```

- **القبول:** اختبار وحدة يدخل نصاً ملوثاً ويخرج نظيفاً. علامتا ZWNJ وZWJ لا تُحذفان.

### R3 — تصدير كملفات لا كنص (P0)

الزر الحالي «مشاركة» يرسل الكود كنص (`ShareUtils.shareText`)، فقد يعدله أو يقسمه التطبيق المستقبِل.

- زر رئيسي «حفظ كل الملفات (ZIP)» عبر `ACTION_CREATE_DOCUMENT`.
- المحتوى: `Code.gs` و`Index.html` و`appsscript.json` و`README.txt`، بترميز UTF-8 دون BOM.
- المشاركة بملف عبر `FileProvider`.
- «نسخ» يبقى خياراً ثانوياً ويمر بـ `clean`.
- **القبول:** بصمة SHA-256 للملف المصدَّر تطابق بصمة الأصل داخل التطبيق.

### R4 — بوابة في CI (P0)

الملفات تُحفظ مستقلة في `backend/` وتُنسخ إلى أصول التطبيق، لا داخل نصوص Kotlin. هذا السكربت يُشغَّل بـ `node check.mjs backend/` ويُفشل البناء عند أي خطأ:

```javascript
import fs from 'node:fs'; import path from 'node:path';
const BAD = /[\u061C\u200B\u200E\u200F\u202A-\u202E\u2066-\u2069\uFEFF]/;
const dir = process.argv[2]; let failed = 0;
for (const f of fs.readdirSync(dir)) {
  if (!/\.(gs|json|html)$/.test(f)) continue;
  const s = fs.readFileSync(path.join(dir, f), 'utf8');
  s.split('\n').forEach((l, i) => {
    if (BAD.test(l)) { console.error(`${f}:${i + 1} hidden character`); failed++; }
  });
  if (f === 'Code.gs' && /[^\x00-\x7F]/.test(s)) { console.error(`${f}: non-ASCII text`); failed++; }
  try {
    if (f.endsWith('.gs')) new Function(s);
    if (f.endsWith('.json')) JSON.parse(s);
    if (f.endsWith('.html'))
      for (const m of s.matchAll(/<script>([\s\S]*?)<\/script>/g))
        new Function(m[1].replace(/<\?!?=?[\s\S]*?\?>/g, '0'));
  } catch (e) { console.error(`${f}: ${e.message}`); failed++; }
}
process.exit(failed ? 1 : 0);
```

### R5 — معالج إعداد يمنع الأخطاء الشائعة (P1)

- يعرض الأسماء الدقيقة: `Code.gs`، و`Index` بحرف I كبير، و`appsscript.json`.
- ينبه إلى حذف محتوى الملف كله قبل اللصق.
- يطلب تشغيل `setupProject` لا `doGet`.
- «اختبار الاتصال» يقارن `ENGINE_VERSION` ويخبر إن كان الكود المنشور قديماً.

### R6 — لاحقاً: نشر دون لصق (P2)

النشر عبر Apps Script API أو `clasp` من CI. يتطلب تسجيل دخول OAuth وصلاحيات إضافية، فلا يُنفذ قبل استقرار R1–R4.

## 3. اختبار القبول النهائي

1. صدّر الحزمة من هاتف واجهته عربية.
2. انقلها إلى حاسوب.
3. الصق الملفات في مشروع جديد: تُحفظ دون خطأ ولا مربعات حمراء.
4. `setupProject` يكتمل، والنشر ينجح، واختبار الاتصال ينجح.

## 4. تعليمات للوكيل البرمجي

```text
نفذ R1 ثم R2 ثم R4 ثم R3. ابحث أولاً عن الرموز المخفية في المشروع الحالي وأبلغ بمواضعها.
لا تغير منطق الخلفية غير المتعلق بالمشكلة. اعرض ناتج الفحص والاختبارات قبل أن تقول "تم".
```
