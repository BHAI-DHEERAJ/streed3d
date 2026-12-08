# CypherV6

CypherV6 is a Fabric client mod based on [Aoba Client](https://github.com/Cocolots/Aoba-Client), imported at commit `fa94cc87c07f458ac5199fb96c3293699e1d25c3`. The upstream copyright notices and GPL license are retained; see [LICENSE](LICENSE).

## Build

Use JDK 25 and run `./gradlew build` (or `gradlew.bat build` on Windows). The build downloads Minecraft, Fabric, Gradle and other dependencies from their configured repositories. The resulting jars are in `build/libs/`. GitHub Actions runs the build and tests on pushes and pull requests and uploads the Linux build artifacts. A workflow must actually run successfully before an artifact can be considered verified.

The imported upstream build targets Minecraft 26.3 and Fabric; its dependency versions and availability are inherited from upstream. The internal `aoba` mod ID, package names and configuration filenames remain unchanged for compatibility.

## Modules and ClickGUI

Open the ClickGUI with **Right Shift**. Drag category headers to reposition the floating panels, or use the search panel to filter modules. Left-click a module to toggle it; right-click its name or use the gear to open its settings and keybind. The client exposes AutoMine, Triggerbot, Freecam, ItemESP, Nametags, XRay, AutoEat, AutoSneak, NoRender, FOV, Zoom, Fullbright, EntityESP and Tracer. FOV and Zoom work together and restore the original FOV when disabled.

The remaining upstream module classes and internal fields are retained for compatibility with existing mixins but are not registered or available for activation. Third-party addon modules are not loaded into the module list. Use modules only where permitted by the server's rules.

See [SECURITY-REVIEW.md](SECURITY-REVIEW.md) for the scope and limitations of the preliminary security review. Do not treat this source import or its build as a security certification.

The ClickGUI uses separate compact category panels, a shared search box and independently scrollable settings windows. Panel positions are saved in the global settings file. Recent module rewrites simplify Triggerbot (crosshair target and attack cooldown), AutoEat (hunger-based hotbar food), ItemESP and Tracer. Tracer targets only other players; Fullbright has an adjustable brightness boost and leaves the saved Minecraft gamma unchanged. The remaining requested modules still use the earlier implementations.

## Farm ESP


This is a heuristic, not proof of player placement: Minecraft normally exposes no placement history to clients. Naturally generated structures can be false positives, and scattered or vertical farms may be missed. The scan uses the effective render-distance chunk square and loaded chunks only, a vertical range of 16 blocks above and below the player, 1,200 candidates and 200 rendered markers; it progresses from nearby chunks over multiple ticks. At large distances, during movement, or in dense farms, the cap and scan time can prevent distant results from appearing. It does not inspect dispenser inventories or verify component orientation.

## Donut-oriented module work

The ClickGUI includes independently configurable **AncientDebrisFinder**. Right Shift opens the GUI; left-click toggles a module, and right-click or the gear opens its settings, including its keybind. Settings use the existing profile system under the `aoba/settings` game directory. No new dependencies are required.


### Architecture and implementation plan

The client targets Fabric and Minecraft 26.3, using Java 25 and Mojang-named APIs. Modules are fields in `ModuleManager`, gated by `AvailableModules`; settings are registered in `SettingManager` and edited in the existing ClickGUI. Modules register and remove event listeners on enable/disable. World rendering uses `Render3DListener`, HUD drawing uses `Render2DListener`, and scans run incrementally on client ticks to avoid unsafe background access to Minecraft world objects. Module keybinds use the existing keybind setting.

The remaining work should add render-only hooks for the farm optimizer; build configurable server-command and feedback handling before RTP or selling automation; add a persistent wheel editor and region-boundary configuration within the existing UI; and only then implement a fail-safe hunt state machine with navigation that can stop immediately. Automated navigation, command semantics and region mapping require in-game/server verification and should not be inferred from the client alone.

### Remaining scope

Farm Optimizer, Donut Wheel, Auto RTP, Auto Base Hunt, Auto Sell and Region Map are not implemented. Server commands, failure messages and region boundaries require server-specific configuration or observations; base probability cannot be established reliably from ordinary client data. These features need their own implementation and testing rather than assumed server support. No specification was provided for the unidentified remaining modules in the reference.

## AutoMine

Enable AutoMine in the World category of the ClickGUI (Right Shift), then look at a block to mine it continuously using normal Minecraft mining mechanics. It stops targeting when you look away, open a screen, release mouse capture or lose window focus; it does not attack entities. Right-click the module in the ClickGUI to configure its optional toggle or momentary keybind. Server protection and normal reach, tool and mining-speed rules still apply.

## SpawnMinimap

Enable **SpawnMinimap** under Render in the Right Shift ClickGUI; right-click it to configure its keybind and settings. It is a north-up, coordinate-only display: no blocks, terrain, biomes or entities are read. The amber dot marks X=0, Z=0, and the cyan arrow marks the player and their facing. The view automatically expands to fit both markers; **Minimum half-span** controls the closest zoom. Size, background opacity, horizontal/vertical screen position, compass, coordinates and distance/bearing can be changed in the module settings and are saved with the profile.

Distance is `sqrt(X² + Z²)` using the player's current dimension coordinates. The origin is always the numerical coordinate (0,0), not the world's actual spawn point or a home, and no Nether-to-Overworld coordinate conversion is applied. Actual spawn can be elsewhere; other dimensions do not provide an Overworld location from client coordinates alone.

## Block ESP scanning


## AutoSugarcane

Enable **AutoSugarcane** in World through Right Shift. It scans loaded blocks incrementally and selects the nearest visible sugarcane within normal reach. Immediately before mining it verifies that the target is cane, the block below is cane, and the block below that is not cane. It only mines that second block; higher cane falls through normal game mechanics. Configure radius, delay, reach, inventory and durability pauses, optional X/Z farm-center filter and estimated price in its settings.

**Collection limitation:** this implementation does not walk or pathfind. “Wait for collection” waits briefly for nearby drops and asks you to walk over them; pickup is the normal Minecraft mechanic. Disable it to continue harvesting without waiting. The harvested count is observed client-side block removals, not a server-confirmed sale or count of all upper blocks. Collected count is an estimate from inventory increases and may include manually added sugarcane; price and hourly rate are estimates. Server protection, network lag, changing blocks and anti-cheat may prevent or undo harvesting. AutoMine and the manual attack key pause AutoSugarcane to avoid conflicting mining actions.

## ClickGUI appearance

Open the ClickGUI and right-click **ClickGUI** in Misc (or click its gear). The settings change the category panels' theme, font, font size and column width. These are saved like other module settings and apply whether the ClickGUI entry is toggled on or off. Column width changes retain your panel positions, so drag panels apart if they overlap. The font choices are the bundled Lato and Helvetica; HUD and settings-window styling are not changed.

Open **Nametags** settings from the Combat panel and drag the **Size** slider to change name tag scale (1.0 is normal; range 0.25–5.0). Nametags scales vanilla name tags. With **Always Visible** enabled, it also supplies names for nearby non-invisible players when vanilla does not show them, within 64 blocks; it does not reveal invisible players or guarantee visibility through walls. Existing profiles may need to enable this setting.

## BlockESP

Enable **BlockESP** in Render and right-click it for settings. Every listed redstone/storage type has its own switch and a preset color; buttons, wood plates and shulker boxes include variants. Minecarts and item frames are entities, not blocks. Both trapped-chest switches refer to the same block: the redstone color takes priority if both are enabled. Enable **Use custom color** to override all preset colors. Fill opacity, stroke opacity, stroke width and tracers are independent controls. Scanning is incremental and limited to loaded blocks within the selected horizontal radius and 16 blocks vertically, with at most 2,048 cached block markers. Updates appear after a scan; occluded/unloaded server data is not available.

## CopyME

Enable **CopyME** in Misc, open its settings, choose **Record**, and close the GUI to record. It captures movement keys, view direction and attack/use held states once per tick for up to five minutes. Open the GUI and choose **Idle** to stop recording, return to the starting position, choose **Play** and close the GUI to replay. **Repeat** only loops when the route finishes near its start. The recording is temporary and is discarded on disable or world change. Opening a screen or losing focus pauses and releases replay controls; death, a divergent path or conflicting AutoMine/AutoSugarcane stops playback. Disable the module to stop immediately.

CopyME replays sampled inputs, not packets, pathfinding or an exact world state. Very short clicks, held-use repeats, inventory changes, other mod inputs, server lag and changing terrain may not reproduce. Normal reach and server checks still apply; test away from valuable blocks or dangerous terrain. Playback controls movement and view; avoid manual input and disable conflicting automation while it runs.
