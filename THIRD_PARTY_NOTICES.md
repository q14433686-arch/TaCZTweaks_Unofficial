# Third-party notices

## Original TaCZ Tweaks mod icon

- Project: <https://github.com/MUKSC/TaCZTweaks>
- Source revision: v2.14.2 (`74ba2412a6149a1d91788c3663497c4c81992983`)
- Upstream resource: <https://github.com/MUKSC/TaCZTweaks/blob/74ba2412a6149a1d91788c3663497c4c81992983/src/main/resources/icon.png>
- Modrinth icon source: <https://cdn.modrinth.com/data/H8peNuJG/0c9fcf0f40ec59d591b7cc17452c63a843df122e.png>
- Author: MUKSC
- License: GPL-3.0
- SHA-256: `c8591fdd552d0bbad05cd8a60136faf89d5e9fd6d0dab08eb96fa04439c6db9d`
- Use here: `src/main/resources/icon.png` (the mod icon distributed in the jar).

The icon is distributed as a resource of the GPL-3.0-licensed original project. The full
GPL-3.0 text is included as [`LICENSE`](LICENSE).

## Original TaCZ Tweaks example-pack audio

- Project: <https://github.com/MUKSC/TaCZTweaks>
- Version: v2.14.2 (`74ba2412`)
- Author: MUKSC
- License: GPL-3.0
- Use here: metal-impact and whizz `.ogg` fixtures under `tacz-tweaks-example-pack/assets/`.

The full GPL-3.0 text is included as [`LICENSE`](LICENSE).

## Vendored compile/runtime input jars

The following local jars are referenced from `libs/` to make this checkout build and test
against fixed Fabric 26.3 targets. **They are not committed to Git**; run
`python3 scripts/download_dependencies.py` to fetch and verify them. Their source URLs,
versions, checksums and release-jar inclusion status are pinned in
[`RESOURCE_IMPORT_MANIFEST.tsv`](RESOURCE_IMPORT_MANIFEST.tsv).

### TaCZ Refabricated Unofficial 1.2.0+fabric.26.3.R1-hotfix2

- File: `libs/TACZ-Refabricated-26.3-1.2.0+fabric.26.3.R1-hotfix2.jar`
- Project: <https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial>
- Release: <https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial/releases/tag/26.3_R1>
- License declared by its `fabric.mod.json`: `GPL3 / CC BY-NC-ND 4.0`
- SHA-256: `faa1ce770c184ee2a69ef901a9402f83ee81382372ede07222270fde3530620f`
- Use here: compile-only and test-runtime API/mixin target dependency. It is not nested into
  this project's published jar; users must install the TaCZ Refabricated mod separately.

### YetAnotherConfigLib 3.9.7+26.3-fabric

- File: `libs/yacl-fabric.jar`
- Project: <https://github.com/isXander/YetAnotherConfigLib>
- Modrinth file: <https://cdn.modrinth.com/data/1eAoo2KR/versions/s9SjoFu1/yet_another_config_lib_v3-3.9.7%2B26.3-fabric.jar>
- License declared by its `fabric.mod.json`: `LGPL-3.0-or-later`
- SHA-256: pending (`UNVERIFIED_PENDING_CI` in the manifest). Modrinth publishes only
  sha1 `e54d86dd4a78f95cd6ec0309d96fae01e661c00d` and a sha512; the first CI run records the
  sha256 via `scripts/download_dependencies.py --print-sha256`.
- Use here: runtime configuration library expected as a separate installed mod. It is not
  nested into this project's published jar.

## MixinExtras 0.5.4

- Project: <https://github.com/LlamaLad7/MixinExtras>
- Version/tag commit: `a6a2a42611341b1976b8b33b9a927ff5c84424ec`
- Author: LlamaLad7
- License: MIT
- Use here: `mixinextras-fabric` is embedded in the published mod jar.

Copyright (c) 2022-present LlamaLad7

Permission is hereby granted, free of charge, to any person obtaining a copy of this software
and associated documentation files (the "Software"), to deal in the Software without
restriction, including without limitation the rights to use, copy, modify, merge, publish,
distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the
Software is furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all copies or
substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED,
INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR
PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE
FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR
OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER
DEALINGS IN THE SOFTWARE.

## First Aid New 1.3.x shader compatibility copies

- Project: <https://github.com/maoruiQa/FIrst-Aid-New>
- Source snapshot: `8fc4dd579c02ba3d3b29b96b2d22a2e12c48a5c5`
- License: GPL-3.0 (compatible with this project's GPL-3.0 distribution)
- Modified files:
  - `assets/firstaid/shaders/post/pain_pulse_blur.fsh`
  - `assets/firstaid/shaders/post/saturation_boost.fsh`
- Modification: removed the unused `minecraft:dynamictransforms.glsl` import that refers to
  a uniform block absent from First Aid's post chains.

The full GPL-3.0 license is included in this repository as [`LICENSE`](LICENSE). These
compatibility copies are constrained to First Aid `>=1.3.0,<1.4.0`; they should be removed
once a supported upstream release contains the equivalent correction.
