# Zerkalo

I built this launcher for my own personal use. If you find it interesting enough, you're welcome to use it, but it's made to suit me and the way I use my phone.

It's a fork of [Kvaesitso](https://github.com/MM2-0/Kvaesitso) by MM20. The launcher underneath (search, widgets, settings) is their work. What I'm changing is the look, a neon HUD crossed with an old terminal, and the widgets I want on my home screen.

## Icons

Zerkalo draws every app icon in the theme's colours. Apps that ship a monochrome icon are easy; for the rest it works out the mark from the picture, checks the result, and falls back (the icon's own colours, a two-tone version, then the first letter) when a tinted tile would come out as a solid block or a blank. How it reads icons, the checks, and how to fix one by hand are in [docs/icons.md](docs/icons.md). Settings > Appearance > Icon check lists every app that needed a fallback.

## Battery and speed

The launcher has to stay quick and light on the battery, so these are the limits I measure against before and after each release:

| What | Limit |
|---|---|
| Home at rest | Nothing redrawn while nothing changes; with seconds on the clock, at most one frame a second |
| Scrolling and swiping | 90% of frames under 8.3 ms (120 Hz), under 2% janky frames |
| Cold start | Under 700 ms on a Pixel 10a |
| Memory | Under 200 MB at rest |
| Screen off | No CPU time and no wakeups from the launcher |

The screen effects (scanlines, flicker, glitch) turn themselves off on battery saver, at 20% battery or less off the charger, and on phones too slow for them. Weather and exchange rates refresh in the background only through WorkManager, on a network and not on a low battery. There are no wakelocks, exact alarms or polling loops.

## Thanks to

- [MM2-0](https://github.com/MM2-0) and all the [Kvaesitso contributors and translators](https://github.com/MM2-0/Kvaesitso/graphs/contributors)
- [@EliotAku](https://github.com/EliotAku) for Kvaesitso's app icon

## License

GPL-3.0, the same as Kvaesitso. The original copyright notice is kept below.

```

Copyright (C) 2021–2026 MM2-0 and the Kvaesitso contributors

This program is free software: you can redistribute it and/or modify
it under the terms of the GNU General Public License as published by
the Free Software Foundation, either version 3 of the License, or
(at your option) any later version.

This program is distributed in the hope that it will be useful,
but WITHOUT ANY WARRANTY; without even the implied warranty of
MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
GNU General Public License for more details.

You should have received a copy of the GNU General Public License
along with this program.  If not, see <https://www.gnu.org/licenses/>.
```

The plugin SDK modules (`plugins/sdk` and `core/shared`) are licensed under the Apache License 2.0.
