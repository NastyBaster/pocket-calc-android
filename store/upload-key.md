# The upload key, step by step

Play App Signing needs two keys, and only one of them is yours to make:

- **the app signing key** is made by Google, kept by Google, and never exists on
  your machine. If it is lost, Play can replace it.
- **the upload key** is made by you, on your machine. It proves to Play that the
  bundle came from you. Play checks it, then re-signs the app with its own key.

So the key you are about to make is the upload key. It is not the key that ends up
signing the app people install, and it is not the key the sideloaded APKs used
before now. That is the whole reason for making a new one.

Nothing below is generated for you. You make the key, you hold the passwords, and
nothing leaves your machine until you upload a bundle yourself.

## 1. Make the key in Android Studio

1. Open the project in Android Studio: **File > Open**, pick the folder with
   `settings.gradle.kts` in it.
2. **Build > Generate Signed App Bundle or APK...**
3. Choose **Android App Bundle**, then **Next**.
4. Next to *Key store path*, click **Create new...**.
5. Fill it in exactly like this:
   - **Key store path**: `~/keystores/pocket-calc-upload.jks` (any folder that is
     not inside this project; `~/keystores` is a good home for it)
   - **Password**: a long one. Write it down before you type it.
   - **Alias**: `pocket-calc`
   - **Key password**: the same long one is fine
   - **Validity (years)**: 25
   - **Certificate**: put your name in *First and Last Name* and leave the rest
     empty. This is only shown inside the certificate; it is not your store
     listing.
6. **OK**, then **Next**.
7. Tick **release**, leave both signature versions ticked, and click **Finish**.

You now have a `.jks` file and a signed `.aab` in
`app/build/outputs/bundle/release/`. Keep the `.jks`; do not delete it when the
build folder is cleaned.

If you prefer the command line, this makes the same key:

```
keytool -genkeypair -v \
  -keystore ~/keystores/pocket-calc-upload.jks \
  -alias pocket-calc \
  -keyalg RSA -keysize 4096 -validity 9125
```

## 2. Store three things, in two places

| What | Where |
| --- | --- |
| `pocket-calc-upload.jks` | the folder above, plus a copy in cloud storage you control |
| the keystore password | a password manager, and on paper somewhere safe |
| the alias `pocket-calc` and the key password | the same password manager entry |

Lose all copies of the `.jks` and Play can still be asked for a new upload key
(Play Console: **Setup > App signing > Request upload key reset**), so this is not
the catastrophe it is with a self-signed key. But it is a support round trip of a
few days, and until it is done you cannot ship an update. Copy the file.

Never commit the `.jks` and never put its password in this repository. The
`.gitignore` already refuses both.

## 3. Point the build at it

Create `keystore.properties` in the project folder (it is in `.gitignore`, so it
stays on your machine):

```
storeFile=/home/YOU/keystores/pocket-calc-upload.jks
storePassword=the-keystore-password
keyAlias=pocket-calc
keyPassword=the-key-password
```

`app/build.gradle.kts` reads that file, so from then on:

```
./gradlew bundleRelease
```

produces a signed bundle at `app/build/outputs/bundle/release/app-release.aab`.
Without the file the bundle still builds, but it comes out unsigned and Play
refuses it.

## 4. First upload

1. Play Console > **Create app**: name, default language, "App", "Free".
2. **Testing > Internal testing > Create new release**, upload the `.aab`.
3. Play asks once whether you want Play App Signing. For a new app it is the only
   option: accept it. That is the moment Google makes the app signing key, and the
   key you just made becomes the upload key.
4. Every upload after that is signed with the same upload key.

Do not upload anything until the listing and the console answers are final.
