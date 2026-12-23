<img src="assets/icon.png" width="128" alt="">

# RainGrowth

[![Build](https://github.com/Axenavi/RainGrowth/actions/workflows/build.yml/badge.svg)](https://github.com/Axenavi/RainGrowth/actions/workflows/build.yml)

A Paper plugin that makes crops grow faster while rain falls on them.

## How it works

Each time a crop grows naturally in the rain, it has a chance to grow an extra stage. Nothing is scanned, so it adds almost no work for the server.

The crop needs open sky above it and must be in a biome where it rains. Snow does not count, and bone meal works as normal.

## Requirements

- Paper 1.21.4 or newer (tested on 1.21.4, 26.3 and 26.4.1)
- Java 21 for Paper 1.21, or Java 25 for Paper 26

## Install

1. Download the `RainGrowth` jar from the [latest release](https://github.com/Axenavi/RainGrowth/releases/latest).
2. Copy it into your server's `plugins` folder.
3. Restart the server.

To build and test it yourself, run `mvn package`. The jar is created in `target`.

## Configuration

Edit `plugins/RainGrowth/config.yml`, then run `/raingrowth reload`:

| Setting | Default | What it does |
| --- | --- | --- |
| `growth-multiplier` | `1.5` | Growth speed in the rain. `1.5` is 50% faster and `2.0` is twice as fast. |
| `crops` | wheat, carrots, potatoes, beetroots, melon and pumpkin stems, sweet berries | Crops that are affected. Only crops that grow in stages work. |
| `disabled-worlds` | none | Worlds where this is turned off. |
| `check-for-updates` | `true` | Looks for a newer version when the server starts. |

## Command

| Command | Permission | Default | What it does |
| --- | --- | --- | --- |
| `/raingrowth reload` | `raingrowth.reload` | Operators | Applies changes to `config.yml` without a restart. If the file has a mistake, the old settings stay. |

## Update notices

On startup, the plugin looks at this repository's latest release page. If there is a newer version, it says so in the console and to players with `raingrowth.update` (operators by default). It never downloads anything.

## Statistics

This plugin uses [bStats](https://bstats.org/plugin/bukkit/RainGrowth/36212) to count anonymously how many servers run it. To turn that off for all your plugins, set `enabled` to `false` in `plugins/bStats/config.yml`.

## License

[MIT](LICENSE)
