# IS IT RESKINNED

A purely cosmetic RuneLite plugin that gives the Great Olm's claws in the Chambers of Xeric a pair of fingerless gloves, with a logo or your own text on the back.

![The Olm's claws before and after](preview.png)

## Features

- Leather fingerless gloves on both of the Great Olm's claws. Fingertips and nails stay bare, and the gloves stop at the wrist.
- Pick any glove colour. The claw's own lighting is kept, so the gloves still look 3D.
- A decal on the back of each glove: the skull logo, your own text, or nothing. It follows the hand as it animates and always reads the right way round.
- Only changes how the claws look on your screen. It doesn't change what the claws do or show anything the game doesn't.

## Settings

| Setting | What it does |
|---|---|
| Glove colour | Colour of the gloves. |
| Glove decal | Logo, Text or None. |
| Glove text | Text shown when Glove decal is Text. Use `\|` for a new line. |
| Text colour | Colour of the glove text. It always gets a black outline. |
| Test claws | Spawns both claws next to you, playing their real animations, so you can see the gloves without a raid. Only you can see them. Off by default. |
| Debug info | Shows each claw's model face count, and whether the gloves fit it. |

## How it works

The Olm's hands are scenery objects whose models are a hand merged with a rock or crystal. The glove faces and decal anchor points were worked out from the game's cache models:

- A skin face is part of the glove when it is more than 120 units from every nail and within 400 units of the centre of the three finger nails.
- The decal is stretched between three points on the back of the hand, each the average of six nearby vertices, so it moves with the animation.

If a game update changes the claw models, the plugin detects that the face count no longer matches and leaves the claws alone rather than recolouring the wrong faces.

## Known limitations

- The decal is drawn over the game, so it can show through anything that passes in front of the hand.
