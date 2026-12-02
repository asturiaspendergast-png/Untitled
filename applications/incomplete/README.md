# Left behind until complete

These surfaces have real code or data, but they do not meet the approval gate for the surface they claim. They stay in their canonical locations and are **not** approved for migration.

| Slot | Surface | Canonical source | Why it is still here |
|---|---|---|---|
| [`linux-os/`](linux-os/APP.md) | Linux OS image | [`linux/`](../../linux) | Recipes pass, but no ISO was built or booted; no app launched in a Linux session |
| [`android-host/`](android-host/APP.md) | Android read-only host | [`android_host/`](../../android_host) | No JDK/SDK/APK; no device or emulator run |
| [`dictionary-pack/`](dictionary-pack/APP.md) | Offline visual dictionary pilot | [`dictionary_pack/`](../../dictionary_pack) | Provenance check fails; five-headword pilot, not a complete dictionary |

## Rule

Do not move an incomplete entry into `approved/` because the code looks finished. An incomplete entry becomes approved only when its `APP.md` exit criteria pass and the registry evidence changes from a blocker to a passing check. The implementation stays canonical in the meantime.

## What is not a blocker

Some limits are deliberately carried rather than fixed: StitchRIP’s documented terminal gaps, QAZ’s authored-not-reviewed content, and Vera’s single-bone fingers. Those are listed under approved entries because they are known product boundaries, not unresolved verification of the approved surface. The distinction is recorded per app, not guessed from a folder name.
