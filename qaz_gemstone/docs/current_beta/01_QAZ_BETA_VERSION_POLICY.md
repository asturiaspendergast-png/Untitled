# QAZ GEMSTONE — Canonical Beta Version Policy (`Beta_Version 1.0` / `versionCode = 21`)

## 1. Single Canonical Version Source (`/config/qaz-version.properties`)

All active release version values derive from `/config/qaz-version.properties`:

```properties
beta.channel=Beta
beta.releaseOrdinal=100
android.versionCode=21
```

## 2. Deterministic Integer Ordinal Progression

Version labels use integer arithmetic (`major = ordinal / 100`, `minor = ordinal % 100`) and never floating-point math:

| `beta.releaseOrdinal` | Formatted `versionName` | Monotonic `android.versionCode` |
|---|---|---|
| `100` | `Beta_Version 1.0` | `21` |
| `101` | `Beta_Version 1.01` | `22` |
| `102` | `Beta_Version 1.02` | `23` |
| `110` | `Beta_Version 1.10` | `31` |
| `199` | `Beta_Version 1.99` | `120` |
| `200` | `Beta_Version 2.0` | `121` |

## 3. Immutable Identity & Historical Preservation Rules

- `applicationId = "com.aistudio.qazgemstone.kxmpzq"` and `namespace = "com.example"` are immutable.
- `android.versionCode` is strictly monotonic above Play Console version `20` and never resets to `1`.
- Historical roadmaps and release records under `docs/old_version_records/` are preserved unchanged for backtracking.
