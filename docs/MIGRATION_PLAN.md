# Albatros40 feature migration plan

## Source-of-truth rule

1. Mola Plus is the base application.
2. Keep every Mola Plus feature that works correctly.
3. Identify missing or failing features before changing code.
4. Use the corresponding Albatros implementation only to repair or fill a verified gap.
5. Test each transferred feature and check that unrelated Mola Plus behavior still works.

## Required inputs

The current repository contains the Android starter project, not the original source code for either compiled APK. A compiled APK is useful for inspection, but it is not a substitute for the original Android source project.

Before feature integration, make the Mola Plus APK (and Albatros APK if needed) available for inspection, and preferably add the original Android Studio source project if it exists.

## Integration checklist

- [ ] Inspect Mola Plus package name, manifest, permissions, SDK requirements, and app components.
- [ ] Inventory screens, services, receivers, providers, assets, native libraries, and embedded SDKs.
- [ ] Identify features that are missing or fail in Mola Plus.
- [ ] Locate corresponding implementations in Albatros.
- [ ] Port only the required implementation and dependencies.
- [ ] Preserve Mola Plus branding-independent behavior and working features.
- [ ] Build the debug APK in GitHub Actions.
- [ ] Install and test the APK on a device.
- [ ] Record test results and known limitations.

## Build output

The workflow uploads a ZIP artifact named `Albatros40-debug-apk`. The ZIP contains the installable debug APK. The workflow artifact is a build output, not the Android source project.
