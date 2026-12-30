# Mola Plus playlist and map asset inventory — 2026-12-29

Inspected directly from `assets/turkiye.m3u`, `assets/radio.m3u`, and `assets/map_style.json` in the uploaded Mola Plus APK.

## Packaged playlist snapshots

| Asset | Entries | Groups |
|---|---:|---:|
| `turkiye.m3u` | 226 | 8 |
| `radio.m3u` | 10 | 1 |

The Turkey TV list's eight group labels and entry counts are:
- Diğer: 103
- Ulusal: 44
- Haber: 25
- Müzik: 20
- Sinema: 19
- Spor: 8
- Çocuk: 6
- Dizi: 1

The radio list contains ten entries, all grouped under `Radyo`. Its labels include SomaFM stations and Turkish radio services.

These are bundled default-list snapshots only. They do not prove that the streams are currently reachable, licensed for redistribution, or that user-added/Xtream lists work at runtime. Stream URLs and channel assets are intentionally not reproduced in this public report.

## Map style asset

`assets/map_style.json` is a MapLibre style document:
- Style version: 8
- Style name: `Night drive`
- Vector map source: OpenFreeMap planet tiles
- Glyph endpoint: OpenFreeMap fonts
- Additional empty GeoJSON sources: `ways`, `near`, and `far`

The style defines dark-themed map layers for land, land use, parks, water, waterways, roads and related map features. The style file establishes a MapLibre map presentation asset, but does not by itself implement location permissions, geocoding, routing, spoken turn guidance, or alternative-route selection.

## Engineering implications

1. Preserve Mola Plus's playlist model and group semantics when implementing a replacement; the release notes explicitly mention hiding channels/groups, shifting programme times, logo URLs and Xtream category handling.
2. Keep playlist ingestion separate from playback. Parse M3U metadata into a neutral model, then route streams to the selected playback engine.
3. Treat the bundled playlists as sample data, not a production channel service. Do not copy their stream URLs or logo collection into the public repository.
4. Keep map rendering, geocoding, route calculation, navigation guidance and floating-player behavior as separate components. The MapLibre style is only one part of that stack.
5. The uploaded Mola Plus APK includes `libmaplibre.so`, consistent with the bundled MapLibre style. Runtime integration still requires source/dependency analysis and device tests.

## Verification limits

This inventory confirms packaged file contents and M3U entry/group counts. It does not validate network streams, map tile availability, route accuracy, live traffic, or actual application behavior.
