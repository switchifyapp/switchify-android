---
title: Switch Forwarding
description: Use external switches connected to your Android device to control a paired computer with Generic keyboard, Grid 3, Switchify scanning or a custom profile.
---

Switch Forwarding sends the press and release of up to eight external switches connected to your Android device to the connected computer. When it starts, Switchify's own scanning stops and the highlight is cleared, and your switches control the PC. The profile on the computer turns each press into a key, a mouse action, or a Grid 3 or scanning action.

Camera switches are not forwarded; only external switches are.

## Start

1. [Pair](/pc-control/pairing/) and connect the computer. Switchify's accessibility service must be on and at least one external switch set up.
2. Open the **Forwarding** surface in PC control, or give a switch the **Open PC Switch Forwarding** or **Start PC Switch Forwarding** action.
3. Choose a profile and choose **Start forwarding**.

While forwarding, the surface shows only the status and the **Stop forwarding** button. If you have more than eight external switches, only the first eight are forwarded and Switchify tells you how many are left out.

## Profiles

Profiles come from the computer. Look for these built-in names in the profile list.

| Profile | What it does |
| --- | --- |
| **Generic keyboard** | Switch 1 sends Space and switch 2 sends Enter. |
| **Grid 3** | Your switches control Smartbox Grid 3 on Windows. |
| **Switchify scanning** | Your switches control point scanning, menus and the keyboard on the computer using its scanning settings and switch assignments. Press Select to begin. |

Custom profiles appear under the names you give them in Switchify PC. You can assign keys, shortcuts, mouse buttons, scrolling or media actions to your switches. See the [Switchify PC docs](https://pc.theswitchify.app/android/switch-forwarding/).

## Stop

- Choose **Stop forwarding**, or hold any forwarded switch for the **hold-to-stop** time: 3, 5 or 8 seconds, set in PC control's Settings. The default is 5 seconds. With the **Switchify scanning** profile, shorter holds run the computer's own hold actions.
- Forwarding also stops by itself after 60 seconds without any switch activity, when you leave the Forwarding surface, when the connection is lost, when your switch configuration changes, or when scanning on the PC is stopped (for example with its Escape key). Start again after a stop.
- Scanning on the phone stays stopped after forwarding ends. Press a switch to start it again.
