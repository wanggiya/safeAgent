// safeAgent ESP32-S3 radio sensor — protocol v1 (see protocol/event.schema.json).
// Build/flash/smoke evidence: docs/status/F1_SENSOR_VALIDATION.md; F1 also requires a one-hour soak.
//
// PASSIVE / LISTEN-ONLY: counts 802.11 management frames and runs passive AP scans.
// Never transmits deauth/disassoc/beacon frames, never captures payloads.
//
// Output: one JSON object per line on native USB CDC (Serial), 115200 nominal.
// Input:  one JSON command per line: {"cmd":"ping"} | {"cmd":"set_channel_mode","mode":"hop"|"fixed","ch":6}
#include <Arduino.h>
#include <ArduinoJson.h>
#include <WiFi.h>
#include <esp_wifi.h>

static const char *FW_VERSION = "0.2.2";
static const uint32_t RATE_WINDOW_MS = 1000;
static const uint32_t SCAN_INTERVAL_MS = 30000;
static const uint32_t HEARTBEAT_MS = 10000;
static const size_t MAX_CMD_LEN = 256;
static const size_t MAX_EVENT_LEN = 1024;
static const size_t TX_QUEUE_BYTES = 16384;
static const uint8_t MAX_CH = 11;  // Conservative baseline: channels 1..11.

static volatile uint32_t deauthCount = 0;
static volatile uint32_t beaconCount = 0;
static portMUX_TYPE counterMux = portMUX_INITIALIZER_UNLOCKED;
static uint32_t lastRate = 0;
static uint32_t seq = 0;
static bool hopMode = true;
static uint8_t curCh = 1;

// Promiscuous RX callback runs in the Wi-Fi task: keep it tiny, count only, no allocation.
static void IRAM_ATTR sniffer(void *buf, wifi_promiscuous_pkt_type_t type) {
  if (type != WIFI_PKT_MGMT) return;
  const auto *pkt = static_cast<const wifi_promiscuous_pkt_t *>(buf);
  if (pkt->rx_ctrl.sig_len < 1) return;
  const uint8_t subtype = (pkt->payload[0] >> 4) & 0x0F;
  portENTER_CRITICAL(&counterMux);
  if (subtype == 0x0C || subtype == 0x0A) deauthCount++;  // deauth / disassoc
  else if (subtype == 0x08) beaconCount++;                // beacon
  portEXIT_CRITICAL(&counterMux);
}

// All output goes through ArduinoJson so attacker-controlled strings (SSIDs) are escaped.
static void emit(const char *type, JsonDocument &data) {
  JsonDocument doc;
  doc["v"] = 1;
  doc["seq"] = seq++;
  doc["ts"] = millis();
  doc["src"] = "esp32";
  doc["type"] = type;
  doc["data"] = data;
  // The core's 256-byte default queue can discard bytes during AP-report bursts. Serialize a
  // complete bounded line first, then wait for room instead of feeding it one byte at a time.
  static char frame[MAX_EVENT_LEN];
  const size_t length = measureJson(doc);
  if (length + 1 > sizeof(frame)) return;  // seq remains consumed: a whole dropped event is visible.
  serializeJson(doc, frame, sizeof(frame));
  frame[length] = '\n';
  const uint32_t waitStart = millis();
  while (Serial.availableForWrite() < static_cast<int>(length + 1)) {
    if (millis() - waitStart >= 1000) return;  // bounded backpressure, no partial line deliberately sent
    delay(1);
  }
  Serial.write(reinterpret_cast<const uint8_t *>(frame), length + 1);
}

static void startPromiscuous() {
  wifi_promiscuous_filter_t filt = {};
  filt.filter_mask = WIFI_PROMIS_FILTER_MASK_MGMT;
  esp_wifi_set_promiscuous_filter(&filt);
  esp_wifi_set_promiscuous_rx_cb(&sniffer);
  esp_wifi_set_promiscuous(true);
  esp_wifi_set_channel(curCh, WIFI_SECOND_CHAN_NONE);
}

static void scanAPs() {
  // Passive scan: no probe requests. Sensing/rate reporting pauses during the scan.
  esp_wifi_set_promiscuous(false);
  const int n = WiFi.scanNetworks(false, true, true, 120, hopMode ? 0 : curCh);
  for (int i = 0; i < n && i < 64; i++) {  // bounded report burst, even in a crowded environment
    JsonDocument d;
    d["ssid"] = WiFi.SSID(i);       // untrusted, escaped by serializer
    String bssid = WiFi.BSSIDstr(i);
    bssid.toLowerCase();
    d["bssid"] = bssid;
    d["ch"] = WiFi.channel(i);
    d["rssi"] = WiFi.RSSI(i);
    d["auth"] = static_cast<int>(WiFi.encryptionType(i));
    emit("ap_seen", d);
  }
  WiFi.scanDelete();
  portENTER_CRITICAL(&counterMux);
  deauthCount = 0; beaconCount = 0;
  portEXIT_CRITICAL(&counterMux);
  lastRate = millis();  // Never label a scan interruption as a normal one-second rate window.
  startPromiscuous();
}

static void reply(const char *type, const char *what, const char *detail = nullptr) {
  JsonDocument d;
  d["what"] = what;
  if (detail) d["detail"] = detail;
  emit(type, d);
}

static void handleCommand(const char *line) {
  JsonDocument cmd;
  if (deserializeJson(cmd, line)) { reply("error", "bad_json"); return; }
  const char *c = cmd["cmd"] | "";
  if (strcmp(c, "ping") == 0) { reply("ack", "ping"); return; }
  if (strcmp(c, "set_channel_mode") == 0) {
    const char *mode = cmd["mode"] | "";
    if (strcmp(mode, "hop") == 0) { hopMode = true; reply("ack", "set_channel_mode", "hop"); return; }
    const int ch = cmd["ch"] | 0;
    if (strcmp(mode, "fixed") == 0 && ch >= 1 && ch <= MAX_CH) {
      hopMode = false;
      curCh = static_cast<uint8_t>(ch);
      esp_wifi_set_channel(curCh, WIFI_SECOND_CHAN_NONE);
      reply("ack", "set_channel_mode", "fixed");
      return;
    }
    reply("error", "bad_args");
    return;
  }
  reply("error", "unknown_cmd");  // no other commands exist by design (no shell, no TX)
}

static void pollSerial() {
  static char buf[MAX_CMD_LEN + 1];
  static size_t len = 0;
  static bool overflow = false;
  while (Serial.available() > 0) {
    const int ch = Serial.read();
    if (ch == '\n' || ch == '\r') {
      if (overflow) reply("error", "cmd_too_long");
      else if (len > 0) { buf[len] = '\0'; handleCommand(buf); }
      len = 0; overflow = false;
    } else if (len < MAX_CMD_LEN) {
      buf[len++] = static_cast<char>(ch);
    } else {
      overflow = true;
    }
  }
}

void setup() {
  Serial.setTxBufferSize(TX_QUEUE_BYTES);  // configure before begin() enables USB interrupts
  Serial.setRxBufferSize(512);  // includes room to detect/reject a command beyond the 256-byte limit
  Serial.begin(115200);
  delay(500);
  WiFi.persistent(false);
  WiFi.setAutoReconnect(false);
  WiFi.mode(WIFI_STA);
  WiFi.disconnect();
  wifi_country_t country = {"US", 1, MAX_CH, 20, WIFI_COUNTRY_POLICY_MANUAL};
  esp_wifi_set_country(&country);
  startPromiscuous();
  lastRate = millis();
  JsonDocument d;
  d["fw"] = FW_VERSION;
  d["board"] = "esp32s3-n8r8";
  d["psram"] = ESP.getPsramSize();
  emit("hello", d);
  // TODO F3: NimBLE passive scan -> "ble_seen" (trackers, advert spam).
  // TODO F4: BLE GATT notify transport (needed for iPhone).
}

void loop() {
  static uint32_t lastScan = 0, lastBeat = 0;
  const uint32_t now = millis();
  pollSerial();
  if (now - lastRate >= RATE_WINDOW_MS) {
    portENTER_CRITICAL(&counterMux);
    const uint32_t d = deauthCount, b = beaconCount;
    deauthCount = 0; beaconCount = 0; lastRate = now;
    portEXIT_CRITICAL(&counterMux);
    JsonDocument dr; dr["per_s"] = d; dr["ch"] = curCh; emit("deauth_rate", dr);
    JsonDocument br; br["per_s"] = b; br["ch"] = curCh; emit("beacon_rate", br);
    if (hopMode) {
      curCh = (curCh % MAX_CH) + 1;
      esp_wifi_set_channel(curCh, WIFI_SECOND_CHAN_NONE);
    }
  }
  if (now - lastScan >= SCAN_INTERVAL_MS) { lastScan = now; scanAPs(); }
  if (now - lastBeat >= HEARTBEAT_MS) {
    lastBeat = now;
    JsonDocument hb; hb["uptime_s"] = now / 1000; hb["heap"] = ESP.getFreeHeap(); hb["hop"] = hopMode;
    emit("heartbeat", hb);
  }
  delay(5);
}
