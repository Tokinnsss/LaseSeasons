# LaseSeasons

[Download 1.0.0](https://github.com/Tokinnsss/LaseSeasons/releases/tag/v1.0.0) · [Issues](https://github.com/Tokinnsss/LaseSeasons/issues)

Four seasons with blossoms, fireflies, falling leaves and snow, a persistent calendar, crop growth and optional LaseSnow integration.

## The calendar

Use `/season` to see the current season and day. The calendar starts in winter and changes every 14 in-game days by default. Seasons follow the selected overworld's time, including skipped nights, and persist across restarts.

* Spring brings cherry blossoms and a chance for an extra stage of crop growth.
* Summer brings fireflies after dark.
* Autumn brings orange leaves and starts with rain.
* Winter brings snowflakes and slower growth for wheat, carrots, potatoes and beetroot.

## Administration

Operators with `laseseasons.admin` can use `/season next` or `/season set spring|summer|autumn|winter`. Players have `laseseasons.view` by default. Set the world, starting season and duration in config.yml. Particles, weather, growth and LaseSnow control can be switched off individually. The starting season only applies to a new calendar.

LaseSnow is optional. When installed, seasonal synchronization switches its global snow effect on for winter and off for other seasons. Users who joined before snow was enabled may need to reconnect. Set `sync-lasesnow: false` to keep manual control.

## Installation

Use Java 25 and Paper or Purpur 26.3. Install [LaseCore 1.0.0](https://github.com/Tokinnsss/LaseCore/releases/latest) alongside this plugin. Place the JARs in `plugins/` while the server is stopped, start the server and review `plugins/LaseSeasons/config.yml`. If using a command allowlist, include `/season`.

## Build

Use Python 3.11+ and JDK 25. Supply the directory of a previously launched Paper or Purpur 26.3 server with its libraries.

```text
python build.py <server-folder> <path-to-LaseCore-1.0.0.jar>
```

## License

All Rights Reserved.
