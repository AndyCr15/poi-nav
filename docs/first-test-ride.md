# First test ride checklist

A few notes and a short checklist will help more than a FIT dump alone.

## Highest value (write these down)

1. **At start of navigation** (route loaded, moving): clock time, Next ETA **“in”** and **“at”**, Next POI name + distance, and optionally Karoo’s own destination ETA if shown.
2. **At 1–2 midpoints** (e.g. after a climb, after a stop): same three — ETA in/at, next POI distance/name. Note if you were stopped when you looked (live speed biases ETA).
3. **When you reach the next POI / destination**: actual clock time vs the last **“at”** you noted, and whether the field switched POI / fell back to destination cleanly.

That start vs finish **arrival clock** comparison is the best success check for ETA. Distance field success is simpler: did Next POI match what you expected along the route?

## Do this once after the ride

- Open **POI Nav → Save diagnostics** (before you kill the app if possible). That already includes route name, next POI, DTD, and the **eta profile** block (live / learned / user / default sources, sample counts). That file is the most useful thing to send if something felt wrong.

Path on the Karoo:

`Android/data/com.andycr15.poinav/files/poi-nav-diagnostics.txt`

## Optional but useful

- **FIT file**: helpful if ETA was badly off on hills (we can sanity-check climb vs time), or if Next POI jumped oddly. Not required if the notes above look good.
- Note whether you set **typical flat / ~5% climb** on About, or left them blank (first ride learning won’t be confident yet — ≤30 samples means mostly **LIVE** while moving).

## Skip unless something breaks

Full route screenshots, continuous logging, or comparing every kilometer. Tap behavior (ETA in↔at, Saved POIs list back to ride) is a quick side check, not the main metric.

## Success bar for ride 1

- Next POI feels right
- ETA “at” within roughly **±10–15 minutes** on a ~2h ride (or proportional on shorter)
- No dashes when a route/pin is active
- Taps feel instant

If you can, drop the diagnostics file plus those 3–4 timestamp notes after — that’s enough to judge and tune.
