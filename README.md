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

Enable **AutoSugarcane** in World through Right Shift. With **Walk to cane and drops** enabled, it incrementally scans for mature sugarcane, searches for a safe route and uses normal forward movement to approach it. It rechecks reach, line of sight and the two blocks below before mining only the second cane block. With **Wait for collection** enabled, it also tries to walk toward nearby sugarcane drops for normal Minecraft pickup. It does not teleport, fly or move items directly.

The walker deliberately handles only level paths with full solid floors and clear air at feet/head height. It avoids fluids, farmland, magma, cactus, honey, slime, soul sand and unloaded chunks; it won't jump, drop down, swim or navigate doors, slabs or uneven farms. It searches a limited area and stops on an unsafe changed path, lack of progress, screens, death, inventory/durability pauses or conflicting input/modules. Some drops may remain unreachable and require manual pickup. Disable the module to stop it. Test in a safe farm first: lag, entities, other movement mods and server corrections can interfere. Counts and price are estimates; normal server permissions and checks still apply.

## ClickGUI appearance

Open the ClickGUI and right-click **ClickGUI** in Misc (or click its gear). The settings change the category panels' theme, font, font size and column width. These are saved like other module settings and apply whether the ClickGUI entry is toggled on or off. Column width changes retain your panel positions, so drag panels apart if they overlap. The font choices are the bundled Lato and Helvetica; HUD and settings-window styling are not changed.

Open **Nametags** settings from the Combat panel and drag the **Size** slider to change name tag scale (1.0 is normal; range 0.25–5.0). Nametags scales vanilla name tags. With **Always Visible** enabled, it also supplies names for nearby non-invisible players when vanilla does not show them, within 64 blocks; it does not reveal invisible players or guarantee visibility through walls. Existing profiles may need to enable this setting.

## BlockESP

Enable **BlockESP** in Render and right-click it for settings. Every listed redstone/storage type has its own switch and a preset color; buttons, wood plates and shulker boxes include variants. Minecarts and item frames are entities, not blocks. Both trapped-chest switches refer to the same block: the redstone color takes priority if both are enabled. Enable **Use custom color** to override all preset colors. Fill opacity, stroke opacity, stroke width and tracers are independent controls. Scanning is incremental and limited to loaded blocks within the selected horizontal radius and 16 blocks vertically, with at most 2,048 cached block markers. Updates appear after a scan; occluded/unloaded server data is not available.

## CopyME

Enable **CopyME** in Misc, open its settings, choose **Record**, and close the GUI to record. It captures movement keys, view direction and attack/use held states once per tick for up to five minutes. Open the GUI and choose **Idle** to stop recording, return to the starting position, choose **Play** and close the GUI to replay. **Repeat** only loops when the route finishes near its start. The recording is temporary and is discarded on disable or world change. Opening a screen or losing focus pauses and releases replay controls; death, a divergent path or conflicting AutoMine/AutoSugarcane stops playback. Disable the module to stop immediately.

CopyME replays sampled inputs, not packets, pathfinding or an exact world state. Very short clicks, held-use repeats, inventory changes, other mod inputs, server lag and changing terrain may not reproduce. Normal reach and server checks still apply; test away from valuable blocks or dangerous terrain. Playback controls movement and view; avoid manual input and disable conflicting automation while it runs.

## BoatFly

Enable **BoatFly** under Movement, then sit in the driver's seat of a boat or chest boat. W/A/S/D move forward/left/back/right relative to your view; up and down arrows ascend and descend. Release the keys to hover. Horizontal and vertical speeds are adjustable in the module settings. Input pauses for screens, loss of focus, Freecam or CopyME, and normal boat physics resumes when disabled or dismounted. Movement uses the local boat's usual collision handling and stops at unloaded chunks; it does not teleport or change other boats. These are physical W/A/S/D and arrow keys, independent of remapped Minecraft movement keys.

A server controls whether vehicle flight is accepted: it can correct your position, reject movement or disconnect you. Test in a safe world before using it over hazards; turning the module off in midair can make the boat fall.

## MinecartFly

Enable **MinecartFly** in Movement and sit in a rideable minecart in a single-player world. W/A/S/D move relative to your view and the up/down arrows change altitude; releasing the keys stops the commanded movement, but normal minecart gravity and rail physics still apply. Speed sliders are in the module settings. Motion is applied on the integrated server thread with collision and loaded-chunk checks; it pauses for screens, loss of focus and conflicting Freecam/CopyME, and server physics resumes when disabled. Test over safe terrain, since the minecart can fall when disabled and ordinary minecart physics may affect motion.

**Multiplayer is not supported:** vanilla servers own minecart movement and reject or ignore client-only vehicle movement. This module does not spoof authority or pretend to move the cart on remote servers.
