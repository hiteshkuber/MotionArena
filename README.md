<div align="center">

# Motion Arena

**First-person pixel art boxing for Android and Wear OS**

Set your phone upright, raise your watch hand and step into the ring.

<img src="screens/phone-Home.png" width="29%" alt="Motion Arena home screen with Fight and Training options"> <img src="screens/phone-FIGHT.png" width="29%" alt="First-person fight with a blue-gloved rival and red player gloves"> <img src="screens/phone-FREE.png" width="29%" alt="Free training with a suspended heavy bag">

[Play](#play) · [Training](#training) · [Build and install](#build-and-install) · [Troubleshooting](#troubleshooting) · [Source guide](#source-guide)

</div>

Motion Arena turns short wrist movements into jabs, crosses, uppercuts and blocks. The phone runs the fight and draws both gloves. A single paired Wear OS watch supplies the motion data. You can also play with touch controls in **Phone Test Mode**.

## Play

### First session

1. Pair your watch with your phone and [install both apps](#build-and-install). Open Motion Arena on both devices.
2. Place the phone upright beyond your punching range. Keep the area clear and use short, gentle movements.
3. On the phone, open **Watch Connection** and wait for the sensors to be ready.
4. Open **Calibration**, select your watch wrist and playing hand, then hold your watch fist upright beside your cheek.
5. Watch the animated glove preview. Tap **Start countdown** and follow **Ready 2 → 1** on the phone. On **GO**, perform the movement once and return slowly to guard. For **Hold**, stay still for two seconds. The watch sends timing updates to the phone.
6. Try **Training → Free training** first. When you can reliably land all three punches, choose **Fight** and select Easy, Normal or Hard.

For touch controls, choose **Phone Test Mode → Start match**. Tap a punch button and hold **Guard** to block.

### Controls

| Action | Move the wrist wearing the watch |
| --- | --- |
| Jab | Punch straight forward with a steady wrist. |
| Cross | Punch forward with a gentle wrist turn. |
| Uppercut | Lift your fist in a short upward arc, clear of your chin. |
| Block | Hold the calibrated guard pose still for about 350 ms after the movement cooldown. Move or tilt the wrist to release. |

The watch estimates guard from wrist orientation, tilt and stillness. It cannot measure the distance between your fist and your face. Recalibrate if you change wrists or how you wear the watch.

### Win a fight

Win two of three 30-second rounds. A knockout wins the round immediately. At the bell, the boxer with more health wins the round. Equal health gives neither boxer a round. Watch for the attack warning, raise your guard and counter after the block. Guard also restores stamina faster.

<div align="center">
<img src="screens/phone-FIGHTHit.png" width="29%" alt="A jab lands and the opponent recoils"> <img src="screens/phone-Practice.png" width="29%" alt="Learn moves screen with touch controls and jab instructions"> <img src="screens/phone-Results.png" width="29%" alt="Session results with points, accuracy, combinations and XP">
</div>

### Combinations

Keep the gap between punches within 1.5 seconds. For a counter, land the first punch within 1.5 seconds of a successful block.

| Combination | Sequence |
| --- | --- |
| One two | Jab → Cross |
| Double jab cross | Jab → Jab → Cross |
| Pop up | Jab → Uppercut |
| Power lift | Cross → Uppercut |
| Rising finish | Jab → Cross → Uppercut |
| Counter cross | Block → Cross |
| Guard break | Block → Jab → Cross |

## Training

| Drill | Time | Goal |
| --- | --- | --- |
| Free training | Untimed | Practice on a swinging bag. Select **Finish training** to save the score. |
| Combo drills | 60 s | Follow the punch sequence on screen. |
| Speed bag | 30 s | Keep punches less than a second apart. |
| Heavy bag | 60 s | Score double points for crosses and uppercuts. |
| Defense | 45 s | Block incoming punches and counter. |
| Endurance | 120 s | Pace your punches and recover stamina in guard. |

## On the watch

<div align="center">
<img src="screens/watch-Controller.png" width="26%" alt="Connected watch with Start session and Calibrate actions"> <img src="screens/watch-Session.png" width="26%" alt="Watch session showing effort, pause and stop controls"> <img src="screens/watch-Offline.png" width="26%" alt="Watch reconnect screen when the phone is offline">
</div>

Keep both apps in the foreground during play. You can pause from either device. Heart rate is optional. If you grant sensor access and the watch supplies reliable readings, the phone can show a session average in Results.

The screenshots in this README were rendered from the Android UI with Robolectric on API 35 using simulated connection states. Sensor accuracy and timing on a physical watch can vary.

## Build and install

Use Android Studio Meerkat or newer, JDK 17, Android SDK Platform 35, Build Tools 35.0.0 and Platform Tools. Both modules target API 35 and require API 26 or newer. Motion play requires a paired Wear OS watch with an accelerometer and gyroscope, plus Google Play services on both devices.

Open the directory containing `settings.gradle.kts` in Android Studio and let Gradle sync. Run the following commands from that directory. The first build downloads dependencies.

### Windows PowerShell

```powershell
.\gradlew.bat :phoneApp:assembleDebug :watchApp:assembleDebug
```

For phone-only play, select **phoneApp** and your phone in Android Studio, then click **Run**.

For watch play, enable USB debugging on the phone and wireless debugging on the watch. Connect the computer and watch to the same Wi-Fi network. In the watch's wireless debugging menu, choose **Pair new device**. Use the pairing address first, then the connection address from the main wireless debugging screen.

```powershell
$pairAddress = Read-Host "Watch pairing IP and port"
adb pair $pairAddress
$watchAddress = Read-Host "Watch connection IP and port"
adb connect $watchAddress
adb devices -l
```

Copy the first column for each device marked `device`. The [Windows installer](Install-Boxing.ps1) checks device types, builds both modules and installs each APK on its intended device.

```powershell
$phoneSerial = Read-Host "Phone serial"
$watchSerial = Read-Host "Watch serial"
.\Install-Boxing.ps1 -PhoneSerial $phoneSerial -WatchSerial $watchSerial
```

### macOS and Linux

After connecting both devices with ADB, run the following in Bash.

```bash
chmod +x gradlew
./gradlew :phoneApp:assembleDebug :watchApp:assembleDebug
adb devices -l
read -r -p "Phone serial: " phoneSerial
read -r -p "Watch serial: " watchSerial
adb -s "$phoneSerial" install -r phoneApp/build/outputs/apk/debug/phoneApp-debug.apk
adb -s "$watchSerial" install -r watchApp/build/outputs/apk/debug/watchApp-debug.apk
```

Both apps use `com.motionarena.game` and must share a signing certificate for the Wear OS Data Layer. Build both on the same machine with the same key. The project blocks a combined `installDebug` because installing the watch APK on the phone can replace the phone app.

## Troubleshooting

| Symptom | What to check |
| --- | --- |
| Phone shows only Start session and Calibrate | Check the device serials and reinstall the phone module on the phone. |
| Watch stays offline | Open both apps, confirm the devices are paired, check Google Play services and tap Reconnect. |
| Countdown stays on Waiting for watch | Install the same revision on both devices and keep the watch app visible. |
| Missed punches or unexpected blocks | Check strap fit, return to the calibrated pose and repeat calibration. Adjust motion sensitivity in Settings. |
| ADB reports a downgrade | Check the installed version and target device. Use a matching or newer version of the correct module. |
| ADB reports incompatible signatures | Rebuild with the original signing key to preserve local progress. Uninstalling clears app data. |

## Source guide

| Path | Responsibility |
| --- | --- |
| [phoneApp](phoneApp/src/main/java/arena/phone) | Compose screens, calibration guidance, scoring, audio and session state |
| [Game.kt](phoneApp/src/main/java/arena/phone/game/Game.kt) | Rounds, stamina, training rules and combinations |
| [Art.kt](phoneApp/src/main/java/arena/phone/ui/Art.kt) | Arena, fighter sprites, glove movement and bag animation |
| [watchApp](watchApp/src/main/java/arena/watch) | Watch controls, sensor capture and countdown |
| [Recognizer.kt](watchApp/src/main/java/arena/watch/movement/Recognizer.kt) | Motion classification and guard recognition |
| [shared](shared/src/arena) | Wear OS messages, sensor math, settings and calibration profiles |

The watch samples movement and classifies gestures locally. During play it sends recognized actions through the Wear OS Data Layer. The phone owns scoring and stores progress and calibration locally. The game requires no account or game server.

### Development checks

Run `./gradlew testDebugUnitTest` on macOS or Linux, or `.\gradlew.bat testDebugUnitTest` on Windows. The UI rendering checks write PNG files to each module's `build/screens/` directory. The README uses the selected captures in [screens](screens).

## Credits

Motion Arena uses original generated pixel art, a Sound instrumental loop and filtered noise for impacts. Barlow Condensed ExtraBold Italic is distributed under the [SIL Open Font License](Barlow-LICENSE.txt).
