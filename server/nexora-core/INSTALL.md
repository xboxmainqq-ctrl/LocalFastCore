# Installing NEXORA Core

> **Deployment status:** NEXORA is still an early Bedrock server implementation. A successful build and process startup do not mean that retail Bedrock clients can reliably join or that all vanilla gameplay is implemented. Do not replace a production server until the real-client acceptance checks below pass.

## Requirements

- 64-bit Java 21 runtime.
- A host that permits the required TCP signaling port and UDP ICE port range.
- Public HTTPS for NetherNet signaling. Configure the built-in PEM certificate/key support or terminate TLS with a reverse proxy that correctly forwards the signaling requests and WebSocket/HTTP traffic.
- Publicly reachable UDP ICE allocation. Opening TCP alone is insufficient.
- Persistent writable storage for the `data/` directory.

## Install

1. Download the `nexora-install-bundle` artifact produced by the successful **NEXORA Core** GitHub Actions run, or build `server/nexora-core/target/server.jar` with `mvn clean verify` on Java 21.
2. Extract the bundle into an empty server directory.
3. Keep `server.jar`, `start.sh` (or `start.bat`) and `INSTALL.md` together.
4. On Linux, run `chmod +x start.sh && ./start.sh`. On Windows, run `start.bat`.
5. Keep the generated `data/` directory between restarts. Back it up before upgrades.
6. Configure host allocations and TLS before exposing the server publicly.

The default signaling/ICE port is 23472 unless the hosting panel supplies `SERVER_PORT`, `PORT`, or an explicit NEXORA port override. The same allocation must be available over TCP for signaling and UDP for ICE. Confirm the actual values in startup logs and hosting-panel allocation settings.

## Important environment settings

- `NEXORA_PORT`: signaling port; hosting `SERVER_PORT` / `PORT` may supply the default.
- `NEXORA_HTTP_BIND`: signaling bind address (defaults to the main bind address).
- `NEXORA_DATA_DIR`: persistent data directory (defaults to `data`).
- `NEXORA_AUTOSAVE_SECONDS`: autosave interval (defaults to 300).
- `NEXORA_UDP_PORT_MIN` and `NEXORA_UDP_PORT_MAX`: ICE UDP port range (defaults to the signaling port).
- `NEXORA_ADVERTISED_HOST` and the transport's public UDP configuration: public endpoint advertised to clients.
- `NEXORA_STUN_URLS`: optional semicolon-separated STUN URLs.
- `NEXORA_REQUIRE_OFFICIAL_SIGNATURE`: set to `true` only when official Ed25519 signing is configured and the JAR verifies.

Set environment variables in the hosting panel; do not put private keys in scripts or commit them to Git. Preserve the NetherNet operator identity file in the data directory across normal restarts.

## Before production

A release is not production-ready until all of these are demonstrated on the target host:

- HTTPS signaling and public UDP ICE reachability work from outside the host network.
- A retail Bedrock client completes authenticated login, resource-pack negotiation, spawn and chunk streaming.
- Movement, block interaction, inventory, death/respawn and reconnect work in a real client.
- Restart and forced-stop recovery preserve world/player data.
- The exact target host allocation and Java runtime have been tested.
- Known unsupported gameplay and protocol features are accepted for the intended server use.

Keep the previous server installation and a verified data backup until these checks pass. Never use a successful CI build as a substitute for the real-client test.
