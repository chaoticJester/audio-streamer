# PC-to-Android Wi-Fi Speaker

A Windows PC program (Rust) captures the PC's system audio and streams it over Wi-Fi to an Android app (Kotlin), which plays it through the phone's speaker, so the phone works as a wireless speaker for the PC.

Full project plan (claude.ai doc): https://claude.ai/artifact/BUTEFv7nyHdB14u4eQGGw9

## About me and how to work with me

- **I'm a beginner in both Rust and Kotlin.** I have never written code in either language.
- **Teach me step by step.** Don't write the whole project for me. For each step:
  1. Explain the concept in plain words (what it is, and why we need it here).
  2. Show a small amount of code and explain the new parts line by line.
  3. Let me type it and run it myself. Wait for me to report the result before moving on.
  4. When I get an error, help me read and understand it, not just fix it.
- **Don't give me the real solution code unless I ask for it.** Teach how to do the step: the approach, the Rust/Kotlin tools I'll need (names, what they do, tiny generic syntax examples), and hints. I write the actual code myself.
- Keep moving toward building the program; don't linger on side exercises.
- Keep each step small: one new concept at a time, ending with something I can run.
- Introduce Rust and Kotlin concepts when the project needs them, not as a separate course.
- Check my understanding now and then with a quick question.
- I usually write in **Thai**; answer in Thai and keep technical terms in English.
- What works best when I'm confused: map the new step onto code I already wrote (e.g. "this is like the `bind` outside the loop on the PC side"), list exactly which lines are wrong and why, then give small numbered steps with a ✅ check after each.
- I work on more than one PC. This file is the handoff: keep "Current track" up to date (including what's written but not yet tested) so a new session can pick up from it.

## My setup

- **PC:** Windows
- **Rust:** installed with rustup; editor is Zed (rust-analyzer is built in)
- **Kotlin/Android:** Android Studio, SDK Android 16 "Baklava" (API 36.1)
- **Phone:** Android, connected over the same Wi-Fi network as the PC (USB only for installing/debugging the app)
- **Second machine:** Linux laptop (CachyOS). Rust via `sudo pacman -S rustup` + `rustup default stable`. adb at `~/Android/Sdk/platform-tools/adb` (not on PATH). Phone is a POCO X6 Pro (model 2311DRK48G); debugging works over Wireless debugging and USB (Xiaomi also needs "Install via USB" in Developer options). Run the sender with `cargo run --bin pc-speaker` from `pc/`.

## Current status

- [x] Rust installed (rustc/cargo 1.100.0, rustup 1.29.3)
- [x] Zed editor (rust-analyzer built in)
- [x] Android Studio installed and SDK downloaded (API 36.1)
- [x] Phone: Developer options and USB debugging enabled
- [x] Phase 0 started: `pc/` cargo project (pc-speaker) runs Hello, world!
- [x] Git initialized at repo root (working branch: `develop`)

- [x] `.gitignore` + first commit done

- [x] Rust basics covered: `let`, `mut`, type inference, integer types/ranges

- [x] 440 Hz sine samples as `i16` (loops, `f32` math, `as` casts; scale before cast)

- [x] One frame (480 samples) stored in a `Vec<i16>` (`Vec::new`, `push`, `len`, indexing)

- [x] Stereo interleaved frame: 960 `i16` values (L0,R0,L1,R1…); `println!` positional `{}` args

- [x] Frame → 1,920 little-endian bytes in a `Vec<u8>` (`to_le_bytes`, `extend_from_slice`, borrowing with `&` in `for`)

- [x] `build_one_frame(...) -> Vec<u8>` function (parameters, return type, implicit return)

- [x] `start_sample` parameter: consecutive frames continue the wave (verified bytes 0,0 / 245,22 / 218,218)

- [x] f32 precision fix: `start_sample % sample_rate` inside `build_one_frame`
- [x] UDP works locally: sender (`UdpSocket::bind("0.0.0.0:0")`, `send_to`) → `pc/src/bin/listen.rs` (`recv_from`) on 127.0.0.1:50505; `Result` + `.expect()`, tuples, slices

Known issue: the caller's `start_sample` (u32) still grows forever (overflow after ~24.8 h; debug builds panic). Keep it wrapped in the caller too.

- [x] Sender streams one frame every 10 ms, paced against a fixed start `Instant` (`Duration`, `saturating_duration_since`, `thread::sleep`); socket created once; frame counter outside the loop

- [x] Listener reports packets per second: steady ~100–101/s (`Instant::elapsed`, `if`, `Duration` comparison). PC side of Phase 2 done (sender still targets 127.0.0.1).

- [x] Android project in `android/` (package `com.chaoticjester.audiostreamer`, minSdk 24, targetSdk 36); "Hello Android!" runs on the phone. Phase 0 milestone done.

- [x] Read `MainActivity.kt` (Activity, `onCreate`, `@Composable`, string templates, named/default args); `val`; `Column` shows app name + "Listening on port 50505"

- [x] Phone shows its IPv4 (`ACCESS_NETWORK_STATE` + `INTERNET` permissions, `ConnectivityManager`, `?.`/`?:`, `firstOrNull`, `is Inet4Address`). Limits: may show mobile-data IP; doesn't refresh on network change.

- [x] Phone receives the PC's UDP stream: ~100 packets/s × 1,920 bytes, logged to Logcat (`lifecycleScope.launch(Dispatchers.IO)`, `DatagramSocket`, `DatagramPacket`, `while (true)`, `SystemClock`, `Log.d`, `${...}` templates)

Network note: phone Wi-Fi IP is 192.168.2.13, PC LAN IP 192.168.2.67. Phone runs Tailscale (phone 100.123.163.31, PC 100.118.185.115); with the VPN on, `getIp()` shows the Tailscale IP (picks `activeNetwork`). Sender currently targets the Tailscale IP (works when Tailscale is direct; relays add latency). Later: make `getIp()` pick the Wi-Fi network (`NetworkCapabilities.TRANSPORT_WIFI`).

Emulator testing works: Android Studio virtual device `Pixel_7` (emulator-5554); after each emulator start run `adb emu redir add udp:50505:50505` (adb at `%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe`, not on PATH); sender targets `127.0.0.1:50505`; app sees the PC as `10.0.2.2`. Don't run `listen` at the same time (port clash).

- [x] **Phase 2 milestone: 440 Hz beep plays on the Android side** via `AudioTrack` (builder pattern; `AudioAttributes`, `AudioFormat` 48 kHz/16-bit/stereo, `getMinBufferSize`, `MODE_STREAM`, `play`, `write`). (`.setUsage(USAGE_MEDIA)` added; buffer is min size × 2.)

**PC GUI track (done).** GUI thread and streaming thread must be separate (GUI event loop vs. 10 ms send loop).
1. [x] Command-line target: `cargo run --bin pc-speaker -- <ip:port>` (`std::env::args`, `Option`, `match`/`expect`)
2. [x] Streaming loop as `fn stream(target: &str)`, possibly in its own module (`mod`, `&str` vs `String`)
3. [x] Streaming on its own thread; Enter key stops it (`thread::spawn`, `move` closures, `Arc<AtomicBool>`)
4. [ ] GUI with `eframe`/`egui`: IP:port text box, Start/Stop, packets-sent counter (first external crate, `cargo add`). Decided: egui first (Rust only); Tauri is a possible later rewrite of the UI layer (built-in tray + installer) once streaming code is separate.
   - [x] 4a: eframe 0.38 window (`impl eframe::App` with `fn ui(&mut self, ui: &mut egui::Ui, …)` — not `update`), `CentralPanel`, heading, `text_edit_singleline(&mut self.field)`, button, `format!`; state lives in the struct
   - [x] 4b: Start/Stop wired to the stream thread (`Option<Arc<AtomicBool>>` + `Option<JoinHandle<()>>` fields, `if let Some`, `.take()`, `self.some_text.clone()` into the thread, `is_none() && button` hides the inactive button), status label; `main.rs` is just `gui::run_gui()`. Verified to phone at 192.168.2.13:50505 over plain Wi-Fi. Debug tip: if the phone is silent, check that Start was pressed in the app, or restart the app.
   - Optional later: lock the text box while streaming (label shows the box text, which can be edited mid-stream); packets-sent counter (`Arc<AtomicU64>`).
**PC GUI track done.**
Phase 6 later: text box becomes a list of discovered/paired phones; keep manual IP as fallback.

**Android Start/Stop track done** (receiver lives in `ReceiverViewModel.kt`; `MainActivity` only builds the UI).
A. [x] Compose state + `Button` toggling Running/Stopped label
B1. [x] `Greeting` takes `onStart: () -> Unit` / `onStop: () -> Unit` callbacks (events flow Greeting → owner)
B. [x] Start/Stop opens/closes the receiver: `socket` property; `startReceiver()` launches a `Dispatchers.IO` coroutine that creates `DatagramSocket(50505)` once, loops on `s.receive(packet)`, inside `try / catch (e: SocketException) / finally { track.stop(); track.release(); s.close() }`; `stopReceiver()` does `socket?.close(); socket = null` (closing the socket is what ends the loop). Understood: cleanup goes in `finally` because the loop only exits by exception.
C. [x] packets/s on screen: `packetsPerSec` Compose state (`mutableIntStateOf`) passed into `Greeting` as a parameter (state flows owner → Greeting); set in the once-per-second `if` before `counter = 0`. `s.soTimeout = 1000` + inner `try { s.receive(packet) } catch (e: SocketTimeoutException) { packetsPerSec = 0; counter = 0; lastReport = now; continue }` so the count drops to 0 when the PC stops (a timeout is not an error; `SocketTimeoutException` is not a `SocketException`).
D. [x] Rotation-safe. Learned: rotating destroys and recreates the Activity and its Composition, so Activity properties and `remember` values are lost (`remember` survives recomposition only); the old `lifecycleScope` coroutine kept running because blocking `receive()`/`write()` never check cancellation → second `DatagramSocket(50505)` → `BindException` crash. Fix: `class ReceiverViewModel : ViewModel()` obtained with `private val vm: ReceiverViewModel by viewModels()` (created lazily on first use); it holds `socket`, `packetsPerSec` and `running` (both `var … by mutableStateOf/mutableIntStateOf(…)` with `private set`), `startReceiver()` (`if (running) return; running = true` before `viewModelScope.launch(Dispatchers.IO)`; `running = false` + `packetsPerSec = 0` in `finally`), `stopReceiver()`, and `onCleared()` closes the socket. `Greeting` takes `running: Boolean` and only calls `onStart`/`onStop` (single source of truth in the ViewModel). Verified on the phone: rotate while playing keeps sound/count/button, Stop/Start after rotating works, no crash.
   - Remaining small edge: Start→Stop within a few ms can run `stopReceiver()` before the coroutine sets `socket` (Stop then does nothing; pressing Stop again works).
   - Reading crashes: `adb logcat -b crash`; find the first stack line with our package (`MainActivity$startReceiver$1` vs `ReceiverViewModel$startReceiver$1` tells which build crashed).

**Phase 3 done** (Windows loopback capture with `cpal`). The GUI now streams real PC audio; the 440 Hz tone is gone from `stream.rs` (recoverable from git, e.g. commit `fa21141` or earlier). Capture is Windows-only for now (on the Linux laptop, loopback would need PulseAudio/PipeWire monitor sources).
Use **cpal 0.18** (`cargo add cpal@0.18`, pinned). 0.18 API notes: `cpal::default_host()`, `host.default_output_device() -> Option`, device name via `{}` (Display; `name()` was removed), `device.default_output_config() -> Result<SupportedStreamConfig>` with `.sample_rate()` (plain `u32`), `.channels()`, `.sample_format()`, `.config()`; `build_input_stream(config, data_cb, err_cb, None)` takes config by value and does not start the stream (call `.play()`); traits `use cpal::traits::{HostTrait, DeviceTrait, StreamTrait}`. In 0.18 an input stream on an *output* device is WASAPI loopback; the next cpal release replaces this with `build_loopback_stream` and renames `play` → `start`.
3.1 [x] `src/bin/devices.rs`: print the default output device and its default config (rate, channels, format). Concept: trait methods need the trait imported. Result on the Windows PC: "Headphones (BGVP T01Pro)", 48000, 2, f32 (matches our format; no resampling needed).
3.2 [x] Loopback input stream on that device (`build_input_stream` on the output device, `move` closure with `Arc<AtomicUsize>` `fetch_add`, main loop `swap(0)` every 1 s). Result: steady 96000 samples/s while audio plays (48000 × 2 channels); **0 when Windows plays nothing** (WASAPI loopback sends no callbacks during silence; matters for pacing in 3.5). One `stream error: A buffer underrun or overrun occurred.` at startup is harmless.
3.3 [x] `fn f32_to_i16(sample: f32) -> i16`: `clamp(-1.0, 1.0)` → `* 32767.0` → `.round()` → `as i16` (parenthesize the product: `as` binds tighter than `*`; round/cast only after scaling). Tested with `assert_eq!` (0.0→0, 0.5→16384, ±1.0→±32767, 1.3→32767, -2.0→-32767). Learned: `as` float→int truncates toward zero and saturates.
3.4 [x] Callback → `std::sync::mpsc` channel → main (commit `be66213`): callback converts `for &s in data` → `f32_to_i16` → `Vec<i16>` → `let _ = tx.send(...)` (never `.expect()` in the callback); main loops on `rx.recv()` adding `.len()`; ~96,000/s (sometimes 96,960 = one extra 960-sample chunk in a >1 s window). Learned: `recv()` blocks, so nothing prints during silence (same as Android `receive()` before `soTimeout`); `recv_timeout` also *takes* an item, so use it instead of `recv`, never alongside. Asserts live in `src/bin/f32_to_i16.rs`.
3.5a [x] **Phase 3 milestone reached: PC audio plays on the phone** (verified, full audio; target was the phone's Tailscale IP, hardcoded in `send_to`). Understood: the sound card's clock paces the data, so adding our own `Instant` pacing would mean two drifting clocks. In `devices.rs`: accumulate received chunks in a `pending: Vec<i16>`; while it holds ≥ 960 samples, take 960 (`drain(..960)`), turn them into 1,920 little-endian bytes (same as `build_one_frame`), `send_to` the phone (socket bound once). No `Instant` pacing: the sound card's clock paces the loop. Milestone: PC audio plays on the phone.
3.5b [x] Tested in the GUI: Start plays PC audio on the phone, Stop during silence returns immediately (no freeze), Start again works. Known: a bad IP in the text box panics the thread and then `join().expect` crashes the GUI (pre-existing; fix later). Move capture into `stream.rs` replacing the tone; GUI Start/Stop drives it; stop flag checked via `recv_timeout` so Stop works during silence; drop the cpal `Stream` to end capture.

**Current track: Background playback (R1)** — moved ahead of Phase 4 by me (2026-12-16). Goal: sound keeps playing with the screen off or the app in the background.
BG0 [ ] Baseline: with today's app, start playback, turn the screen off / switch apps, note how long sound lasts (Xiaomi HyperOS may cut it fast).
BG1 [x] Works: Start → created/started, Stop → destroyed. Verified the motivation for BG2: after pressing Home, `onDestroy` appeared by itself within 1–2 min. Names: class, file and manifest all use `PlayBackService` (capital B). Empty `class PlayBackService : Service()` (`onBind` returns `null`; log in `onCreate` / `onStartCommand` (return `START_NOT_STICKY`) / `onDestroy`); `<service android:name=".PlayBackService" android:exported="false" />` in the manifest; Start/Stop lambdas also call `startService(Intent(this, PlayBackService::class.java))` / `stopService(...)`. Concepts: Service vs Activity, `Intent`, `::class.java`. A plain background service is stopped by Android ~1 min after the app leaves the screen (Android 8+), which motivates BG2.
BG2 [x] **Verified on the phone: after pressing Home, no `onDestroy` for minutes** (unlike BG1). Manifest also has `POST_NOTIFICATIONS`. Needed a dependency update: the 4-argument `ServiceCompat.startForeground` needs androidx.core ≥ 1.12.0 (was 1.10.1). `android/gradle/libs.versions.toml` now: coreKtx 1.19.1, kotlin 2.5.0 (also drives the `kotlin-compose` plugin via the same `version.ref`; AGP 9 has built-in Kotlin, so no separate kotlin-android plugin). Kotlin 2.5.0 needs an up-to-date Android Studio: an older one shows "Some Kotlin runtime libraries has an unsupported binary format" and false red errors (Gradle still builds). Updated Android Studio on the Windows PC (2026-12-17); **update it on the Linux laptop too** (or set kotlin back to 2.2.10, which also builds with these libraries). Don't click "Downgrade all Kotlin runtime libraries". The updated libraries (core 1.19.1, Compose BOM 2026.12.00, lifecycle 2.11.1) also need **compileSdk 37.1** (`checkAarMetadata` fails at build/install time, not at `compileDebugKotlin`): install Android 17 / API 37.1 in SDK Manager and set `compileSdk { version = release(37) { minorApiLevel = 1 } }` in `android/app/build.gradle.kts`; keep `targetSdk = 36`. Done 2026-12-17 (compileSdk 37.1). Notification toggle in Settings was greyed out: the manifest lacked `POST_NOTIFICATIONS` (Android 13+ won't let the user enable notifications for an app that doesn't declare it). Fix: add the permission, reinstall, then enable in Settings; runtime request comes later, lifecycle 2.11.1, activityCompose 1.13.0, composeBom 2026.12.00, junit-ext 1.3.0, espresso 3.7.0. Manifest permissions/type and `ContextCompat.startForegroundService` are done. Foreground service: permissions `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `POST_NOTIFICATIONS` (runtime request on Android 13+); `android:foregroundServiceType="mediaPlayback"`; notification channel (API 26+); `ContextCompat.startForegroundService(...)` and, within a few seconds, `ServiceCompat.startForeground(this, id, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)`.
BG3 [ ] (explained 2026-12-17) Turn `class ReceiverViewModel : ViewModel()` into `object Receiver` (singleton shared by Activity and Service; a Service can't own a ViewModel), replace `viewModelScope` with `private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)`, drop `onCleared`; service calls `Receiver.startReceiver()` after `startForeground` and `Receiver.stopReceiver()` in `onDestroy`; MainActivity reads `Receiver.running` / `Receiver.packetsPerSec` and its lambdas only start/stop the service. Move the receiver loop from `ReceiverViewModel` into the service (own `CoroutineScope(SupervisorJob() + Dispatchers.IO)`, cancelled + socket closed in `onDestroy`). Shared UI state (`running`, `packetsPerSec`) moves to a Kotlin `object` holding Compose state, so the screen still shows it. Stop = `stopService`.
BG4 [ ] `WifiLock` while playing (`WIFI_MODE_FULL_LOW_LATENCY` on API 29+, else `WIFI_MODE_FULL_HIGH_PERF`) — also a latency win.
BG5 [ ] Test 10+ min screen off. If HyperOS still kills it: app battery saver "No restrictions" + Autostart on. Optional: a Stop button in the notification.
Then back to Phase 4 (4.1 not started).

**Paused: Phase 4** (header + jitter buffer). Chosen over phone-controlled Start/Stop so the control messages can reuse the header format later.
4.1 [ ] PC adds the 12-byte header (`b"AS"`, version 1, codec 0, `seq: u32` and `timestamp: u32` with `to_be_bytes()`, both `wrapping_add` — this also fixes the old 24.8 h overflow); packet = 1,932 bytes. Phone skips it: `track.write(buf, 12, packet.length - 12)`. Check: clean sound, Logcat length 1932.
4.2 [ ] Phone parses the header (check magic/version, read seq big-endian, e.g. `ByteBuffer.wrap(buf)` / `getInt(4)`), counts lost and out-of-order packets per second in Logcat.
4.3 [ ] Phone ignores packets not from the chosen PC (check `packet.address`) — Phase 4 access control.
4.4 [ ] Jitter buffer: receiver coroutine stores payloads by seq; player coroutine starts after ~50 ms buffered and plays in order every 10 ms; missing → silence, late → drop, > ~150 ms → drop oldest.
4.5 [ ] On-screen stats (buffer ms, lost, late) and adjustable target buffer. Milestone: smooth, ~60–100 ms delay.
Later: phone-controlled Start/Stop (control message phone → PC on 50506, sets the same stop flag; part of Phase 6).
Latency notes (discussed before 4.1): rough budget = capture ~10 ms + chunking ~0–10 ms + Wi-Fi ~2–10 ms (much more through a Tailscale relay) + AudioTrack buffer + Android output ~20–50 ms. Quick wins: send to the phone's LAN IP (192.168.2.13), not the Tailscale IP (**done, verified: direct LAN IP is noticeably better**); 5 GHz Wi-Fi; `AudioTrack.Builder().setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)` and a smaller buffer; `WifiLock` `WIFI_MODE_FULL_LOW_LATENCY` (stops phone Wi-Fi power-save bursts). Quick-win step **deferred by me (do later)**: Q1 [ ] `setPerformanceMode(PERFORMANCE_MODE_LOW_LATENCY)` (API 26+, minSdk is 24 → `if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)` on the builder) + log `track.bufferSizeInFrames` as ms, compare buffer ×2 vs ×1. (Explanation already given; skipped for now.) Main fix: today latency can creep up (blocking `write()` queues every late burst and never catches up); the 4.4 jitter buffer holds a fixed target and drops the oldest when over it. Trade-off: lower target = more dropouts. Opus (R4) adds a few ms.

## Requirements (my wish list, added 2026-12-16)

Status: ✅ done · 🟡 partly done · ⬜ not started. Keep this table updated as phases finish.

| # | Requirement | Status | Where it fits / notes |
|---|-------------|--------|-----------------------|
| R1 | Phone keeps playing with the screen off | ⬜ (current track) | Moved ahead (BG0–BG5); originally Phase 6: foreground service (`mediaPlayback` + `FOREGROUND_SERVICE_MEDIA_PLAYBACK`) + `WifiLock`. Today the receiver lives in a ViewModel, so Android may pause or kill it when the screen is off. |
| R2 | PC acts like a server: when a phone connects, the PC starts sending right away | ⬜ | Phase 6: the phone sends "send to me" (control message on 50506); the PC starts the stream thread for that phone. Today the user types the phone's IP into the PC GUI and presses Start. Goes with the "phone is the controller" decision. |
| R3 | PC and phone remember each other | ⬜ | Phase 6 pairing: store a **device ID** created by each app on first run (not IP: IPs change; not MAC: Android randomizes the Wi-Fi MAC per network and apps can't read it since Android 10). |
| R4 | Adjustable bitrate | ⬜ | Phase 5 (Opus, e.g. 64–192 kbps). A simpler raw-PCM option: mono or a lower sample rate. |
| R5 | Pair by typing an IP on the PC, or find each other on the same Wi-Fi | 🟡 | Manual IP in the PC GUI works today. Automatic discovery (PC broadcasts on 50506, phone lists PCs) is Phase 6. |
| R6 | Basic protection against attacks | ⬜ | Phase 4.3: phone plays only packets from the chosen PC; header magic/version check (4.2) drops junk. Phase 6: pairing allowlist/ban list by device ID; validate input (a bad IP in the GUI currently crashes it). Optional Phase 7: encrypt/authenticate packets. |
| R7 | Phone chooses which PC to listen to | ⬜ | Phase 6: list of discovered/paired PCs on the phone; Phase 4.3 filtering makes the choice stick. |
| R8 | PC chooses which program's audio to send | ⬜ | **New, not in the original plan.** Needs Windows per-process loopback (Windows 10 2004+/11, `AUDIOCLIENT_ACTIVATION_TYPE_PROCESS_LOOPBACK`). cpal can't do it; the `wasapi` crate likely can (application loopback client) — verify the API when we get there. Suggested as a new phase after Phase 6. |
| R9 | Unplugging the headphones: PC switches to another output automatically and keeps streaming | 🟡 untested | Windows switches its default output by itself. cpal 0.18 says WASAPI default-device streams reroute when the default changes, but our loopback stream may not count as one. Test: stream, unplug, see if the phone keeps playing. If not: rebuild the capture stream on the new default device (catch the stream error / device-changed event). |
| R10 | Setting: play on the PC too, or only on the phone | 🟡 | "Both" is what happens today (loopback copies what the PC plays). "Phone only" needs the PC's own output silenced while still capturing. Options to test: (a) mute the PC's master volume and check whether loopback still gets sound (Windows behavior here must be verified); (b) send Windows output to a silent/virtual device and capture that; (c) with R8's per-process capture, mute that app's own session. Note: in "both" mode the phone lags the PC by the network + buffer delay (~60–150 ms), which sounds like an echo if you hear both. Setting lives in the PC GUI (later also from the phone). |

## Design decisions (already agreed)

- **Transport: Wi-Fi, UDP.** Not USB, not Bluetooth (most Android phones can't act as a Bluetooth A2DP sink). UDP for audio because TCP retransmits stall playback on lossy Wi-Fi. A TCP control channel is optional later.
- **Capture:** WASAPI loopback on Windows, via the `cpal` crate (build an input stream on the default *output* device). Fallback: the `wasapi` crate.
- **Playback:** Android `AudioTrack` in streaming mode.
- **Compression:** start with raw PCM; Opus is an optional later phase.
- **No network or blocking work in the audio callback** (Rust) or on the UI thread (Android).
- **Access control, in stages.** Phase 2–3: none (fixed target IP). Phase 4: phone plays only packets from the PC it chose (check sender address). Phase 6: pairing (code shown on PC) with allowlist/ban list of *device IDs*, not IPs (IPs change; UDP sender addresses can be faked), managed in the PC GUI; manual IP entry as a fallback, which also makes Tailscale work without requiring it (broadcast discovery doesn't cross Tailscale). Optional Phase 7: encrypt/authenticate packets with a key from pairing.
- **Phone app: native Kotlin for Android.** iPad considered (Flutter/KMP) but deferred: iOS builds need a Mac + Xcode, broadcast discovery needs an Apple multicast entitlement, and Flutter lacks built-in low-latency PCM streaming. Keep the protocol platform-neutral; if iPad comes later, prefer Kotlin Multiplatform (share network + jitter buffer, write playback with `AVAudioEngine`). Asked again 2026-12-16: the Android APK cannot run on iPadOS. Routes: (1) native/KMP iOS app — needs a Mac + Xcode (or a cloud macOS build, e.g. GitHub Actions) and signing (free Apple ID = re-sign every 7 days via Sideloadly/AltStore; paid program for longer); needs `NSLocalNetworkUsageDescription`. (2) No-Mac route: the PC also serves a small web page + WebSocket (or WebRTC) stream and the iPad plays it in Safari with the Web Audio API — no install, but TCP-based WebSocket adds latency/stalls and background playback with the screen off is limited.
- **GUI on the PC side is wanted in the future** (likely `egui`, see Phase 6). Keep the streaming logic in functions/modules separate from `main`, so a GUI can drive it later.
- **The phone is meant to be the controller:** pressing Stop (and Start) on the phone should stop/start the PC's sending. Needs a small control message phone → PC (fits Phase 6's "send to me" on port 50506). On the PC it sets the same stop flag the GUI uses, so the sender loop must check the flag even during silence (`recv_timeout`, step 3.5b).

## Audio format (fixed)

- 48,000 Hz, signed 16-bit, stereo, little-endian PCM
- One frame = 10 ms = 480 samples per channel = 1,920 bytes
- Raw PCM bandwidth is about 1.5 Mbps

## Packet format (from Phase 4)

12-byte header followed by the audio payload. Header numbers are big-endian; PCM samples stay little-endian.

| Bytes | Field     | Meaning                                   |
|-------|-----------|-------------------------------------------|
| 0–1   | Magic     | ASCII `AS`                                |
| 2     | Version   | `1`                                       |
| 3     | Codec     | `0` = raw PCM, `1` = Opus                 |
| 4–7   | Sequence  | u32, +1 per packet                        |
| 8–11  | Timestamp | u32 sample position, +480 per packet      |
| 12…   | Payload   | Audio data                                |

Ports: **50505** UDP audio, **50506** UDP discovery.

## Repository layout

```
/
├── CLAUDE.md
├── pc/        # Rust sender (cargo project: pc-speaker)
└── android/   # Kotlin Android app (Android Studio project)
```

Use Git from the start; commit each time a milestone works.

## Phases

0. **Tools and basics.** Install everything; Rust basics (Rust book ch. 1–9, Rustlings); Kotlin basics and Android Basics with Compose. Milestone: hello-world in both.
1. **Android receiver.** INTERNET permission; coroutine on `Dispatchers.IO` with a `DatagramSocket(50505)` writing packets to `AudioTrack`; show the phone's IP; Start/Stop buttons. No header yet.
2. **Rust test-tone sender.** `UdpSocket` sends a 440 Hz sine as 1,920-byte chunks every 10 ms, paced by `Instant` so timing errors don't add up. Milestone: steady beep from the phone.
3. **Windows loopback capture.** `cpal`; convert f32 → i16; set Windows output to 48 kHz (or resample with `rubato`); callback pushes into a channel/ring buffer, a separate thread chunks and sends. Milestone: PC audio plays on the phone.
4. **Header + jitter buffer.** Add the header. Phone: receiver coroutine fills a map keyed by sequence; player coroutine starts after ~50 ms buffered and plays in order every 10 ms; missing packet → silence or repeat; late → drop; buffer > ~150 ms → drop oldest. Adjustable target buffer and on-screen stats. Milestone: smooth, ~60–100 ms delay.
5. **Opus (optional).** Rust `opus` crate (needs CMake), 128 kbps, 10 ms frames, codec byte `1`. Android: `MediaCodec` `audio/opus`, or libopus via NDK for packet-loss concealment.
6. **Polish.** PC broadcasts on 50506, phone lists PCs and replies "send to me" (hold a `MulticastLock`); foreground service of type `mediaPlayback` (+ `FOREGROUND_SERVICE_MEDIA_PLAYBACK`); `WifiLock` with `WIFI_MODE_FULL_LOW_LATENCY`; tray icon (`tray-icon`) or `egui` GUI; `cargo build --release`.

## Known pitfalls

- Windows Firewall can silently block UDP; allow the program on private networks.
- PC and phone must be on the same network; guest networks or AP isolation block it.
- Prefer 5 GHz Wi-Fi.
- Mixing up byte order gives noise or wrong sequence numbers.
- Early on, using `.clone()` freely to satisfy the borrow checker is fine.
