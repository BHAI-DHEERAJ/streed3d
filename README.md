# CypherV6

CypherV6 is a Fabric client mod based on [Aoba Client](https://github.com/Cocolots/Aoba-Client), imported at commit `fa94cc87c07f458ac5199fb96c3293699e1d25c3`. The upstream copyright notices and GPL license are retained; see [LICENSE](LICENSE).

## Build

Use JDK 25 and run `./gradlew build` (or `gradlew.bat build` on Windows). The build downloads Minecraft, Fabric, Gradle and other dependencies from their configured repositories. The resulting jars are in `build/libs/`. GitHub Actions runs the build and tests on pushes and pull requests and uploads the Linux build artifacts. A workflow must actually run successfully before an artifact can be considered verified.

The imported upstream build targets Minecraft 26.3 and Fabric; its dependency versions and availability are inherited from upstream. The internal `aoba` mod ID, package names and configuration filenames remain unchanged for compatibility.

## Modules and ClickGUI

Open the ClickGUI with **Right Shift**. Use the sidebar to choose a category or search for a module. Left-click a module to toggle it; right-click its name or use the gear to open its settings and keybind. The client exposes Triggerbot, StorageESP (chests, barrels, shulker boxes, hoppers and dispensers), FarmESP (nearby planted crops), Freecam, AutoFarm, ItemESP, Nametags, XRay, AutoEat, AutoSneak, NoRender, FOV, Zoom, Fullbright, EntityESP and Tracer. FOV and Zoom work together and restore the original FOV when disabled.

The remaining upstream module classes and internal fields are retained for compatibility with existing mixins but are not registered or available for activation. Third-party addon modules are not loaded into the module list. Use modules only where permitted by the server's rules.

See [SECURITY-REVIEW.md](SECURITY-REVIEW.md) for the scope and limitations of the preliminary security review. Do not treat this source import or its build as a security certification.

The ClickGUI uses one centered module browser with category filters, search and scrollable settings. Recent module rewrites simplify Triggerbot (crosshair target and attack cooldown), AutoEat (hunger-based hotbar food), ItemESP and Tracer. Tracer targets only other players; Fullbright has an adjustable brightness boost and leaves the saved Minecraft gamma unchanged. The remaining requested modules still use the earlier implementations.

## Farm ESP

FarmESP incrementally searches loaded blocks near the player, clusters nearby redstone, machinery, storage, rails and crop blocks, and uses a configurable confidence score before highlighting a group. Nearby water, lava, trapdoors, fence gates, slime, honey, soul sand, magma and TNT are shown only around a qualifying group; minecarts are shown only near one. Toggle categories, choose boxes/tracers/both, set range and confidence, and choose whether to require line of sight. A small HUD lists representative block names, approximate distances and scores. StorageESP also offers boxes, tracers or both.

This is a heuristic, not proof of player placement: Minecraft normally exposes no placement history to clients. Naturally generated structures can be false positives, and scattered or vertical farms may be missed. The scan is bounded to loaded chunks, a vertical range of at most 16 blocks, 1,200 candidates and 200 rendered markers, and is processed over multiple ticks. It does not inspect dispenser inventories or verify component orientation.
