# KSeF official PDF visualization bundle

`ksef-fe-invoice-converter.umd.js` is a prebuilt, self-contained browser bundle of the official
Ministry of Finance invoice/UPO visualization library
[CIRFMF/ksef-pdf-generator](https://github.com/CIRFMF/ksef-pdf-generator) (package
`@akmf/ksef-fe-invoice-converter`, not published to npm). It bundles its own fonts (pdfmake
`vfs_fonts`), QR rendering and i18n, so it needs no network access at runtime.

It is executed inside a headless `WebView` (Android) / `WKWebView` (iOS) to reproduce the official
KSeF invoice layout. The exposed UMD global is `window["ksef-fe-invoice-converter"]`; the entry
point used by the app is `generateInvoice(file, { nrKSeF, qrCode }, "base64")`, which returns a
base64 PDF.

Desktop runs the same bundle in an embedded QuickJS engine (`JvmKsefWebPdfRenderer`). QuickJS has
no browser APIs and no `Intl`, so `jvmMain/resources/ksefpdf/quickjs-env.js` provides the subset
the bundle uses. After upgrading, run `./gradlew :shared:jvmTest`: the desktop tests render the
official sample invoice and fail if the new version needs an API the environment does not cover.

## Regenerating / upgrading

The bundle is licensed under the MIT/ISC terms in `LICENSE`. To update to a newer library version:

```bash
# the package is not published to npm; build it from the release tag
git clone --branch <tag> https://github.com/CIRFMF/ksef-pdf-generator
cd ksef-pdf-generator
npm ci
npm run build
# copy dist/ksef-fe-invoice-converter.umd.cjs over this file (renamed to *.umd.js)
```

Current pinned version: **1.1.48**.
