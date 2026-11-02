# BOOKS & NOVELS — RATING INDEX

**Compiled:** 2026-10-25 · **Scope:** every manuscript area known in Drive
**Purpose:** answer "what is in this book, how mature is it, and where" **without quoting the text**.

---

## 0. How this index works, and why

The usual way to log mature content is to quote a line so the author can find it. That is exactly what must not happen here: it copies explicit text into every index, backup and search result, and it makes the index itself unpublishable.

So this index stores **coordinates, not content**:

| Stored | Never stored |
|---|---|
| title · chapter · line range · page (where paginated) | the matched sentence |
| category · severity · one neutral clause of context | quoted dialogue |
| whether it was human-reviewed | the passage itself |

A row like `heart of Dracula · Ch.1 · L118–L124 · S0 / V3 · non-sexual horror` tells you everything you need — where to go, how bad, which axis — and carries none of the prose. Open the file at that line and you are looking at it in two seconds.

**Two consequences that matter:**

1. **Ratings are per-passage, then aggregated.** A book is not "XXX" because it contains one XXX passage. It gets a per-chapter profile and an envelope maximum. This is what stops the false-flag problem before it starts.
2. **Severity is an axis, not a vibe.** Sexual explicitness and graphic violence are scored separately, because a horror novel with no sexual content should not be filed next to erotica.

---

## 1. The scale

### Axis S — sexual explicitness

| Code | Meaning |
|---|---|
| `S0` | none. No sexual content, no innuendo beyond ordinary romantic tension. |
| `S1` | suggestive. Desire, flirtation, innuendo, fade-to-black. No anatomy, no act. |
| `S2` | mature. Sexual content referenced or implied; non-graphic. |
| `S3` | explicit. Sexual content depicted on the page, non-graphic in detail. |
| `S4` | graphic explicit. Detailed sexual content. |

### Axis V — violence / horror

| Code | Meaning |
|---|---|
| `V0` | none |
| `V1` | mild — threat, off-page death |
| `V2` | moderate — on-page violence, injury |
| `V3` | graphic — detailed gore, mutilation, body horror |
| `V4` | extreme — sustained graphic violence, torture |

### Overall band

| Band | Rule |
|---|---|
| `G` | S0, V0–V1 |
| `PG` | S0–S1, V0–V2 |
| `PG-13` | S0–S1, V0–V3 |
| `R` | S2, or V3–V4 sustained |
| `XXX` | S3–S4 |

**A title's band is its highest chapter band, and the table always shows which chapter set it.** That single column is what lets you widen or narrow a rating without re-reading anything.

---

## 2. What is already known — verified entries

These four have real evidence, in the project's own words, from logs written by sessions that read the text directly.

### `heart of Dracula` — *Succubus And The Heart Of Dracula*
**Band: R · S0 / V3 · confidence HIGH — full text read 2026-10-13**

The project's own NSFW catalog addendum records the decisive fact: **"Nothing sexually explicit was found. Nothing was quarantined."** The mature content is horror, not sex.

| Location | S | V | Note (neutral, no quotation) |
|---|---|---|---|
| Ch.1 | S1 | V3 | murders and mutilation of young girls; a hag who animates the dead as hosts |
| Ch.1 + variant | S1 | V2 | a love-letter whose verse uses desire-and-lust language |
| Ch.2 | S0 | V3 | a threat addressed to a child; treated as horror, not romance |
| Ch.3–17 (Loop I) | — | — | transcribed in full; no explicit content found |
| Ch.3–6 (Loop II alt) | — | — | transcribed in full; no explicit content found |

**This is the correct-label example.** A title with a "Succubus" in its name and a child-murder scene in chapter one is easy to mis-file as sexual content. It isn't. It is R for horror. Anyone re-rating it from the title alone would produce a false flag, and this row is the record that prevents that.

*Caveat from the same source: files added after 2026-10-07 (`01_Characters.md`, `02_Places_World_Map.md`, Ch.3/4) were opened for structure, not re-screened line by line. Inheritance from screened source text is assumed, not verified.*

---

### `Lume I — The Failed Battle, A Wizard's Lament` (cover: *Knight of the King of Twilight*; working: *The Wizard of War*)
**Band: PG-13 for the book itself · S1 / V2 · confidence MEDIUM — structural read, not a full screen**

**This is the false-flag case, and it is the important one.**

The book's `00_BOOK_MASTER_LOG.md` records that one of its three source files, `Lume_I_WizardOfWar_Plotline_Outline.doc`, is **not a Lume outline** — it is a 509,000-character AI chat container holding at least seven unrelated works, two of which are explicitly titled adult pieces.

Those two titles appear in the container. **They are not Lume I.** A naive full-text scan of the container — or of any PDF built from it — would stamp `S4` on the entire saga. That would be wrong.

| Source | S | V | Why |
|---|---|---|---|
| S1 `ALT_VERSION` (119,822 B, clean single pass) | S1 | V2 | battle scene, character death; report of a love-letter verse |
| S2 `ELABORATED_FULL` (1,163,970 B) | S1 | V2 | 6+ rewrite passes of Ch.1–4; no adult passage attributed to Lume I |
| S3 `Plotline_Outline.doc` (172,279 B) | **S4 present, not Lume I** | — | multi-topic container; the adult titles are separate embedded works |

**Rule this establishes for the whole project:** rate the *work*, not the *container*. When a source file is a chat dump, its rating is the maximum of its **attributed** segments, and unrelated segments are carved out into their own catalogue rows — which is exactly what `REVIEW-0018` (topic-segmentation of S3) exists to do. Until that segmentation runs, `Lume I` carries `S1` with a footnote, not `S4`.

Also recorded and still open: the embedded `The Desire of A Destiny's Promise` **is** a separate collection title in its own right (see §3). Two different things share one name across two folders.

---

### `Juniper's Breeze`
**Band: PG-13 · S0–S1 / V1 · confidence HIGH — content note written from direct read**

The log's content note is explicit that nothing needed special handling: a high-school-age protagonist, a clean coming-of-age psychological thriller (a strained ex-relationship, a new supportive romance, harassment via technology). The code blocks in the manuscript are short textbook illustrations used as narrative devices — a port scanner, a vulnerable `strcpy`, iptables and shutdown scripts — not a technical manual.

| Location | S | V | Note |
|---|---|---|---|
| whole manuscript | S1 | V1 | romance and harassment themes; no sexual content, no graphic violence |

**A note on the protagonist's age.** The title is logged `PG-13` with `S1` — romantic tension only. That is only defensible because the text contains no sexual content involving a minor. If a future draft changes that, this entry must be revised downward and the passage quarantined; there is no version of that content this index will ever catalogue as anything but a hard stop.

**Rebuild note — 2026-10-30.** The planned three-volume rebuild is **mature / R-equivalent**, with an envelope of **S0–S1 / V2–V3**. The higher band is for stalking, identity theft, psychological horror, digital hallucinations and a staged murder, not for sexual content or gore. This is a plan, not a screening of a finished manuscript. The PG-13 band above describes the older draft only and must not be inherited by the rebuild.

---

### `00_Pre-Catalog_Origin_Materials` — dracula origin set
**Band: not rated · confidence NONE — source materials, not a manuscript**

Origin/materials folder (2023 drafts, outlines, fragments). Individual pieces are not a continuous work, so no band is assigned. Rated only if a specific file is promoted to manuscript status.

---

## 3. The 25-title collection — screening queue

Every folder under `1FaRtASEMjOtQgAe8c9IkSbGI-0mcw_D8` has prose, characters, and a 190–540-byte roadmap stub. **None of these 25 has been screened for content.** They are listed as `UNSCREENED` rather than guessed at, because a rating invented from a title is worse than no rating.

| # | Title | Folder ID | Status |
|---|---|---|---|
| 1 | Janus the jinx | `1o4Xk65OMWL1gT4Oed8XFvNUZ_Hj_koYi` | `UNSCREENED` |
| 2 | Loki the bounty's gate | `1tDQT6CZ-h6kh1yhZPU9wWdHS5Gawz9q9` | `UNSCREENED` |
| 3 | Time stone of mar | `1R0W4-DM0NOIod3N8-UIxoydnLnM8NEN9` | `UNSCREENED` |
| 4 | Dwarf star Galaxy Bends | `1Lsbm4AUzknVBAiJj4gywTfZjqZVaKIB5` | `UNSCREENED` |
| 5 | Imp devils and orphaned children | `1idXWFHUBXLfvTLGs5tybumn41FHate02` | `UNSCREENED` |
| 6 | The Jaded Empress | `1C1WOk6AyiUAs9Pmcdi-5qd_h7K4TaG7k` | `UNSCREENED` |
| 7 | The Girl that saved the Elf | `1eUlIuJEZp7O1urBPMn8eW6iaCX75vx6b` | `UNSCREENED` |
| 8 | Lost Human | `1hwgXkE1vGUUveBpo_opsb_wSMWedyana` | `UNSCREENED` |
| 9 | Elfies Lost Dream of hope | `1-ttNB-qskMspBBWP8aOSyIiQ0xrZmQLy` | `UNSCREENED` |
| 10 | Resurection Of a Winters Dream | `1WAkbjmdYIAGRq6d3-MIj31jlLK7JTbaO` | `UNSCREENED` |
| 11 | The wildest And wisest Sage | `1rxYPUcSZzzcNRpMGmyCFwL8U1QmtoO78` | `UNSCREENED` |
| 12 | Enola Newton And The Celestial Seven | `11XT771mlwXQhDs8ktRu9uIHdYHQ6co1m` | `UNSCREENED` |
| 13 | Time's Gateway His Fate Sealed | `1a4TDsOhY1omznnugATcxXXW1gHzLg1L2` | `UNSCREENED` |
| 14 | Light of summer 's End | `1jnEAVZp9xddOzNYhkKH3IDwUXYVTywkM` | `UNSCREENED` |
| 15 | Twilight King of Night | `1C-OZ9H4WpqulW_x8xWa9ccQceO5gWiu0` | `UNSCREENED` |
| 16 | Tome Of Twilight | `1s91cnEul4_hbWxxg4r88ltHGmt3ZKnGt` | `UNSCREENED` |
| 17 | The Promise of Lie's | `1DaSBOLApythsCQLqs3nGLjGVuwhlJixD` | `UNSCREENED` |
| 18 | Faded History Not Yet Dead | `1jB4G4yt_6k7yDrRvnWZw_-2izCxjucXn` | `UNSCREENED` |
| 19 | Lament Of The Elder Sage | `1KcUulkgfGEaEvrsIno4Ipie-DJEBUopz` | `UNSCREENED` |
| 20 | Harlequin vs Pan The Fairy Wars | `1j-3hf4t9O4NClP1HXuKQK6HQGwLqW7oX` | `UNSCREENED` |
| 21 | The Forgotten Truth PearlStar | `1PDZTSVO0Anf6DAvwQsyBjyHAdIVJkylL` | `UNSCREENED` |
| 22 | Pearls Of Wisdom | `1DJUjF5Y38qoXilx-wYmXzwJFZAJ1_rHA` | `UNSCREENED` |
| 23 | Sages of The Old Arcana | `1tAuJUQ-gMB6ZsA1rbAwUw52Pi3ciT8E9` | `UNSCREENED` |
| 24 | Time Rages onward | `1pEFdvx2lvgbAZbNWrJ9E7w82ls5a_AeQ` | `UNSCREENED` |
| 25 | The Desire of A Destiny's Promise | `19MTLoQIprq3V5OAjh6fLBMucIdUR9f--` | `UNSCREENED` — also embedded in Lume I's S3 container |

**Screening these is mechanical, not interpretive.** `scripts/screen_manuscript.py` (shipped alongside this index) produces the location table without printing a single matched line. Run it per title, paste the table into this file. Twenty-five titles is a couple of hours of compute and near-zero judgment.

---

## 4. Loose creative works at `Base` — untracked

| Work | Kind | Band |
|---|---|---|
| `A Strike On The Clock` | Google Doc | `UNSCREENED` |
| `Dark Fantasy Twists` | Doc + 1.24 MB ChatGPT HTML | `UNSCREENED` |
| `Realms Unveiled: The Chronicles of the Elemental Guardians` | Google Doc | `UNSCREENED` |
| `Baron Of Tempest Lore The Chronicles Of the Cursed.rtf` | RTF | `UNSCREENED` |
| `wizard of war` ×2 | Docs, 172,461 B each | `UNSCREENED` — relates to Lume I, see REVIEW-0017 |
| `Vera listing` · `Dense listing` · `Here's the plan…` | Docs, 2,844 B each | `UNSCREENED` — likely one doc saved three times |

Title mismatch already flagged upstream: **`Bain Of Tempest Lore` vs `Baron Of Tempest Lore`**. Not resolved here; recorded so it does not get silently "corrected" into the wrong name.

---

## 5. False-flag prevention — the rules this index enforces

1. **Never rate from a title.** *Succubus And The Heart Of Dracula* is R for horror at S0. *Lume I* is PG-13 despite an XXX-titled fragment living inside one of its source containers.
2. **Never rate from a container.** Chat-export `.doc`s and `.pdf`s mix many works. Attribute first (`REVIEW-0018`), then rate.
3. **Never inherit a rating across a duplicate.** `wizard of war` exists in five sizes across four folders; they are *not* the same manuscript and have never been text-diffed (`REVIEW-0017`).
4. **Never let violence masquerade as sexual content, or the reverse.** The two axes exist precisely so this cannot happen.
5. **A high-water mark needs a named chapter.** No band without a location.
6. **Corrections are appended, not overwritten** — matching the project's own charter rule. If a rating is later found wrong, the wrong one stays visible with the correction beside it.

### How a false flag gets caught
If a title is flagged above its true band, the cause is almost always one of three things: a container file scored as a work, a duplicate scored as a variant, or a title scored instead of a text. Each of those maps to a row above. Checking those three before accepting any new `R`/`XXX` rating resolves nearly every false positive.

---

## 6. What remains

| Task | Owner | Effort |
|---|---|---|
| Run `screen_manuscript.py` across the 25 collection titles | automatic | ~2 h compute |
| `REVIEW-0018` — topic-segment Lume I's S3 container | human call on attribution | 1 session |
| `REVIEW-0017` — text-diff the five `wizard of war` variants | automatic | ~1 h |
| Screen the six loose creative Docs in §4 | automatic | ~1 h |
| Confirm the 2026-10-07+ Dracula additions inherit the screened band | human read | 1 h |
| Hash-verify every `EXACT_DUPLICATE` in the master index | automatic | ~30 min |

No passage in this repository, this index, or the generated tables contains quoted mature text. That is by construction, not by luck — the scanner reports coordinates only.
