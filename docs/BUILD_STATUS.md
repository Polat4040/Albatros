# Albatros40 build status

Last verified: 2026-12-29

## Repository and build pipeline
- Repository: Polat4040/Albatros
- Default branch: main
- GitHub Actions workflow: .github/workflows/android.yml
- Latest checked workflow run: 52548187674 (run #17)
- Run URL: https://github.com/Polat4040/Albatros/actions/runs/52548187674
- Head commit: dcd915443e96d59a9a9acd50f9cb6cf640d75ab5
- Result: success
- Build task: :app:assembleDebug
- Verified steps: checkout, JDK 17 setup, Gradle setup, debug APK build, APK structure verification/checksum, artifact upload
- Artifact: Albatros40-debug-apk (ZIP containing app-debug.apk and checksum)
- Artifact ID: 18156291109
- Artifact size: 850,015 bytes
- Artifact expires: 2027-01-28T15:05:44Z
- Artifact archive digest: sha256:921f92a23d801820195dff84424ef853cbdcd2fa689f9d83cd9fd43d393ac2a7

## APK inspected
- Previously extracted APK size: 857,256 bytes
- Previously extracted APK SHA-256: 27b090bf7c9b632e1ed8ba062482a4e914035444dfd1627cb1a8d5119d7e4850
- Contains AndroidManifest.xml and DEX bytecode.
- Current launcher activity is still the Albatros40 preparation/placeholder screen.
- This APK is not yet the merged Mola Plus application.
- The artifact archive digest above is for the uploaded ZIP artifact, not the APK file hash.

## Source recovery investigation
- The linked GitHub account exposes only the new Albatros repository.
- Public searches for the old repository names Albatrosates and Polat980 returned no matches.
- Two similarly named public repositories, yazilimvar-design/mola-plus and nakkohen34-hash/mola-plus, were inspected. Both README files link to the same unavailable moris545454/mola-plus release page; searches did not locate Android source code in either repository. Neither is confirmed as a source mirror.
- No recovered source or verified APK download was found in these leads.

## Migration rule
- Mola Plus remains the base application.
- Preserve all Mola Plus features that work.
- Use Albatros only to replace a feature that is confirmed missing or failing in Mola Plus.
- Verify each migrated feature and check that unrelated working behavior remains intact.

## Blocking input
The current repository contains the starter Android source project, not the original Mola Plus or Albatros Android source projects. The previously uploaded compiled APKs are not currently exposed as readable source files in this working session. A safe, maintainable feature migration needs the original Android Studio source project, or accessible APK binaries together with a suitable decompilation/build toolchain.

## Do not misrepresent the build
A successful GitHub Actions build confirms only that the starter project compiles and passes the configured archive-structure checks. It does not confirm that Mola Plus features have been migrated or that the resulting APK has been device-tested.
