package net.aoba.module;

import java.util.Set;

/** Built-in modules exposed by CypherV6. Other upstream classes remain for compatibility. */
public final class AvailableModules {
    private static final Set<String> TYPES = Set.of(
        "ClickGui", "TriggerBot", "ChestESP", "FarmESP", "Freecam", "AutoFarm", "AutoMine", "AutoSugarcane", "ItemESP",
        "Nametags", "XRay", "AutoEat", "Sneak", "NoRender", "Fov", "Zoom",
        "Fullbright", "EntityESP", "Tracer", "BaseESP", "AncientDebrisFinder", "BaseFinder", "SpawnMinimap");

    private AvailableModules() { }

    public static boolean contains(Module module) {
        return TYPES.contains(module.getClass().getSimpleName())
            && module.getClass().getName().startsWith("net.aoba.module.modules.");
    }
}
