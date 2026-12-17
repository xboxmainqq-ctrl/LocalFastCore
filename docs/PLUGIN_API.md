# NEXORA Plugin API

## Product boundary

NEXORA Core remains an ordinary Java 21 project built with Maven. Core contributors can read, build, debug and change the server without learning a proprietary language. Plugins are optional extensions; the server must remain useful without any third-party plugin.

The first plugin API is Java-first. Kotlin plugins may be supported because they run on the JVM, but Java is the reference language and the compatibility baseline.

## Existing foundation

The core already contains a lifecycle and module foundation in `ru.nexora.modules`:

- `NexoraModule` defines `descriptor()`, `onLoad(context)`, `onEnable()` and `onDisable()`.
- `ModuleDescriptor` declares a stable module ID, module version, API version, dependencies and required capabilities.
- `ModuleRegistry` validates API versions, duplicate IDs, dependency presence/cycles and granted capabilities. It loads dependencies first, enables modules after loading, and disables them in reverse order. Failed startup triggers rollback.
- `ModuleContext` exposes the module identity, logger and its declared capabilities.

This is the lifecycle foundation, not yet a complete public plugin SDK. The current server does not promise discovery of arbitrary JARs, hot reload, or sandboxing of third-party Java code.

## Compatibility rules

1. Plugins compile against a separately versioned public API artifact, not internal `ru.nexora.*` implementation packages.
2. API versions are explicit. An unsupported API version must fail at startup with a clear diagnostic; never silently load it.
3. Module IDs are stable, lowercase, namespaced identifiers such as `example.economy`.
4. Dependencies are declared, validated and started before dependents.
5. Capabilities are opt-in. A plugin must declare the permissions it needs; operators grant those permissions in server configuration.
6. Lifecycle methods must be fast and must not block the network or world tick thread. Long-running work must use an API-managed executor once that service is introduced.
7. Public API changes require compatibility notes and tests. Internal implementation classes are not compatibility promises.

## Planned JAR entrypoint

The intended packaging is a normal JAR with a service provider entry for the public plugin interface, plus a small manifest describing ID, version, API version, dependencies and requested capabilities. Discovery will be deterministic and will reject duplicate IDs before any plugin is enabled.

The loader is deliberately a later step. It must validate the full plugin set before executing plugin code, use a dedicated class loader per plugin, close loaders during shutdown, and report that Java plugins are trusted code: a class loader is not a security sandbox. Untrusted plugins require a separate process or another real isolation boundary.

## Example direction

The eventual SDK should make common tasks straightforward without exposing core internals:

```java
public final class WelcomePlugin implements NexoraPlugin {
    @Override
    public PluginDescriptor descriptor() {
        return PluginDescriptor.builder("example.welcome")
                .version("1.0.0")
                .apiVersion(NexoraApi.VERSION)
                .build();
    }

    @Override
    public void onEnable(NexoraApi api) {
        api.events().subscribe(PlayerJoinEvent.class, event ->
                event.player().sendMessage("Welcome!"));
    }
}
```

This is a target API sketch, not currently compilable code. The event, player and SDK types must be introduced as stable public contracts before this example is treated as supported.

## Delivery sequence

1. Stabilize the lifecycle, descriptors, dependency validation and capability model.
2. Define a small public API artifact with event registration and safe service access.
3. Add deterministic JAR discovery and manifest validation.
4. Add plugin lifecycle, shutdown cleanup and failure isolation tests.
5. Add game-mode APIs on top of the same public contracts.
6. Add examples, migration notes and a plugin developer guide.

Hot reload is not a v1 requirement. Correct shutdown and clean restart are more important than pretending arbitrary JVM code can always be unloaded safely.
