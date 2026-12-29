# Albatros40 build status

Last verified: 2026-12-29

## Repository and build pipeline
- Repository: Polat4040/Albatros
- Default branch: main
- GitHub Actions workflow: .github/workflows/android.yml
- Latest checked workflow run: 52547844088
- Run URL: https://github.com/Polat4040/Albatros/actions/runs/52547844088
- Head commit: eb4115884e5a988ee91bda9fe1daba5efe78220a
- Result: success
- Build task: :app:assembleDebug
- Verified steps: Gradle build, APK structure verification/checksum, artifact upload
- Artifact: Albatros40-debug-apk (ZIP containing app-debug.apk and checksum)
- Artifact ID: 18155593556
- Artifact expires: 2027-01-28T15:04:04Z
- Artifact archive digest: sha256:3115dbf92806a5618fdc4023d750eb67ddc5f2c0c2e37a57d9699e8ec6d6e376

## APK inspected
- Previously extracted APK size: 857,256 bytes
- Previously extracted APK SHA-256: 27b090bf7c9b632e1ed8ba062482a4e914035444dfd1627cb1a8d5119d7e4850
- Contains AndroidManifest.xml and DEX bytecode.
- This is the current starter/scaffold application. Its launcher activity displays the Albatros40 preparation screen.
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
The current repository contains the starter Android source project, not the original Mola Plus or Albatros Android source projects. The previously uploaded compiled APKs are not currently exposed as readable source files in this working session. A compiled APK can be inspected, but a safe, maintainable feature migration and rebuild needs the original Android Studio project/source (or the APK binaries made available for reverse-engineering, together with a suitable decompilation/build toolchain).

## Do not misrepresent the build
A successful GitHub Actions build confirms only that the starter project compiles and passes the configured archive-structure checks. It does not confirm that Mola Plus features have been migrated or that the resulting APK has been device-tested.
