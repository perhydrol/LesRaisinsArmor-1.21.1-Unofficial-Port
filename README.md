# Les Raisins Armor · Unofficial Port

[中文](README-cn.md) · **Minecraft 1.21.1** · **NeoForge**

Put on the IRS Service Suit and press **V** to reveal ore veins behind cave walls. Heading into the Deep Dark? Wear the Joker Armored Helmet and Chest to sneak past sculk sensors without a sound.

This port brings **Les Raisins Armor** from Forge 1.20.1 to NeoForge 1.21.1, keeping all **62 armor pieces** and the original artwork. The original mod gave four sets special bonuses. Now **all 16 sets** have a role, and individual pieces grant bonuses even when you mix and match.

> [!IMPORTANT]
> This is an unofficial port. The maintainer is independent of [LesRaisins Studios](https://github.com/LesRaisins-Studios/), who own all the artwork. AI carried out the entire port, with no human-written code added during the migration. If you're uncomfortable with that, please skip this project. Many thanks to the original author for their contributions!

## Installation

This port supports **Minecraft 1.21.1 only**. Install **NeoForge 21.1.248** or a later build for Minecraft 1.21.1. Then place this mod and **GeckoLib 4.9.3** or a later compatible release in your `mods` folder.

GeckoLib is the only required mod dependency. Set bonuses and ore scanning work without any of the [optional integrations](#optional-integrations).

## Your first loadout

**Mixing and matching?** Try Attacker Boots for movement speed, a Medical Chestplate for extra health, and Sniper Leggings for faster sneaking. That leaves your helmet slot free.

**Going for a set bonus?** Most sets require a helmet, chestplate, leggings, and boots. Two families give you more flexibility.

- **Chemical suits** let you mix standard and armored pieces. Fill all four slots to gain immunity to Poison and Nausea. Wear all four armored pieces for a full seal.
- **Joker Combat** consists of just the Armored Helmet and Armored Chest. Wear both to sneak faster with silent footsteps. Add the standard Joker leggings and boots to walk silently and take less fall damage.

If your loadout qualifies for multiple tiers of the same bonus, only the highest tier applies.

**In first person**, your sleeves show the arm texture from your chestplate's set. The texture fits both standard and slim Minecraft arms without adding bulk. In third person, you still see the full 3D armor.

### Gear movement sounds

This port adds a soft **nylon rustle** to each step, layered with backpack movement and an occasional metallic click. The game shuffles 24 mixes to keep long walks from sounding repetitive. Sniper and Joker pieces are quieter. Both the full Joker dress set and the complete mixed Joker set mute gear sounds entirely.

Thank you to the three Freesound creators who shared these recordings under CC0. We sampled the fabric swish, backpack rustle, and metallic clicks from the following tracks, respectively.

- **IENBA** · [Nylon Jacket or Raincoat](https://freesound.org/people/IENBA/sounds/658410/)
- **breadparticles** · [backpack rustling sounds](https://freesound.org/people/breadparticles/sounds/657832/)
- **serøutōnin--deprivəd** · [A pistol being moved around and handled w/ foley](https://freesound.org/people/ser%C3%B8ut%C5%8Dnin--depriv%C9%99d/sounds/725400/)

### How to scan for ores

1. Equip all four pieces of the **IRS Service Suit**. Make sure your helmet has more than 2 durability points left.
2. Press **V** and stay near your starting position while the scan runs. You can rebind **Active Ore Scan** in Controls.
3. Look for highlighted ores within **12 blocks**. Highlights last **5 seconds** and use colors sampled from your resource pack's ore textures. The scan can also detect modded ores.

Each completed scan uses **2 points of helmet durability** and starts a **30-second cooldown**, even if it finds nothing.

### Reading and adjusting the scan HUD

The scan HUD is **centered above the experience bar** by default. It shows the key binding, scan status, and time left on the cooldown and ore highlights. It also tells you when your helmet lacks durability, the server has disabled scanning, or the results are in unloaded chunks.

To turn down gear sounds, reposition the scan HUD, or disable scanning on a server, see the [configuration wiki](wiki/Configuration.md).

## Armor sets at a glance

The **Bullet resistance** column shows the default damage reduction against standard TaCZ bullets for a full set without armor plugins. It includes both individual pieces and the set bonus. Other defenses apply separately, and armor-piercing hits may bypass some of this protection.

| Full loadout | Benefits and trade-offs | Bullet resistance |
| --- | --- | ---: |
| Attacker | Move faster and gain armor toughness and knockback resistance. Sprinting drains hunger faster. | 20% |
| Defender | Take less damage from most sources, but move slightly slower and take more fall damage. | 30% |
| Scout | Move faster and step up higher blocks without jumping. Base protection is low. | 10% |
| Sniper | Mobs have a harder time spotting you while sneaking. Stay still for 2 seconds to strengthen the effect. Attacking or taking damage breaks concealment for 5 seconds. | 12% |
| Medical | If a hit leaves you below 30% health, gain Regeneration IV for 5 seconds. Cooldown is 30 seconds. | 12% |
| Chemical Protective | Gain immunity to Poison and Nausea, but burn longer if set on fire. | 5% |
| Armored Chemical | Gain a full seal and take less magic damage, but more fire damage. | 18% |
| ATF Service | Take less fire damage and burn for less time. | 8% |
| ATF Special | Resist explosions and knockback, but take more fall damage. | 25% |
| DEA Service | Gain immunity to Poison and Nausea. | 8% |
| DEA Special | Gain immunity to Nausea. Poison, Weakness, Slowness, and Blindness wear off sooner. | 20% |
| FBI Service | Gain general damage reduction. | 12% |
| FBI Special | Take less damage from bullets and other projectiles, but more from magic. | 35% |
| IRS Service | Gain Luck, mine faster, and unlock ore scanning. | 5% |
| Joker Organization | Sneak faster and walk or sneak silently. Taking damage briefly exposes you. | 3% |
| Joker Combat Mixed (armored helmet and chestplate, standard leggings and boots) | Sneak even faster, silence your footsteps, and take less fall damage. Attacking or taking damage briefly exposes you. | 15% |

**How does concealment differ from silent movement?** The Sniper Suit reduces the distance at which mobs can spot you while you sneak. Other players can still see you. Joker gear suppresses footstep sounds and vibrations while sneaking. A full set also silences walking. Other actions, such as landing after a jump, can still alert nearby mobs.

## Optional integrations

| Mod | What changes in game |
| --- | --- |
| TaCZ | Every armor piece offers some bullet resistance. Completing a set adds a bonus. See the [full loadout values](#armor-sets-at-a-glance). |
| Spore | Any four-piece chemical suit prevents Mycelium Infection. A full Armored Chemical Suit also blocks Corrosion, Madness, and several other harmful effects while preserving Symbiosis. **Putting on a suit won't cure an existing infection.** |
| Touhou Little Maid | Maids can wear armor and benefit from passive abilities such as emergency healing, chemical protection, and damage reduction. They won't activate ore scans. |
| Epic Fight | Armor follows your character's combat animations. |
| Presence Footsteps | When Joker's silent movement is active, it also silences ground footsteps and footwear sounds from this mod. Sprinting, jumping, landing, and water sounds still play. In multiplayer, listeners also need this port installed for the effect to apply on their clients. |
| Iris | Ore scans default to outlines when a shader pack is active. |
| JEI / EMI | Browse suit details, plugin compatibility, and ability sources from the item list. |

### How can I check set bonuses before crafting?

Left-click an armor piece in the JEI or EMI item list, or hover over it and press **R**. Open the **Suit Details** tab to see required pieces, alternatives, bonuses, penalties, and activation conditions. You don't need to own or equip the armor. For longer descriptions, scroll in JEI or use the page arrows in EMI.

Right-click an item or press **U** to see its uses, including any matching **Plugin Compatibility**, **Suit Details**, and **Ability Sources** pages.

### Can I install armor plugins in Survival?

Installing or removing armor plugins currently requires an operator command. Plugins such as the Reinforced Armor Plate are separate items. Once installed, they stay with the armor without changing its appearance. Recipe viewers show which items fit together. You can't install plugins at a crafting table yet.

## Reporting issues

Please report problems with this port in **this repository's Issues** so they reach the port maintainer. Include your mod and NeoForge versions, any relevant integrations, steps to reproduce the problem, and screenshots or logs if available.

**For rendering stutters**, run `/lrarprofile start detail 60` in game and reproduce the problem during recording. Attach `summary.json` and `frames.csv` from the corresponding report folder under `lrarmor-profiles/` in your game directory. Automatic profiling on login is off by default. To capture performance as you enter a world, add `-Dlrarmor.profile.auto=true` to your JVM arguments.
