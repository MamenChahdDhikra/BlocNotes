# BlocNotes

تطبيق ملاحظات احترافي لأندرويد مبني بـ **Kotlin + Jetpack Compose** معمارية **Bloc/MVI** (Unidirectional Data Flow).

## الميزات

- إنشاء / تعديل / حذف الملاحظات
- بحث فوري في العنوان والمحتوى
- تثبيت (Pin) وأرشفة (Archive) الملاحظات
- تصنيفات: Personal · Work · Study · Ideas
- 6 ألوان مخصصة لكل ملاحظة
- حفظ محلي دائم عبر **Room** (offline-first)
- واجهة Material 3 responsiveGrid
- طبقة مزامنة سحابية جاهزة للربط (`CloudSyncDataSource`)

## المعمارية (Bloc Pattern)

```
UI (Compose) ──Event──> Bloc ──reduce──> State ──> UI
                              │
                              └──> Repository ──> Room DB
```

- `NotesBloc` — يدير قائمة الملاحظات (بحث، تصنيف، أرشيف، pin، حذف)
- `EditorBloc` — يدير حالة محرر الملاحظة (مسودة، حفظ، حذف)
- `NotesReducer` / `EditorReducer` — دوال pure قابلة للاختبار
- `NoteRepository` — الواجهة الوحيدة للبيانات، Room

## التشغيل

```bash
./gradlew assembleDebug     # بناء APK
./gradlew testDebugUnitTest # تشغيل الاختبارات
```

المشروع يتطلب Android SDK (compileSdk 35) — يُقرأ المسار من `local.properties`.

## الاختبارات

7 اختبارات Unit تغطي:
- فلترة البحث والتصنيف والأرشيف
- ترتيب التثبيت والأحدث
- الـ Reducers
- تكامل الـ Bloc مع Repository (pin / delete / emission)

النتيجة: **7/7 ناجحة** — `app/build/reports/tests/testDebugUnitTest/index.html`
