# Third-Party Notices

LrcHud includes the following third-party components:

## juniversalchardet 2.5.2

- Project: <https://github.com/albfernandez/juniversalchardet>
- Maven coordinates: `com.github.albfernandez:juniversalchardet:2.5.2`
- Copyright: Alberto Fernández and contributors; based on Mozilla Universal Charset Detector
- License: tri-licensed under Mozilla Public License 1.1, GNU General Public License 3.0, or GNU Lesser General Public License 3.0
- How LrcHud uses it: under the GNU General Public License 3.0 option, for detecting legacy file encodings

LrcHud's own license is GPL-3.0-only; the full GPLv3 text is in [LICENSE](LICENSE).

## androidx.recyclerview 1.4.0

- Project: <https://developer.android.com/jetpack/androidx/releases/recyclerview>
- Maven coordinates: `androidx.recyclerview:recyclerview:1.4.0`
- Copyright: The Android Open Source Project
- License: Apache License 2.0
- How LrcHud uses it: displays the scrollable lyric list inside the floating subtitle window

The remaining AndroidX and Kotlin dependencies are used as libraries under their
respective licenses; their full license texts are available from their upstream
projects.

## LXGW WenKai Lite

- Project: <https://github.com/lxgw/LxgwWenKai-Lite>
- Bundled file: `LXGWWenKaiLite-Regular.ttf`, version 1.522
- Bundled at: `app/src/main/res/font/lxgw_wenkai_lite_regular.ttf`
- Copyright: 2021–2026 LXGW; 2020 The Klee Project Authors
- License: SIL Open Font License 1.1; the complete notice and license text is in
  [docs/licenses/LXGW-WenKai-Lite-OFL.txt](docs/licenses/LXGW-WenKai-Lite-OFL.txt)
- How LrcHud uses it: an optional bundled subtitle typeface in the floating window;
  it is not modified and is not sold separately

The optional Windows desktop companion, **LrcPress** (幕读字幕工坊), is maintained in a
separate repository: <https://github.com/Orange-Cat624/LrcPress>.
It has its own README, credits and third-party notices. It is not part of the
Android application and its dependencies are not bundled in this repository.
