# تقرير تدقيق الجودة الشامل — FormStudio (`QA_Audit_Report_AR.md`)

- **تاريخ التدقيق**: 2026-12-27
- **الإصدار المفحوص**: `versionCode = 3` | `versionName = "1.0.0"` | `applicationId = "com.aistudio.formstudio.qvxkmp"` | `Engine v3.0.0` | `ThemeManifest v3`
- **نطاق المهمة**: التحقق الأمين من دليل الاختبارات المرفق، إضافة وتنفيذ **60 اختباراً آلياً جديداً** (+ **26 اختبار Node.js VM فعلياً على `backend/Code.gs`**)، توثيق **50 خطأً وفجوةً ومخاطرة حقيقية** بأدلة السطر والملف، واقتراح **60 تحسيناً عملياً مخصصاً** للشفرة الحالية.
- **الالتزام**: لم يتم تعديل أي ملف إنتاجي (`app/src/main/**` أو `backend/Code.gs` أو `app/build.gradle.kts` أو `signingConfigs`) في هذه الجولة؛ اقتصر العمل على التدقيق والاختبار والتوثيق فقط.

---

## قرار بوابة الإطلاق (Release Gate Verdict)

> **❌ غير جاهز للإصدار المستقر (NO-GO)** — يُمنع اعتماد النسخة المستقرة `Stable 1.0` قبل:
> 1. إغلاق عيوب **P0** المؤكدة أدناه (خطوط العربية المفقودة `REG-027`، تباين النص `1.00:1` في 4 ثيمات `REG-017`، حجب التمرير `.fs-canvas { touch-action: none }` `REG-018`، كسر مقياس `scaleMin=0`، قبول `Infinity` كرقم، قبول `__OTHER__` فارغاً، غياب `JPEG` من القائمة الافتراضية، قبول ملف `TXT`/`CSV` صفري البايت، عيب شريط المسودة في `PublishScreen.kt:88`، غياب حارس ما قبل النشر، وفقدان قواعد التحقق الرقمي عند الاستيراد).
> 2. استكمال الاختبارات الميدانية التي لا يمكن تنفيذها داخل بيئة الحاوية السحابية (أجهزة Android فعلية خاصةً API 24، iPhone Safari، Chrome Android، متصفحات فيسبوك/واتساب الداخلية، TalkBack/VoiceOver، وحساب Google Apps Script/Sheets/Drive حي).

---

## ملخص تنفيذي لنتائج التشغيل الآلي الفعلي

| المجموعة | الأمر المنفّذ | النتيجة الفعلية |
|---|---|---|
| اختبارات Kotlin/Robolectric الجديدة (60 اختباراً) | `./gradlew :app:testDebugUnitTest` | **`60 / 60` نجح** (`0` فشل، `0` متخطى، `10.854s`) |
| اختبارات الوحدة السابقة (`FormStudioUnitTests`) | `./gradlew :app:testDebugUnitTest` | **`23 / 23` نجح** (`0` فشل، `0.818s`) |
| اختبارات القالب (`ExampleRobolectricTest` + `ExampleUnitTest`) | `./gradlew :app:testDebugUnitTest` | **`2 / 2` نجح** (`0` فشل) |
| **إجمالي اختبارات Gradle/JVM/Robolectric** | `./gradlew :app:testDebugUnitTest` | **`85 / 85` نجح (`BUILD SUCCESSFUL`)** |
| اختبارات Node.js VM الفعلية على `backend/Code.gs` | `node --test backend/tests/code_gs.test.mjs` | **`26 / 26` نجح** (16 اختبار عقد + 10 مجسات إثبات عيوب مؤكدة، `198.88ms`) |
| فحص نظافة الخلفية (`check.mjs`) | `node check.mjs backend && node check.mjs app/src/main/assets/backend` | **`OK` لكلا المجلدين** (ASCII نقي لـ `Code.gs` و`appsscript.json`، بلا محارف خفية) |
| فحص محارف الخطوط المضمّنة (`cmap` Python) | فحص ثنائي لـ `app/src/main/res/font/*.ttf` | **فشل مؤكد (`REG-027`)**: `0` محارف عربية في `cairo.ttf` و`ibm_plex_sans_arabic.ttf` |
| فحص تباين WCAG 2.2 لجميع الـ 50 ثيماً | تحليل برمجي لـ `ThemeCatalog` | `0` فشل على `surface`، لكن **4 ثيمات** تفشل على `canvas` (`REG-017`) و**31/50** تفشل في تباين الحدود `border/input` (`REG-050`) |

---

## القسم 1 — التحقق الأمين من دليل الاختبارات المرفق (`FormStudio_دليل_الاختبارات.md`)

> **ملاحظة صدق منهجي**: الحالات المصنّفة `لم يُختبر` لم تُختبر لعدم توفر محاكي أو جهاز Android/iOS فعلي أو متصفح حي أو Playwright أو TalkBack أو حساب Google Apps Script حي داخل هذه البيئة. لا يوجد أي ادعاء نجاح مختلق.

| المجموعة / المعرّفات | الحالة | الأدلة / الملاحظات |
|---|---|---|
| **`BLD-001`–`BLD-007`** (البناء، الحزمة، `check.mjs`، النسخ المتطابق) | `نجح آلياً` (جزئياً) | `testDebugUnitTest` (85/85) و`check.mjs` (OK) و`t56`–`t59` (تطابق بايتي كامل بين `backend/` و`assets/backend/`). بناء APK موقّع بمفتاح Release وتثبيت الترقية على جهاز فعلي (`BLD-009`، الترقية فوق Beta): `لم يُختبر`. |
| **`BLD-008`** (تعتيم R8 / قواعد ProGuard) | `فشل - عيب مؤكد` | `app/build.gradle.kts:46` يضبط `isMinifyEnabled = false` وملف `proguard-rules.pro` يخلو من أي قواعد keep لـ Moshi Reflection (`BUG-42`). |
| **`SET-001`–`SET-012`** (إعداد `Code.gs`، `ping`، `ADMIN_TOKEN`، الروابط) | `نجح آلياً` (عقود VM) / `لم يُختبر` (سحابياً) | `NODE-01`–`NODE-05` و`t09`–`t13` و`t52` نجحت في VM وJVM. الإعداد الفعلي داخل محرر Apps Script، تشغيل Google Sheets/Drive، ومنح صلاحيات OAuth الحية: `لم يُختبر`. |
| **`FLD-001`–`FLD-013`** (النصوص، البريد، الرابط، الإلزامية، الطول) | `نجح آلياً` (أساسياً) / `فشل جزئي` | الفحص الأساسي يعمل عبر `NODE-12` و`t17`. لم يُختبر تفاعل لوحة المفاتيح الفعلية على الأجهزة، بينما تأكد عيب تعدد رسائل `DATE_TIME` في العميل (`FormHtmlRenderer.kt:356-357`). |
| **`FLD-014`–`FLD-015`** (الأرقام الهندية `١٢٣`، القيم الحدية `1e309`) | `فشل - عيب مؤكد` | `PROBE-BUG-03` يثبت قبول `1e309` (`Infinity`) في `Code.gs:839-841` و`FormHtmlRenderer.kt:722-723`. الأرقام العربية الهندية `١٢٣` تُرفض بسبب غياب التحويل في `Code.gs:841` (`BUG-04`, `BUG-24`). |
| **`FLD-016`–`FLD-024`** (الاختيارات، `__OTHER__`، تكرار الخيارات) | `فشل - عيب مؤكد` | `PROBE-BUG-04` يثبت قبول `__OTHER__` مع نص فارغ رغم الإلزام (`Code.gs:849-870`، `FormHtmlRenderer.kt:691-697`). `QuestionEditDialog.kt:282` يسمح بخيارات مكررة/فارغة (`BUG-05`, `BUG-10`). |
| **`FLD-025`–`FLD-032`** (القوائم المنسدلة والتفرع الشرطي) | `فشل - عيب مؤكد` | `PROBE-BUG-10` يثبت تجاهل `computeReachableQuestionIds_` لتفرع `DROPDOWN` والقفز إلى `'SUBMIT'` (`Code.gs:764`). العميل أيضاً يتجاهلهما في `FormHtmlRenderer.kt:538` (`BUG-18`, `BUG-33`). |
| **`FLD-033`–`FLD-036`** (المقياس الخطي، البداية من 0، الحدود المعكوسة، الوصول) | `فشل - عيب مؤكد` | `PROBE-BUG-02` يثبت تحويل `scaleMin=0` إلى `1` عبر `|| 1` (`Code.gs:874`, `FormHtmlRenderer.kt:479`). `QuestionEditDialog.kt:285-286` يسمح بـ `scaleMin >= scaleMax`. أزرار `.scale-btn` بلا `role="radio"`/`aria-checked` (`BUG-03`, `BUG-09`, `BUG-30`). |
| **`FLD-037`–`FLD-041`** (التاريخ والوقت والتقويم) | `نجح آلياً` (جزئياً) / `فشل جزئي` | `NODE-10` يؤكد قبول سنة كبيسة `2024-02-29` ورفض `04-31`. لكن `Code.gs:883-886` يقبل ذيل `T25:99` و`FormHtmlRenderer.kt:356-357` بلا `$` anchor (`BUG-25`, `BUG-28`). |
| **`FLD-042`–`FLD-049`** (رفع الملفات، الامتدادات، الحجم الصفري، `JPEG`) | `فشل - عيب مؤكد` | `PROBE-BUG-01` يثبت رفض `JPEG` افتراضياً رغم دعم `verifyMagicMime_` له. `PROBE-BUG-05` يثبت قبول ملف `TXT`/`CSV` بحجم `0` بايت. العميل ينقصه `accept` على `<input type="file">` ويفشل في تنظيف الملفات عند إعادة الاختيار (`BUG-06`, `BUG-07`, `BUG-31`, `BUG-32`). |
| **`SUB-001`–`SUB-013`** (الإرسال، التكرار، `honeypot`، الحزم الكبيرة) | `نجح آلياً` (VM) / `فشل جزئي` | `NODE-13`–`NODE-15` تؤكد idempotency وحظر `honeypot` وربط التوكنات. لكن `PROBE-BUG-09` يثبت تضخيم `upload_count` بالتوكنات المكررة وانتهاء حد اليوم كل 6 ساعات (`21600s`). اختبار الشبكة البطيئة/المقطوعة الحقيقية: `لم يُختبر` (`BUG-16`, `BUG-17`). |
| **`IMP-001`–`IMP-041`** (استيراد Google Forms، `Grid`، القيود، DOM Fallback) | `نجح آلياً` (أساسياً) / `فشل جزئي` | `t17`–`t26` تنجح في JSON وGrid و`ServiceLogin` وRTL/LTR وDOM fallback. عيوب مؤكدة: فقدان قيد الأرقام في `SHORT_ANSWER` (`BUG-11`)، تجاهل العناصر بلا عنوان (`t25`, `BUG-36`)، تجاهل `-2`/`-3` (`BUG-37`)، فقدان بنية `Grid` المتعددة (`BUG-38`)، استبدال مشروع بنفس `formId` دون تأكيد (`BUG-41`). |
| **`EDT-001`–`EDT-013`** (المحرر، الحفظ، `Undo/Redo`، التدوير، النسخ الاحتياطي) | `فشل - عيب مؤكد` | `rememberSaveable = 0` عبر جميع الشاشات الـ 12 (`EDT-007`)؛ `createBlankForm`/`startImport` لا تمسحان السجل؛ `deleteQuestion` يترك `goToSectionId` معلقاً؛ لا يوجد debounce عند تحريك السلايدر/الحقول. اختبار التدوير الفعلي على جهاز: `لم يُختبر`. |
| **`RSP-001`–`RSP-013`** (الردود، النشر، التراجع، الإيقاف المؤقت، التصفية) | `فشل - عيب مؤكد` | `PROBE-BUG-06` (إعادة نشر `PAUSED` يعيدها `PUBLISHED`)، `PROBE-BUG-07` (تصادم `v2.json` بعد `rollback`)، `PROBE-BUG-08` (صف `Registry` يتيم عند فشل النشر الأول)، غياب `LockService` في `publishForm_`، وتحميل `_raw` كاملاً في `getFormStats_`. |
| **`SEC-001`–`SEC-010`** (SSRF، XSS، Formula Injection، الأسرار، `backup`) | `نجح آلياً` (مع تحفظات) | `t09`–`t16` و`NODE-04`, `NODE-06`, `NODE-08`, `NODE-09`, `NODE-11`, `NODE-16` تنجح. تحفظات مؤكدة: `sanitizeCell_` يضع `'` قبل الأرقام السالبة والهواتف ويُستدعى مرتين (`BUG-19`)، `validateAppsScriptUrl` يقبل query/fragment (`t13`, `BUG-44`)، `BLOCKED_EXTENSIONS` غير متزامنة بين Kotlin و`Code.gs` (`BUG-43`). |
| **`PRF-001`–`PRF-008`** (الأداء، تسريب الذاكرة، `ResizeObserver`) | `فشل - عيب مؤكد` | `SceneRecipesJs.kt:271-298` لا يزيل مستمعي `window` (`pointerup`/`pointermove`) ويفتقر لـ `ResizeObserver` و`IntersectionObserver` (`BUG-35`). قياس FPS/LCP/INP الفعلي على أجهزة ضعيفة: `لم يُختبر`. |
| **`ACC-001`–`ACC-038`** (الوصولية، التباين، الخطوط، الترجمة، اللمس) | `فشل - عيب مؤكد` | الخطوط العربية بلا محارف عربية (`REG-027`)، 4 ثيمات بتباين `1.00–1.13:1` على `canvas` (`REG-017`)، 31/50 ثيم بحدود `< 3:1` (`REG-050`)، أهداف لمس `< 48px` (`.fs-mini-btn` `36px`, `.file-rm` `32px`)، نصوص صلبة مختلطة العربية/الإنجليزية. TalkBack/VoiceOver: `لم يُختبر`. |
| **مصفوفة الثيمات الـ 50 (`A..I`)** | `نجح آلياً` (بنيوياً) / `فشل بصري وتباين` | `t37`–`t39` و`t43`: الـ 50 ثيماً فريدة وصحيحة بنيوياً وتنجح على `surface`. `t44`–`t45`: تفشل 4 ثيمات على `canvas` و31 ثيماً في تباين الحدود، و4 ثيمات في لون المقياس المحدد `#090D0B`. الفحص البصري/لقطات الشاشة (Playwright): `لم يُختبر`. |
| **حالات الانحدار `REG-001`–`REG-050`** | مختلط (مؤكد بالأدلة) | انظر تفصيل العيوب المؤكدة `REG-004`, `REG-010`, `REG-011`, `REG-013`, `REG-014`, `REG-015`, `REG-016`, `REG-017`, `REG-018`, `REG-019`, `REG-020`, `REG-021`, `REG-022`, `REG-023`, `REG-024`, `REG-025`, `REG-026`, `REG-027`, `REG-031`, `REG-033`, `REG-035`, `REG-036`, `REG-037`, `REG-038`, `REG-039`, `REG-041`, `REG-042`, `REG-047`, `REG-048`, `REG-049`, `REG-050` في القسم 3. |

---

## القسم 2 — نتائج الاختبارات الآلية (60 اختبار Kotlin/Robolectric + 26 اختبار Node.js VM)

### أ) 60 اختباراً آلياً جديداً (`app/src/test/java/com/example/FormStudioComprehensiveTestSuite.kt`)

التنفيذ: `./gradlew :app:testDebugUnitTest` — **النتيجة: `60 / 60` نجح (`10.854s`, `@Config(sdk = [36])`)**.

| # | اسم الاختبار | المجال وما يتحقق منه | النتيجة |
|---|---|---|---|
| 01 | `t01_exportSanitizer_removesAllHiddenBidiAndBomMarkers` | إزالة `BOM` ومحارف الاتجاه الخفية وتوحيد `CRLF -> LF` | ✅ نجح |
| 02 | `t02_exportSanitizer_preservesZwnjAndZwjCharacters` | الإبقاء المتعمّد على `ZWNJ` و`ZWJ` | ✅ نجح |
| 03 | `t03_exportSanitizer_utf8NoBomHasNoBomHeaderAndLfOnly` | ضمان بايتات UTF-8 بلا BOM وبنهايات LF فقط | ✅ نجح |
| 04 | `t04_exportSanitizer_sha256HexMatchesKnownVector` | مطابقة بصمة SHA-256 للمتجه القياسي الفارغ | ✅ نجح |
| 05 | `t05_shareUtils_buildBackendZipIsDeterministicAndPreservesEntries` | حتمية أرشيف ZIP وتطابق محتوى `Code.gs` و`appsscript.json` | ✅ نجح |
| 06 | `t06_shareUtils_formatTimestampHandlesNullZeroAndValid` | تنسيق التوقيت لقيم `null`/صفر/سالب/صحيح | ✅ نجح |
| 07 | `t07_backendExportFile_sha256IgnoresBomAndCrlfDifferences` | ثبات `sha256Hex` بعد تنظيف BOM وCRLF | ✅ نجح |
| 08 | `t08_appsScriptTemplates_loadBackendFilesReturnsFourCleanFiles` | تحميل الملفات الأربعة النظيفة من `assets/backend/` | ✅ نجح |
| 09 | `t09_urlSecurity_rejectsBlankAndMalformedUrls` | رفض الروابط الفارغة أو غير الصالحة | ✅ نجح |
| 10 | `t10_urlSecurity_rejectsNonHttpsLocalhostIpAndDotLocal` | حظر `ftp`, `localhost`, عناوين IP, و`.local` | ✅ نجح |
| 11 | `t11_urlSecurity_enforcesFormsPathAndShortIdLength` | فرض مسار `/forms/` وطول معرّف `forms.gle` | ✅ نجح |
| 12 | `t12_urlSecurity_rejectsSubdomainSpoofingAndUserInfo` | صد انتحال النطاق الفرعي و`userInfo` المضمن | ✅ نجح |
| 13 | `t13_urlSecurity_appsScriptUrlValidationBehavior` | رفض `/dev` والمنفذ `8443` وتوثيق قبول `?foo=bar` | ✅ نجح |
| 14 | `t14_urlSecurity_escapeHtmlNeutralizesAllFiveSpecialChars` | تهريب `& < > " '` مع الحفاظ على العربية | ✅ نجح |
| 15 | `t15_urlSecurity_sanitizeHexColorRejectsShortAlphaAndCssInjection` | رفض `#fff` والشفافية وحقن CSS | ✅ نجح |
| 16 | `t16_urlSecurity_sanitizeFormulaCellPrefixesTriggerChars` | تحييد `= + - @ \t \r` ضد Formula Injection | ✅ نجح |
| 17 | `t17_parser_extractsParagraphRadioCheckboxAndDropdown` | استخراج الفقرات والاختيارات والقائمة المنسدلة | ✅ نجح |
| 18 | `t18_parser_extractsLinearScaleDateTimeAndSection` | استخراج المقياس (`0..4`) والتاريخ والوقت والقسم | ✅ نجح |
| 19 | `t19_parser_extractsGridRowsAndColumnsWithUnsupportedWarning` | حفظ صفوف وأعمدة `Grid 3x4` مع وسم تحذير | ✅ نجح |
| 20 | `t20_parser_rejectsServiceLoginWithoutPublicLoadData` | رفض النماذج الخاصة المحولة إلى `ServiceLogin` | ✅ نجح |
| 21 | `t21_parser_fallsBackToDomWhenPublicLoadDataCorrupted` | الانتقال إلى DOM fallback مع إظهار تحذير عند فساد JSON | ✅ نجح |
| 22 | `t22_parser_detectsEnglishLtrDirection` | اكتشاف الاتجاه `LTR` واللغة `en` | ✅ نجح |
| 23 | `t23_parser_detectsArabicRtlDirection` | اكتشاف الاتجاه `RTL` واللغة `ar` | ✅ نجح |
| 24 | `t24_parser_deterministicFormIdIgnoresQueryParams` | توليد `formId` حتمي يتجاهل معاملات الاستعلام | ✅ نجح |
| 25 | `t25_parser_skipsBlankTitleItemsDocumentingReg025` | توثيق سلوك إسقاط العناصر بلا عنوان (`REG-025`) | ✅ نجح |
| 26 | `t26_parser_appliesCustomFileUploadPolicyToFileQuestions` | تمرير سياسة رفع الملفات المخصصة للأسئلة المستوردة | ✅ نجح |
| 27 | `t27_renderer_escapesClosingScriptAndHtmlComments` | منع كسر وسم `</script>` داخل HTML المعاينة | ✅ نجح |
| 28 | `t28_renderer_embedsAllFiftyThemeEntries` | تضمين الثيمات الـ 50 كاملة داخل سجل JS | ✅ نجح |
| 29 | `t29_renderer_previewHtmlShowsPreviewBannerAndNoAppsScriptPlaceholder` | تفعيل وضع المعاينة ومنع بقايا `<?= formId ?>` | ✅ نجح |
| 30 | `t30_renderer_appsScriptHtmlContainsFormIdTemplatePlaceholder` | وجود `const FORM_ID = '<?= formId ?>'` ونداء `getPublishedForm` | ✅ نجح |
| 31 | `t31_renderer_includesLocalizedErrorHelper` | وجود `fsLocalizeErr` وترجمة رموز الأخطاء | ✅ نجح |
| 32 | `t32_renderer_respectsReducedMotionAndVisibilityPause` | دعم `prefers-reduced-motion` و`visibilitychange` | ✅ نجح |
| 33 | `t33_renderer_stepByStepFlowModePreservedAcrossPresets` | استقلال `STEP_BY_STEP` عن تبديل الثيمات | ✅ نجح |
| 34 | `t34_renderer_setsDirAndLangForEnglishForm` | ضبط `dir="ltr"` و`lang="en"` للنموذج الإنجليزي | ✅ نجح |
| 35 | `t35_renderer_sceneRecipesPresentInPublishedHtml` | وجود `.fs-scene-ctrls` و`.fs-canvas` وأزرار التحكم | ✅ نجح |
| 36 | `t36_renderer_confirmsTouchActionNoneDefectReg018` | **مسبار عيب مؤكد**: `.fs-canvas` يحوي `touch-action: none` (`REG-018`) | ✅ نجح (يثبت العيب) |
| 37 | `t37_themeCatalog_hasExactlyFiftyUniqueManifests` | فحص تفرد الـ 50 `id`, `slug`, `number`, `recipeId` | ✅ نجح |
| 38 | `t38_themeCatalog_allManifestsPassStructuralValidator` | اجتياز جميع الـ 50 ثيماً لفحص `ThemeManifestValidator` | ✅ نجح |
| 39 | `t39_themeCatalog_getReturnsMatchingManifestAndPreset` | استرجاع كل ثيم مع `manifestVersion = 3` | ✅ نجح |
| 40 | `t40_themeManifestValidator_rejectsOutOfRangeGeometryAndBadHex` | رفض قيم هندسية خارجة عن النطاق وألوان hex خاطئة | ✅ نجح |
| 41 | `t41_themeMigration_mapsAllLegacyTemplatesLosslessly` | ترحيل قوالب Beta الخمسة دون فقدان `flowMode` | ✅ نجح |
| 42 | `t42_themeContrastGuard_luminanceAndRatiosMatchWcagBounds` | دقة حساب WCAG (`21.0`, `1.0`, واختيار النص الأنسب) | ✅ نجح |
| 43 | `t43_themeCatalog_allFiftyThemesPassTextAndMutedOnSurfaceAa` | نجاح جميع الـ 50 ثيماً في تباين النص/الفرعي على `surface` | ✅ نجح |
| 44 | `t44_themeCatalog_confirmsFourThemesFailTextOnCanvasReg017` | **مسبار عيب مؤكد**: فشل 4 ثيمات في `text` على `canvas` (`REG-017`) | ✅ نجح (يثبت العيب) |
| 45 | `t45_themeCatalog_confirmsBorderVsInputContrastBelowThreeReg050` | **مسبار عيب مؤكد**: فشل ≥25 (الفعلي 31) ثيماً في `border/input < 3.0` | ✅ نجح (يثبت العيب) |
| 46 | `t46_formThemeConfig_withPresetAndResetColorsKeepFlowMode` | حفظ `flowMode` عند تغيير الثيم أو إعادة ضبط الألوان | ✅ نجح |
| 47 | `t47_room_upsertAndFetchProjectById` | إدراج واسترجاع مشروع في Room بالذاكرة | ✅ نجح |
| 48 | `t48_room_observeAllProjectsOrderedByUpdatedAtDesc` | ترتيب المشاريع تنازلياً حسب `updatedAt` | ✅ نجح |
| 49 | `t49_room_deleteByIdRemovesProject` | حذف مشروع بالمعرّف من Room | ✅ نجح |
| 50 | `t50_room_auditLogInsertOrderAndClearAll` | ترتيب سجل التدقيق ومسحه بالكامل | ✅ نجح |
| 51 | `t51_appSettings_buildDefaultFilePolicyClampsAndFiltersBlocked` | تقييد الحدود وتصفية الامتدادات المحظورة والمكررة | ✅ نجح |
| 52 | `t52_appSettings_isBackendConfiguredRequiresUrlAndToken` | اشتراط توفر الرابط والرمز الإداري معاً | ✅ نجح |
| 53 | `t53_mergeAnswerPairsWithOther_mergesRadioAndCheckboxTokens` | دمج `__OTHER__` للاختيار الواحد والمتعدد | ✅ نجح |
| 54 | `t54_mergeAnswerPairsWithOther_handlesInvalidJsonAndBlankOther` | معالجة JSON تالف أو نص `other` فارغ دون انهيار | ✅ نجح |
| 55 | `t55_moshi_roundTripsComplexFormSchema` | تسلسل واسترجاع كامل لـ `FormSchema` مع القيود | ✅ نجح |
| 56 | `t56_backend_codeGsAndManifestArePureAscii` | نقاء ASCII الكامل في `Code.gs` و`appsscript.json` | ✅ نجح |
| 57 | `t57_backend_allFilesHaveNoHiddenBidiBomOrCrChars` | خلو ملفات الخلفية الـ 8 من BOM/CR/bidi خفية | ✅ نجح |
| 58 | `t58_backend_rootAndAssetsMirrorAreByteIdentical` | تطابق بايتي كامل بين `backend/` و`assets/backend/` | ✅ نجح |
| 59 | `t59_backend_indexHtmlEngineVersionMatchesRenderer` | تطابق `Index.html` حرفياً مع ناتج `FormHtmlRenderer` | ✅ نجح |
| 60 | `t60_fonts_bundledArabicFontsExistAndConfirmMissingArabicGlyphsReg027` | **مسبار عيب مؤكد**: غياب `U+0627` من خطي العربية المضمّنين | ✅ نجح (يثبت العيب) |

### ب) 26 اختبار Node.js VM فعلياً على `backend/Code.gs` (`backend/tests/code_gs.test.mjs`)

التنفيذ: `node --test backend/tests/code_gs.test.mjs` — **النتيجة: `26 / 26` نجح (`198.88ms`)**.

- **16 اختبار عقد (`NODE-01`–`NODE-16`)**: تصريف V8 و`ENGINE_VERSION 3.0.0`، حجب `setupProject` لغير المالك، idempotency لـ `setupProject`، رفض `ADMIN_TOKEN` الخاطئ، `ping`، تنقية `sourceUrl`/`sourceImportReport`، `cleanId_`، فحص الامتدادات المزدوجة، `verifyMagicMime_` (رفض EXE متخفٍ كـ PDF)، `isValidCalendarDate_` (سنة كبيسة)، `sanitizeCell_`، دورة `publishForm_` و`getPublishedForm`، idempotency لـ `submitResponse`، صد `honeypot`/التعبئة السريعة/الحقول المجهولة، ربط `uploadAllowedFile` ورفض توكن لإرسال مختلف، وحماية `cleanupPendingUploads`.
- **10 مجسات إثبات عيوب مؤكدة (`PROBE-BUG-01`–`PROBE-BUG-10`)**:
  - `PROBE-BUG-01`: غياب `JPEG` من القائمة الافتراضية (`REG-013`).
  - `PROBE-BUG-02`: تحويل `scaleMin=0` إلى `1` بسبب `|| 1` (`FLD-034`).
  - `PROBE-BUG-03`: قبول `1e309` (`Infinity`) في حقل `NUMBER` (`FLD-015`).
  - `PROBE-BUG-04`: قبول `__OTHER__` بنص فارغ في سؤال إلزامي (`FLD-022`/`REG-014`).
  - `PROBE-BUG-05`: قبول ملف `TXT` صفري البايت (`FLD-045`).
  - `PROBE-BUG-06`: إعادة نشر نموذج `PAUSED` تعيد حالته إلى `PUBLISHED` بصمت (`RSP-003`/`REG-015`).
  - `PROBE-BUG-07`: `rollback` إلى `v1` ثم النشر ينتج تصادم `v2.json` (`RSP-004`/`REG-010`).
  - `PROBE-BUG-08`: فشل أول نشر يترك صف `Registry` يتيماً (`RSP-005`/`REG-011`).
  - `PROBE-BUG-09`: تكرار `uploadTokens` يضخم `upload_count`، وTTL حد اليوم `21600s` (6 ساعات فقط).
  - `PROBE-BUG-10`: تجاهل تفرع `DROPDOWN` في `computeReachableQuestionIds_`، وإضافة `'` قبل الأرقام السالبة في CSV.

---

## القسم 3 — 50 خطأً وفجوة ومخاطرة حقيقية موثقة (`BUG-01`–`BUG-50`)

التصنيف: **`P0`** مانع للإصدار المستقر / خلل بيانات أو عرض حرج | **`P1`** مرتفع يؤثر في صحة الوظيفة أو الأمان | **`P2`** متوسط / قابلية صيانة واتساق.

| # | الأولوية | الملف والسطر | العيب / الدليل المؤكد | الإصلاح المقترح |
|---|---|---|---|---|
| `BUG-01` | **P0** | `app/src/main/res/font/cairo.ttf`, `ibm_plex_sans_arabic.ttf`, `jetbrains_mono.ttf` | الخطوط العربية المضمّنة تحوي `0` محارف عربية (`has_0627=False`؛ مثبت بـ `t60` و`REG-027`). | استبدال الملفات بنسخ عربية كاملة من Google Fonts مع فحص `cmap` آلي في CI. |
| `BUG-02` | **P0** | `app/src/main/java/com/example/ui/screens/PublishScreen.kt:88` + `FormStudioRepository.kt:64-81` | شريط "المسودة أحدث من المنشور" ميت رياضياً لأن `saveSchema` ينسخ `entity.updatedAt = updatedSchema.updatedAt` (`REG-033`). | إضافة عمود `lastPublishedAt` منفصل في Room ومقارنته بـ `schema.updatedAt`. |
| `BUG-03` | **P0** | `FormHtmlRenderer.kt:479` + `backend/Code.gs:874` | التعبير `Number(q.scaleMin || 1)` يحول `0` إلى `1` فيكسر المقياس `0..N` (`PROBE-BUG-02`, `FLD-034`). | استبداله بـ `q.scaleMin !== undefined && q.scaleMin !== null ? Number(q.scaleMin) : 1`. |
| `BUG-04` | **P0** | `backend/Code.gs:839-841` + `FormHtmlRenderer.kt:722-723` | `isNaN(Infinity)` تعيد `false` فيقبل النظام `1e309` كرقم صحيح (`PROBE-BUG-03`, `FLD-015`). | اشتراط `Number.isFinite(n)` في الخادم والعميل. |
| `BUG-05` | **P0** | `backend/Code.gs:849-870` + `FormHtmlRenderer.kt:691-697` | قبول خيار `__OTHER__` بنص فارغ أو مسافات حتى لو كان السؤال إلزامياً (`PROBE-BUG-04`, `REG-014`). | إلزام وجود نص غير فارغ بعد `trim()` عند اختيار `__OTHER__`. |
| `BUG-06` | **P0** | `backend/Code.gs:207` + `FormSchema.kt:47` | غياب `JPEG` من `DEFAULT_ALLOWED_EXTENSIONS` رغم دعم `verifyMagicMime_` له (`PROBE-BUG-01`, `REG-013`). | إضافة `"JPEG"` إلى كلا المصدرين وتوحيدهما. |
| `BUG-07` | **P0** | `backend/Code.gs:222-231` | قبول ملفات `TXT`/`CSV` بحجم `0` بايت عند فك ترميز مسافات Base64 (`PROBE-BUG-05`, `FLD-045`). | رفض أي ملف `bytes.length === 0` قبل الكتابة في Drive. |
| `BUG-08` | **P0** | `FormHtmlRenderer.kt:171` | `.fs-canvas { touch-action: none; }` يمنع التمرير العمودي باللمس فوق مشاهد Canvas السبعة (`t36`, `REG-018`). | تغييرها إلى `touch-action: pan-y;` وتفعيل `none` فقط أثناء السحب المقصود داخل `physics-sandbox`. |
| `BUG-09` | **P0** | `QuestionEditDialog.kt:285-286` | السماح بحفظ `scaleMin >= scaleMax` مما يرسم صفراً من أزرار المقياس (`FLD-035`, `REG-037`). | فرض `scaleMin < scaleMax` مع رسالة خطأ قبل الحفظ. |
| `BUG-10` | **P0** | `QuestionEditDialog.kt:282` + `FormStudioViewModel.kt:521` | السماح بخيارات مكررة/فارغة وعدم وجود حارس ما قبل النشر (`REG-036`) يمنع `Grid` غير المحول أو `goToSectionId` المعلق. | منع الحفظ/النشر عند وجود خيارات فارغة/مكررة أو مراجع قسم محذوف أو تحذير `UNSUPPORTED_WARNING`. |
| `BUG-11` | **P0** | `GoogleFormsParser.kt:288,511-544` | أسئلة `SHORT_ANSWER` (`typeCode=0`) ذات تحقق رقمي (`category=1`) تبقى `SHORT_ANSWER` فلا يفرض `Code.gs:839` حدود `minNumber/maxNumber` (`REG-022`). | ترقية السؤال إلى `QuestionType.NUMBER` عند وجود قاعدة تحقق رقمية صالحة. |
| `BUG-12` | **P0** | `ThemeCatalog3DImmersive.kt` (ثيمات #28, #29, #36, #39) | فشل تباين `text` و`muted` على `canvas`: `#28` (`1.00:1`/`1.86:1`)، `#29` (`1.13:1`/`2.19:1`)، `#36` (`1.00:1`/`2.36:1`)، `#39` (`1.00:1`/`2.36:1`) (`t44`, `REG-017`). | تعديل لوحات الألوان الأربعة بحيث يكون `text`/`muted` فاتحين على `canvas` الداكن أو إضافة طبقة خلفية فاتحة للنص. |
| `BUG-13` | **P1** | `backend/Code.gs:574-575` | إعادة نشر نموذج `PAUSED` تعيد حالته بصمت إلى `PUBLISHED` (`PROBE-BUG-06`, `REG-015`). | الحفاظ على الحالة الحالية عند تحديث المخطط، وتغيير الحالة فقط عبر `setFormStatus`. |
| `BUG-14` | **P1** | `backend/Code.gs:574` | بعد `rollbackRevision_` إلى `v1` ثم النشر، يُنشأ `v2.json` متصادم مع الإصدار السابق (`PROBE-BUG-07`, `REG-010`). | استخدام عدّاد رتيب `maxExistingVersion + 1` عند إنشاء كل نسخة جديدة. |
| `BUG-15` | **P1** | `backend/Code.gs:564,583,587,599-605` | فشل أول نشر بعد إدراج `Registry` يحذف Sheet وFolder لكنه يترك صفاً يتيماً في `Registry` (`PROBE-BUG-08`, `REG-011`). | إضافة rollback لصف `Registry` أو إدراجه كآخر خطوة بعد نجاح كتابة `schema.json`. |
| `BUG-16` | **P1** | `backend/Code.gs:533` | `publishForm_` بلا `LockService` مما يسمح بتضارب نشرين متزامنين (`REG-048`). | إحاطة `publishForm_` بقفل `LockService` مع مفتاح/مهلة مناسبة. |
| `BUG-17` | **P1** | `backend/Code.gs:457,467,795-807,1036` | تكرار `uploadTokens` يضخم `upload_count`، و`checkDailyRateLimit_` يستخدم TTL `21600s` (أقصى مهلة `CacheService` 6 ساعات) فيُعاد التعيين 4× يومياً (`PROBE-BUG-09`, `REG-047`). | إزالة التكرار عبر `Set` للتوكنات، وإضافة مفتاح تاريخ UTC أو تخزين عدّاد يومي دائم. |
| `BUG-18` | **P1** | `backend/Code.gs:764` | `computeReachableQuestionIds_` يتجاهل تفرع `DROPDOWN` والقفز إلى `'SUBMIT'` (`PROBE-BUG-10`, `REG-024`). | دعم `DROPDOWN` وحالة `'SUBMIT'` بنفس دالة المسارات في الخادم والعميل. |
| `BUG-19` | **P1** | `backend/Code.gs:1052-1055` + `472,745` | `sanitizeCell_` يضع `'` قبل الأرقام السالبة (`-3.5`) والهواتف (`+213...`)، يفتقر لفحص `\n`، ويُستدعى مرتين (عند الكتابة وعند CSV) (`REG-004`). | التحقق من الأرقام السالبة الخالصة، إضافة `\n`، ومنع التضاعف عند التصدير. |
| `BUG-20` | **P1** | `backend/Code.gs:293-308` | كتابة Drive و3 استدعاءات `setValue` خارج القفل؛ أي عطل جزئي يترك ملفاً يتيماً عند تعليم الصف `DELETED`. | تغليف التحديثات بقفل وتسجيل حالة `PENDING` مع تعويض cleanup عند الفشل. |
| `BUG-21` | **P1** | `backend/Code.gs:364` | فحص `JSON.stringify(payload).length` يقيس وحدات UTF-16 وليس بايتات UTF-8 (العربية تتجاوز حد `100KB`). | حساب طول البايتات الفعلي via `Utilities.newBlob(raw).getBytes().length`. |
| `BUG-22` | **P1** | `backend/Code.gs:368` | `formLoadedAt` اختياري ويُرسل من العميل فقط فيسهل تزويره أو إسقاطه. | إصدار `nonce`/`issuedAt` موقّع من الخادم عند `getPublishedForm`. |
| `BUG-23` | **P1** | `backend/Code.gs:211,324,493-530` | اسم ملف بلا نقطة `'pdf'` يُعامل كـ `PDF`؛ ومحدد `releaseUpload` عام للنموذج بأكمله؛ و`cleanupPendingUploads` تبتلع الأخطاء بـ `catch {}`. | اشتراط وجود `.` في الامتداد، فصل حد المعدل بالجلسة، وتسجيل أخطاء التنظيف. |
| `BUG-24` | **P1** | `backend/Code.gs:660-723,818,841` | `getFormStats_` يقرأ جميع صفوف `_raw` بكل طلب ويُصفّح `uploads` بشكل مستقل (`REG-031`)؛ `MAX_ANSWER_LEN` يُفحص بعد دمج `CHECKBOXES` وقد يطبع `[object Object]`؛ و`١٢٣` تفشل كرقم. | إضافة فهرسة/صفحات مشتركة أو ملخص مخبأ، التحقق من نوع كل عنصر، وتحويل الأرقام العربية-الهندية. |
| `BUG-25` | **P1** | `backend/Code.gs:883-886,1077-1082` | تعبير `DATE` يقبل ذيل `T25:99`؛ و`updateRegistryRow_` لا يحدّث العمود 9 (`engine_version`). | تشديد regex التاريخ إلى `$` كامل وتحديث `engine_version` عند النشر. |
| `BUG-26` | **P1** | `FormHtmlRenderer.kt:500` + `376-397` | `esc(th.sl)` يعيد `undefined`/فارغ لأن `migrateTheme()` تحذف الحقل `sl`. | تمرير `sl` في `migrateTheme()` أو توليد `slug` احتياطي آمن. |
| `BUG-27` | **P1** | `FormHtmlRenderer.kt:338-340,292,645` | الإشارة لخطوط `Cairo`/`IBM Plex`/`JetBrains Mono` بلا `@font-face` (`REG-016`)، نص تحميل عربي صلب في النماذج الإنجليزية (`REG-020`)، و`aria-label="Remove"` إنجليزي صلب. | تضمين/تحميل خطوط بديلة موثوقة وتدويل جميع النصوص والوسوم حسب `dir`/`lang`. |
| `BUG-28` | **P1** | `FormHtmlRenderer.kt:356-357` | تعبيرات `isValidCalendarDate` تخلو من `$` فتسمح بنصوص مثل `'12:30abc'` أو `'2026-02-28xyz'`. | إضافة `^` و`$` لتطابق كامل. |
| `BUG-29` | **P1** | `FormHtmlRenderer.kt:472,476` | وضع `<input type="text">` داخل `<label>` يلف radio/checkbox يربك النقر وقارئ الشاشة. | فصل حقل نص "أخرى" خارج `<label>` وربطه بـ `aria-controls`/`aria-label`. |
| `BUG-30` | **P1** | `FormHtmlRenderer.kt:481` + `266` | `.scale-btn` تفتقر لـ `role="radio"`, `aria-checked`, والتنقل بالأسهم (`REG-049`)؛ ولون النص المحدد `#090D0B` ثابت فيفشل التباين على 4 ثيمات (#28 `3.37`, #29 `3.39`, #36 `1.70`, #39 `3.65`). | تحويلها إلى `radiogroup` قياسي وحساب لون النص المحدد ديناميكياً من `primary`. |
| `BUG-31` | **P1** | `FormHtmlRenderer.kt:486,509,655` | غياب `accept` على `<input type="file">`؛ استبدال الملفات المختارة بلا استدعاء `releaseUpload`؛ وابتلاع أخطاء `releaseUpload(...).catch(()=>{})`. | توليد `accept` من السياسة، تحرير الملفات السابقة، وإظهار تنبيه عند فشل التحرير. |
| `BUG-32` | **P1** | `FormHtmlRenderer.kt:706-711,670,676` | العميل لا يتحقق من الملف `0` بايت أو الامتداد المزدوج؛ و`q.id` يُدرج في CSS selector دون `CSS.escape`. | إضافة فحص الحجم الصفري والامتداد المزدوج واستخدام `CSS.escape(q.id)`. |
| `BUG-33` | **P1** | `FormHtmlRenderer.kt:538` | زر "التالي" في العميل يتجاهل قفزات `DROPDOWN` وقيمة `'SUBMIT'`. | توحيد دالة التوجيه الشرطي مع `Code.gs`. |
| `BUG-34` | **P2** | `FormHtmlRenderer.kt:176,270` | أهداف لمس أصغر من `48px` (`.fs-mini-btn` `min-height: 36px`, `.file-rm` `32×32px`). | رفع الحد الأدنى إلى `44–48px` حسب WCAG/Material 3. |
| `BUG-35` | **P1** | `SceneRecipesJs.kt:22-30,134,145,261-298,304` | **تسريب ذاكرة**: مستمعات `window` (`pointerup`/`pointermove`) لا تُزال عند `cleanup` (`PRF-007`)؛ غياب `ResizeObserver` و`IntersectionObserver` (`REG-019`)؛ نصوص `aria-label` إنجليزية صلبة و`تشغيل/إيقاف` عربية صلبة؛ و`catch(_){}` صامت. | تخزين المراجع وإزالتها في `cleanups`، إضافة المراقبين، وتوطين النصوص حسب اللغة. |
| `BUG-36` | **P1** | `GoogleFormsParser.kt:268` | إسقاط العناصر بلا عنوان بصمت (الصور، الفيديو، الأسئلة بدون نص) (`t25`, `REG-025`). | إضافتها إلى `sourceImportReport.warnings` بوضوح بدلاً من إسقاطها بصمت. |
| `BUG-37` | **P1** | `GoogleFormsParser.kt:277` | تجاهل أهداف القفز `-2` (متابعة) و`-3` (إرسال النموذج) (`REG-024`). | تحويل `-3` إلى `'SUBMIT'` وحفظ `-2` كمتابعة قسم افتراضية. |
| `BUG-38` | **P1** | `GoogleFormsParser.kt:407-420,429-436,454-457` | `Grid` (نوع 7) يُخزن كـ `MULTIPLE_CHOICE` فيفقد بنيته عند النشر (`REG-021`)؛ نوع 9 يتجاهل `DATE_TIME`؛ نوع 18 (Rating) يسقط في `else`؛ نوع 6 (عنوان/وصف) يُحوّل إلى `SECTION` بلا تحذير. | إضافة نموذج `MATRIX_GRID` أو منع نشره مع إرشاد تحويل، ودعم `DATE_TIME` و`Rating` وتحذير نوع 6. |
| `BUG-39` | **P1** | `GoogleFormsParser.kt:511-544,558` | قراءة أول قاعدة تحقق فقط (تفويت regex/contains/equal/whole-number) (`REG-023`)؛ و`parseDomFallback` يحذف العناوين المكررة عبر `distinct()`. | تحليل جميع القواعد المدعومة وإزالة `distinct()` لتجنب حذف أسئلة مكررة مقصودة. |
| `BUG-40` | **P1** | `FormStudioViewModel.kt:202,288,340,412,498` | `createBlankForm` و`startImport` لا تستدعيان `clearHistory()`؛ كل تعديل يكتب Room فوراً بلا debounce (`REG-035`)؛ `deleteQuestion` يترك `goToSectionId` معلقاً؛ و`importProjectBackup` بلا حد حجم أو تأكيد استبدال. | مسح السجل، إضافة debounce (500–800ms)، تنظيف المراجع المعلقة، وفحص حجم النسخة الاحتياطية. |
| `BUG-41` | **P1** | `FormStudioViewModel.kt:249,325` + `HomeScreen.kt:304-313` + `FormStudioRepository.kt:155-158` | حذف مشروع منشور لا يذكّر بإيقافه على الخادم (`REG-038`)؛ إعادة الاستيراد تستبدل مشروعاً بنفس `formId` بلا تأكيد (`REG-026`)؛ والرابط المختصر `is.gd` يُعاد استخدامه حتى لو تغيّر `GAS_WEB_APP_URL` (`REG-039`). | إضافة حوارات تأكيد، وربط كاش `shortUrl` ببصمة `longUrl`. |
| `BUG-42` | **P1** | `app/build.gradle.kts:46` + `proguard-rules.pro` | `isMinifyEnabled = false` ولا توجد أي قواعد keep لـ Moshi Reflection (`BLD-008`). | كتابة قواعد `-keep` صريحة لـ `FormSchema`/`ThemeManifest` وتفعيل R8 بعد اختبار Release. |
| `BUG-43` | **P1** | `FormSchema.kt:48` vs `backend/Code.gs:16` | عدم تزامن قائمة `BLOCKED_EXTENSIONS` (10 في Kotlin مقابل 16 في `Code.gs`). | استخراج قائمة واحدة موحدة وتغطيتها باختبار تطابق آلي. |
| `BUG-44` | **P1** | `UrlSecurity.kt:82,92` | `validateAppsScriptUrl` يقبل query strings وfragments بعد `/exec` (`t13`). | رفض أي `uri.rawQuery` أو `uri.rawFragment` غير مرغوب فيهما. |
| `BUG-45` | **P1** | `AppsScriptClient.kt:122,150,174` | `longUrl` الاحتياطي يفتقر إلى `URLEncoder.encode`؛ و`setFormStatus`/`rollbackRevision` لا تفحصان فراغ `adminToken` قبل إرسال POST. | ترميز `longUrl` والتحقق المبكر من `adminToken` محلياً. |
| `BUG-46` | **P1** | جميع شاشات الواجهة الـ 12 (`QuestionEditDialog.kt`: 20، `SettingsScreen.kt`: 9) | **`rememberSaveable = 0`** في كامل طبقة الواجهة؛ أي تدوير شاشة أو إعادة إنشاء Process يفقد المدخلات المفتوحة (`REG-041`). | تحويل حالة الحقول/الحوارات الحساسة إلى `SavedStateHandle` أو `rememberSaveable`. |
| `BUG-47` | **P1** | `ThemeCatalogClassicGraphic.kt` + `ThemeCatalog3DImmersive.kt` | **31/50 ثيماً** تفشل في WCAG 1.4.11 (`border/input < 3.0`) مثل #2 (`1.24`), #9 (`1.24`), #4 (`1.26`)؛ **12/50** تفشل في `success/surface < 4.5`؛ **3/50** في `error/surface`؛ و**6/50** في `buttonFg/primary < 4.5` (`t45`, `REG-050`). | رفع تباين الحدود والحالات وألوان الأزرار وتفعيل فحص آلي صارم في `ThemeCatalogTest`. |
| `BUG-48` | **P2** | `QuestionEditDialog.kt:264,274,296-300` | يعرض `DEFAULT_ALLOWED_EXTENSIONS` ثابتة ولا يتيح تعديلها أو `minChoices/maxChoices/allowDecimal`؛ يعيد ضبط `importStatus = EXTRACTED` حتى على `Grid` غير المحول؛ وأزرار الحفظ/الإلغاء بلا `testTag`. | إضافة حقول التحرير والتحقق، حفظ تحذير `Grid`، وإضافة `Modifier.testTag`. |
| `BUG-49` | **P2** | `app/build.gradle.kts:87,108,109,126,130` + `strings.xml` + `AndroidManifest.xml:16,21` | تبعيات غير مستخدمة (`retrofit2`, `HttpLoggingInterceptor`, `firebase`, `coil`)؛ `strings.xml` من 22 سطراً فقط (نصوص عربية صلبة في Kotlin — `REG-042`)؛ واسم الثيم القالبي `@style/Theme.MyApplication`. | حذف التبعيات غير المستخدمة، نقل النصوص إلى `strings.xml`، وإعادة تسمية الستايل. |
| `BUG-50` | **P2** | `ShareUtils.kt:103,115` + ملفات Kotlin متضخمة + `backup_rules.xml` | فحص `uri.scheme == "https"` حساس لحالة الأحرف؛ `SimpleDateFormat` يعتمد `Locale.getDefault()`؛ ملفات متضخمة (`DesignStudioScreen.kt` 816 سطر، `FormHtmlRenderer.kt` 739، `NativeFormPreview.kt` 710، `FormStudioViewModel.kt` 689، `GoogleFormsParser.kt` 633)؛ و`backup_rules.xml` تستثني `DataStore` (مفيد أمنياً لكنه يتطلب تنبيهاً للمستخدم بإعادة إدخال `ADMIN_TOKEN` بعد الاستعادة). | استخدام `equals(..., ignoreCase = true)` و`Locale.US`/`Locale.ROOT`، تقسيم الملفات الضخمة لوحدات أصغر، وإضافة رسالة توضيحية عند الاستعادة. |

---

## القسم 4 — 60 تحسيناً عملياً مخصصاً للمشروع (`IMP-01`–`IMP-60`)

### أ) الخلفية والعقود (`backend/Code.gs`) — `IMP-01` إلى `IMP-12`
1. **`IMP-01` [P0]**: إصلاح `scaleMin || 1` ودعم `scaleMin = 0` في `Code.gs:874`.
2. **`IMP-02` [P0]**: إضافة `Number.isFinite(n)` لمنع قبول `Infinity`/`1e309` وتحويل الأرقام العربية-الهندية `٠-٩`.
3. **`IMP-03` [P0]**: إلزام وجود نص غير فارغ عند اختيار `__OTHER__` في `MULTIPLE_CHOICE` و`CHECKBOXES`.
4. **`IMP-04` [P0]**: إضافة `"JPEG"` إلى قائمة الامتدادات الافتراضية ومنع الملفات ذات الحجم `0` بايت.
5. **`IMP-05` [P1]**: فصل تحديث مخطط النموذج عن تغيير حالته كي لا تُعاد `PAUSED` إلى `PUBLISHED`.
6. **`IMP-06` [P1]**: استخدام ترقيم إصدارات رتيب (`maxRevision + 1`) بدلاً من عدّاد يسبب تصادم `v2.json`.
7. **`IMP-07` [P1]**: جعل `publishForm_` عملية ذرية بقفل `LockService` وتراجع كامل لصف `Registry` عند أي فشل.
8. **`IMP-08` [P1]**: إزالة تكرار `uploadTokens` عند احتساب `upload_count` وتحويل حد المعدل اليومي لمخزن دائم (Property/Sheet) بدلاً من TTL `21600s`.
9. **`IMP-09` [P1]**: تحديث `computeReachableQuestionIds_` لدعم تفرع `DROPDOWN` وحالة `'SUBMIT'`.
10. **`IMP-10` [P1]**: إصلاح `sanitizeCell_` بحيث لا يفسد الأرقام السالبة والهواتف، ويمنع التكرار بين الكتابة وCSV، ويشمل `\n`.
11. **`IMP-11` [P1]**: حساب حد حمولة `submitResponse` ببايتات UTF-8 الفعلية، وإصدار `formLoadedAt` موقّع من الخادم.
12. **`IMP-12` [P1]**: إضافة فهرسة/صفحة موحدة في `getFormStats_` وتحديث العمود 9 (`engine_version`) وتسجيل أخطاء `cleanupPendingUploads`.

### ب) محرك HTML والمشاهد والوصولية (`FormHtmlRenderer.kt` & `SceneRecipesJs.kt`) — `IMP-13` إلى `IMP-24`
13. **`IMP-13` [P0]**: استبدال `.fs-canvas { touch-action: none; }` بـ `pan-y` لإعادة التمرير الطبيعي على الهواتف.
14. **`IMP-14` [P0]**: إصلاح لوحات تباين `canvas` في ثيمات #28، #29، #36، #39 لتجاوز `4.5:1`.
15. **`IMP-15` [P0]**: تضمين أو توفير خطوط عربية صالحة فعلياً (أو `@font-face` مضبوط مع fallback نظامي سريع).
16. **`IMP-16` [P1]**: تمرير `sl` في `migrateTheme()` كي لا يظهر `undefined` داخل DOM.
17. **`IMP-17` [P1]**: إضافة `^...$` لتعبيرات `isValidCalendarDate` والتحقق من `0`-byte والامتدادات المزدوجة في العميل.
18. **`IMP-18` [P1]**: تحويل `.scale-btn` إلى `role="radiogroup"` مع `aria-checked` وتنقل بالأسهم وحساب لون النص المحدد ديناميكياً.
19. **`IMP-19` [P1]**: إخراج حقل نص `__OTHER__` خارج `<label>` الخاص بخيار radio/checkbox.
20. **`IMP-20` [P1]**: إضافة `accept` على `<input type="file">` وتحرير الملفات المستبدلة عبر `releaseUpload` مع معالجة الأخطاء.
21. **`IMP-21` [P1]**: استخدام `CSS.escape(q.id)` عند البحث عن العناصر وتوحيد منطق القفز لـ `DROPDOWN` و`'SUBMIT'`.
22. **`IMP-22` [P1]**: تنظيف مستمعات `window` (`pointerup`/`pointermove`) داخل `cleanups` لمنع تسريب الذاكرة.
23. **`IMP-23` [P1]**: إضافة `ResizeObserver` و`IntersectionObserver` لإيقاف الرسم خارج الشاشة وملاءمة تغيير الأبعاد.
24. **`IMP-24` [P2]**: توطين جميع النصوص (`جاري تحميل النموذج`، `Remove`، `تشغيل/إيقاف`) ورفع أهداف اللمس لـ `48px`.

### ج) استيراد Google Forms (`GoogleFormsParser.kt`) — `IMP-25` إلى `IMP-32`
25. **`IMP-25` [P0]**: ترقية `SHORT_ANSWER` ذي التحقق الرقمي إلى `QuestionType.NUMBER` مع حفظ `minNumber`/`maxNumber`.
26. **`IMP-26` [P1]**: توثيق العناصر بلا عنوان (صور/فيديو/عناوين فارغة) في `sourceImportReport.warnings`.
27. **`IMP-27` [P1]**: تحويل أهداف القفز `-3` إلى `'SUBMIT'` ومعالجة `-2` كمتابعة قسم افتراضية.
28. **`IMP-28` [P1]**: إضافة تمثيل حقيقي لسؤال `Grid/Matrix` أو توفير أداة تحويل تفاعلية إلى أسئلة متعددة قبل النشر.
29. **`IMP-29` [P1]**: دعم `DATE_TIME` الكامل لنوع 9 وتحويل `Rating` (نوع 18) إلى `LINEAR_SCALE` مع تحذير واضح لنوع 6.
30. **`IMP-30` [P1]**: تحليل جميع قواعد التحقق المتعددة (regex، contains، equal، whole number) بدلاً من القاعدة الأولى فقط.
31. **`IMP-31` [P1]**: إزالة `distinct()` من `parseDomFallback` حتى لا تُحذف أسئلة مكررة مقصودة.
32. **`IMP-32` [P2]**: إنشاء مجموعة Fixtures HTML مجهّلة لجميع أنواع أسئلة Google Forms لاختبار الانحدار المستمر.

### د) واجهة Android وإدارة الحالة والمحرر — `IMP-33` إلى `IMP-44`
33. **`IMP-33` [P0]**: استبدال الخطوط الثلاثة في `app/src/main/res/font/` بملفات TTF عربية حقيقية كاملة (`Cairo`, `IBM Plex Sans Arabic`).
34. **`IMP-34` [P0]**: إضافة عمود `lastPublishedAt` في Room لإصلاح شريط "المسودة أحدث من المنشور".
35. **`IMP-35` [P0]**: إضافة حارس ما قبل النشر (`PrePublishValidator`) يمنع الخيارات الفارغة/المكررة والمقياس المعكوس و`Grid` غير المحول والمراجع المعلقة.
36. **`IMP-36` [P1]**: فرض `scaleMin < scaleMax` وتمكين تحرير `allowedExtensions` و`minChoices/maxChoices/allowDecimal` داخل `QuestionEditDialog`.
37. **`IMP-37` [P1]**: عدم إعادة `importStatus = EXTRACTED` تلقائياً عند حفظ سؤال `Grid` لم يُعالج هيكله بعد.
38. **`IMP-38` [P1]**: استخدام `rememberSaveable` و`SavedStateHandle` لحماية مدخلات المستخدم عند التدوير.
39. **`IMP-39` [P1]**: استدعاء `clearHistory()` عند `createBlankForm` و`startImport` وإضافة debounce (500–800ms) لحفظ Room.
40. **`IMP-40` [P1]**: تنظيف مراجع `goToSectionId` المعلقة تلقائياً عند حذف قسم أو سؤال.
41. **`IMP-41` [P1]**: إضافة تأكيد قبل حذف مشروع منشور (مع خيار إيقافه سحابياً) وتأكيد قبل استبدال مشروع بنفس `formId`.
42. **`IMP-42` [P1]**: فرض حد حجم آمن عند `importProjectBackup` والتحقق من سلامة المخطط قبل الكتابة.
43. **`IMP-43` [P2]**: ربط كاش الرابط المختصر `is.gd` ببصمة `longUrl` الكاملة لتجنب عرض رابط قديم بعد تغيير `GAS_WEB_APP_URL`.
44. **`IMP-44` [P2]**: إضافة `Modifier.testTag` لجميع أزرار الحفظ والإلغاء ونقل جميع النصوص إلى `res/values/strings.xml`.

### هـ) الأمان والخصوصية والتوافق — `IMP-45` إلى `IMP-52`
45. **`IMP-45` [P1]**: رفض `rawQuery` و`rawFragment` داخل `UrlSecurity.validateAppsScriptUrl`.
46. **`IMP-46` [P1]**: ترميز `longUrl` عبر `URLEncoder.encode` وفحص `adminToken` محلياً قبل طلبات الإدارة في `AppsScriptClient`.
47. **`IMP-47` [P1]**: توحيد `BLOCKED_EXTENSIONS` بين `FormSchema.kt` و`backend/Code.gs` في مصدر حقيقة واحد.
48. **`IMP-48` [P1]**: تفعيل قواعد ProGuard/R8 المناسبة لـ Moshi وتشغيل اختبار دخان على APK Release مصغّر.
49. **`IMP-49` [P1]**: عرض رسالة واضحة بعد استعادة النسخ الاحتياطي بأن `ADMIN_TOKEN` يحتاج لإعادة إدخال بسبب استبعاد `DataStore` الأمني.
50. **`IMP-50` [P2]**: جعل فحص `uri.scheme` غير حساس لحالة الأحرف واستخدام `Locale.ROOT` في `SimpleDateFormat`.
51. **`IMP-51` [P1]**: ضبط تباين `border/input` (31 ثيماً)، `success/surface` (12 ثيماً)، `error/surface` (3)، و`btnFg/primary` (6) لبلوغ WCAG 2.2 AA/1.4.11.
52. **`IMP-52` [P2]**: استبدال اسم الثيم القالبي `@style/Theme.MyApplication` باسم التطبيق `Theme.FormStudio`.

### و) الهيكلة والأداء والبناء والاختبارات — `IMP-53` إلى `IMP-60`
53. **`IMP-53` [P2]**: حذف التبعيات غير المستخدمة (`retrofit2`, `HttpLoggingInterceptor`, `firebase`, `coil`) لتقليص حجم APK وزمن البناء.
54. **`IMP-54` [P2]**: تقسيم الملفات المتضخمة (`DesignStudioScreen`, `FormHtmlRenderer`, `NativeFormPreview`, `FormStudioViewModel`, `GoogleFormsParser`) إلى وحدات أصغر (< 400 سطر).
55. **`IMP-55` [P1]**: تحويل مجسات العيوب (`t36`, `t44`, `t45`, `t60`, `PROBE-BUG-01..10`) إلى تأكيدات نجاح صارمة فور إصلاح كل عيب لمنع الانتكاس.
56. **`IMP-56` [P1]**: إضافة فحص `cmap` آلي للخطوط وفحص تباين WCAG 2.2 لـ 50 ثيماً داخل GitHub Actions CI.
57. **`IMP-57` [P1]**: إضافة تشغيل `node --test backend/tests/code_gs.test.mjs` و`./gradlew :app:testDebugUnitTest` كخطوة إلزامية في `build-apk.yml`.
58. **`IMP-58` [P1]**: إعداد اختبارات Playwright مصغرة لناتج `FormHtmlRenderer` للتحقق الفعلي من لقطات الثيمات الـ 50 على `320px/360px/768px/1280px`.
59. **`IMP-59` [P1]**: تنفيذ جولة اختبار دخان موثّقة على جهاز API 24 حقيقي، Android حديث، وiPhone Safari (بما في ذلك متصفح WhatsApp/Facebook الداخلي).
60. **`IMP-60` [P1]**: توثيق نتيجة اختبار فعلي لحساب Google Apps Script حي (إنشاء Sheet/Drive، رفع 10MB، cleanup trigger، TalkBack، واستنفاد الحصة).
