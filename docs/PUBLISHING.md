# Publishing guide

Creator / author: **Sir Mephisto Pheles**  
Project license: **MIT-0**  
Game version: **Minecraft Java 26.3**  
Loader: **Fabric**  
Required dependency: **Fabric API for 26.3**  
Optional dependency: **Mod Menu**

## GitHub source repository

1. Create an empty public GitHub repository, for example `jason-voices`. Do not initialize a second README or license when uploading this folder.
2. Extract `Jason-Voices-1.0.3+26.3-GitHub-Source.zip` and open its `jason-voices` folder.
3. Upload the **contents** of that folder to the repository root, including `.github`, `.gitignore`, `.gitattributes`, and the Gradle wrapper JAR. The ZIP file itself is a source release download, not a browsable repository.
4. GitHub Desktop or Git can publish the extracted folder. For the browser uploader, ensure hidden files and `.github/workflows` are included. GitHub may require an authenticated workflow-capable upload method for workflow files.
5. Create a GitHub Release tagged `v1.0.3+26.3`. Attach the normal playable JAR and, optionally, the source ZIP and release documentation. Keep large audio/build files out of the repository itself.
6. Add the real repository URL to the Source/Source Code field on Modrinth, CurseForge, and Planet Minecraft. No guessed repository URL is embedded in the prepared descriptions.

The prepared folder contains no original repository history, local caches, machine configuration, game saves, or raw M4A library. The source archive includes a per-file SHA-256 manifest so its contents can be checked after transfer.

## Build and CI

The default workflow compiles the source and runs seven audio-independent unit tests. It deliberately publishes no playable JAR. The optional **Full build with release audio** workflow is run manually: supply the HTTPS download URL of the original 1.0.3 JAR. Its checksum must match `voice-assets.lock.json`. The workflow restores only audio/resources, compiles all Java code from this repository, runs all eight unit tests, and uploads build artifacts. It does not publish a release or upload anything to a mod platform.

See the main README for local build commands. Do not mark the source-only checks as equivalent to a Minecraft integration run. The local 1.0.3 release already passed the documented runtime matrix; GitHub-hosted workflows still need their first run in the actual repository.

## Listing files

- Modrinth: paste `publishing/modrinth-description.md` into the Markdown description editor.
- CurseForge: select the **Markdown** editor, then paste `publishing/curseforge-description.md`.
- Planet Minecraft: open **BB Code Source** and paste `publishing/planetminecraft-description.bbcode.txt`. Do not paste it as rich text or wrap the entire description in a code block. Preview before saving because editor variants can differ.
- Use `publishing/project-summary.txt` for a short plain-text summary.

The descriptions use the requested Introduction, Features, Install, Uninstall, and Disclaimer sections. They are English and contain no local file links, private paths, or placeholder download/repository URLs.

Select Fabric API as a required dependency and Mod Menu as optional. Upload the normal mod JAR, not the source archive or `-sources.jar`.

## Modrinth content disclosure fields

The project was developed with substantial AI assistance, and the prepared descriptions were AI-assisted. Set the applicable **AI-generated code** and **AI-generated text** disclosure fields when creating the Modrinth page. The descriptions already state the use of AI assistance. Do not mark supplied voice recordings as AI-generated solely because automated transcription or categorization was used; describe their actual origin accurately.

## Formatting references

- [Modrinth Markdown formatting](https://support.modrinth.com/en/articles/8801962-advanced-markdown-formatting)
- [CurseForge submission and editor guide](https://support.curseforge.com/support/solutions/articles/9000199552-project-submission-guide-and-tips)
- [Planet Minecraft BBCode guide](https://www.planetminecraft.com/forums/pmc/discussion/the-official-guide-the-site-side-461552/)
- [Modrinth content disclosures](https://support.modrinth.com/en/articles/16567675-content-disclosures)
