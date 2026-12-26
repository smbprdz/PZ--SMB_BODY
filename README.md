<p align="center">
  <img src=".github/logo.png" width="180" alt="SIMBAproduz">
</p>

<h1 align="center">SMB BODY</h1>

<p align="center">
  A body that follows weight and strength, and a living face, for Project Zomboid Build 42.
</p>

<p align="center">
  <img alt="Version" src="https://img.shields.io/badge/version-0.2.2-ff1b8d">
  <img alt="Game" src="https://img.shields.io/badge/Project%20Zomboid-42.22.2%20%7C%2042.23-3a3a3a">
  <img alt="Requires" src="https://img.shields.io/badge/requires-ZombieBuddy%202.3.4%2B-6a5acd">
  <img alt="Requires" src="https://img.shields.io/badge/requires-Tomb%27s%20Player%20Body-6a5acd">
  <img alt="License" src="https://img.shields.io/badge/license-GPL--3.0%20(code)-2fb4ff">
  <a href="https://steamcommunity.com/sharedfiles/filedetails/?id=3840794977"><img alt="Steam Workshop" src="https://img.shields.io/badge/Steam%20Workshop-3840794977-1b2838"></a>
</p>

---

## What it does

- **A body that follows the game.** The body changes with the weight and strength the game already tracks: weak,
  skinny, normal, strong, fat and the mixes, for men and women. Clothes follow the body. The skin is simple, in the
  game's style, with no sexual content.
- **A living face.** The eyes blink and the face reacts to pain, panic, tiredness, sleepiness, aiming, strain and
  shouting. Eight emotions (joy, sadness, anger, held-back fear, disgust, surprise, relief, distrust) come from what
  happens in the game or from the Emotes wheel (hold Q, then Emotions). Other players see them.
- **Mouth and voice.** In multiplayer the mouth follows the game's voice chat, with teeth. With SMB HAIR, the beard
  follows the mouth.
- **Zombies** get different builds and dead faces, the same on every player's screen.
- **Character creation** adds height, body hair, vitiligo and eye color.

It only changes what you see: health, strength and speed are untouched. The Mod ID is `SMB_PED`; SMB BODY is the
public name.

## Install

1. Install **[ZombieBuddy](https://steamcommunity.com/sharedfiles/filedetails/?id=3619862853)** and follow its
   [installation guide](https://github.com/zed-0xff/ZombieBuddy/blob/main/doc/Installation.md). ZombieBuddy is the
   open Java mod loader this mod runs on.
2. Subscribe to **[Tomb's Player Body](https://steamcommunity.com/sharedfiles/filedetails/?id=3429790870)**. SMB BODY
   is built on it and requires it.
3. Subscribe to **[SMB BODY](https://steamcommunity.com/sharedfiles/filedetails/?id=3840794977)** and enable it
   together with Tomb's Player Body, in **MODS on the main menu**.
4. Start the game. Before it loads `SMB_PED.jar` for the first time, and again after every update, ZombieBuddy opens a
   window with the file's SHA-256. It should match the hash in [Verify it yourself](#verify-it-yourself). Click
   **Yes** to allow it. If you enabled the mod while the game was open, restart the game.
5. Create a new character to choose height, body hair, vitiligo and eye color.

Use one body mod at a time, and no other face or skin mod.

**Dedicated servers:** add `TombBody`, `ZombieBuddy` and `SMB_PED` to the mod list. The server has a part too (it
swaps the base body and keeps each character's height and face): the dedicated server has to start with ZombieBuddy
loaded and allow `SMB_PED.jar` there (see ZombieBuddy's
[command line options](https://github.com/zed-0xff/ZombieBuddy/blob/main/doc/CommandLine.md)). Without it the server
prints `[SMB BODY] portao do servidor: sem a parte Java pelo ZombieBuddy`. A server without this part was only tested
through the Host button, where players keep the base body, without the SMB height and face.

## How the Java part works

> **Java mods are not sandboxed.** A Java mod runs with the same access as the game itself. Read
> [A Note on Java Mods and Modding](https://projectzomboid.com/blog/news/2026/10/a-note-on-java-mods-and-modding/)
> from The Indie Stone before you install any Java mod, this one included. The full source is in this repository and
> you can rebuild the jar yourself.

SMB BODY uses only what ZombieBuddy offers to every Java mod:

- **`Main`** (`com.simbaproduz.ped.Main`): ZombieBuddy calls it once when the game starts. It finds out if it runs in
  a game or on a dedicated server, loads (without starting them) the game classes the patches change, and checks that
  every game method and field the mod needs exists. If one is missing, SMB BODY stays off and says which one. Then it
  prepares the body engine and gives the mod's Lua its functions.
- **`@Patch`**: 38 small classes named `PedPatch*`. ZombieBuddy adds them at the start or end of these methods:

  | Class | Methods |
  |---|---|
  | `zombie.core.skinnedmodel.animation.AnimationPlayer` | `getSkinTransforms`, `updateModelTransformsInternal`, `updateAnimation_SharedSkeleTrack`, `UpdateSkinTransforms`, `onReleased`, `startClip` |
  | `zombie.core.skinnedmodel.ModelManager` | `create`, `loadModel`, `getBodyModel`, `newAdditionalModelInstance`, `update` |
  | `zombie.core.skinnedmodel.advancedanimation.AnimatedModel` | `renderMain`, `getAnimationPlayer`, `setModelData` |
  | `zombie.core.skinnedmodel.model.ModelInstanceTextureCreator` | both `init`, `addClothingItem`, `createFullCharacterTexture`, `render` |
  | `zombie.core.textures.SmartTexture` | `addTexture`, `calculate` |
  | `zombie.core.skinnedmodel.visual.HumanVisual` | `getModel`, `copyFrom`, `load` |
  | `zombie.core.skinnedmodel.model.FileTask_LoadMesh` | `getMeshName`, `loadX`, `loadFBX`, `loadGLTF` |
  | `zombie.core.physics.BallisticsTarget` | `getBoneTransforms`, `initialize` |
  | `zombie.core.raknet.VoiceManager` | `UpdateVMClient`, `getUserPlaySound` |
  | `zombie.core.raknet.UdpConnection` | `getConnectedGUID` |
  | `fmod.javafmod` | `FMOD_Sound_GetData`, `FMOD_System_RAWPlayData` |
  | `viewpoint.models.ModelCapture`, `viewpoint.models.LivePoses`, `viewpoint.render.LivePoseGpu` | `collapse`, `record` (only when the Viewpoint mod is installed) |

  `BallisticsTarget` keeps bullet hit areas in line with each character's height. The three Viewpoint classes belong
  to another mod: they are patched only if you have it, so its first-person camera also hides the BODY's extra face
  bones. The order of the two mods in your list doesn't matter.
- **`@LuaMethod`**: 38 functions named `smbPed...` that the mod's Lua files call, published through ZombieBuddy's own
  `Exposer.addClassWithGlobalLuaMethod`.

**Shared with SMB Tattoo.** Both mods paint on the skin right after the game adds the base skin texture. Both jars
carry the same small class, `com.simbaproduz.comum.CamadasDaPeleV1`, byte-for-byte (the build checks its hash).
Whichever mod gets there first draws every registered layer once, in a fixed order (BODY 100, Tattoo 200), so the
result is always skin, then BODY, then tattoos, whatever the order of your mod list. Each mod still works alone.

What it touches outside the game's memory:

- **No network code.** The Java part never connects to anything and sends nothing over the game's network.
- **Voice chat:** to move the mouth, it looks at the voice audio the game itself already records from your microphone
  and plays from other players. It does not record or save that audio, and sends nothing.
- **Reads** texture files of the game and of loaded mods, through the game's own file system, to paint the face
  (makeup) and to fit clothes to the body.
- **Writes** one thing: a cache of clothes already fitted to each body, in `Zomboid/SMB_PED_RoupaCache`, at most
  64 MB, only in your game (never on a server). It removes its own old cache folders when the version changes.
- **Changes some of the game's internal values directly.** Some things the mod needs are not reachable through the
  game's normal functions, so it uses Java reflection to read and change internal values of the game's animation,
  model and texture classes (for example bone transforms, the skin texture name and clothing caches), and to call
  one internal game function, `AnimationPlayer.getSkinTransformData`, the same one the game calls right after; with
  it the BODY builds each body's skin matrices with the game's own loop. It only touches objects in memory, and each
  place is in the source.
- Runs one low priority background thread that prepares fitted clothes ahead of time.

The mod checks itself. After 600 frames it confirms that every patch actually ran. If one did not (for example,
another mod replaced the same game method), SMB BODY turns itself off and shows a message on screen instead of
failing silently. The dedicated server runs the same check and writes the result to its console.

## Known limits

- **Turn it on in MODS on the main menu, then restart the game.** If SMB BODY is on only in your save, its Java part
  arrives too late: the mod stays off and the game says so. Leaving to the menu and loading again is not enough.
- With the **Host** button, only the SMB Java mods you already approved run on that server.
- The mouth of a player you muted in voice chat stays still on your screen, because the game does not play their
  voice.
- Voice chat with real voices was checked outside the game, not with two people talking.
- Needs Build 42.22 or newer (`versionMin=42.22`). Texts are in English and Brazilian Portuguese. No Sandbox options.
- Tested on Project Zomboid **42.22.2** and **42.23** with ZombieBuddy **2.3.4**, in single player, on a dedicated server with two
  players, with the Host button and with the Viewpoint first-person camera.

## Verify it yourself

The jar in `Contents/` can be rebuilt from `source/` and comes out **byte-for-byte identical**:

| File | SHA-256 | Built by |
|---|---|---|
| `Contents/mods/SMB_PED/42/media/java/SMB_PED.jar` | `C3C99366B950664C6148D499BD0D9624C79F29B7CEF63D65E475D104F82FA81A` | `source/Tools/build_zombiebuddy.py` |

**What you need**

- Windows with Python 3.10 or newer
- [Microsoft Build of OpenJDK](https://learn.microsoft.com/java/openjdk/download) 25.0.4
- `projectzomboid.jar` from Project Zomboid **42.22.2** (in the game folder), SHA-256
  `3C4A7C5F149D784758C6FB5F8FA85F3A21D572E38BC081400E89035F8120D287`
- `ZombieBuddy.jar` **2.3.4** (`mods/ZombieBuddy/libs/ZombieBuddy.jar` in the ZombieBuddy Workshop item), SHA-256
  `EB79B9876332010733A8E0D7CE4FE0377846059A9E28859029E2A0FB449F6CF2`

The script refuses other versions of those two files. It copies the source to the output folder and turns
`source/Development/modulo/dados/prontos.bin` into a Java class there (`source/Tools/gerar_prontos_dados.py`), so the
repository is never written. It refuses Java comments (except in the shared skin contract, checked by its hash),
builds the jar twice to make sure it is reproducible, checks that the shared contract classes match SMB Tattoo's,
counts the 38 `@Patch` classes, scans the classes for anything outside ZombieBuddy's own system (Instrumentation,
class transformers, ASM) and compares the result with the jar in `Contents/`.

`prontos.bin` holds clothes already fitted to each body level, made inside the game by a tool that is not in this
repository. The build only packs it; it does not recreate it.

**Command** (from the repository root)

```powershell
python .\source\Tools\build_zombiebuddy.py --game-jar '<game folder>\projectzomboid.jar' `
  --zombiebuddy '<ZombieBuddy Workshop folder>\mods\ZombieBuddy\libs\ZombieBuddy.jar' `
  --jdk '<jdk-25.0.4>' --out '<new empty folder>'
```

It ends with `SAME_AS_CONTENTS` when the jar you built is identical to the one players download.

## Tomb's body pieces are only on the Workshop

SMB BODY is built on [Tomb's Player Body](https://steamcommunity.com/sharedfiles/filedetails/?id=3429790870). Its 58
body and head meshes (`media/models_X/Skinned/`) are Tomb's meshes, modified for the BODY body levels and the face,
and Tomb allowed them in the Workshop item. They stay there and are not in this repository: you get them from the
Workshop, together with Tomb's mod. [`WORKSHOP_ONLY.txt`](WORKSHOP_ONLY.txt) lists each one with its size and
SHA-256, so you can check the files the Workshop gives you. Nothing in this repository needs them to build the jar.

## What's in each folder

```
Contents/                                  what the Steam Workshop delivers, without Tomb's 58 meshes (same bytes)
  mods/SMB_PED/42/mod.info                   requires Tomb's Player Body and ZombieBuddy, points to the jar
  mods/SMB_PED/42/media/java/                SMB_PED.jar
  mods/SMB_PED/42/media/lua/                 character creation, face, emotions, the Java gates and warnings
  mods/SMB_PED/42/media/textures/            face, body paint, zombies and the game skins with a mouth
  mods/SMB_PED/42/media/clothing/, scripts/  the face pieces and body details as game items
source/
  Development/modulo/src/main/java/          the Java source of the jar
  Development/modulo/dados/prontos.bin       clothes already fitted to each body level (packed into the jar)
  Tools/build_zombiebuddy.py                 the build script above
  Tools/gerar_prontos_dados.py               turns prontos.bin into a Java class during the build
WORKSHOP_ONLY.txt                          the 58 Tomb meshes that are only in the Workshop item
THIRD_PARTY.txt                            what is not under GPL-3.0: Tomb-based parts of the jar, game assets
```

## License

SIMBAproduz's code and original artwork are under [GPL-3.0](LICENSE).

Some files are built on other people's work and the GPL does not apply to them:

- The 58 meshes listed in `WORKSHOP_ONLY.txt` are modified meshes of
  [Tomb's Player Body](https://steamcommunity.com/sharedfiles/filedetails/?id=3429790870). They are only in the
  Workshop item, with its author's permission on his terms (his mod is required), and they remain his work.
- The 15 skins in `Contents/mods/SMB_PED/42/media/textures/Body/` are Project Zomboid's skins with the inside of the
  mouth and the teeth painted in. Project Zomboid and its assets belong to The Indie Stone.

### Three parts inside the jar come from Tomb's body

`SMB_PED.jar` stays whole in this repository, so you can rebuild it and compare. Three parts inside it are calculated
from [Tomb's Player Body](https://steamcommunity.com/sharedfiles/filedetails/?id=3429790870) and are **not** under
GPL-3.0:

- **The makeup map**: `com/simbaproduz/ped/runtime/PedMaquiagemTabela.class` in the jar, built from
  `source/Development/modulo/src/main/java/com/simbaproduz/ped/runtime/PedMaquiagemTabela.java`. It links the face
  piece to the body's texture and was calculated from Tomb's meshes as modified for the BODY.
- **The game's clothes fitted to each body level**: `com/simbaproduz/ped/runtime/PedRoupaProntosDados.class` in the jar,
  built from `source/Development/modulo/dados/prontos.bin`. The clothing meshes belong to The Indie Stone; the fit
  follows the BODY body levels, which come from Tomb's body.
- **The clothing table**: `com/simbaproduz/ped/runtime/PedRoupaTabelaDados.class` in the jar, built from
  `PedRoupaTabelaDados.java`. That file is one long string of zlib-compressed data (it starts with `x\332`, the zlib
  header; inside, the tag `SMBPED-ROUPA-TABELA`), and `PedRoupaTabela` only reads it as numbers, never runs it. For each
  of the game's clothing meshes, found by a hash of its vertices, it says how the BODY fits it on each body level, with a
  fingerprint of each level. It was measured inside the game, by a tool not in this repository, from the game's clothes
  and the BODY body levels. It holds no mesh.

The map and the fitted clothes are also stored as long text strings in their `.java` files, for the same reason: data
packed into the jar, not code. The same note is in [`THIRD_PARTY.txt`](THIRD_PARTY.txt).

Thanks to Tomb for the body this mod is built on.

---

<p align="center">
  Made by <a href="https://simbaproduz.com">SIMBAproduz</a>
</p>
