# JettMace Evolving Soul Mace Resource Pack

A Java Edition 1.21.11 resource pack for the JettSMP Soul Mace.

## What changed
- Rebuilt 3D hammer silhouette with a raised forged rim, inset soul crystal, side spikes, wrapped handle and metal pommel.
- Six separately textured tiers: Dormant, Azure, Astral, Eclipse, Celestial and Sovereign.
- Each tier is selected from the Soul Mace custom model data written by the JettMace plugin.
- Custom pack icon and 64x64 pixel-art texture atlases.

## Install
1. Download the `JettSMP-SoulMace-Resource-Pack` artifact from the latest successful GitHub Actions run.
2. If the artifact download itself is a ZIP containing another ZIP, extract the outer artifact and use the inner `JettSMP-SoulMace-Resource-Pack.zip`.
3. Put the resource-pack ZIP in `.minecraft/resourcepacks`. Do not unzip the inner pack.
4. Enable it in Options → Resource Packs.
5. Set `resource-pack.enabled: true` in `plugins/JettMace/config.yml` and restart the server.

The plugin deliberately leaves the vanilla mace model active while the config toggle is false.

## Third-party asset credit
The base held-mace Blockbench geometry is adapted from **Mace but 3D** by **Volery (Volery39)**, published under the MIT license on Modrinth:
https://modrinth.com/resourcepack/mace-but-3d-resourcepack

The JettMace geometry additions, six tier texture atlases, pack icon and integration files are original JettSMP adaptations. See `LICENSES/MIT-Mace-but-3D.txt`.
