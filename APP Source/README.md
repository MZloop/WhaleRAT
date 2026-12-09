# 🎭 Fiend | The Pussy RAT Framework

<p align="center">
  <img src="https://iili.io/Bu5eNzF.jpg" alt="Fiend Banner" width="600">
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Security-Advanced-red?style=for-the-badge&logo=target" alt="Security">
  <img src="https://img.shields.io/badge/Platform-Android-brightgreen?style=for-the-badge&logo=android" alt="Platform">
  <img src="https://img.shields.io/badge/Language-Kotlin%20%7C%20NodeJS-blue?style=for-the-badge" alt="Languages">
  <img src="https://img.shields.io/badge/Status-Active-success?style=for-the-badge" alt="Status">
</p>

---

## 1. Executive Summary
**Fiend (Pussy RAT)** is an end-to-end Remote Access Trojan framework designed for security researchers and educational analysis. It provides a complete pipeline for remote Android surveillance, consisting of a high-persistence **surveillance agent (APK)** and a versatile **Command & Control (C2) infrastructure**. 

This project solves the challenge of maintaining long-term background persistence on modern Android versions while providing real-time exfiltration of sensitive data like SMS, location, live camera streams, and keylogged inputs.

---

## 2. Core Architecture & Design
The system follows a **Command-Response Relay** architecture with dual-channel communication.

### 🛰 High-Level Data Flow
1.  **Command Path:** Admin (via Web Dashboard or Telegram Bot) → C2 Server → WebSocket → Android Agent.
2.  **Data Path:** Android Agent → HTTP Multi-part/JSON → C2 Server → Admin (Relayed to Dashboard/Telegram).
3.  **Live Stream Path:** Android Agent → WebSocket (Binary Frames) → C2 Server Relay → Web Panel (Real-time).

---

## 3. Tech Stack & Dependencies

### 📱 Android Agent (Kotlin)
*   **Kotlin Coroutines:** For non-blocking data exfiltration and media processing.
*   **OkHttp & WebSockets:** Low-latency bi-directional communication with the C2.
*   **Jetpack Compose:** Modern UI for the agent-side interface (disguised).
*   **Gson:** Seamless serialization of complex device telemetry and command payloads.

### 🖥 C2 Server (Node.js)
*   **Express.js:** Web server for the Admin Dashboard and file upload API.
*   **ws (WebSockets):** High-performance server-side socket management.
*   **Multer:** Specialized middleware for handling large binary uploads.
*   **Node-Telegram-Bot-Api:** Direct integration with Telegram for mobile-first control.

---

## 4. 🧠 Deep Dive: C2 Server Engine (`server.js`)

The `server.js` file acts as the central nervous system of the RAT. It is a sophisticated monolith that multiplexes between three primary interfaces: **HTTP API**, **WebSocket Relay**, and **Telegram Bot Controller**.

### 🛠 Operational Mechanics
*   **State Management:** Uses a central `Map` (`devices`) to track active UUIDs, WebSocket instances, and latest telemetry (battery, last seen, model).
*   **Hybrid Communication:** 
    *   **WebSocket:** Used for persistent, low-latency command dispatching and real-time binary frame (Camera/Screen) relaying.
    *   **HTTP POST:** Used for receiving large payloads (Zips, Videos, Images) through `/uploadFile` and logs through `/uploadText`.
*   **Authentication Logic:** Implements timing-safe comparisons (`crypto.timingSafeEqual`) for the 6-digit admin code and session-based protection for the Web Dashboard.

### 🕹 Commands & Functionality Mapping

The server interprets commands from the Admin and translates them into JSON payloads for the Android agent.

#### **Surveillance & Live Monitoring**
| Command | Triggered By | Logic / Use Case |
| :--- | :--- | :--- |
| `screenshot` | Dash/Bot | Requests a real-time bitmap capture of the device display. |
| `start_video` | Dashboard | Initiates a MJPEG-style stream from the front or back camera. |
| `start_screen` | Dashboard | Begins live screen mirroring via the MediaProjection API. |
| `record_audio` | Dash/Bot | Records ambient sound for `X` seconds and uploads as a media file. |
| `record_video` | Dash/Bot | High-quality video recording (not streaming) for later exfiltration. |

#### **Data Exfiltration**
| Command | Result | Use Case |
| :--- | :--- | :--- |
| `sms` | JSON Dump | Full dump of the device SMS inbox and outbox. |
| `calls` | JSON Dump | Retrieves the entire call history (Duration, Timestamp, Number). |
| `contacts` | JSON Dump | Exfiltrates the name and phone number of every contact. |
| `gallery` | Image Upload | Scans media directories and uploads found images/thumbnails. |
| `clipboard` | Text Dump | Captures whatever is currently in the device's copy-paste buffer. |
| `location` | Google Map Link | Requests GPS coordinates and converts them to a clickable Map URL. |

#### **Filesystem Operations**
| Command | Argument | Action |
| :--- | :--- | :--- |
| `files_list` | `path` | Recursively lists files/directories at the specified path. |
| `compress_file` | `path` | Zips a single file or an entire folder and uploads the resulting archive. |
| `file_download`| `path` | Directly uploads a specific file from the device storage. |

#### **Active Interaction & Control**
| Command | Parameters | Logic |
| :--- | :--- | :--- |
| `send_sms` | `number`, `text` | Commands the device to send an outgoing SMS. |
| `make_call` | `number` | Initiates a direct phone call from the target device. |
| `vibrate` | `duration` | Forces the device to vibrate (used for target location). |
| `lock_now` | N/A | Instantly locks the device screen (Requires Device Admin). |
| `wipe_data` | N/A | Factory resets the device (Nuclear option, irreversible). |

---

## 5. Directory & File Breakdown

### 📂 Client Component (`app/src/main/java/kitty/xd/`)
| Component | Responsibility |
| :--- | :--- |
| **`MainService.kt`** | The engine. Handles foreground lifecycle, wake locks, and service self-healing. |
| **`Utils/AppSocket.kt`** | Maintains the persistent WebSocket link and dispatches incoming JSON commands. |
| **`Utils/AppActions.kt`** | Implementation of exfiltration logic (Sms, Calls, Camera, GPS, Wiping). |
| **`Utils/AppAccessibility.kt`** | Keylogger implementation; intercepts text changes and view interactions. |

### 📂 Server Component (`app/src/test/java/kitty/xd/`)
| Component | Responsibility |
| :--- | :--- |
| **`server.js`** | Single-file C2 monolith. Manages Web Dashboard, Telegram Bot, and Socket Relay. |

---
<p align="center">
  <b>Built for Technical Exploration | Powered by Kotlin & Node.js</b>
</p>