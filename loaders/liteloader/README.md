# EaglePad LiteLoader integration

**Target:** Minecraft 1.12.2
**Loader:** LiteLoader 1.12.2
**Artifact:** `eaglepad-liteloader-v1.0-pre-1.litemod`

## Implemented in this source package

- LiteLoader entrypoint `LiteModEaglePad`.
- LiteLoader initialization, tick, and shutdown callbacks.
- LWJGL 2 controller backend.
- Shared controller engine bundled into the `.litemod`.
- LiteLoader metadata.

The module was compiled and its `.litemod` package contents were verified in the project owner's Windows environment. It has not yet been launched in Minecraft 1.12.2. The build downloads the Mojang 1.12.2 client JAR on demand and verifies its SHA-1 before compiling; the client JAR is not redistributed in this source package.

The LWJGL 2 backend uses generic button/axis indices. It detects controllers and reads state, but does not yet inject controller input into Minecraft gameplay controls.
