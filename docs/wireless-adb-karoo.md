# Wireless ADB — Hammerhead Karoo (this project)

Use the same Wi‑Fi as the Karoo (e.g. `192.168.1.x`). Enable **Developer options** and **Wireless debugging** on the head unit.

## First time on this PC (pair once)

1. Karoo: **Developer options → Wireless debugging → Pair device with pairing code** (leave the dialog open).
2. Note the **pairing** line: `IP:PORT` and the **6-digit code**.
3. On the PC (Android SDK `platform-tools` on PATH):

```powershell
adb pair 192.168.1.210:PAIR_PORT
```

When prompted, enter the pairing code.

Pairing is remembered until you **Forget** the computer on the Karoo or **Revoke USB debugging authorizations**.

## Connect for a session

The **connect** port is not the pairing port. It changes; read it fresh each time.

**Option A — main screen on Karoo**

**Developer options → Wireless debugging** (top of screen, not the pairing dialog). Note `IP address & port`, then:

```powershell
adb connect 192.168.1.210:CONNECT_PORT
adb devices -l
```

**Option B — discover from the PC (after pairing)**

```powershell
adb mdns services
adb connect 192.168.1.210:PORT_FROM_TLS_CONNECT_LINE
adb devices -l
```

You may see a device line like `adb-00452GA263440107-…` without running `connect` if mDNS already attached it.

## Install POI Nav debug build

From the repo root:

```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

## If it fails

- Confirm Karoo **Settings → Wi‑Fi** IP still matches (e.g. `192.168.1.210`).
- PC on the same subnet; avoid guest Wi‑Fi / AP isolation between devices.
- Wake the Karoo and reopen **Wireless debugging** (ports expire).
- Allow **adb** through Windows Firewall on Private networks.
- USB fallback: plug in, `adb devices`, install, or `adb tcpip 5555` then `adb connect IP:5555` (may reset after reboot).

## This Karoo (reference)

- Serial (USB/wireless): `00452GA263440107`
- Last known Wi‑Fi IP: `192.168.1.210` (DHCP — verify on device if connect fails)