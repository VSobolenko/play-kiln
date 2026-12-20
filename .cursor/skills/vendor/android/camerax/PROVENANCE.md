# Provenance: camerax

- **Source owner:** `android` (Google / Android Developers)
- **Upstream repository:** https://github.com/android/skills
- **Branch:** `main`
- **Upstream path:** `camera/camerax/`
- **Fetch date:** 2026-12-12
- **Licence:** Apache License 2.0 (upstream `LICENSE.txt`, committed here verbatim as `LICENSE.txt`)
- **Upstream NOTICE:** none exists at the repository root (checked via the GitHub contents API on 2026-12-12), so none is carried here.

## Files vendored (verbatim, names unchanged)

```
SKILL.md
references/camera1-to-camerax.md
references/camera2-to-camerax.md
references/expert-blueprints.md
references/foldables.md
references/immutability.md
references/low-light.md
references/mlkit-spatial.md
references/modern-apis.md
references/testing.md
references/thermals.md
references/wear-os.md
references/xr.md
```

Every file was fetched from `https://raw.githubusercontent.com/android/skills/main/<upstream path>` and written byte-for-byte; each file's size matches the blob size reported by the GitHub tree API (`https://api.github.com/repos/android/skills/git/trees/d5cae7c7021555a3d63b9d08049e21865af06b3d?recursive=1`).

## How it applies to PlayKiln

The camera is a free, local device capability the factory may use as a slot's own core or as a `data_in` handoff (`.cursor/rules/app-depth.mdc` lists `ACTION_IMAGE_CAPTURE`, `TakePicture` and `ImageCapture` as `data_in` tokens, and `.cursor/rules/ideation-gate.mdc` permits using the phone fully). This skill is the upstream authority on CameraX: lifecycle binding, use cases, the Camera1/Camera2 migration paths, low-light and thermal handling, testing and foldable/XR layouts. A builder adding camera capture to a slot should follow it instead of hand-rolling a preview pipeline from memory. It is guidance only: it changes no gate, grants no permission, and every runtime permission a slot adds is still justified separately under `.cursor/rules/security-devsecops.mdc`.
