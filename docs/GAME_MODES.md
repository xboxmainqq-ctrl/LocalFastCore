# NEXORA Game Modes

## Principle

A game mode is a first-class extension built on the public NEXORA Plugin API. It is not a fork of the server and it must not require editing core source code.

Examples include Survival, Creative, Hardcore, RPG, Skyblock, Minigames and operator-created custom modes.

## Responsibilities

A mode may eventually contribute:

- rules and player lifecycle policy (join, respawn, death);
- world selection and generation configuration;
- gameplay event handlers;
- commands and permissions;
- recipes, items and progression systems;
- mode-specific configuration and persistent data.

A mode must not directly own the Bedrock transport, packet codecs, authoritative session state or storage internals. Those remain core responsibilities exposed only through reviewed public services.

## Composition model

A server installation may enable one primary mode and any number of compatible supporting plugins. A mode can declare dependencies on other modules. The module registry already provides deterministic dependency ordering and lifecycle rollback; a dedicated mode-selection and validation layer still needs to be implemented.

Example installation layout (target layout, not yet implemented):

```text
NEXORA/
  server.jar
  plugins/
    economy.jar
    custom-items.jar
  modes/
    survival.jar
    rpg.jar
  config/
    server.yml
    permissions.yml
```

The operator chooses the active mode in configuration. Startup must reject a missing mode, duplicate mode ID, incompatible API version, missing dependency or ungranted capability before the server admits players.

## Runtime safety

- Core owns the authoritative world tick and determines when gameplay callbacks run.
- Plugin callbacks run on documented execution contexts; world mutations are only allowed through the appropriate server-thread API.
- Every event dispatch has defined ordering and cancellation semantics.
- Plugins cannot bypass capability checks by receiving internal core objects.
- A plugin exception is logged with its module ID and event context. Critical lifecycle failures abort startup; ordinary event failures must not crash the server.
- Disabling a mode requires a defined policy for online players and mode-owned state. Until that exists, mode changes require a clean server restart.

## Implementation order

1. Publish stable player/world/event service interfaces.
2. Define `NexoraGameMode` and immutable mode metadata.
3. Implement mode selection, validation and lifecycle integration.
4. Add a minimal built-in Survival mode as the reference implementation.
5. Add an example external mode and integration tests.
6. Document how to create, configure, test and distribute a mode.

The current core has module lifecycle infrastructure and gameplay runtime components, but does not yet have a complete external plugin loader or selectable game-mode system. This document describes the intended contract, not completed functionality.
