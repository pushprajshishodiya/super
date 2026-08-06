---
name: Implement a stubbed feature
about: Track turning one of the scaffold's TODOs into a real implementation
title: "[Implement] "
labels: enhancement
---

**Module / TODO location**
e.g. `core/network/src/.../TransportBackends.kt` — `WifiDirectTransport`

**What needs to be built**
Reference the relevant section of `README.md` / `docs/API.md` if
applicable.

**Suggested approach / API**
(e.g. which Android API, which third-party library)

**Dependencies on other unimplemented pieces**
Does this need pairing/handshake done first? A specific `core:*` module?

**Definition of done**
- [ ] Real implementation replacing the stub/TODO
- [ ] Unit tests
- [ ] Manual test on at least 2 physical devices / OEM skins
- [ ] Security checklist reviewed if this touches permissions, crypto, or
      a new transport
