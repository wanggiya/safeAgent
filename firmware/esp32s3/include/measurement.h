#pragma once
#include <cstddef>
#include <cstdint>
#include <limits>

namespace measurement {
inline void increment(uint32_t &value) { if (value != UINT32_MAX) ++value; }
inline uint64_t perSecond(uint32_t count, uint32_t duration) {
  return duration ? uint64_t(count) * 1000 / duration : 0;
}
struct Counts {
  uint32_t deauth = 0, disassoc = 0, beacon = 0;
  uint32_t invalid = 0, otherChannel = 0;
  void observe(const uint8_t *frame, size_t length, unsigned rxState,
               unsigned receivedChannel, unsigned expectedChannel) {
    // SDK sig_len includes four FCS bytes. Never read payload or retain identifiers.
    if (!frame || rxState != 0 || length < 28 || (frame[0] & 0x0f) != 0) {
      increment(invalid); return;
    }
    const auto subtype = frame[0] >> 4;
    if ((subtype == 12 || subtype == 10) && length < 30) { increment(invalid); return; }
    if (subtype == 8 && length < 40) { increment(invalid); return; }
    if (receivedChannel != expectedChannel) { increment(otherChannel); return; }
    if (subtype == 12 && uint64_t(deauth) + disassoc < UINT32_MAX) increment(deauth);
    else if (subtype == 10 && uint64_t(deauth) + disassoc < UINT32_MAX) increment(disassoc);
    else if (subtype == 8) increment(beacon);
  }
};
struct Snapshot { Counts values; uint32_t duration; bool wasActive; };
// Caller serializes callback access. No frame collected during a pause enters a window.
struct Window {
  Counts counts;
  bool active = false;
  uint8_t channel = 1;
  uint32_t start = 0, pauseStart = 0;
  uint64_t pausedMs = 0;
  Snapshot close(uint32_t now) {
    Snapshot out{counts, uint32_t(now - start), active};
    if (active) { active = false; pauseStart = now; }
    counts = {};
    return out;
  }
  void begin(uint32_t now, uint8_t nextChannel) {
    pausedMs += uint32_t(now - pauseStart);
    channel = nextChannel; counts = {}; start = now; active = true;
  }
  void observe(const uint8_t *frame, size_t length, unsigned rxState, unsigned receivedChannel) {
    if (active) counts.observe(frame, length, rxState, receivedChannel, channel);
  }
};
}
