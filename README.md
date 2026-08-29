# 📡 Offline Chat

An Android peer-to-peer messaging app that lets nearby devices discover each other, connect in a **mesh network**, and exchange text messages **entirely offline** — no internet, no cellular data, no central server. Built on top of Google's Nearby Connections API using Bluetooth and Wi-Fi Direct.

![Platform](https://img.shields.io/badge/platform-Android-3DDC84?logo=android)
![Language](https://img.shields.io/badge/language-Kotlin-7F52FF?logo=kotlin)
![Min SDK](https://img.shields.io/badge/minSdk-24-blue)
![License](https://img.shields.io/badge/license-MIT-green)

---

## ✨ Features

- **Fully offline messaging** — devices connect directly via Bluetooth/Wi-Fi Direct, no internet required
- **Mesh network topology** — a single device can hold multiple simultaneous connections (`P2P_CLUSTER` strategy), allowing messages to propagate across a cluster of nearby phones
- **Background operation** — a foreground service keeps advertising, discovery, and active connections alive even when the app isn't in the foreground
- **Custom device naming** — rename how your device appears to peers
- **Toggleable discovery** — start/stop advertising and scanning on demand
- **Manual refresh** — re-scan for nearby devices without dropping existing connections
- **Push notifications** — get notified of incoming messages when a chat isn't open on screen
- **Broadcast messaging** — send one message to every connected peer at once
- **Persistent chat history** — conversations are saved locally (on-device JSON storage) and survive app restarts
- **Message timestamps** — every message shows when it was sent

## 🎥 ScreenShots
<img width="381" height="868" alt="0" src="https://github.com/user-attachments/assets/8a24df87-f51f-4c08-9688-1398a2858346" />
<img width="381" height="868" alt="0" src="https://github.com/user-attachments/assets/0fba3e51-1c40-4563-8b53-75e1282960ca" />

## 🏗️ Architecture

Deliberately kept lightweight for an MVP — no Room, no Hilt/Dagger, no complex MVVM layering. State is managed through simple Kotlin singleton objects.

```
com.meshlink
├── ui/         → Activities & RecyclerView adapters (Splash, Home, Chat)
├── nearby/     → NearbyController — wraps Google Nearby Connections API
├── model/      → Data classes (Device, Message) + in-memory/persisted stores
├── service/    → MeshLinkService — foreground service for background operation
└── utils/      → PermissionsHelper, Prefs, TimeUtils
```

**Core flow:**
1. `MeshLinkService` starts advertising (so other devices can find this one) and discovery (so this device can find others) simultaneously, using `Strategy.P2P_CLUSTER`.
2. Incoming connection requests are **auto-accepted** — no manual pairing step.
3. Advertising/discovery is **never stopped** after a connection succeeds, so the mesh keeps growing as more devices come into range.
4. Messages are sent as byte payloads via `ConnectionsClient.sendPayload()` and persisted locally per-peer.

## 🛠️ Tech Stack

| Layer | Choice |
|---|---|
| Language | Kotlin |
| UI | XML layouts + ViewBinding + Material 3 (no Jetpack Compose) |
| P2P Networking | [Google Nearby Connections API](https://developers.google.com/nearby/connections/overview) (`play-services-nearby:19.3.0`) |
| Persistence | SharedPreferences + JSON (no Room) |
| Concurrency | Kotlin Coroutines |
| Min SDK / Target SDK | 24 / 34 |

## 📋 Permissions

Nearby Connections requires different permissions depending on Android version:

| Android Version | Permissions |
|---|---|
| 11 and below | `BLUETOOTH`, `BLUETOOTH_ADMIN`, `ACCESS_FINE_LOCATION` |
| 12 | `BLUETOOTH_ADVERTISE`, `BLUETOOTH_CONNECT`, `BLUETOOTH_SCAN`, `ACCESS_FINE_LOCATION` |
| 13+ | `NEARBY_WIFI_DEVICES`, `BLUETOOTH_ADVERTISE`, `BLUETOOTH_CONNECT`, `BLUETOOTH_SCAN`, `POST_NOTIFICATIONS` |
| 14 (foreground service) | `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_CONNECTED_DEVICE` |

All handled dynamically at runtime in `PermissionsHelper.kt`.

## 🚀 Getting Started

### Prerequisites
- Android Studio (Koala or newer recommended)
- **2–3 physical Android devices** — Nearby Connections relies on real Bluetooth/Wi-Fi radios, so emulators cannot discover each other

### Setup
```bash
git clone https://github.com/<your-username>/offline-chat.git
cd offline-chat
```
Open the project in Android Studio, let Gradle sync, then build and install on multiple physical devices:
```bash
./gradlew installDebug
```

### Usage
1. Launch the app on two or more devices
2. Tap **Start Discovery** on each (grant the requested permissions)
3. Devices will appear in each other's Nearby Devices list within a few seconds
4. Tap an unconnected device to send a connection request (auto-accepted on the other end)
5. Tap a connected device to open the chat and start messaging
6. Use **Broadcast to All** to message every connected peer at once

## 🗺️ Roadmap / Ideas for Future Work

- [ ] Multi-hop message relaying (forward messages through intermediate peers to reach devices out of direct range)
- [ ] Group chat rooms instead of only 1:1 chat views
- [ ] Media/file sharing (images, small files) via `Payload.fromFile()`
- [ ] Message delivery/read receipts
- [ ] End-to-end encryption for message payloads

## 📄 License

This project is licensed under the MIT License — see [LICENSE](LICENSE) for details.

## 👤 Author

**Vedant Salve**
B.Tech, Data Science & Engineering — Dr. B.R. Ambedkar National Institute of Technology, Jalandhar
