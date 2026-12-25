# ADR-001: Mobile Companion LAN-Only Binding & Firewall Configuration

- **Status**: Accepted
- **Context**: Mobile companion communicates with store backend strictly over local Wi-Fi (no cloud/VPS).
- **Decision**: Server binds to `0.0.0.0:8085` (`server.address: ${SERVER_ADDRESS:0.0.0.0}`). Windows firewall rule must allow TCP port 8085 for Private networks only:
  `netsh advfirewall firewall add rule name="ElectroMeublePro Backend" dir=in action=allow protocol=TCP localport=8085 profile=private`
- **Consequences**: Fast local LAN operation without cloud dependency; mobile discovers server via QR pairing or mDNS.
