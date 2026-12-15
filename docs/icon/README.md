# App icon source

The launcher icon uses the user-provided “橘猫听歌入睡” artwork.

- `orange-cat-icon.svg`: rounded-square version, 1024 × 1024.
- `orange-cat-icon-square.svg`: full-bleed square version used as the source for the Android adaptive foreground.

Generated Android resources:

- `drawable-*/ic_launcher_foreground.png`: 108 dp layer with the artwork scaled to 84 dp and centered.
- `drawable/ic_launcher_background.xml`: cream gradient for the adaptive background layer.
- `mipmap-*/ic_launcher.webp` and `ic_launcher_round.webp`: legacy launcher icons.
- `mipmap-anydpi-v26/ic_launcher*.xml`: adaptive icon definitions.

Additional design notes and preview boards from the original asset pack remain outside the repository in the workspace `UI素材` folder.
