# Source file 03: `app/src/main/AndroidManifest.xml`

- **Project version:** 0.3.2-preview
- **Original relative path:** `app/src/main/AndroidManifest.xml`
- **Source type:** `xml`
- **Integrity note:** Code below is copied from the supplied v0.3.2-preview project archive without functional edits.

## Complete file contents

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <application
        android:allowBackup="false"
        android:icon="@mipmap/ic_launcher"
        android:label="QAZ GEMSTONE"
        android:roundIcon="@mipmap/ic_launcher_round"
        android:supportsRtl="true"
        android:theme="@style/Theme.QAZGemstone">
        <activity
            android:name="org.qaz.gemstone.app.MainActivity"
            android:exported="true"
            android:windowSoftInputMode="adjustResize">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
```

---

**End of source file.** Preserve the original path when restoring this file into the Android project.
