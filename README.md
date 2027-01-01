# CLIPboard

**Calculate Loads, Inventory Plates**

CLIPboard is an offline Android and Web app that tells you which plates to load on a bar, dumbbell handle, or cable stack based on the equipment you actually own. It works on regular phones, desktop browsers, and opens into a two-pane layout on foldables and wide screens.

## Screenshots

### Phone layout

| Calculator (light) | Calculator (dark) | Plate inventory | Equipment |
| :---: | :---: | :---: | :---: |
| ![Calculator (light)](docs/screenshots/calculator-light.jpg) | ![Calculator (dark)](docs/screenshots/calculator-dark.jpg) | ![Plate inventory](docs/screenshots/inventory.jpg) | ![Equipment](docs/screenshots/equipment.jpg) |

### Foldable & landscape layout

| Stack calculator (unfolded) | Stack calculator (landscape) |
| :---: | :---: |
| ![Stack calculator (unfolded)](docs/screenshots/calculator-foldable-stack.jpg) | ![Stack calculator (landscape)](docs/screenshots/calculator-landscape-stack.jpg) |

## Using & Installing

### Web app

Open [**classic-dave.github.io/CLIPboard**](https://classic-dave.github.io/CLIPboard/) in your browser—no install required. It shares the same Compose Multiplatform UI, plate solver, and layout as the Android app (except local P2P workout sharing via Link).

### Android APK

1. Open the **Releases** tab on this page and download the latest `CLIPboard-vX.Y.Z.apk` file to your Android phone (Android 8.0 or newer).
2. Tap the downloaded file in your browser or Files app.
3. If Android asks for permission to install apps from that source, allow it and tap **Install**.

## How to use it

### 1. Add your plates

Open **Inventory** to enter the plates you own, grouped by Bumper, Iron, Magnetic, and Clip-on. Use **Filter** at the top to narrow what's active. The calculator only builds combinations from your active plates.

### 2. Add your equipment

Open **Equipment** to set up loadable dumbbell handles, custom bars, and weight stack machines (including separate top carriage weights). Tap **Rules** if you want to set defaults for how plates get picked.

On a phone, you flip between **Calculator**, **Inventory**, and **Equipment** like sheets on a clipboard. Unfold a foldable phone or widen the browser window and the layout splits into two panes so you can tweak controls on the left while watching the breakdown and plate diagram on the right.

### 3. Calculate a load

Open **Calculator** and pick **Dumbbell**, **Bar**, or **Stack**. Enter your target weight (or step it with `+` and `-`) to see what to load on one side and whether it's an exact match. You can also expand **Plate options** to rule out certain plate types or sizes for that station.

In **Stack** mode, you get a visual pin diagram and an expandable **Stack pin chart** showing the weight at every pin position.

### 4. Adjust plates by hand

If you want to check what's already on the bar or round to a slightly different number, tap `+` or `-` next to a plate or use **+ Add plate** to see the updated total. Changing the target weight switches back to automatic calculation.

### 5. Lift together with Link (Android)

Open the `...` menu and choose **Link** to share a workout locally with nearby phones. No account or cloud server is needed. It uses local Wi-Fi or a hotspot, with offline P2P (`Enable offline P2P`) as a fallback.

Enter your lifter name, then either tap **Host workout** so others can claim stations against your gym's equipment and rules, or tap **Find nearby sessions** to join someone else's.

### 6. Change units, theme, or back up

Open **Settings** from the `...` menu to:

- Switch the theme between **Auto**, **Light**, and **Dark**.
- Switch between **LB** and **KG** (targets, increments, limits, and equipment convert automatically).
- Export or import a local JSON backup with **Export JSON** and **Import JSON**.
- Wipe your setup with **Clear all** if you want to start over.
