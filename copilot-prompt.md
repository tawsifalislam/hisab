# হিসাব — Codespace-এ Copilot-কে দেওয়ার প্রম্পট

Codespace খুলে Copilot চ্যাটে নিচের লেখাটা হুবহু পেস্ট করবেন।

---

Read Hisab-Plan.md in this repo and build the complete Hisab Android app exactly as specified in that plan. Do not add features that are not in the plan.

- Language: Kotlin, Jetpack Compose + Material 3, Navigation Compose, Room, WorkManager. Gradle 8.7, AGP 8.5.2.
- Package: com.hisab.app. Version 1.0 (versionCode 1), minSdk 24, targetSdk 34.
- All UI text in Bengali, amounts in ৳, dates in Bengali format. Offline-first — all data in Room on the phone, no server, no account, no network code except Android SpeechRecognizer for Bengali voice entry (bn-BD).
- Brand colours: dark teal #00393A, bright teal #26DBC8, gold #C9A227, cream #FAF6EC.
- Launcher icon: assets/hisab-logo-teal.webp. Splash / About screen: assets/wordmark-teal.png.
- Build in this Codespace with JDK 21 + Android SDK 34. Set up the SDK first if it is not installed.
- Build in this order: (1) Room data layer — Customer, LedgerEntry, Sale, Expense, Supplier, CashSession, HalkhataEvent, Settings, with DAO + Repository, one ViewModel per screen; (2) all 15 screens/features from the plan, every button working for real, no placeholder or fake screens; (3) run ./gradlew assembleDebug and fix every error until the build succeeds.
- Rules from the plan: no hardcoded secrets or API keys; total baki = all BAKI − all JOMA with running balance after every entry; confirmation screen is mandatory before saving a voice entry; Bengali spelling must be correct.

When the build succeeds, tell me the APK path (app/build/outputs/apk/debug/app-debug.apk).

---

## ধাপ (বাংলায়)

১. github.com/tawsifalislam/hisab খুলুন (tawsifalislam অ্যাকাউন্টে সাইন-ইন থাকতে হবে — রেপো Private)।
২. সবুজ **Code** বাটন → **Codespaces** ট্যাব → **Create codespace on main**।
৩. Codespace চালু হলে Copilot চ্যাট খুলে উপরের প্রম্পটটা পেস্ট করুন।
৪. কোড শেষ হলে টার্মিনালে চালান: `./gradlew assembleDebug`
৫. APK পাবেন: `app/build/outputs/apk/debug/app-debug.apk` — ডাউনলোড করে ফোনে ইনস্টল করুন।

নোট: PDF Customizer-এর APK-ও একইভাবে Codespaces-এ (JDK 21 + Android SDK 34, Gradle) বানানো হয়েছিল, তাই এই পথটা পরীক্ষিত। প্রথম বিল্ডে SDK বসাতে একটু সময় লাগতে পারে — Copilot-কে বললেই ও সেটা করে দেবে।

---

## Hisab v2.4-debug — ভয়েস হিসাব নিশ্চিতকরণ ডায়ালগ

- Dashboard এবং কাস্টমার-লিস্টের ভয়েস ডায়ালগের কার্ড ওপরের দিকে স্থির থাকবে; IME padding বা keyboard height-এর ওপর অবস্থান/আকার নির্ভর করবে না।
- ছোট স্ক্রিনে ক্ষেত্রগুলো কার্ডের ভেতরে স্ক্রল করবে; amount-এর decimal keyboard অপরিবর্তিত থাকবে।
- সংরক্ষণ বাটনের এক-লাইনের লেবেল: “সংরক্ষণ করুন”।
- সংস্করণ: `versionCode 24`, `versionName 2.4-debug`; একই debug signing key-তে APK তৈরি।
