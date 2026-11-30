# Inventory: where the app still shows the OLD-style dragon/cobra (2026-11-30)
Scope (owner): every place with a dragon in the old form EXCEPT the small main-screen dragon (`RMascotView`). Method: every `r_*` drawable was matched against the code (`R.drawable.*`, `@drawable/*`, quoted names, dynamic prefixes like `"r_lv_${…}"`). "used" = referenced; "UNUSED" = no reference found (safe to delete or reuse). Contact sheets (reference images to attach to an image prompt) are in this folder.

## Places (each = one picture set + one prompt)
| # | Place (code) | Families (files) | State | Reference sheet |
|---|---|---|---|---|
| P1 | Reader: the wise old cobra + small cobra scenes (`RReaderCobraView`) | `r_g_*` 7 (wise cobra walking/idle), `r_h3_*` 8 (wise hits small cobra), `r_j_*` 2, `r_stick_*` 5, `r_mascot_*` 9 (blink, happy, open, proud, sad, stretch, tired, where, yawn) | used (r_g_07, r_j_3..5 unused) | P1_reader-cobra.jpg |
| P2 | Reader: the dragon that drops in (`RReaderDropDragon`) | `r_e2_*` 8, `r_mascot_*` 3 | used | P2_reader-drop-dragon.jpg |
| P3 | Floating / throwable small dragon in the end-of-chapter card and stats (`RFloatDragonView`, `ChapterTransition`, `RStatsSections`) | `r_mascot_*` 5 (happy, point, scared, dizzy...), `r_hammer_*` 2 | used (new style already) | – |
| P4 | Between chapters: sleepy dragon with tea / blanket / zzz (`RChapterSleepView`) | `r_cs_*` 6 of 10, `r_sd_*` 6, `r_se_*` 5 of 8 | used (r_cs_s0..s3 unused) | P4_chapter-sleep.jpg |
| P5 | Profile cobra picture + shop accessories (`RProfileExtras`, `RShop`) | `r_cobra_pow_0..4` (5 power stages), `r_cobra_acc_*` 14 | used (new cap + beads already new style) | P5_profile-cobra-and-shop.jpg |
| P6 | Level screen, rank card avatar, costumes (`RDragonLevelController`, `RDragonLook`, `RRankCardView`) | `r_lv_*` 12, `r_av_*` 12, `r_avc_*` 21, `r_costume_*` 21 | used, already the NEW 2026-11-23/24 sheets | – |
| P7 | NOT USED anywhere | `r_sb_*` 8, `r_sd2_*` 6, `r_sg2_*` 11, `r_xpg_*` 11, `r_j3b_*` 3, `r_ic_*` 8 (new icons, never wired), `r_badge_*` 16 (wired via RAchievements), partial: `r_bed_rub/walk/yawn`, `r_cobra_bored/nod1/nod2/peek_*/rub/yawn`, `r_sa_1/6/7`, `r_sage2_angry/think`, `r_g_07`, `r_j_3..5` | dead weight (APK size) | P7_unused-families.jpg |

Other families used by the small main-screen dragon only (NOT in scope): `r_mascot` (27 in RMascotView), `r_sa r_sage r_sc r_sc2 r_sd r_sf r_sg0 r_sg3 r_tf r_egg r_fri r_bed r_bedcap`.

## What looks OLD vs NEW (check against the sheets)
- NEW style (round head, big eyes, thick outline): `r_lv r_av r_avc r_costume r_re r_fri r_cobra_acc_cap/beads r_hammer r_ic r_re`.
- OLD cobra (older head shape, different outline weight): P1 `r_g r_h3 r_j r_stick`, P2 `r_e2`, P4 `r_cs r_se`, P5 `r_cobra_pow`.
So the pictures to REDO for style are P1, P2, P4, P5; P7 can just be deleted (owner decides).

## Prompts (one per place; attach the reference sheet of that place + `R05_SG3_friday_faces_no_beads.jpg` as the NEW character reference)
Common rules for all: same cobra character as the new reference (round hood, big green eyes, thick clean dark outline, soft cel shading), flat 2D sticker style, flat light-grey background, no text, no shadows on the floor, every frame the same size and on the same baseline, wide gaps, high resolution.

P1 (reader scenes): "Redraw the attached frames in the new cobra style: (a) the WISE old cobra (white beard and brows, straw hat, wooden staff) 7 frames walking/idle, (b) the wise cobra hitting the small cobra with the staff, 8 frames (small cobra reaction: calm, surprised, gets hit, stars, dizzy, hurt, rubbing head, bump), (c) the small cobra blink / happy / open mouth / proud / sad / stretch / tired / looking / yawn. Keep the poses and the order of the reference sheet exactly."
P2 (drop dragon): "Redraw the 8 attached frames (dragon falling into the reader, landing, shaking head, looking around) in the new cobra style, same poses and order."
P4 (sleep): "Redraw the sleepy sequence in the new style: sits with a tea cup (4 frames), drags a blanket over himself (5 frames), asleep breathing with floating z (the last frame must be a clean loop frame), same order as the reference."
P5 (profile power stages): "Five full-body pictures of the new cobra growing stronger: stage 0 baby with tiny hood … stage 4 majestic with big glowing hood and small gold crown, same pose family, same baseline, centred, 300x340 proportion."
P7: no prompt (delete or keep, owner decides).

## How the next account uses the results
Cut with the same tools as the other sheets (`make_sheets_2026_11_24.to_rgba` for white or grey backgrounds, `make_cobra_cap_beads_2026_11_29.py` for grey) into the SAME drawable names (`r_g_00…`, `r_h3_0…`, `r_e2_*`, `r_cs_*`, `r_se_*`, `r_cobra_pow_*`) so no Kotlin change is needed; keep the frame counts and order.
