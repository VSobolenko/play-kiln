---
name: camerax-mlkit-qr-scan
description: Add or review QR/barcode scanning with CameraX and ML Kit. Use when a slot needs to read a printed label, a QR code or a barcode, and must work offline on a clean install.
---

# CameraX + ML Kit barcode scanning

One camera path, one bundled model. The failure this skill exists to prevent is a scanner that
works on the developer's phone and fails on a fresh install with no network.

## Dependencies

```toml
androidx-camera-core     = { module = "androidx.camera:camera-core",     version.ref = "cameraX" }
androidx-camera-camera2  = { module = "androidx.camera:camera-camera2",  version.ref = "cameraX" }
androidx-camera-lifecycle = { module = "androidx.camera:camera-lifecycle", version.ref = "cameraX" }
androidx-camera-view    = { module = "androidx.camera:camera-view",      version.ref = "cameraX" }
mlkit-barcode-scanning  = { module = "com.google.mlkit:barcode-scanning", version.ref = "mlkitBarcode" }
```

- Use **`com.google.mlkit:barcode-scanning`** (the BUNDLED model): the model ships inside the APK and
  decodes with no network and no Play-services download.
- **Never** `play-services-mlkit-barcode-scanning`: it downloads its model on first use, so it fails
  offline and on a clean install. Search the slot for it: it must appear nowhere.
- Pin the latest stable of both (`.cursor/rules/dependency-freshness.mdc`).

## Manifest

```xml
<uses-permission android:name="android.permission.CAMERA" />
<uses-feature android:name="android.hardware.camera" android:required="false" />
```

`required="false"` so a device without a camera can still install the app and use the manual entry
path. No runtime permission beyond `CAMERA`; the scanner is the only reason for it.

## Permission: rationale and denial path

- Ask with `ActivityResultContracts.RequestPermission()` at the moment the user opens the scanner,
  not at launch.
- Show a rationale before or beside the system dialog, and on denial a real path: a message plus a
  manual-entry field or a button to app settings. A scanner screen that is a dead end when the
  permission is refused is a defect.
- Never loop the request. One ask, one explanation, one route to settings.

## The pipeline

- `PreviewView` in Compose via `AndroidView`, bound with `ProcessCameraProvider`.
- Two use cases on one camera: `Preview` (what the user sees) and `ImageAnalysis` (what decodes).
  `ImageCapture` is not needed for scanning.
- Resolve dependencies with `cameraProvider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)`.
- `ImageAnalysis` with a single executor and `STRATEGY_KEEP_ONLY_LATEST`, so a slow frame never
  queues behind newer ones.
- In the analyzer: convert with `InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)`
  - the rotation is what makes a portrait-held phone decode at all - feed the scanner, then
  **always** `imageProxy.close()` (in the callback, or the camera stalls after a few frames).

## The scanner

```kotlin
val scanner = BarcodeScanning.getClient(
    BarcodeScannerOptions.Builder()
        .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
        .build(),
)
scanner.process(image)
    .addOnSuccessListener { barcodes -> barcodes.firstOrNull()?.rawValue?.let(::onDecoded) }
    .addOnFailureListener { ... }
    .addOnCompleteListener { imageProxy.close() }
```

- Restrict formats to the ones the app actually prints; a permissive scanner reads a random code on a
  background poster.
- Debounce: one decoded value fires the handler once, and the scan loop pauses while the result is
  handled.
- **Close the scanner** (`scanner.close()`) and unbind the camera when the screen leaves composition
  (`DisposableEffect`), or the camera stays open behind the next screen and the client leaks.

## Done criterion (it must be able to fail)

On the attached device, with a **clean install** and **airplane mode on**:

1. Print (or display on another screen) a label the app itself encodes.
2. Open the scanner, grant the camera, and scan it - the value arrives.
3. Deny the permission on a fresh install - the screen explains and offers the manual path.
4. `rg "play-services-mlkit-barcode-scanning" apps/<slot>` returns nothing.

A scan that only worked with Wi-Fi on is the network model, not this one.
