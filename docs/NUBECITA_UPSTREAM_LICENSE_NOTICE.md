# NUBECITA Native — upstream licensing notice

This repository's CI builds and embeds the title-specific ARM64 host from
[Lixmodz/Nube-native](https://github.com/Lixmodz/Nube-native), pinned at
`663e598b3c9381410eae6ba66be1afe7dbf587ce`.

## Effective license

The upstream Android host contains GPL-3.0-or-later components, including the
compute mesh-draw emulation described by upstream `android/NOTICE.md`.
Consequently, the combined host/APK artifact must be treated as
**GPL-3.0-or-later**. Disabling LSFG does not make the resulting host MIT-only:
other GPL components remain present. This notice is not a substitute for the
complete GPL text or corresponding source.

The CI configuration explicitly sets `-DNX_LSFG=OFF` to omit the optional
Lossless Scaling frame-generation sources. This narrows the included code but
does not change the effective GPL licensing stated above.

## Corresponding source and notices

The exact upstream source used for the native host is available at the pinned
revision above. The build must retain upstream's notices and GPL texts,
including the license files identified by upstream `android/NOTICE.md`.
When redistributing APKs, provide the complete corresponding source for the
combined GPL work, build scripts/configuration and applicable notices in
accordance with GPL-3.0-or-later; do not distribute a binary-only release.

The host is currently built from upstream source in CI, rather than copied as
an opaque prebuilt. A future release pipeline should attach a source archive
at the same pinned revision and a license inventory alongside the APK.

## Scope

This is a compliance disclosure for the upstream host dependency, not a claim
that every dependency in the whole Android application has been exhaustively
audited. Review third-party notices again whenever the pinned upstream
revision changes.
