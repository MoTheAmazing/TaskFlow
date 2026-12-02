# TaskFlow
An Android todo app built in native Kotlin. 

Taskflow is a Kotlin based task planner designed for Android. It pairs a restrained Material 3 interface with local-first task storage and deterministic natural-language date recognition.

## GitHub Actions APK signing

Debug and release APKs built by the repository's GitHub Actions workflow use the same persistent CI signing key when the following repository Actions secrets are configured:

- `ANDROID_SIGNING_KEYSTORE_BASE64`: the CI keystore file encoded as a single-line Base64 value.
- `ANDROID_SIGNING_STORE_PASSWORD`: the keystore password.
- `ANDROID_SIGNING_KEY_ALIAS`: the alias of the signing key in the keystore.
- `ANDROID_SIGNING_KEY_PASSWORD`: the signing key password.

Create a dedicated keystore outside the repository and keep a protected backup. For example, run `keytool -genkeypair -v -keystore taskflow-ci-signing.jks -alias taskflow-ci -keyalg RSA -keysize 2048 -validity 10000` in a secure directory; enter and retain the passwords securely when prompted. Do not put the keystore in the repository. On Windows, the Base64 value can be sent directly to GitHub CLI without printing it:

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("C:\secure\path\taskflow-ci-signing.jks")) | gh secret set ANDROID_SIGNING_KEYSTORE_BASE64
```

In the repository, open **Settings > Secrets and variables > Actions > New repository secret** and add the three password/alias values above with the exact secret names shown. The keystore secret can also be added there by pasting the Base64 output from:

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("C:\secure\path\taskflow-ci-signing.jks"))
```

The workflow decodes the keystore only into the runner's temporary directory. If these secrets are absent, local builds and CI builds use the normal Gradle debug key; GitHub does not expose repository secrets to workflows triggered by fork pull requests. Such fork-build APKs therefore do not share the persistent CI signing identity.

The application ID remains `com.taskflow.app` and the current version code is `6`. Android requires both a matching application ID and signing certificate to install an APK as an update. Because previously published CI APKs used runner-generated keys, install the first APK signed with the persistent key after uninstalling an older CI APK once; subsequent APKs signed with this same keystore can update it without uninstalling. Keep the version code at least as high as the installed APK's version code to avoid Android's downgrade protection.
