# CypherV6

CypherV6 is a Fabric client mod based on [Aoba Client](https://github.com/Cocolots/Aoba-Client), imported at commit `fa94cc87c07f458ac5199fb96c3293699e1d25c3`. The upstream copyright notices and GPL license are retained; see [LICENSE](LICENSE).

## Build

Use JDK 25 and run `./gradlew build` (or `gradlew.bat build` on Windows). The build downloads Minecraft, Fabric, Gradle and other dependencies from their configured repositories. The resulting jars are in `build/libs/`. GitHub Actions runs the build and tests on pushes and pull requests and uploads the Linux build artifacts. A workflow must actually run successfully before an artifact can be considered verified.

The imported upstream build targets Minecraft 26.3 and Fabric; its dependency versions and availability are inherited from upstream. The internal `aoba` mod ID, package names and configuration filenames remain unchanged for compatibility.

## Changes

- CypherV6 display name, watermark, chat prefix and artifact name.
- AutoJump movement module; AutoWalk's automatic jump setting now works.
- ClickGUI search starts on screen and uses case-insensitive, trimmed searches. Right-click a module name to open its settings; left-click toggles it.
- Existing upstream modules, including combat and movement modules, remain available. Use only where permitted by the server's rules.

See [SECURITY-REVIEW.md](SECURITY-REVIEW.md) for the scope and limitations of the preliminary security review. Do not treat this source import or its build as a security certification.
