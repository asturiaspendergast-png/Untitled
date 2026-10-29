# VERA FILES — 639 children, every one named

**Captured:** 2026-10-29 from the live Drive, folder `Vera files`
(`1shRbmWQeLj_miYTUvBMnKJque-SLUP9z`).

Names are in the order Drive returned them (five pages: 100 + 150 + 150 + 150 + 89),
not alphabetical. Re-sorting would suggest a structure the folder does not have.

| | |
|---|---|
| Children, by the five-page name walk | **639** |
| Named in this file | **639** |
| Distinct names | **638** |
| Names held by two children | **1** |

| Class | Count |
|---|---|
| zip archives | 204 |
| PDFs | 177 |
| markdown documents | 80 |
| Python scripts and dumps | 110 |
| text dumps | 12 |
| shell scripts | 6 |
| checksum files | 5 |
| JSON config | 4 |
| traces and pickles | 2 |
| archives (non-zip) | 1 |
| other / no extension | 38 |

Class is by suffix: `.py` and `.py.txt` count as Python scripts and dumps, every
other `.txt` as a text dump, and `.tar.xz` separately from `.zip`.

**Every child is named.** The walk was repeated on 2026-10-29 and each page was
diffed name for name against this list. Pages 1, 3 and 4 matched exactly. Three entries
had been missing, not two:

- `Certainly! Here's a Python program that uses AI to generate 3D models of character
  descriptions from PDF and eBooks---.pdf` — lost from page 2's transcription.
- `personality_v5 (1).py` — lost from page 5's.
- a **second child** called `CCCApplicationFinal-BerkeleyCityCollege.pdf`. The folder
  really does hold two files under that name. An earlier pass read the repeat as a
  transcription error and deleted it, so the list understated the folder by one *and*
  hid a duplicate worth seeing. Names are not unique in Drive; a list keyed on names
  cannot dedupe.

The count moves from 638 to 639 — five pages of 100 + 150 + 150 + 150 + 89. The earlier
638 came from three ID-only pages (300 + 300 + 38), so one item separates the two
readings and it is left unexplained rather than smoothed over: the walk enumerates what
it counts, so 639 is the number the list itself can defend.

## What the names show

The folder is four different things stacked in one place, and with every child named the
split can be counted rather than described. Grouped by name, with the rule printed so
the numbers can be argued with:

| Group | Children |
|---|---|
| upstream repository mirrors (`-main`, `-master`, `-develop…`, `-gh-pages`) | **75** |
| `ArcaneWardrobeRPG-*` builds | **26** |
| `grok-workspace` exports | **13** |
| `BOOK_NOVEL` copies | **9** |
| vendor bridges (`Tripo3d_*`) | **6** |
| authored work and everything else | **510** |

The groups interleave. The mirror occupies positions 412–582, but authored zips resume
after it and run to 605 — `VERA_ARTBOOK_MASTERPLAN.zip`,
`VERA_BISHOP_BUILD_211_RUNTIME_KERNEL.zip`, the `vera_live_*` builds, the
`Vera_Long_Horizon_*` scaffolds. Authored work is **not** a prefix of this folder, which
is why "from `AI-master.zip` onward it is a mirror" was a fair guess and a wrong rule.

Two vendor checkouts carry no `-main`/`-master` suffix and therefore sit in the authored
column: `cocos2d-x-4.zip` and `Megatron-LM-multi-query-attention.zip`.

### What is worth pulling home

Of the 75 authored archives, most are older copies of work already in this repo. The ones
that are not:

| Archive | Why it is not replaceable |
|---|---|
| `Vera stuff.zip` (4.88 GiB) | the one object nobody has opened; nothing in this repo establishes its contents |
| `VERA_BISHOP_BUILD_211_RUNTIME_KERNEL.zip` | a named build with no local counterpart |
| `VERA_FULL_REVIEWED_SCRIPT_BUNDLE.zip` | the reviewed-script set as a single artifact |
| `vera_remaining_66_files.zip` (+ `-1`) | the remaining 66, if the name is literal |
| `Vera_Bishop_Codex_Mobius_0.1.0.zip` | the Codex/Mobius lineage |
| `vera_live_v4.6.zip` (then 4.5, 4.2, 3.1) | the live builds, newest first |
| `Vera_Long_Horizon_Cognitive_Platform_Starter_Scaffold*.zip` | five copies; pull the newest only |
| `QAZ_v2_3_CI02_Programming_Complete_Lesson_Pack.zip` | QAZ lesson pack; `-1` is the duplicate |
| `QAZ_v2_1_Computing_IT_Curriculum_Build.zip` | curriculum build |
| `QAZ_v1_7_Key_Recovery_AntiRollback_Storage_and_Metadata_Migration.zip` | the v1.7 migration |
| `StitchReaperguildOS_VeraBridge_0_6_1.zip` | newest bridge; `0_6_0` is superseded |
| `StitchReaperguildOS_Phase2_12_Android_SAF_Adapter.zip` | newest Phase2 layer |
| `ArcaneWardrobeRPG-Full-Project-v5.zip` | newest of the 26 builds |
| `Realm_ArtBook_Expanded_25pct_Masters.zip` | art masters, not regenerable |
| `BOOK_NOVEL.zip` | newest of 9 copies |

**Four of these held nothing new.** Eight of the small archives were fetched and diffed
by basename against this tree on 2026-10-29 (`catalog/INTAKE_2026-10-29_DRIVE_PULL.md`):
`VERA_BISHOP_BUILD_211_RUNTIME_KERNEL` (226 of 226 present), `Vera_Bishop_Codex_Mobius_0.1.0`
(30 of 30) and `QAZ_v2_1_Computing_IT_Curriculum_Build` (48 of 51, the rest `.pyc`) are this
repository zipped, and `VERA_FULL_REVIEWED_SCRIPT_BUNDLE` is 212 `.pyc` beside sources already
here. The genuinely new material sits in the `QAZ_v1_7` key-recovery package (75 of 77 files
absent), the CI02 v2.3 lesson pack (30 of 33), VeraBridge `0_6_1` (93 of 338, including four
ADRs and 18 Kotlin files) and the variant pack in `vera_remaining_66_files` (33 of 67) —
231 files in total, extracted to `intake/drive_pull_2026-10-29/`.

The six were afterwards audited by digest rather than by name
(`catalog/INTAKE_2026-10-29_SIX_ARCHIVES.md`): **0 absent across 842 entries**, so
nothing on this list is missing from the tree. One correction — the variant pack in
`vera_remaining_66_files` is not new material: all 66 of its entries duplicate bytes
already under `v5.2.0/`.

### `Vera stuff.zip` — identity pinned, contents still sealed

The archive is now identified precisely enough that any future copy can be checked:

| Field | Value |
|---|---|
| Drive id | `1BzpVx4WioOMkJCE12dVb0fZWc6TMr3YS` |
| Bytes | 5,241,317,525 |
| md5 | `f7909d2bfe165d7ad14f27c66f4a2a31` |
| mime | `application/zip` |
| modified | 2026-10-26T02:00:30.843Z |

Two attempts to read its index without pulling all 4.88 GiB were made, and both failed for
different reasons. They are recorded because "unopened" was previously a habit, and now it
is a measured statement:

1. **Staged download refused.** The Drive tool copies an object to temporary storage before
   returning a URL, and it rejected this one: *"Insufficient disk space to download file —
   the file is too large for the available temporary storage."* The ceiling is 5.2 GiB
   against that store, not this workspace (7.5 GiB free).
2. **Ranged read refused.** A ZIP keeps its central directory in its final kilobytes, so one
   `Range` request could have listed every entry without moving the archive. The download
   endpoint answered `302 → accounts.google.com`: the file is not shared for anonymous
   access, so a range request needs the session a browser already has.

What unblocks it is a browser download (or a link-share change), and the md5 is what to
check the result against:

```sh
md5sum "Vera stuff.zip"          # expect f7909d2bfe165d7ad14f27c66f4a2a31
unzip -l "Vera stuff.zip" | tail -1
```

**Do not pull:** the 75 upstream mirrors and the 6 `Tripo3d_*` bridges. Each is a public
repository or vendor drop that re-downloads in minutes, and together they are most of the
folder's weight.

Sizes appear only where they were measured. Nothing here has been opened, so "worth
pulling" is a judgement from names and lineage — not from contents.

## The list

```
  1. Vera stuff.zip
  2. Vera Bishop Brain.zip
  3. incomplete sorting of Vera.zip
  4. StitchReaperApp.zip
  5. f0d26fa91ae2893da6feb43df3b1ef1d14dc787992865133ad032612c61d1f9c-2025-07-12-22-30-07-820d623be5c34cc3a7004ff41ef7a129.zip
  6. AI_ML_Education_Resource_Kit.zip
  7. Add a heading.zip
  8. 3088dbe7304e703e77568fb4b76ff465d327365f96a29f873b309828553208f4-2025-07-10-23-04-28-310bc7196e23456fb2d04eaa2f5abff5.zip
  9. 60bf3f0e149d969ed0717602eef06a1fe8b1ea618450af1fd0c2d1300f218cbe-2024-08-24-15-09-08.zip
 10. vera GUI terminal internet (2)
 11. vera GUI terminal internet
 12. vera conversation (2)
 13. vera conversation
 14. vera bishops sandbox guide (2)
 15. vera bishops sandbox guide
 16. vera bishops playground 1.3
 17. vera bishops playground 1 (2).3
 18. vera bishop guide 1.1
 19. vera bishop guide 1.0
 20. vera bishop guide 1 (2).1
 21. vera bishop guide 1 (2).0
 22. vera Bishop AI (2)
 23. vera Bishop AI
 24. vera bash (2)
 25. vera bash
 26. vera ai app structure (2)
 27. vera ai app structure
 28. vera (2).py
 29. TOODO.txt.txt
 30. TGGB.py
 31. textgenrnn (2)
 32. textgenrnn
 33. TerminalEmulator.py
 34. TerminalEmulator (2).py
 35. storage_profile.json
 36. storage_profile (2).json
 37. steps I need to take (2)
 38. steps I need to take
 39. setup.sh
 40. setup (2).sh
 41. SelfPromtingEnginev2.py.txt
 42. SelfPromtingEngine.py.txt
 43. Self-PromtingandMemoryRetentionManager.py.txt
 44. redundancy_check.py.txt
 45. QuantumCircuitExecuter.py.txt
 46. QuantumCircuitBuilder.py.txt
 47. python_memory_bridge.py.txt
 48. python cheat sheat (2)
 49. python cheat sheat
 50. PerceptualMemoryModule.py.txt
 51. offline_ai_sandbox.py
 52. offline_ai_sandbox_organizer.py
 53. offline_ai_sandbox_organizer (2).py
 54. offline_ai_sandbox_evolved.py
 55. offline_ai_sandbox_evolved (2).py
 56. offline_ai_sandbox (2).py
 57. ObservationalProcessing.py.txt
 58. New Python File.py
 59. mood gen (2)
 60. mood gen
 61. minimal playground combined 1.1
 62. minimal playground combined 1 (2).1
 63. minimal playground combined (2)
 64. minimal playground combined
 65. MemoryTransfer.py.txt
 66. MemoryStorageOptimizationandCompression.py.txt
 67. MemoryManagmentNAS.py.txt
 68. MemoryManager.py.txt
 69. memorylogging.py.txt
 70. MemoryIndexingSystem.py.txt
 71. MemoryBridge.py.txt
 72. memory.py.txt
 73. LongTermMemoryManagement.cpp.txt
 74. LongTermMemory(UPDATED).cpp.txt
 75. LongTermMemory.hpp.txt
 76. LongTermMemory.cpp.txt
 77. LayeredMemoryModel.py.txt
 78. Language_understanding.py.txt
 79. kotlin terminal.py.txt
 80. InterfaceManager.py.txt
 81. html scrapervera (2)
 82. html scrapervera
 83. hierarchical files and folders structure.py.txt
 84. godel.py
 85. godel_termux.py
 86. godel_termux (2).py
 87. godel (2).py
 88. gifanimation.py.txt
 89. GeneticMemoryCompressionManager.py.txt
 90. GeneticMemoryCompressionandMigrationManager.py.txt
 91. FeedbackLoop.py.txt
 92. ExternalObservationModule.py.txt
 93. EnhancedSelfPromptingEngine.py.txt
 94. EnhancedGeneticMemoryManager.py.txt
 95. DecesionMaker.py.txt
 96. data_processing.py.txt
 97. darwin_config.json
 98. darwin_config (2).json
 99. cpp_memory_bridge.cpp.txt
100. core_init.py.txt
101. compression_handler.py.txt
102. communication_module.py.txt
103. cognative_processer.py.txt
104. code integration and exicution (2)
105. code integration and exicution
106. code extraction (2)
107. code extraction
108. Archiver.py.txt
109. app directory vera (2)
110. app directory vera
111. PHASE2_1_STABILIZATION_REPORT.md
112. PHASE2_5_README.md
113. PHASE2_10_README.md
114. PHASE2_10_TERMINAL_WORKSPACE_CONTRACT.md
115. PHASE2_10_WORKSPACE_UI_AND_STORAGE_PROVIDERS.md
116. PHONE_BUILD_GUIDE-1.md
117. PHONE_BUILD_GUIDE-2.md
118. PHONE_BUILD_GUIDE.md
119. QAZ __ Unit 01.md
120. QAZ Academy — Programming_ Access + Unit 00_01_02.md
121. QAZ Academy — Programming_ Phase A+B+C Complete (Unit 00–16).md
122. QAZ Academy — Programming_ Unit 00–07 Full Lessons.md
123. QAZ_CHARTER_MASTER_ARCHIVE_VERA_UPDATE_UPGRADE.md
124. QAZ_CI02_Programming_Complete_Lesson_Pack_v2_3-1.md
125. QAZ_CI02_Programming_Complete_Lesson_Pack_v2_3.md
126. QAZ_PERSONA_PRODUCT_BOUNDARIES.md
127. README (1) (1).md
128. README (1).md
129. README (2) (1).md
130. README (2) (2).md
131. README (2).md
132. README (3) (1).md
133. README (3).md
134. README (4).md
135. README (5) (1).md
136. README (5).md
137. README (6).md
138. README_pastel_neon_sorceress_model.md
139. README-1.md
140. README-2.md
141. README.md
142. REFERENCE_INTEGRATION_MAP.md
143. STITCH_SHELL_FULL_SPEC.md
144. StitchReaperguildOS_A53_No_PC_Build_Guide.md
145. StitchReaperguildOS_Android_Linux_RPG_Masterplan.md
146. StitchReaperguildOS_B1_B4_Reference_Integration_Upgrade_Guide.md
147. StitchReaperguildOS_B1_B4_Stabilization_Upgrade_Guide.md
148. StitchReaperguildOS_File_Folder_Migration_Plan_v1-1.md
149. StitchReaperguildOS_File_Folder_Migration_Plan_v1.md
150. StitchReaperguildOS_Phase1_Grok_Asset_Review_and_Integration_Blueprint.md
151. story_master_checklist_updated-1.md
152. story_master_checklist_updated.md
153. story_master_checklist.md
154. The_City_That_Forgot_the_Night_Chapter_01_Full_Draft.md
155. The_City_That_Forgot_the_Night_Master_Bible_Development_02.md
156. Thomas_Compendium_Recovery_Pack.md
157. Thomas_Compendium_Section_10_Logic_Proof_Foundations_v2.md
158. Thomas_Compendium_Section_12_Geometry_Topology_Spatial_Notation_v2.md
159. Thomas_Compendium_Section_15_Probability_Statistics_Stochastic_Notation_v2.md
160. UPGRADE_VALIDATION_NOTES.md
161. VALIDATION_REPORT.md
162. VB_PROJECT_SCRIPT_ASSET_REVIEW_LOG.md
163. VERA_BISHOP_ARCHIVE_MANIFEST_2026-10-20_v2.md
164. VERA_BISHOP_BUILD_211_COMPLETE_SOURCE_ARCHIVE.md
165. VERA_BISHOP_CHARACTER_PROFILE_AND_EPISTEMIC_BLOBS.md
166. VERA_BISHOP_DEEP_DIVE_OFFLINE_LLM_COMPRESSION_TAGGING.md
167. Vera_Bishop_Master_Roadmap.md
168. VERA_BISHOP_MASTER_SOURCE_DOCUMENT_001-260_v2.md
169. VERA_BISHOP_MASTER_SOURCE_DOCUMENT_001-260-1.md
170. VERA_BISHOP_MASTER_SOURCE_DOCUMENT_001-260-2.md
171. VERA_BISHOP_MASTER_SOURCE_DOCUMENT_001-260-3.md
172. VERA_BISHOP_MASTER_SOURCE_DOCUMENT_001-260-4.md
173. VERA_BISHOP_MASTER_SOURCE_DOCUMENT_001-260-5.md
174. VERA_BISHOP_MASTER_SOURCE_DOCUMENT_001-260-6.md
175. VERA_BISHOP_MASTER_SOURCE_DOCUMENT_001-260-7.md
176. VERA_BISHOP_MASTER_SOURCE_DOCUMENT_001-260-8.md
177. VERA_BISHOP_MASTER_SOURCE_DOCUMENT_001-260.md
178. Vera_Bishop_Science_Fiction_Inspired_Advanced_Development_Blueprint-1.md
179. Vera_Bishop_Science_Fiction_Inspired_Advanced_Development_Blueprint-2.md
180. Vera_Bishop_Science_Fiction_Inspired_Advanced_Development_Blueprint-3.md
181. Vera_Bishop_Science_Fiction_Inspired_Advanced_Development_Blueprint.md
182. VERA_BISHOP_V2_CORE_TYPES_HIERARCHY_v0.1.md
183. VERA_BRIDGE_PROTOCOL_V1.md
184. Vera_Forge_0.3_Additional_Upgrade_Recommendations-1.md
185. Vera_Forge_0.3_Additional_Upgrade_Recommendations-2.md
186. Vera_Forge_0.3_Additional_Upgrade_Recommendations.md
187. VERA_SOURCE_INTEGRATION_LEDGER.md
188. VERA_V4_7_MIGRATION.md
189. WORKSPACE_1_4_PREMISE_CLARIFICATION_AND_GAPS.md
190. WORKSPACE_5_FILESYSTEM_ORGANIZATION.md
191. ♠ NetHeart The Awakening ♠.pdf
192. 0. Practice Google Assignment.pdf
193. 01_core_types_Vera_Bishop (1).pdf
194. 01_core_types_Vera_Bishop (2).pdf
195. 01_core_types_Vera_Bishop (3).pdf
196. ADDENDUM_NCA_ThoughtLattice_Correction.pdf
197. AI program that learns whatever you tell it to learn (2).pdf
198. AI program that learns whatever you tell it to learn.pdf
199. AI_MULTI_DRIVE_MASTER_PLAN_ROADMAP_CHARTER_v1.0.pdf
200. AI_MULTI_DRIVE_MASTER_PLAN_ROADMAP_CHARTER_v2.0.pdf
201. CCCApplicationFinal-BerkeleyCityCollege.pdf
202. Certainly! Here's a Python program that uses AI to generate 3D models of character descriptions from PDF and eBooks---.pdf
203. Complete_Compendium_All_CheatSheets.pdf
204. CONCEPT_ONLY_SecurityRisk_InteractiveAI_RemoteCodeFix.pdf
205. Continuation of python speed math module.pdf
206. Cpp_HTML_JS_JSON_Bash_Expanded_CheatSheet.pdf
207. Creating an AI program that can replicate and improve its own programming.pdf
208. CyberQuest_TeacherArchetypes_NetrunnerFixerNomad.pdf
209. dc6938d2-b022-4f7b-a815-ba26b2a7c13d.pdf
210. Dense listing.pdf
211. Digestive system notes (Life Science).pdf
212. EARLIEST_SEED_SimpleRPG_PlayerEnemyGame.pdf
213. Example usage-project_name = -my_project--repositories .pdf
214. fa468783-f9be-495d-a664-2bb65f5bfdad.pdf
215. fab54212-1e2e-4dda-8c2b-4fe8a1bc0692.pdf
216. Finalized assignment music comparative.pdf
217. from chatterbot import ChatBot.pdf
218. GUI for performing advanced math calculations (1).pdf
219. GUI for performing advanced math calculations.pdf
220. GUI for rendering a 3D RPG.pdf
221. Hod edits and add onn-1.pdf
222. How to use TeXPage (1).pdf
223. How to use TeXPage.pdf
224. I FUNDAMENTALS OF LIFE SCIENCE.pdf
225. II CELLS & TISSUES STRUCTURE FUNCTION, AND ORGANIZATION.pdf
226. III THE INTEGUMENTARY SYSTEM PROTECTION, REGULATION, AND SENSORY FUNCTION.pdf
227. import random--class Avatar--.pdf
228. import tkinter as tk--class RPGGame-- (1).pdf
229. import tkinter as tk--class RPGGame--.pdf
230. IV THE SKELETAL SYSTEM STRUCTURE, GROWTH, AND SUPPORT-.pdf
231. IX THE LYMPHATIC & IMMUNE SYSTEM , DEFENSE, DRAINAGE, AND HOMEOSTASIS-.pdf
232. kivy_sandbox_compiler_reference.pdf
233. Learn_Linux_File_Management.pdf
234. LINEAGE_NOTES_Vera_2023_to_2026.pdf
235. Linux_Command_Line_Basics.pdf
236. Linux_Terminal_Commands_CheatSheet.pdf
237. lume_v_ch1-2_deevil_and_bishop.pdf
238. main folder named -memories- for simple machine learning-- (1).pdf
239. main folder named -memories- for simple machine learning--.pdf
240. MASTER_PLAN_ROADMAP-QAZ_CHARTER (1).pdf
241. MASTER_PLAN_ROADMAP-QAZ_CHARTER-1.pdf
242. MASTER_PLAN_ROADMAP-QAZ_CHARTER-2.pdf
243. MASTER_PLAN_ROADMAP-QAZ_CHARTER.pdf
244. MASTER_VeraBishop_2023_FullVisionDoc.pdf
245. Math_Science_Symbols_Workbook-1.pdf
246. Math_Science_Symbols_Workbook.pdf
247. Nervous System Notes (1).pdf
248. Nervous System Notes.pdf
249. Noob level one .pdf
250. NPC_Profile_class_mood_system.pdf
251. nteractive AI.pdf
252. pemdas.pdf
253. PLACEHOLDER_EMPTY_FILES_TRACKER_v4_FINAL.pdf
254. PLACEHOLDER_EMPTY_FILES_TRACKER_v5_FINAL.pdf
255. PLACEHOLDER_EMPTY_FILES_TRACKER.pdf
256. Pre-HSE Social Studies.pdf
257. progit.pdf
258. Project_Bishop_Workspace_Audit (1).pdf
259. Project_Bishop_Workspace_Audit.pdf
260. Promt for editer.pdf
261. Python GUI Solarized Window.pdf
262. Python_Complete_Mastery_CheatSheet.pdf
263. Python_Popular_Modules_CheatSheet.pdf
264. Python_Programming_Glossary_CheatSheet.pdf
265. python-pocket-reference-5th-edition.pdf
266. QAZ_CHARTER_MASTER_ARCHIVE_VERA_UPDATE_UPGRADE-1.pdf
267. QAZ_CHARTER_MASTER_ARCHIVE_VERA_UPDATE_UPGRADE-2.pdf
268. QAZ_CHARTER_MASTER_ARCHIVE_VERA_UPDATE_UPGRADE.pdf
269. QAZ_Integrals_25x50 (1).pdf
270. QAZ_Integrals_25x50 (2).pdf
271. QAZ_Integrals_25x50.pdf
272. QAZ_Multiplication_25x50.pdf
273. QAZ_Multiplication_200x50.pdf
274. Random .pdf
275. README.md (1).pdf
276. README.md.pdf
277. Realm_Character_Art_Book_25pct_Upscaled.pdf
278. RECOVERED_Irish_Personality_Full_Profile.pdf
279. requirements.pdf
280. respective details for RPGs--.pdf
281. review later of 1.2 Chemical Senses Guided Readings.pdf
282. RPG character's variables--.pdf
283. RPG_Game_Classes_GameGUI_Player_QuestSystem.pdf
284. Sandbox_Dev_Environments_Guide.pdf
285. simple AI that can read, write, and execute a file--.pdf
286. simple programming language interpreter (1).pdf
287. simple programming language interpreter.pdf
288. simple RPG game structure-- (1).pdf
289. simple RPG game structure--.pdf
290. snippet.pdf
291. state_cpp_UState_stub.pdf
292. stats for RPGs,.pdf
293. StitchReaper_Technical_Education_Manual-1.pdf
294. StitchReaper_Technical_Education_Manual-2.pdf
295. StitchReaper_Technical_Education_Manual-3.pdf
296. StitchReaper_Technical_Education_Manual.pdf
297. StitchReaperguildOS_Android_Linux_RPG_Masterplan.pdf
298. StitchReaperguildOS_File_Folder_Migration_Plan_v1 (1).pdf
299. StitchReaperguildOS_File_Folder_Migration_Plan_v1-1.pdf
300. StitchReaperguildOS_File_Folder_Migration_Plan_v1-2.pdf
301. StitchReaperguildOS_File_Folder_Migration_Plan_v1.pdf
302. StitchReaperguildOS_Vera_Integrated_Masterplan_v3.pdf
303. SuperTerminal - Final Project Summary.pdf
304. Thomas Gilbert II Life Science notes redo.pdf
305. Ultimate_Learning_Compendium_EXPANDED_I-V-1.pdf
306. Ultimate_Learning_Compendium_EXPANDED_I-V-2.pdf
307. Ultimate_Learning_Compendium_EXPANDED_I-V-3.pdf
308. Ultimate_Learning_Compendium_EXPANDED_I-V.pdf
309. Ultimate_Learning_Compendium.pdf
310. Unraveling the Threads of Historical Suppression.pdf
311. Untitled document-31.pdf
312. Untitled.pdf
313. user interface and GUI for an AI that recalls information from a file named -memories---.pdf
314. V THE MUSCULAR SYSTEM STRUCTURE, CONTRACTION, AND FUNCTIONAL INTEGRATION-.pdf
315. Vera Bishops program code AI by thomas gilbert II (2).pdf
316. Vera Bishops program code AI by thomas gilbert II.pdf
317. Vera listing .pdf
318. Vera_Bishop_Advanced_Roadmap_Architecture (1).pdf
319. Vera_Bishop_Advanced_Roadmap_Architecture (2).pdf
320. Vera_Bishop_StitchReaper_Masterplan_v2_Workspace_Root.pdf
321. Vera_Bishop_StitchReaper_Masterplan.pdf
322. VERA_REVIEWED_SCRIPTS_TO_ATTENTION.pdf
323. Vera_Script_Workbook_REBUILT (1).pdf
324. Vera_Script_Workbook_REBUILT (2).pdf
325. VeraBishop_2023_ClassBased_TeachingPlatform_AnimeAvatar.pdf
326. VeraGrokHybrid_v1.4_HYPE_FakeAGISingularity.txt.pdf
327. VI THE NERVOUS SYSTEM  STRUCTURE, FUNCTION, AND INTEGRATION--.pdf
328. VII THE ENDOCRINE SYSTEM HORMONAL REGULATION AND INTEGRATION-.pdf
329. VIII THE CARDIOVASCULAR SYSTEM  HEART, BLOOD, AND CIRCULATION.pdf
330. Visual Art 2-.pdf
331. Volume_I_Math_Science_Foundations_EXPANDED.pdf
332. Volume_II_Programming_Languages_EXPANDED.pdf
333. Volume_III_Linux_Systems_Terminal_EXPANDED.pdf
334. Volume_IV_Environments_WSL_EXPANDED.pdf
335. Volume_V_Practice_Workflow_EXPANDED.pdf
336. weapon class.pdf
337. Windows_WSL_Tips.pdf
338. WSL2_Memory_WSLg_GUI_Guide.pdf
339. X THE RESPIRATORY SYSTEM  AIRFLOW, GAS EXCHANGE, AND REGULATION-.pdf
340. XI THE DIGESTIVE SYSTEM  INGESTION, ABSORPTION, AND METABOLISM.pdf
341. XII THE URINARY SYSTEM  FILTRATION, FLUID BALANCE, AND EXCRETION-.pdf
342. XIII THE REPRODUCTIVE SYSTEM  ANATOMY, GAMETOGENESIS, AND HORMONAL REGULATION-.pdf
343. XIV THE MUSCULOSKELETAL SYSTEM  SUPPORT, MOVEMENT, AND INTEGRATION-.pdf
344. XV THE INTEGUMENTARY SYSTEM  PROTECTION, REGULATION, AND SENSORY INTERFACE-.pdf
345. chrome-trace-2026-09-23-045514.pftrace
346. evolution_history.pkl
347. ai min 2.py
348. ai mine.py
349. avatar_self_image.py
350. brain.py
351. cognitive_regions.py
352. core_types.py
353. create_fantasy_rpg_model.py
354. dot.py
355. extract_code_folder.sh.py
356. file_learner.py
357. formula.py
358. g.py
359. girl 2.0.py
360. girl.py
361. gpunk.py
362. gui (1).py
363. gui.py
364. MachineLearning_10912.py
365. main (1).py
366. main_script_EARLIER_DRAFT.py
367. main_window.py
368. main.py
369. master.py
370. memory.py
371. module_manager.py
372. needsorder_MASTER_multichar_dump_UNSORTED.py
373. noob.py
374. observation (1).py
375. personality_v5 (1) (1).py
376. pygame_RPGCharacter_controls_keymapping.py
377. python shooter.py
378. pythongui solarizedwindow.py
379. qaz_contract_validation_harness_v1.py
380. qaz_negative_path_integration_suite_v1.py
381. qaz_reference_state_projection_v1.py
382. quantum_processor.py
383. quantum_simulator.py
384. rpg_game_GameLoop_entrypoint_stub.py
385. run_vera (1).py
386. run_vera.py
387. scaffold_workspace5.py
388. speed text.py
389. start_game.py
390. stitchreaperguildos_migrate.py
391. subconscious_loop (1).py
392. subconscious_loop.py
393. t.py
394. test_observation (1).py
395. tokenizer.py
396. vera brain.py
397. vera_calculator_bridge.py
398. vera_integrated_gui.py
399. Villain_LordMalachiShadowbane.py
400. vitual_world_builderfake.py
401. create_assets_structure.sh
402. create_project_structure.sh
403. jupyter.sh
404. project_Vera.sh
405. StitchReaperguildOS_Phase2_1_Stabilization_Upgrade.zip.sha256
406. StitchReaperguildOS_Phase2_5_Browser_QA_Upgrade.zip.sha256
407. StitchReaperguildOS_Phase2_10_Workspace_UI_Storage_Providers.zip.sha256
408. StitchReaperguildOS_Phase2_12_Android_SAF_Adapter.zip.sha256
409. StitchReaperguildOS_VeraBridge_0_6_0.zip.sha256
410. candy-icons.tar.xz
411. 97d058a0-1e4e-48dd-95ea-a82d7602a20f_ExportBlock-1678c1c1-2cd3-4edb-84e8-ce98b744268b.zip
412. AI-master.zip
413. AIChatWeb-main.zip
414. airflow-main.zip
415. Android-Debug-Database-master.zip
416. anthropic-sdk-python-main.zip
417. ArcaneWardrobeRPG-Android-Project-Controller-v4.zip
418. ArcaneWardrobeRPG-Android-Project-Next (1) (1).zip
419. ArcaneWardrobeRPG-Android-Project-Next (1).zip
420. ArcaneWardrobeRPG-Android-Project-Next (2) (1).zip
421. ArcaneWardrobeRPG-Android-Project-Next (2) (2).zip
422. ArcaneWardrobeRPG-Android-Project-Next (2).zip
423. ArcaneWardrobeRPG-Android-Project-Next (3).zip
424. ArcaneWardrobeRPG-Android-Project-Next.zip
425. ArcaneWardrobeRPG-Android-Project-Rig-Morph-v3 (1).zip
426. ArcaneWardrobeRPG-Android-Project-Rig-Morph-v3 (2) (1).zip
427. ArcaneWardrobeRPG-Android-Project-Rig-Morph-v3 (2).zip
428. ArcaneWardrobeRPG-Android-Project-Rig-Morph-v3.zip
429. ArcaneWardrobeRPG-Android-Project.zip
430. ArcaneWardrobeRPG-Full-Project-v0.7.0 (1) (1).zip
431. ArcaneWardrobeRPG-Full-Project-v0.7.0 (1).zip
432. ArcaneWardrobeRPG-Full-Project-v5 (1) (1).zip
433. ArcaneWardrobeRPG-Full-Project-v5 (1) (2).zip
434. ArcaneWardrobeRPG-Full-Project-v5 (1) (3).zip
435. ArcaneWardrobeRPG-Full-Project-v5 (1).zip
436. ArcaneWardrobeRPG-Full-Project-v5 (2).zip
437. ArcaneWardrobeRPG-Full-Project-v5 (3).zip
438. ArcaneWardrobeRPG-Full-Project-v5.zip
439. ArcaneWardrobeRPG-Godot-Gameplay-v0.7.0 (1).zip
440. ArcaneWardrobeRPG-Godot-Gameplay-v5 (1) (1).zip
441. ArcaneWardrobeRPG-Godot-Gameplay-v5 (1).zip
442. ArcaneWardrobeRPG-Godot-Gameplay-v5.zip
443. awesome-machine-learning-master.zip
444. awesome-ros2-master.zip
445. BOOK_NOVEL-1.zip
446. BOOK_NOVEL-2.zip
447. BOOK_NOVEL-3.zip
448. BOOK_NOVEL-4.zip
449. BOOK_NOVEL-5.zip
450. BOOK_NOVEL-6.zip
451. BOOK_NOVEL-7.zip
452. BOOK_NOVEL-8.zip
453. BOOK_NOVEL.zip
454. camelcode-master.zip
455. car models.zip
456. cc-pyspark-main.zip
457. ChatGPT-main.zip
458. ChatGPT-Next-Web-main.zip
459. ChatterBot-master.zip
460. Claude-API-main.zip
461. cocos2d-x-4.zip
462. cocos3d-master.zip
463. cocos3d-x-master.zip
464. CollationTest.zip
465. commoncrawl-master.zip
466. conda-main.zip
467. cryptography-main.zip
468. Dataset_Synthesizer-master.zip
469. DeepLearningCamelyon-master.zip
470. DeepNet-master.zip
471. eli5-master.zip
472. espeak-ng-master.zip
473. feast-spark-offline-store-develop.zip
474. gespeaker-master.zip
475. gladosvoicegen-master.zip
476. godot-master.zip
477. google-bard-api-master.zip
478. GPT-Telegramus-master.zip
479. gpt4-playground-main.zip
480. grok-workspace-1.zip
481. grok-workspace-2.zip
482. grok-workspace-3.zip
483. grok-workspace-4.zip
484. grok-workspace-5.zip
485. grok-workspace-6.zip
486. grok-workspace-7.zip
487. grok-workspace-8.zip
488. grok-workspace-9.zip
489. grok-workspace-10.zip
490. grok-workspace-13.zip
491. grok-workspace-14.zip
492. grok-workspace.zip
493. huggingface_hub-main.zip
494. kaggle-api-main.zip
495. keras-master.zip
496. kissy-master.zip
497. kivy-master.zip
498. KivyMD-master.zip
499. language-resources-master.zip
500. languagepod101-scraper-master.zip
501. lightgmb2-master.zip
502. Machine-Learning-master (1).zip
503. machine-learning-master.zip
504. MachineLearning-master.zip
505. MASTER_PLAN_ROADMAP-QAZ_CHARTER-1.zip
506. MASTER_PLAN_ROADMAP-QAZ_CHARTER.zip
507. matplotlib-main.zip
508. Megatron-LM-multi-query-attention.zip
509. modAL-master (1).zip
510. modAL-master.zip
511. Moebius_Original_Framework.zip
512. mongo-master.zip
513. mpitutorial-gh-pages.zip
514. Multi-modality-Recurrent-Network-master.zip
515. NLP-progress-master.zip
516. node-main.zip
517. numpy-main.zip
518. OfflineRL-master.zip
519. opencv-4.x.zip
520. pandas-main.zip
521. pandas3d-master.zip
522. pastel_neon_hooded_sorceress_rpg_prototype_bundle.zip
523. pendulum-master.zip
524. plotly.py-master.zip
525. project-bolt-sb1-npnjvzyi.zip
526. pygame-main.zip
527. pyglet-master.zip
528. pyopengl-master.zip
529. python-ogren-4-saatte-python-baslangic-master.zip
530. QAZ_CHARTER_MASTER_ARCHIVE_VERA_UPDATE_UPGRADE-1.zip
531. QAZ_CHARTER_MASTER_ARCHIVE_VERA_UPDATE_UPGRADE.zip
532. QAZ_v1_7_Key_Recovery_AntiRollback_Storage_and_Metadata_Migration.zip
533. QAZ_v2_1_Computing_IT_Curriculum_Build.zip
534. QAZ_v2_3_CI02_Programming_Complete_Lesson_Pack-1.zip
535. QAZ_v2_3_CI02_Programming_Complete_Lesson_Pack.zip
536. Realm_ArtBook_Expanded_25pct_Masters-1.zip
537. Realm_ArtBook_Expanded_25pct_Masters.zip
538. renpy-master.zip
539. requests-html-master.zip
540. requests-main.zip
541. ricehybrid-1.zip
542. ricehybrid-2.zip
543. ricehybrid-3.zip
544. ricehybrid-4.zip
545. ricehybrid.zip
546. RRK_Complete_Handover_2026-09-29-1.zip
547. RRK_Complete_Handover_2026-09-29-2.zip
548. RRK_Complete_Handover_2026-09-29-3.zip
549. RRK_Complete_Handover_2026-09-29.zip
550. scikit-learn-main.zip
551. scipy-main.zip
552. sifirdan-python-ogren-master.zip
553. spark-master.zip
554. sqlitebrowser-master.zip
555. StitchReaperguildOS_B0_B1_Phone_Build_Fixed.zip
556. StitchReaperguildOS_B0_B1_Phone_Build.zip
557. StitchReaperguildOS_B1_B4_Reference_Integration_Upgrade.zip
558. StitchReaperguildOS_B1_B4_Stabilization_Upgrade.zip
559. StitchReaperguildOS_Desktop_0_7_0.zip
560. StitchReaperguildOS_Phase2_1_Stabilization_Upgrade-1.zip
561. StitchReaperguildOS_Phase2_1_Stabilization_Upgrade-2.zip
562. StitchReaperguildOS_Phase2_1_Stabilization_Upgrade.zip
563. StitchReaperguildOS_Phase2_5_Browser_QA_Upgrade.zip
564. StitchReaperguildOS_Phase2_10_Workspace_UI_Storage_Providers.zip
565. StitchReaperguildOS_Phase2_12_Android_SAF_Adapter.zip
566. StitchReaperguildOS_VeraBridge_0_6_0.zip
567. StitchReaperguildOS_VeraBridge_0_6_1.zip
568. StitchReaperos my attempt.zip
569. StitchReaperOS.zip
570. StitchRIPterminal.zip
571. synthesizer-master.zip
572. TeachingKidsProgramming.Java-master.zip
573. tensorflow-master.zip
574. Theano-master.zip
575. transformer-deploy-main.zip
576. Tripo3d_Blender_Bridge-latest.zip
577. Tripo3d_Godot_Bridge-latest.zip
578. Tripo3d_UE_Bridge-latest.zip
579. Tripo3d_Unity_Bridge-latest (1).zip
580. Tripo3d_Unity_Bridge-latest (2).zip
581. Tripo3d_Unity_Bridge-latest.zip
582. triton-main.zip
583. VERA_ARTBOOK_MASTERPLAN.zip
584. VERA_BISHOP_BUILD_211_RUNTIME_KERNEL.zip
585. Vera_Bishop_Codex_Mobius_0.1.0.zip
586. vera_live_v3.1.zip
587. vera_live_v4.2.zip
588. Vera_Long_Horizon_Cognitive_Platform_Starter_Scaffold (1).zip
589. vera_remaining_66_files-1.zip
590. vera_remaining_66_files.zip
591. VeraAI.zip
592. VeraBishop_Interactive_Android_Project.zip
593. VeraBishopadvancedwork (1).zip
594. VeraTerminal-android.zip
595. VPmodules.zip
596. VeraBishopadvancedwork.zip
597. vera_reviewed_scripts_to_attention.zip
598. Vera_Long_Horizon_Cognitive_Platform_Starter_Scaffold.zip
599. Vera_Long_Horizon_Cognitive_Platform_Starter_Scaffold-4.zip
600. Vera_Long_Horizon_Cognitive_Platform_Starter_Scaffold-3.zip
601. Vera_Long_Horizon_Cognitive_Platform_Starter_Scaffold-2.zip
602. Vera_Long_Horizon_Cognitive_Platform_Starter_Scaffold-1.zip
603. vera_live_v4.6.zip
604. vera_live_v4.5.zip
605. VERA_FULL_REVIEWED_SCRIPT_BUNDLE.zip
606. VERA_REVIEWED_SCRIPTS_TO_ATTENTION.txt
607. VERA_REVIEWED_SCRIPTS_TO_ATTENTION-2.txt
608. VERA_REVIEWED_SCRIPTS_TO_ATTENTION-1.txt
609. VERA_ALL_SCRIPTS_ORDERED.txt
610. TEST_REPORT.txt
611. SCRIPT_PATHS.txt
612. test_observation.py
613. personality_v5.py
614. personality_v5 (1).py
615. observation.py
616. brain_v5_integration_example.py
617. Vera_Script_Workbook.pdf
618. Vera_Script_Workbook-3.pdf
619. Vera_Script_Workbook-2.pdf
620. Vera_Script_Workbook-1.pdf
621. Vera_Script_Workbook_REBUILT.pdf
622. Vera_Script_Workbook_REBUILT-4.pdf
623. Vera_Script_Workbook_REBUILT-3.pdf
624. Vera_Script_Workbook_REBUILT-2.pdf
625. Vera_Script_Workbook_REBUILT-1.pdf
626. Vera_Long_Horizon_Cognitive_Platform_Script_Workbook.pdf
627. Vera_Long_Horizon_Cognitive_Platform_Script_Workbook-6.pdf
628. Vera_Long_Horizon_Cognitive_Platform_Script_Workbook-5.pdf
629. Vera_Long_Horizon_Cognitive_Platform_Script_Workbook-4.pdf
630. Vera_Long_Horizon_Cognitive_Platform_Script_Workbook-3.pdf
631. Vera_Long_Horizon_Cognitive_Platform_Script_Workbook-2.pdf
632. Vera_Long_Horizon_Cognitive_Platform_Script_Workbook-1.pdf
633. Vera_Long_Horizon_Cognitive_Platform_Roadmap.pdf
634. Vera_Long_Horizon_Cognitive_Platform_Roadmap_v2.pdf
635. Vera_Bishop_Advanced_Roadmap_Architecture.pdf
636. Vera_Bishop_Advanced_Roadmap_Architecture-1.pdf
637. CCCApplicationFinal-BerkeleyCityCollege.pdf
638. 01_core_types_Vera_Bishop.pdf
639. 01_core_types_Vera_Bishop-1.pdf
```

