# Jason Voices

**By Sir Mephisto Pheles**  
**Minecraft Java 26.3 · Fabric · MIT-0**

## Introduction

Give Minecraft a voice. Jason Voices adds event-based dialogue to living mobs, NPCs, and your player character using a library of **49,162 prerecorded English voice clips**. Hear casual reactions while creatures idle, angry lines when they take damage, farewells when they die, and occasional comments on what your character is doing.

## Features

- **Idle, hurt, and death voices:** separate configurable pools for living mobs, NPCs, and players, including entities without their own vanilla ambient voice.
- **Reactive combat dialogue:** every new damage event interrupts the actor's current hurt line and immediately plays the next clip.
- **Villager interaction and trading:** short responses such as yeah, okay, alright, huh, and wow, plus greetings and thanks.
- **Player commentary:** a 10% base chance of relevant remarks after supported actions such as mining, breaking gold ore, chopping logs, or making a kill. Cow kills have their own pool, including "Bye, cow." An eight-second activity cooldown keeps commentary from firing constantly.
- **Persistent shuffle pools:** each clip in a pool is used before a new order starts. The next cycle cannot begin with the previous cycle's last clip. Identical pools share their cycle, and normal world saves preserve progress.
- **In-game on/off switch:** press **F8**, use **Mod Menu > Jason Voices > Configure**, or enter **/jasonvoicesclient**. Changes apply immediately and are saved automatically. F8 can be rebound in Minecraft's key settings.
- **Restore vanilla voices instantly:** switching off stops current custom voices and allows the original vocal sounds again. In multiplayer, the switch affects your client.
- **Local playback:** voices are included in the release JAR. No separate resource pack, account, or online dialogue service is needed to play.
- **Configurable voices:** adjust pools, volumes, timing, hearing range, and nearby speaker limits in the configuration files.

## Install

1. Install **Minecraft Java 26.3**, **Java 25**, **Fabric Loader 0.20.1 or newer**, and **Fabric API for Minecraft 26.3**.
2. Download the normal Jason Voices mod JAR and place it in your instance's **mods** folder. When updating, remove the previous Jason Voices JAR first.
3. Launch the Fabric profile and enter a world. In singleplayer, the server component starts automatically.
4. Optionally install **Mod Menu** for access through its configuration button. The F8 menu and client commands work without it.
5. For multiplayer, install Jason Voices and Fabric API on the server and on each client that should hear the voices.

Fabric API is required, but the mod does not require one exact API release. **0.161.0+26.3, 0.168.0+26.3, and 0.169.0+26.3** were tested in Minecraft; Fabric API itself must support Minecraft 26.3. Mod Menu **21.0.1** was also tested. Other Minecraft versions, Forge, and NeoForge are not supported by this release.

Do not install the source ZIP or the **-sources.jar** as a mod. You do not need Python or FFmpeg to play.

## Uninstall

Close Minecraft, then remove the Jason Voices JAR from the **mods** folder. Stop a dedicated server before removing the server copy.

You may also delete **config/jasonvoices.json**, **config/jasonvoices-client.json**, and each world's **data/jasonvoices-shuffle.json** to remove saved settings and shuffle progress. Keep Fabric API and Mod Menu if other installed mods use them. Jason Voices adds no blocks, items, or entities that require world conversion.

For temporary silence, use F8 or **/jasonvoicesclient off** instead of uninstalling.

## Disclaimer

This is an unofficial fan project and is not affiliated with or endorsed by Mojang or Microsoft. The supplied dialogue includes **strong language, threats, and mature themes**. Automated transcription and categorization can occasionally select a line that does not perfectly fit the situation. Different recordings of identical words count as different clips. Only actual damage triggers hurt dialogue; vanilla damage immunity still applies.

The mod's source code and documentation are licensed under **MIT-0**. Original recordings and trademarks remain subject to their respective owners' rights; the code license does not transfer those rights. Development tools and project text used AI assistance. During gameplay, the mod selects existing recordings rather than generating dialogue through an online service.
