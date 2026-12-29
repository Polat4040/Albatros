# Albatros40 feature migration plan

## Source-of-truth rule

1. Mola Plus is the base application.
2. Keep every Mola Plus feature that works correctly.
3. Identify missing or failing features before changing code.
4. Use the corresponding Albatros implementation only to repair or fill a verified gap.
5. Test each transferred feature and check that unrelated Mola Plus behavior still works.

## Available inputs and current inspection

- The Mola Plus compiled APK has now been uploaded and inspected.
- Its archive integrity passed; its embedded feature/release-note inventory is documented in [MOLA_PLUS_FEATURE_INVENTORY.md](MOLA_PLUS_FEATURE_INVENTORY.md).
- The current repository still contains the Android starter project, not the original Android Studio source project.
- A compiled APK is useful for inspection, but it is not a substitute for maintainable Kotlin/Java source.
- The Albatros compiled APK/source and original Mola Plus source project are not currently present in the active build workspace.

## Integration checklist

- [x] Inspect Mola Plus APK archive integrity, DEX count, asset inventory, build metadata, and embedded release notes.
- [ ] Decode and inspect Mola Plus package name, manifest, permissions, SDK requirements, and app components.
- [ ] Inventory screens, services, receivers, providers, assets, native libraries, and embedded SDKs in detail.
- [ ] Identify which features are missing or failing in the target Mola Plus build through device testing.
- [ ] Locate corresponding implementations in Albatros for verified gaps.
- [ ] Port only the required implementation and dependencies.
- [ ] Preserve Mola Plus branding-independent behavior and working features.
- [ ] Build the debug APK in GitHub Actions.
- [ ] Install and test the APK on a device.
- [ ] Record test results and known limitations.

## Build output

The workflow uploads a ZIP artifact named `Albatros40-debug-apk`. The ZIP contains the installable debug APK. The workflow artifact is a build output, not the Android source project.

## Honest status

The current Albatros40 starter app has not yet been merged with Mola Plus features. The inventory document is a preparation step, not a claim that feature migration or final APK delivery is complete.
