# Screenshot Overhaul

![Fabric](https://img.shields.io/badge/Loader-Fabric-blue)
![NeoForge](https://img.shields.io/badge/Loader-NeoForge-orange)
![Environment: Client](https://img.shields.io/badge/Environment-Client-red)
![License: MIT](https://img.shields.io/badge/License-MIT-yellow)

Improve Minecraft screenshots with a built-in gallery, metadata, custom names, previews, panoramas, and map
integrations.

---

## Features

- Built-in screenshot gallery available from the title screen and pause menu.
- Full-screen screenshot viewer with navigation, delete, and copy actions.
- Search, sorting, and favorites filtering in the gallery.
- Persistent favorites and an option to hide specific screenshots from compatible maps.
- PNG metadata added to screenshots: position, dimension, biome, seed, world, server, version, resource packs, shader,
  and timestamp.
- Metadata editing directly from the gallery.
- Recycle bin for deleted screenshots and panoramas: restore them, delete them permanently, or empty it.
- Configurable screenshot directory, with support for subfolders.
- Custom screenshot file names using tokens (`<datetime>`, `<worldname>`, `<shader>`, etc.).
- Animated screenshot preview after capture.
- Options to hide the HUD, chat, or hand only while taking a screenshot.
- Optional automatic screenshot capture when an advancement is unlocked.
- Panorama capture with a dedicated keybind.
- Panorama gallery and support for using a captured panorama as the title screen background.
- Optional integration with Xaero's World Map and JourneyMap to display screenshots on the map.
- Iris compatibility to save the active shader in metadata and file-name tokens.
- Fabric and NeoForge support.

---

## Installation

1. Install Minecraft `26.1` with Fabric or NeoForge.
2. Install the dependencies for your loader:
    - Fabric: Fabric Loader, Fabric API.
    - NeoForge: NeoForge.
3. Download the Screenshot Overhaul `.jar` file.
    - [Modrinth](https://modrinth.com/project/screenshot-overhaul)
    - [CurseForge](https://www.curseforge.com/minecraft/mc-mods/screenshot-overhaul)
4. Place the `.jar` file in your `.minecraft/mods/` folder.
5. Launch the game once to generate the configuration file.

This is a client-side mod: it must be installed on the client, not on a dedicated server.

---

## Quick Usage

- Open the screenshot gallery from the title screen or pause menu.
- Press `F9` to take a panorama screenshot.
- Use the `Change panorama` button on the title screen to choose a captured panorama as the background.
- Open the settings from the gallery, through Mod Menu on Fabric, or from NeoForge's mod configuration screen.

---

## Configuration

The configuration file is created automatically on first launch: `.minecraft/config/screenshot_overhaul.json`.

### General

| Option                                 | Type    | Default | Description                                                               |
|----------------------------------------|---------|:-------:|---------------------------------------------------------------------------|
| `title_screen_button_style`            | Enum    | `ICON`  | Style of the mod's button on the title screen. Values: `ICON`, `CLASSIC`. |
| `pause_screen_button_style`            | Enum    | `ICON`  | Style of the mod's button on the pause screen. Values: `ICON`, `CLASSIC`. |
| `show_screenshots_on_xaeros_world_map` | Boolean | `true`  | Shows screenshots on Xaero's World Map if the mod is installed.           |
| `show_screenshots_on_journey_map`      | Boolean | `true`  | Shows screenshots on JourneyMap if the mod is installed.                  |

### Recycle bin

| Option            | Type    |           Default           | Description                                                                                       |
|-------------------|---------|:---------------------------:|---------------------------------------------------------------------------------------------------|
| `use_recycle_bin` | Boolean |           `true`            | Moves deleted screenshots and panoramas to the recycle bin instead of permanently deleting them.  |
| `recycle_bin_dir` | Path    | empty (next to screenshots) | Recycle bin directory. If the screenshots directory is a symbolic link, it is next to its target. |

### Screenshot

| Option                           | Type    |    Default     | Description                                                                                                                        |
|----------------------------------|---------|:--------------:|------------------------------------------------------------------------------------------------------------------------------------|
| `screenshots_file_name`          | String  |  `<datetime>`  | Pattern used to name screenshots. Can include tokens and subfolders.                                                               |
| `screenshots_dir`                | Path    | `screenshots`  | Directory where screenshots are saved.                                                                                             |
| `use_custom_resolution`          | Boolean |    `false`     | Takes screenshots at `screenshot_resolution` instead of the window size. Only applies in a world.                                  |
| `screenshot_resolution`          | Object  |  2560 × 1440   | `width` and `height` of the screenshots, in pixels, when `use_custom_resolution` is enabled. Each clamped between `1` and `16384`. |
| `show_chat_message`              | Boolean |     `true`     | Shows the Minecraft chat message after taking a screenshot.                                                                        |
| `show_preview`                   | Boolean |     `true`     | Shows an animated preview after taking a screenshot.                                                                               |
| `preview_placement`              | Enum    | `BOTTOM_RIGHT` | Corner where the preview is shown. Values: `TOP_LEFT`, `TOP_RIGHT`, `BOTTOM_RIGHT`, `BOTTOM_LEFT`.                                 |
| `screenshot_sound`               | Boolean |    `false`     | Plays a shutter sound when taking a screenshot or a panorama.                                                                      |
| `screenshot_flash`               | Boolean |    `false`     | Shows a white flash on the screen after taking a screenshot.                                                                       |
| `hide_hud_on_screenshot`         | Boolean |    `false`     | Hides the HUD while taking a screenshot.                                                                                           |
| `hide_chat_on_screenshot`        | Boolean |    `false`     | Hides the chat while taking a screenshot. Disabled when `hide_hud_on_screenshot` is enabled.                                       |
| `hide_hand_on_screenshot`        | Boolean |    `false`     | Hides the player's hand while taking a screenshot.                                                                                 |
| `grab_screenshot_on_advancement` | Boolean |    `false`     | Automatically takes a screenshot when an advancement is unlocked.                                                                  |
| `advancement_screenshot_delay`   | Integer |      `20`      | Delay before taking an advancement screenshot, in ticks. Clamped between `0` and `100`.                                            |
| `use_advancement_file_name`      | Boolean |    `false`     | Uses `advancement_file_name` instead of `screenshots_file_name` for advancement screenshots.                                       |
| `advancement_file_name`          | String  |  `<datetime>`  | Pattern used to name advancement screenshots. Can include tokens and subfolders.                                                   |

### Panorama

| Option                      | Type    |        Default        | Description                                                                    |
|-----------------------------|---------|:---------------------:|--------------------------------------------------------------------------------|
| `panorama_folder_name`      | String  | `panorama_<datetime>` | Pattern used to name panorama folders.                                         |
| `panorama_resolution`       | Integer |        `1024`         | Resolution in pixels for each panorama face. Clamped between `256` and `4096`. |
| `rotation_speed`            | Integer |         `10`          | Title screen panorama rotation speed. Clamped between `0` and `100`.           |
| `rotation_direction`        | Enum    |       `TO_LEFT`       | Panorama rotation direction. Values: `TO_LEFT`, `TO_RIGHT`.                    |
| `vertical_angle`            | Integer |         `10`          | Panorama vertical angle. Clamped between `-180` and `180`.                     |
| `starting_horizontal_angle` | Integer |          `0`          | Initial panorama horizontal angle. Clamped between `0` and `360`.              |

### UI-Saved Data

These values are saved by the mod but are not primary gameplay options.

| Option                   | Type           |   Default   | Description                                             |
|--------------------------|----------------|:-----------:|---------------------------------------------------------|
| `screenshot_sort_order`  | Enum           | `DATE_DESC` | Saved sort order for the screenshot gallery.            |
| `panorama_sort_order`    | Enum           | `DATE_DESC` | Saved sort order for the panorama gallery.              |
| `recycle_bin_sort_order` | Enum           | `DATE_DESC` | Saved sort order for the recycle bin.                   |
| `selected_panorama_uuid` | UUID or `null` |   `null`    | Panorama currently used as the title screen background. |

### Naming Tokens

The `screenshots_file_name`, `advancement_file_name` and `panorama_folder_name` options support the following tokens:

| Token           | Description                                                    |
|-----------------|----------------------------------------------------------------|
| `<datetime>`    | Date and time formatted by Minecraft for file names.           |
| `<year>`        | Four-digit year.                                               |
| `<month>`       | Two-digit month.                                               |
| `<day>`         | Two-digit day.                                                 |
| `<hour>`        | Two-digit hour.                                                |
| `<minute>`      | Two-digit minute.                                              |
| `<second>`      | Two-digit second.                                              |
| `<worldname>`   | Singleplayer world name, empty in multiplayer.                 |
| `<serverip>`    | Server address, empty in singleplayer.                         |
| `<version>`     | Minecraft version.                                             |
| `<shader>`      | Active shader if Iris is installed, empty otherwise.           |
| `<advancement>` | Name of the unlocked advancement, empty for other screenshots. |

Examples:

```text
<year>/<month>/<datetime>
<worldname>/screenshot_<datetime>
<serverip>/<datetime>_<shader>
advancements/<datetime>_<advancement>
```

---

## Compatibility

| Mod               | Integration                                                |
|-------------------|------------------------------------------------------------|
| Mod Menu          | Settings access on Fabric.                                 |
| Xaero's World Map | Optional screenshot display on the map.                    |
| JourneyMap        | Optional screenshot display on the map.                    |
| Iris              | Active shader detection for metadata and file-name tokens. |

---

## License

MIT - see [LICENSE](LICENSE) for details.
