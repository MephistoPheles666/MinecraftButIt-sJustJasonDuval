# Jason Voices

**Creator / author: Sir Mephisto Pheles**  
**License: [MIT-0](LICENSE)**  
**Minecraft Java 26.3 | Fabric | Release 1.0.3+26.3**

Jason Voices gives Minecraft's mobs, living NPCs, and player character event-based dialogue from 49,162 prerecorded English voice clips. Idle chatter, angry reactions to damage, farewell lines on death, trading responses, and occasional comments on player actions make the world sound more conversational.

## Features

- Separate idle, hurt, and death pools for living mobs, living NPCs, and players, including entities without a native ambient voice.
- Short reactions for idle chatter and villager interactions; negative dialogue for injury; farewells and sad dialogue for death.
- Every new damage event interrupts that actor's current hurt line and starts the next clip immediately.
- Shuffle bags exhaust each pool before starting a new order. The first clip of a new cycle cannot repeat the previous cycle's last clip. Identical pools share their cycle, and world saves retain progress.
- A 10% base chance of relevant comments after supported player actions, with an eight-second activity cooldown: mining, finding gold ore, chopping logs, and kills, including a dedicated cow-kill pool containing "Bye, cow."
- Spatial voices, speaker limits, priorities, and configurable event pools.
- A persistent in-game on/off switch: **F8**, optional **Mod Menu**, or `/jasonvoicesclient`.
- No additional account, external dialogue service, Python, FFmpeg, or separate resource pack required by the mod.

## Install

1. Use Minecraft Java **26.3**, **Java 25**, **Fabric Loader 0.20.1+**, and a Fabric API release made for Minecraft 26.3.
2. Put the normal Jason Voices release JAR in the instance's `mods` folder. Remove older Jason Voices JARs when updating.
3. Mod Menu is optional. Do not install the `-sources.jar` or this source ZIP as a mod.
4. For multiplayer, install the mod and Fabric API on the server and on each client that should hear voices. In singleplayer, the server component runs automatically.

Fabric API is required, but the mod does not pin the loader dependency to a single API version. API **0.161.0+26.3**, **0.168.0+26.3**, and **0.169.0+26.3** were tested in real Minecraft runs; Mod Menu **21.0.1** was tested separately. Fabric API itself must support the target Minecraft version.

## Controls and settings

Press **F8**, or open **Mod Menu > Jason Voices > Configure**. The key can be rebound under **Options > Controls > Key Binds > Jason Voices**.

- `/jasonvoicesclient`: open the menu.
- `/jasonvoicesclient on`, `off`, or `toggle`: switch immediately, without operator permissions.
- Turning voices off stops current custom voices and restores vanilla vocal sounds. The choice is saved in `config/jasonvoices-client.json`.
- In multiplayer, the switch affects your client. If no enabled listeners are in range, events do not consume new clips.
- `config/jasonvoices.json` controls server event timing, volume, range, entity profiles, and custom pools. The local switch cannot override a server that has disabled voices.
- Administrative commands: `/jasonvoices status`, `/jasonvoices reload`, `/jasonvoices test <pool>`, and `/jasonvoices line <clip_id>`. Reload and playback tests require operator/gamemaster permissions.

Only actual damage triggers hurt dialogue. Vanilla damage immunity is unchanged. The old `hurtCooldownTicks` setting is ignored by 1.0.3.

## Build from source

Requirements: a **Java 25 JDK**, internet access for Gradle dependencies, and **Python 3.11+** for preparing audio assets. FFmpeg is only needed if importing your own original recordings through the legacy importer.

The repository contains the complete mod source, tests, Gradle wrapper, and tools. The large voice library is supplied through the matching release JAR rather than stored in Git. Its expected checksums are recorded in [voice-assets.lock.json](voice-assets.lock.json).

1. Download the original `jason-voices-1.0.3+26.3.jar` release from the project page or a maintainer-provided release.
2. Restore its assets locally:

   ```sh
   python tools/prepare_voice_assets.py --jar "/path/to/jason-voices-1.0.3+26.3.jar"
   ```

   The tool verifies the release SHA-256, metadata, catalog, and complete clip list, and extracts only this mod's asset files. It never imports Java classes from that JAR.

3. Build and run all eight unit tests:

   ```sh
   ./gradlew build
   ```

   On Windows, use `gradlew.bat build` or `powershell -ExecutionPolicy Bypass -File build.ps1`. Ensure `JAVA_HOME` points to your Java 25 JDK when invoking Gradle directly.

The runnable JAR is written to `build/libs/`. A real client integration run is available with `./gradlew runClientGameTest`; it opens a separate Minecraft test instance and requires a graphical display.

### Checks without the audio download

Source compilation and seven audio-independent unit tests can run without the recordings:

```sh
./gradlew compileJava compileClientJava test -x validateVoiceAssets --tests 'hu.yello.jasonvoices.core.ShuffleBagTest' --tests 'hu.yello.jasonvoices.ShuffleStoreTest' --tests 'hu.yello.jasonvoices.core.VoicePolicyTest.activityChanceHasCorrectBoundaryAndDefaultsToTenPercent' --tests 'hu.yello.jasonvoices.core.VoicePolicyTest.muteOnlyEntityVocalizationsPreservingStepsAndWorldSound'
```

This is the default GitHub Actions check. It does **not** produce a playable audio-free release. Full builds must include the verified assets and pass `validateVoiceAssets`.

### Additional maintainer tools

- `tools/audit_fabric_abi.py`: downloads the official API versions listed in `tools/fabric-api-versions.json` and checks used API symbols. This is a binary surface check, not a game test.
- `tools/test_api_compatibility.py`: the Windows/PowerShell runtime matrix for API 0.161, 0.168, and 0.169, plus optional Mod Menu. Run the ABI tool first to populate its official JAR cache.
- `tools/build_voice_assets.py`: original-library importer. It expects the original `RENDEZETT_VOICELINES/kategoria_jegyzek.json` and `PROCESSED_VOICELINES` inputs in the source checkout's parent folder. These original inputs are not needed for the release-JAR build route and are not included here.
- `tools/package_release.py`: maintainer release packaging after audio preparation, the ABI audit, and the complete runtime matrix. Do not reuse stale validation reports after source changes.

See [the Hungarian technical notes](docs/README.hu.md), [the changelog](CHANGELOG.md), and [publishing instructions](docs/PUBLISHING.md). Platform listing text is in `publishing/`.

## Uninstall

Close Minecraft, then remove the Jason Voices JAR from `mods`. On a server, stop the server before removing it. Optional cleanup: remove `config/jasonvoices.json`, `config/jasonvoices-client.json`, and each world's `data/jasonvoices-shuffle.json` if you no longer want saved settings or shuffle progress. Keep Fabric API and Mod Menu if other installed mods use them. The mod does not add blocks, items, or entities that require world conversion.

## Disclaimer

This is an unofficial fan project, not affiliated with or endorsed by Mojang or Microsoft. The voice library includes strong language, threats, and mature dialogue. Automated transcription and categorization can occasionally select a line that does not perfectly fit the situation. Different recordings of the same words count as different clips.

The mod source and documentation are licensed under MIT-0. Third-party voice recordings and trademarks remain subject to their respective owners' rights; the code license does not transfer those rights. Development, transcription/categorization tooling, and project descriptions used AI assistance. Voices are selected from supplied recordings, not generated by an online dialogue service during play.
