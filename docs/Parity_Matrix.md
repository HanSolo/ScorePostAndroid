# ScorePost: feature parity, Android 0.23 against the iOS document and Swift code of 25.12.2026

Status: **done**, **partial**, **different** (on purpose).
The shared logic in `:core` has unit tests. The screens in `:app` were written without an Android SDK: they are
**not compiled and not tried on a device yet**.

| ID | Function | Android | Note |
|---|---|---|---|
| P-01 | Choose photo | done | Game Day keeps the photo per home team. |
| P-02 | Zoom and pan | done | Double tap on the preview resets. |
| P-03 | Free panning | done |  |
| P-04 | Zoom out with blurred copy | done | |
| P-05 | Photo look | done | Tint strength 10...100 %. |
| P-06 | Brightness and contrast | done | Per post type, iOS formula, -1...1, stored in the package fields. |
| P-07 | File browser, RAW, stars | different | Embedded JPEG instead of decoding RAW. Sony MakerNote stars, "Rated" filter and thumbnail size added. |
| L-01 | Formats | done | |
| L-02 | Overlay | done | Area of an imported PNG is detected as on iOS. |
| L-03 | Darkness | done | |
| L-04 | Arrangement | done | |
| L-05 | Logos above scores | done | |
| L-06 | Switches and logo size | done | |
| L-07 | Safe zone | done | |
| T-01 | Title | done | Title and its reset button are on the Match tab. |
| T-02 | Color, border, outline | done | |
| T-03 | Sizes | done |  |
| T-04 | Fonts | done | |
| T-05 | Score style and box | done | |
| T-06 | Equal sizes | done | |
| T-07 | Reset all text settings | done |  |
| V-01 | Select and move | done |  |
| V-02 | Grid | done |  |
| V-03 | Snapping | done |  |
| G-01 | Game Day layout | done | Confirmed against the iPhone. |
| G-02 | Game Day design | done |  |
| Y-01 | Player layout and data | done | |
| Y-02 | Parts: font, size, outline | done |  |
| Y-03 | Part colors | done |  |
| Y-04 | Title box | done |  |
| Y-05 | Number visibility | done | |
| Y-06 | Default vertical left | done | |
| M-01 | Leagues | done |  |
| M-02 | Teams | done | Press and hold a team, "Move to league". |
| M-03 | Team without logo | done |  |
| M-04 | Name instead of logo | done |  |
| M-05 | Package without logo | done |  |
| M-06 | Sponsors (2) | done | |
| M-07 | Library management | done | Rename and delete for overlays and icons; fonts delete only, as in the Swift code. |
| M-08 | Delete with confirmation | done |  |
| B-01 | Quick / Design mode | done |  |
| B-02 | Tools and Settings | done | As in the Swift code: format and grid are under Layout, not under Settings as the document says. |
| B-03 | Save button | done |  |
| B-04 | Slider reset | different | Double tap on the label, with haptics. |
| B-05 | Panel grip | done |  |
| B-06 | Intro / About | done | About is opened from the Library tab. |
| X-01 | Package export | done | |
| X-02 | Package import | done | |
| X-03 | Open .scorepost from other apps | different | Intent filter for files of type "application/octet-stream". Depends on the app that offers the file. |
| X-04 | Unknown fields are kept | done | By reading the code; a test should confirm it. |

## Section 16 (addendum of 25.12.2026)

| Function | Android | Note |
|---|---|---|
| Own size, color, outline, border, font per text, all post types | done | Elements tab. |
| Fifth Game Day line | done | |
| Date and time patterns, date language | done | Uses java.time: a pattern that iOS accepts leniently (unquoted words) falls back to the format here. |
| Date and time switched separately (Game Day) | done | New optional `showTime`; `showDateTime` now means the date row. |
| Rotated title and Game Day subtitle | done | Quarter turns, stored as `turns`. |
| Home and away logo size | done | 0.4 to 1.6, per post type. |
| Score glow | done | Softness is matched to iOS by estimate, not yet compared side by side. |
| Score gradient | done | Same colors and positions as iOS; not yet checked on screen. |

## UI rework (addendum "UI-Umbau")

| Function | Android | Note |
|---|---|---|
| Tabs Photo, Match, Style, Elements; settings behind a gear | done | Screens type-checked against stand-ins, not yet built or seen on a device. |
| Element inspector in a fixed order | done | |
| "vs" styling with grouped logos | different | Android offers it in the logo inspector ("Word between the teams"). |
| Saved looks, copy style | done | Saved on the device, not part of the package. Covered by core tests. |
| Undo and redo | done | Looks, positions and Game Day setup; not scores, photos or player data. |
| Hold to compare, continue as Final, swap teams | done | |

## Addendum "Mehrfachauswahl, Ausrichten, Gruppen, getippte Slider-Werte" (0.28)

| iOS | Android | Note |
|---|---|---|
| Multi-selection, move together | done | "Several" chip instead of the list icon. |
| Align, distribute | done | Core, covered by tests. |
| Groups per league and kind of post | done | SharedPreferences, not in the package. |
| Typed slider values | done | Fields with negative ranges use the text keyboard so that "-" can be typed. |
| Score field selects its content | done | |
| Panel grip: drag only | done | Taller/Shorter stay as accessibility actions. |
| First name at 0.20/0.38 of the last name | done | Follows the spec. The Swift sources do not apply the ratio as default (EditorProject.swift, ElementsPanel.swift). |
| Several items snap with their common frame and stop together | done | Arrows limit each item on its own, as on iOS. |
| Title slider relative to the halftime title, 30 to 400 % | done | Stored textScale unchanged. |
| Jersey number 30 to 300 %, frame grows above 100 % | done | Core, covered by a test. |
| Typed values: draft text, slider follows inside the range, limit on leaving | done | Android never limited while typing; live following added. |
| Name frames of equal height, frame grows above 100 % | done | Android sizes did not change: its text was never limited by the frame height. |
| Noise reduction 0 to 100 % (`photoDenoise` in the look) | different | Own filter: chroma blur as on iOS, then a small bilateral filter instead of Core Image noise reduction (no sharpening). One finished photo is cached. |
| Photo snaps to the middle, zoom to 100 %, move hint | done | 10 dp reach, 3 % zoom, hint 2.4 s for the first four picked photos. |
| Hint from ISO 6400 with "Apply" (40 %) | done | ISO read by :core from JPEG and RAW, ExifInterface for other files; kept until the app closes. |
| Centered outline (1.5 x setting), Border/Line width 20 to 200 %, Outlined uses it | done | getTextPath merged with Path.op(UNION). Fill is drawn as text, the line on top. Team name stand-ins now use the iOS width (they were half as wide). |
| Fix: cancelled drag / other item selected | done | Android restarts the gesture when the selection changes; a cut off drag is now stored. |
| Fix: editor overwrites imported settings | done | One library and one queue of changes, so no write lock is needed. Only the text fields could keep old texts; they start over after an import. |
| Overlay change keeps moved items (not Game Day), format back to 4:5 | done | Only moved items are carried, as the spec says; the Swift code carries all items once one was moved. |
| Player: first and last name share the shrink factor | done | |
| Noise reduction: slider scaled by 0.6, hint applies 30 % | done | The blend mode fix is not needed: Android blurs only the color differences and keeps the brightness. |
| Fix: end of a drag counted as a tap in multiple selection | done | Compose already cancels a tap once the drag consumes the movement; the 0.4 s pause is a safeguard. |
| Last tint and gradient color kept (photoTintLastHex, overlayLastHex) | done | |
| Colored gradient with own overlay or none, Darkness shown | done | |
