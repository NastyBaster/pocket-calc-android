# Play Console answers, with the evidence for each

Everything here was checked against the built app, not against the description of
it. The two files that settle most of it are `app/src/main/AndroidManifest.xml`
and the merged manifest inside the release `.aab`.

## App content

**Privacy policy URL**
https://nastybaster.github.io/pocket-calc-android/privacy/

**App access**
"All functionality is available without special access." There is no login, no
account, no paid tier and no restricted area.

**Ads**
"No, my app does not contain ads." Evidence: the release dependency list is
Kotlin stdlib, Compose (ui, foundation, material3), activity-compose, core-ktx and
lifecycle-runtime-ktx. No ad SDK of any kind is present.

**Content rating questionnaire (IARC)**
Category: Utility / Productivity. Answers, all of them no:
- Violence, sexuality, nudity, language, controlled substances, gambling: no
- User-generated content, chat, sharing between users: no
- Location sharing, personal information sharing: no
- Digital purchases: no
- Unrestricted web access: no (the app has no browser and no internet permission)
Expected outcome: rated for everyone, 3+.

**Target audience**
Age 13 and over. Not because of the content (a calculator has none) but because
selecting an under-13 audience pulls the app into the Families policy programme,
which brings requirements this app does not need to meet.

**News app**: no. **Government app**: no. **Health**: no. **Financial features**:
no (it does arithmetic; it does not connect to a bank, hold money or advise).
**Data deletion request URL**: not applicable, there are no accounts and no data
to delete.

## Data safety

- Does your app collect or share any of the required user data types? **No.**
- Is all of the user data encrypted in transit? Not applicable: no data leaves
  the device.
- Do you provide a way for users to request that their data is deleted? Not
  applicable: nothing is stored on a server. The phone keeps three settings
  (theme, sound mode, full screen), which Android's own backup may restore after
  a reinstall.
- Evidence: the merged manifest has no `android.permission.INTERNET`, so the app
  cannot open a network connection at all. The release dependency list has no
  analytics, crash-reporting or advertising library. The app writes three values
  to its own private storage (`ThemeStore`, `SoundStore`, `FullScreenStore`), which Play does not count as collection
  because it never leaves the device.

One honest detail for the record: the built manifest does declare
`com.nastybaster.pocketcalc.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`. It is
declared by the Android support library, is a signature-level marker that keeps
other apps from sending this app broadcasts, grants no access to user data, and is
never shown to the user. It does not change any answer above.

## Store settings

- **App category**: Tools
- **Contact email**: rsn007@gmail.com (public on the listing)
- **Version**: versionName 8.38, versionCode 46
- **Signing**: the bundle has to be signed with the upload key, and the old
  sideloading key must not be used. `store/upload-key.md` has the steps. A build
  without `keystore.properties` comes out unsigned, and Play refuses it.
- **16 KB page size**: the app does carry native code, but not of its own: Compose
  ships `libandroidx.graphics.path.so` for four ABIs (arm64-v8a, armeabi-v7a,
  x86, x86_64). The requirement therefore applies, and it is met: `zipalign -c -P
  16 -v 4` on the release APK reports "Verification successful". Re-check on the
  uploaded build with the Console's pre-launch report, because the alignment of a
  library that comes from a dependency can change when the dependency updates.
