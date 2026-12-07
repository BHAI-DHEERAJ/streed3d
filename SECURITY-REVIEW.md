# Preliminary security review

Reviewed source imported from Cocolots/Aoba-Client commit `fa94cc87c07f458ac5199fb96c3293699e1d25c3`. This is a limited static review, not an antivirus scan, comprehensive audit, or proof that the project and its dependencies are safe. No antivirus scanner was available in the environment. Third-party build dependencies and the bundled native libraries for Windows, Linux and macOS were not analyzed for malware. The review used targeted searches across the Java source; it was not a line-by-line audit of all 464 Java files. Independently scan the final built jar and its dependencies before use.

Searches covered process execution, HTTP, sockets, native loading, and relevant URLs. No obvious RAT or credential-exfiltration endpoint was identified in those targeted searches; this does not rule out malicious or exploitable behavior elsewhere.

Notable behavior to review before use:

- The alt manager handles Microsoft/Xbox/Minecraft authentication and stores serialized account data in `aoba_alts.json`, using upstream encryption. Treat this file and account tokens as sensitive; do not assume its encryption protects against a local attacker.
- Microsoft login opens a loopback HTTP callback on port 42069. The authorization request and callback do not appear to use an OAuth state parameter, so a local process can send unsolicited callback requests; avoid the alt manager until the login flow has been independently reviewed. Proxy configuration can route Minecraft connections via a configured proxy, and `proxies.json` stores proxy credentials as JSON without encryption.
- Optional Discord Rich Presence loads a bundled platform-specific native library and advertises a Minecraft username via a Minotar image URL. Native binaries for all three platforms have not been audited. The Discord command opens an upstream invite using OS commands.
- The imported AuthCracker functionality references a remote password list and attempts password guessing; review it and use only with explicit authorization.
- The build downloads executable tools and dependencies from external repositories; upstream dependency integrity and availability have not been verified here.

Imported binary SHA-256 values (for identification, not a trust verdict):

- `gradle/wrapper/gradle-wrapper.jar`: `423cb469ccc0ecc31f0e4e1c309976198ccb734cdcbb7029d4bda0f18f57e8d9`
- `src/main/resources/win32-x86-64/discord-rpc.dll`: `5cc2e504800cf4ed2f4781364f661ea22349658ddc391b5d54195e573109d87b`

- `src/main/resources/linux-x86-64/libdiscord-rpc.so`: `fc5fd6b8b7951b43bec9c4b6baa53a2f5779ef1588b22768b6c5cc39fc5e7a4a`
- `src/main/resources/darwin/libdiscord-rpc.dylib`: `b10996f734b278987a146602150c39df1798147bdb6d8c76d496b1e4bfb88076`
