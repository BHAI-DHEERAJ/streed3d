# CypherV6

CypherV6 is a Fabric client mod based on [Aoba Client](https://github.com/Cocolots/Aoba-Client), imported at commit `fa94cc87c07f458ac5199fb96c3293699e1d25c3`. The upstream copyright notices and GPL license are retained; see [LICENSE](LICENSE).

## Build

Use JDK 25 and run `./gradlew build` (or `gradlew.bat build` on Windows). The build downloads Minecraft, Fabric, Gradle and other dependencies from their configured repositories. The resulting jars are in `build/libs/`. GitHub Actions runs the build and tests on pushes and pull requests and uploads the Linux build artifacts. A workflow must actually run successfully before an artifact can be considered verified.

The imported upstream build targets Minecraft 26.3 and Fabric; its dependency versions and availability are inherited from upstream. The internal `aoba` mod ID, package names and configuration filenames remain unchanged for compatibility.

## Modules and ClickGUI

Open the ClickGUI with **Right Shift**. Drag category headers to reposition the floating panels, or use the search panel to filter modules. Left-click a module to toggle it; right-click its name or use the gear to open its settings and keybind. The client exposes AutoMine, Triggerbot, StorageESP (chests, barrels, shulker boxes, hoppers and dispensers), FarmESP (nearby planted crops), Freecam, AutoFarm, ItemESP, Nametags, XRay, AutoEat, AutoSneak, NoRender, FOV, Zoom, Fullbright, EntityESP and Tracer. FOV and Zoom work together and restore the original FOV when disabled.

The remaining upstream module classes and internal fields are retained for compatibility with existing mixins but are not registered or available for activation. Third-party addon modules are not loaded into the module list. Use modules only where permitted by the server's rules.

See [SECURITY-REVIEW.md](SECURITY-REVIEW.md) for the scope and limitations of the preliminary security review. Do not treat this source import or its build as a security certification.

The ClickGUI uses separate compact category panels, a shared search box and independently scrollable settings windows. Panel positions are saved in the global settings file. Recent module rewrites simplify Triggerbot (crosshair target and attack cooldown), AutoEat (hunger-based hotbar food), ItemESP and Tracer. Tracer targets only other players; Fullbright has an adjustable brightness boost and leaves the saved Minecraft gamma unchanged. The remaining requested modules still use the earlier implementations.

## Farm ESP

FarmESP incrementally searches loaded blocks near the player, clusters nearby redstone, machinery, storage, rails and crop blocks, and uses a configurable confidence score before highlighting a group. Nearby water, lava, trapdoors, fence gates, slime, honey, soul sand, magma and TNT are shown only around a qualifying group; minecarts are shown only near one. Toggle categories, choose boxes/tracers/both, set confidence, and choose whether to require line of sight. A small HUD lists representative block names, approximate distances and scores. StorageESP also offers boxes, tracers or both.

This is a heuristic, not proof of player placement: Minecraft normally exposes no placement history to clients. Naturally generated structures can be false positives, and scattered or vertical farms may be missed. The scan uses the effective render-distance chunk square and loaded chunks only, a vertical range of 16 blocks above and below the player, 1,200 candidates and 200 rendered markers; it progresses from nearby chunks over multiple ticks. At large distances, during movement, or in dense farms, the cap and scan time can prevent distant results from appearing. It does not inspect dispenser inventories or verify component orientation.

## Donut-oriented module work

The ClickGUI includes independently configurable **BaseFinder**, **BaseESP**, **StorageESP**, and **AncientDebrisFinder**. Right Shift opens the GUI; left-click toggles a module, and right-click or the gear opens its settings, including its keybind. Settings use the existing profile system under the `aoba/settings` game directory. No new dependencies are required.

BaseESP incrementally checks loaded chunks for block entities and shows bounded container/hopper counts. StorageESP is independently configured and has block-type filters. AncientDebrisFinder incrementally scans loaded Nether blocks, marks *verified* ancient debris and lists coordinates and distances; it does not predict or recover hidden server-side block data. Its vertical scan is limited to 16 blocks in either direction and its results to 256. BaseESP counts only scanned, loaded and selected containers; its rendered markers are capped at 8,192.

### BaseFinder (partial)

BaseFinder scans loaded chunks incrementally, at most 2,500 blocks per tick, in a 33-block-high slice centered on the player. It scores storage, redstone/machinery, crafted deepslate, obsidian concentrations and natural growth context, highlights chunk volumes and lists up to five scores with reasons. Settings allow changing the chunk radius, score threshold, evidence categories and marker color. Results are refreshed after each scan; changing evidence toggles clears old results and starts a new scan. Scores are heuristics, **not probabilities**: naturally generated structures can produce false positives, and unloaded, hidden or out-of-slice blocks are not scanned. Growth is not evidence of player activity on its own. It does not detect tunnels, shafts, live players or placement history; it does not offer hover tooltips or the separate requested subcomponents.

### Architecture and implementation plan

The client targets Fabric and Minecraft 26.3, using Java 25 and Mojang-named APIs. Modules are fields in `ModuleManager`, gated by `AvailableModules`; settings are registered in `SettingManager` and edited in the existing ClickGUI. Modules register and remove event listeners on enable/disable. World rendering uses `Render3DListener`, HUD drawing uses `Render2DListener`, and scans run incrementally on client ticks to avoid unsafe background access to Minecraft world objects. Module keybinds use the existing keybind setting. The existing StorageESP, BaseESP, AncientDebrisFinder and FarmESP should be reused rather than replaced.

The remaining work should add render-only hooks for the farm optimizer; build configurable server-command and feedback handling before RTP or selling automation; add a persistent wheel editor and region-boundary configuration within the existing UI; and only then implement a fail-safe hunt state machine with navigation that can stop immediately. Automated navigation, command semantics and region mapping require in-game/server verification and should not be inferred from the client alone.

### Remaining scope

Base Finder is partial as described above. Farm Optimizer, Donut Wheel, Auto RTP, Auto Base Hunt, Auto Sell and Region Map are not implemented. Server commands, failure messages and region boundaries require server-specific configuration or observations; base probability cannot be established reliably from ordinary client data. These features need their own implementation and testing rather than assumed server support. Existing FarmESP is a separate farm-structure heuristic, not a replacement for Base Finder or Farm Optimizer. No specification was provided for the unidentified remaining modules in the reference.

## AutoMine

Enable AutoMine in the World category of the ClickGUI (Right Shift), then look at a block to mine it continuously using normal Minecraft mining mechanics. It stops targeting when you look away, open a screen, release mouse capture or lose window focus; it does not attack entities. Right-click the module in the ClickGUI to configure its optional toggle or momentary keybind. Server protection and normal reach, tool and mining-speed rules still apply.

## SpawnMinimap

Enable **SpawnMinimap** under Render in the Right Shift ClickGUI; right-click it to configure its keybind and settings. It is a north-up, coordinate-only display: no blocks, terrain, biomes or entities are read. The amber dot marks X=0, Z=0, and the cyan arrow marks the player and their facing. The view automatically expands to fit both markers; **Minimum half-span** controls the closest zoom. Size, background opacity, horizontal/vertical screen position, compass, coordinates and distance/bearing can be changed in the module settings and are saved with the profile.

Distance is `sqrt(X² + Z²)` using the player's current dimension coordinates. The origin is always the numerical coordinate (0,0), not the world's actual spawn point or a home, and no Nether-to-Overworld coordinate conversion is applied. Actual spawn can be elsewhere; other dimensions do not provide an Overworld location from client coordinates alone.

## Block ESP scanning

StorageESP (the module implemented by `ChestESP`) draws boxes and/or tracers without text. StorageESP and BaseESP scan loaded chunks within the client's effective render-distance chunk square instead of a fixed block-distance setting. Scanning is incremental (16 chunks per tick) and refreshes periodically; the server's view distance and sent chunk data can further limit what is available. Both render at most 8,192 markers. BaseESP is separate and retains its optional **Count panel**; FarmESP has its own optional **Structure list**. Disable those settings if you do not want their HUD text. FarmESP also scans horizontally to render distance, but its bounded, player-height scan and candidate/render caps mean it may not show all distant farms. The separate AncientDebrisFinder and BaseFinder are not ESP modules and retain their existing limited scanning ranges.

## AutoSugarcane

Enable **AutoSugarcane** in World through Right Shift. It scans loaded blocks incrementally and selects the nearest visible sugarcane within normal reach. Immediately before mining it verifies that the target is cane, the block below is cane, and the block below that is not cane. It only mines that second block; higher cane falls through normal game mechanics. Configure radius, delay, reach, inventory and durability pauses, optional X/Z farm-center filter and estimated price in its settings.

**Collection limitation:** this implementation does not walk or pathfind. “Wait for collection” waits briefly for nearby drops and asks you to walk over them; pickup is the normal Minecraft mechanic. Disable it to continue harvesting without waiting. The harvested count is observed client-side block removals, not a server-confirmed sale or count of all upper blocks. Collected count is an estimate from inventory increases and may include manually added sugarcane; price and hourly rate are estimates. Server protection, network lag, changing blocks and anti-cheat may prevent or undo harvesting. AutoMine and the manual attack key pause AutoSugarcane to avoid conflicting mining actions.

## ClickGUI appearance

Open the ClickGUI and right-click **ClickGUI** in Misc (or click its gear). The settings change the category panels' theme, font, font size and column width. These are saved like other module settings and apply whether the ClickGUI entry is toggled on or off. Column width changes retain your panel positions, so drag panels apart if they overlap. The font choices are the bundled Lato and Helvetica; HUD and settings-window styling are not changed.
