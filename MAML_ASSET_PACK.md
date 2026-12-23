# MAML / MTZ Asset Pack Import Guide (`res/drawable-nodpi/`)

Drop real PNGs extracted from your Xiaomi HyperOS `.mtz` blueprint theme directly into:

```text
app/src/main/res/drawable-nodpi/
```

Use **all lowercase**, no spaces, `.png` extension. Missing assets automatically fall back to Blueprint Lab's crisp vector wireframe drawables and live `TextClock`.

## 1. Clock Digits (11 PNGs — enables PNG clock strip)
- `digit_0.png` .. `digit_9.png`
- `digit_colon.png`

## 2. Weather Condition Icons (6 PNGs)
- `wth_sun.png` (clear day)
- `wth_moon.png` (clear night)
- `wth_cloud.png` (partly cloudy / overcast / fog)
- `wth_rain.png` (drizzle / rain / showers)
- `wth_snow.png` (snow / snow showers)
- `wth_storm.png` (thunderstorm)

## 3. Optional Full Frame Overlays (5 PNGs — transparent center)
- `frame_1x1.png`
- `frame_2x2.png`
- `frame_4x1.png` (alias: `frame_1x4.png`)
- `frame_4x2.png` (alias: `frame_2x4.png`)
- `frame_4x3.png` (alias: `frame_3x4.png`)

After adding PNGs in Android Studio, run **Build → Rebuild Project** (or push to GitHub Actions **Build APK**). Blueprint Lab detects them automatically!
