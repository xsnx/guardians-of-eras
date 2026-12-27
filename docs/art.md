# Guardians of Eras · Art and rendering

[Project](../README.md) · [Illustrations and prompts](illustrations.md)

## Illustrated and 3D towers

Use the [pause menu](screenshots/pause.png) to toggle between illustrated and 3D towers during a campaign. Both modes use the same paths, tower sites and combat rules.

[Illustrations.kt](../app/src/main/java/com/example/tower_game/Illustrations.kt) selects cells from two 4 × 3 atlases for the towers and landscape. Each illustration is anchored to its base. [Stage.kt](../app/src/main/java/com/example/tower_game/Stage.kt) sets the muzzle position for each weapon. Illustrated towers light up when they attack. In [3D mode](screenshots/towers-3d.png), the weapon rotates to track the target.

The [shadow shader](../app/src/main/res/raw/cast_shadow.glsl) respects transparent edges. The [fragment shader](../app/src/main/res/raw/scene_frag.glsl) blends grass and stone along the roads and keeps brush textures attached to moving surfaces. The outline follows the body and limbs.

## Models and animation

[Sculpt.kt](../app/src/main/java/com/example/tower_game/Sculpt.kt) builds triangles, normals and colors. [Guardians.kt](../app/src/main/java/com/example/tower_game/Guardians.kt) and [Beasts.kt](../app/src/main/java/com/example/tower_game/Beasts.kt) define enemies. [Kingdom.kt](../app/src/main/java/com/example/tower_game/Kingdom.kt) builds the castle and scenery.

[Bastions.kt](../app/src/main/java/com/example/tower_game/Bastions.kt) creates tower bases and side modules for the three paths. [Weapons.kt](../app/src/main/java/com/example/tower_game/Weapons.kt) builds the moving parts. Select Base in the gallery for a level 1 tower or choose a skill path to see its level 6 model.

The [vertex shader](../app/src/main/res/raw/scene_vert.glsl) animates steps, weapons, crystals and flags. The game draws the [sky](../app/src/main/res/raw/sunset.glsl) separately. The camera projection keeps touch targets aligned with construction sites as you zoom.

## Gallery

| Ice Wolf portrait | 3D model |
|:---:|:---:|
| ![Ice Wolf](screenshots/wolf.png) | ![Rotatable Ice Wolf model](screenshots/wolf-3d.png) |

[Art.kt](../app/src/main/java/com/example/tower_game/Art.kt) loads scaled atlases for icons and keeps the original resolution for the gallery. Switching views in [Gallery.kt](../app/src/main/java/com/example/tower_game/Gallery.kt) leaves the battle graphics setting unchanged.

The [drawable resources](../app/src/main/res/drawable-nodpi) include twelve map previews, the cover, the castle icon and texture atlases. Android Canvas draws icons, labels, indicators and effects over the 3D scene.
