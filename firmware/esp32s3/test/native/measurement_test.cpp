#include "measurement.h"
#include <cassert>
#include <cstdio>

int main() {
  measurement::Counts c;
  uint8_t frame[40] = {};
  frame[0] = 0xc0; c.observe(frame, 30, 0, 6, 6);
  frame[0] = 0xa0; c.observe(frame, 30, 0, 6, 6);
  frame[0] = 0x80; c.observe(frame, 40, 0, 6, 6);
  assert(c.deauth == 1 && c.disassoc == 1 && c.beacon == 1);
  c.observe(nullptr, 40, 0, 6, 6);
  c.observe(frame, 1, 0, 6, 6);
  c.observe(frame, 39, 0, 6, 6);
  frame[0] = 0xc0; c.observe(frame, 29, 0, 6, 6);
  c.observe(frame, 30, 1, 6, 6);
  frame[0] = 0xc4; c.observe(frame, 30, 0, 6, 6); // data type
  frame[0] = 0xc1; c.observe(frame, 30, 0, 6, 6); // unsupported version
  assert(c.invalid == 7 && c.deauth == 1);
  frame[0] = 0xc0; c.observe(frame, 30, 0, 7, 6);
  assert(c.otherChannel == 1 && c.deauth == 1);
  frame[0] = 0x40; c.observe(frame, 28, 0, 6, 6); // unrelated management
  assert(c.deauth == 1 && c.beacon == 1);
  frame[0] = 0xc0; frame[1] = 0x08; c.observe(frame, 30, 0, 6, 6); // retry is an observation
  assert(c.deauth == 2);
  c.deauth = UINT32_MAX; c.observe(frame, 30, 0, 6, 6);
  assert(c.deauth == UINT32_MAX);
  assert(measurement::perSecond(30, 3000) == 10);
  assert(measurement::perSecond(29, 3000) == 9);
  assert(measurement::perSecond(UINT32_MAX, 1) == uint64_t(UINT32_MAX) * 1000);
  assert(measurement::perSecond(20, 0) == 0);
  measurement::Window w;
  frame[0] = 0xc0;
  w.begin(100, 6); w.observe(frame, 30, 0, 6);
  auto first = w.close(3100);
  assert(first.wasActive && first.duration == 3000 && first.values.deauth == 1);
  w.observe(frame, 30, 0, 6); // Explicit serial/scan pause, not a new count.
  w.close(4000); // Repeated close must not restart the pause clock.
  w.begin(5100, 7);
  assert(w.pausedMs == 2100 && w.counts.deauth == 0);
  w.observe(frame, 30, 0, 6); // Old-channel callback after hop must not be attributed to 7.
  w.observe(frame, 30, 0, 7);
  auto second = w.close(6100);
  assert(second.duration == 1000 && second.values.deauth == 1 && second.values.otherChannel == 1);
  w.begin(UINT32_MAX - 9, 6);
  assert(w.close(10).duration == 20); // millis rollover, unsigned elapsed time.
  std::puts("PASS: classification, lengths, RX errors, channels, retries, saturation, normalized duration, pause/resume, channel transitions, timer rollover");
}
