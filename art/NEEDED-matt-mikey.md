# Matt and Mikey: art that is derived, and art still wanted

Source: `art/source/matt-mikey-sheet.jpg` (8 drawn poses). Cut by `art/make_sheet_sprites.py`
(`python art/make_sheet_sprites.py app/src/main/res/drawable-nodpi matt mikey`).

## What is drawn and what is derived

Files are `char_<name>_<stage>_<pose>.png`, for `matt` and `mikey`, stages baby/kid/adult/old, poses 0-6.

| Frames | Source | Honest status |
|---|---|---|
| adult 0 stand, 1 wave, 2 cheer, 3 step | Jason's sheet | drawn |
| adult 4 land | stand, squashed 4% wide / 5% short | derived (same as every character) |
| adult 5 jump | stand, stretched | derived (same as every character) |
| adult 6 sick | stand, tinted pale green-grey, 3% droop | derived (same as every character) |
| baby 0-6 | adult poses, head kept big, body squashed | derived (same as every character) |
| kid 0-6 | adult poses, body slightly squashed | derived (same as every character) |
| old 0-6 | adult poses, hair greyed, wrinkles added | derived (same as every character) |

No frame is an empty placeholder: every file exists, so the game never shows a hole.
The derived frames are the ones to replace with real art when a second sheet exists.
Matt's greying only shows at the sides (the cap covers the rest). Mikey's sunglasses hide the eyes, so
his "sick" and "old" frames look the same as the others except for tint and grey hair.

## Second sheet wanted (same style: pixel art, flat grey background, 4 poses per character, Matt left, Mikey right)

Keep both exactly as on the first sheet: Matt = navy cap, blond shoulder-length hair, beige tee, navy
trousers. Mikey = dark sunglasses, long brown ponytail, white Nike tee, dark trousers.

1. SICK (replaces adult 6): "Same character as the first sheet, pixel art, flat grey background, standing
   hunched, pale green-tinted face, hand on stomach, tired eyes (Mikey keeps sunglasses, slightly crooked)."
2. LAND (adult 4): "Same character, pixel art, landing from a jump: knees bent, arms out for balance, body low."
3. JUMP (adult 5): "Same character, pixel art, mid-jump: legs tucked, both arms up, body stretched."
4. BABY: "Same character as a toddler, pixel art, big head and tiny body, same cap / sunglasses / hair
   and shirt colors, 4 poses: stand, wave, both arms up, walking side view."
5. KID: "Same character as a 10 year old, pixel art, slightly bigger head than an adult, same outfit,
   same 4 poses."
6. OLD: "Same character as a grandparent, pixel art, grey hair (Matt: grey hair under the cap; Mikey:
   grey ponytail), slight stoop, holding a wooden walking cane in the right hand, same outfit, same 4 poses."

Each prompt should end with: "8-bit/16-bit SNES style, hard pixel edges, no anti-aliasing, no text,
no shadow, same character height in every pose, characters facing right."

## To decide (not done here)

- Abilities: see `Abilities.kt`. When Mikey joins Matt's garden he is drawn strolling with the stand and
  step poses; a "water the plants / dig" pose for Mikey would suit the garden scene, but nothing is missing.
- Rarity: standard egg odds, like Karta and Nathan. Everyone's share drops from about 12.4% to 9.9%.
- Friends server: its species list (`SPECIES` in `server/src/api.rs`) does not know MATT or MIKEY yet, so
  sharing their pet with friends is refused until it is added and the server is redeployed. Until then a
  friend's Mikey or Matt can never show up as a visitor, so only the joined Mikey exists.
