# Changelog

## 1.0.3+26.3

- Set project metadata, documentation, and license files to MIT-0 and author Sir Mephisto Pheles.
- Every new damage event interrupts the current hurt line and advances the shuffle pool immediately.
- Remove the hurt voice cooldown; existing `hurtCooldownTicks` configuration entries are ignored.

## 1.0.2+26.3

- Add a persistent in-game client voice switch through F8, Mod Menu, and `/jasonvoicesclient`.
- Stop active custom voices and restore vanilla vocal sounds when disabled.
- Notify the server of listener preferences so unheard events do not consume pool entries.

## 1.0.1+26.3

- Remove the unnecessary Fabric API 0.169.0 minimum.
- Compile against API 0.161.0+26.3 and test production code against multiple API runtimes.

## 1.0.0+26.3

- Initial event-based mob, NPC, and player dialogue implementation with 49,162 clips and persistent shuffle pools.

## Source distribution

- Add a portable asset-preparation tool, source checks, optional full-build workflow, and English documentation.
- Provide Modrinth/CurseForge Markdown and Planet Minecraft BBCode listing text.
- Gameplay behavior and release version remain 1.0.3+26.3.
