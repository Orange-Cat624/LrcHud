# Third-Party Notices

LrcHud uses the following third-party components:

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

## Windows desktop companion (`tools/whisperjav-desktop`)

The following components are used by the optional Windows subtitle workshop. They are
installed and updated by the user; this repository does not bundle their source, binaries
or model weights.

### WhisperJAV 1.10.4

- Project: <https://github.com/meizhong986/WhisperJAV>
- Author: meizhong986 and WhisperJAV contributors
- Copyright: (c) 2023 meizhong986
- License: MIT License (verified from the installed 1.10.4 package metadata on 2026-12-17)
- How the desktop companion uses it: invokes the user's installed `whisperjav.exe` and
  `whisperjav-translate.exe` command-line programs for local Japanese speech recognition
  and translation.

### Systran/faster-whisper-large-v2 (model weights)

- Model: <https://huggingface.co/Systran/faster-whisper-large-v2>
- License: MIT (verified from the model metadata on 2026-12-17)
- Upstream: converted from OpenAI Whisper's large-v2 weights; thanks to the OpenAI
  Whisper, faster-whisper and CTranslate2 authors.
- How the desktop companion uses it: downloaded by WhisperJAV into the user's local
  Hugging Face cache on first transcription; not redistributed here.

### pywebview 6.2.1

- Project: <https://github.com/r0x0r/pywebview>
- Author: Roman Sirokov and contributors
- License: BSD-3-Clause
- How the desktop companion uses it: renders the local HTML/CSS/JS interface in a native
  Windows window. It is installed in the user's WhisperJAV Python environment and is
  not bundled in this repository.

Other libraries used by WhisperJAV (including PyTorch, torchaudio, CTranslate2,
faster-whisper and FFmpeg) are supplied with the user's WhisperJAV installation and
remain under their own licenses. See WhisperJAV's own LICENSE and NOTICES files for
details. The optional DeepSeek translation API is a service, not software bundled with
LrcHud. See [tools/whisperjav-desktop/CREDITS.md](tools/whisperjav-desktop/CREDITS.md)
for the desktop companion's acknowledgements.
