VERA BISHOP — LINEAGE NOTES (2023 → 2026)
Compiled by Claude, July 2026, from surviving Drive files.


WHAT THESE FILES ARE
The three files here (vera_need_brains, vera_bash, vera_personality) are raw
ChatGPT conversation exports pasted directly into Drive files, not clean
.py source. Tell-tale sign: literal words like "python", "bash", "css",
"Copy code" appear as bare text mid-file — these are markdown code-fence
tags that got flattened when the chat was copy-pasted rather than saved
properly. They will NOT run as-is. The actual code would need to be
extracted from the surrounding chat narration first.


WHAT THEY CONTAIN (2023-era Vera Bishop concept)
- Real text-to-speech via pyttsx3, with accent selection (Aussie/Irish/
  English/Celtic/Latin voice matching by name string).
- Sentiment analysis via NLTK's VADER (external ML-adjacent dependency).
- A LANGUAGE_REPOSITORY dict (keyword -> canned response).
- An INTERESTS list (gaming, hacking, reading, science, programming).
- Boolean personality flags (LIKES_GAMING, LIKES_HACKING, etc.) driving
  keyword-triggered personality responses.
- Emotional REACTIVITY functions absent from today's build: reacting
  distinctly to compliments, insults, sympathy triggers, and "annoyance."
- A massive single generate_response() built from ~80+ elif keyword
  branches (jokes, riddles, quotes, recipes, trivia...). This version
  calls helper functions (e.g. generate_ai_technologies_info()) that are
  NEVER DEFINED anywhere in the surviving text — it would crash at
  runtime. It also has duplicate elif blocks for the same keyword in
  several places (dead code, since Python takes the first match).
- A "Step 1 -> Step 24" build log embedded in comments, several of the
  later steps (contextual understanding, conversational memory, dynamic
  learning) are stubs that just `pass` — never finished in 2023.


HOW THIS MAPS TO TODAY'S core/ (as of July 2026)
- LANGUAGE_REPOSITORY  -> vocabulary + Markov chain in memory.py
- VADER sentiment       -> hand-built POSITIVE_WORDS/NEGATIVE_WORDS
                           lexicon in personality.py (deliberately
                           dependency-free now, this is a real upgrade,
                           not a loss)
- Mood thresholds       -> mood state machine in personality.py
- INTERESTS list        -> no direct equivalent yet; could inform
                           region weighting in the cognitive-regions
                           architecture
- pyttsx3 voice synth   -> NOT present in current core/. Real gap if you
                           want Vera to speak out loud again.
- Insult/praise/sympathy reactivity -> NOT present in current
                           personality.py, which only reacts to sentiment
                           of content, not how the user is treating her.
                           Real feature gap worth considering.


RECOMMENDATION
Keep these three files as historical/design reference only. The current
brain.py/personality.py architecture (Markov generation + ThoughtLattice
plan) is cleaner and more capable than resurrecting this code directly.
If you want voice synthesis or praise/insult reactivity back, treat them
as NEW features to design against the current architecture, not as code
to merge in from 2023.


OTHER 2023 SCAFFOLDS CHECKED AND CONFIRMED EMPTY/ABANDONED
- Project_Vera/quantum_simulation/quantum_module/ — six .py files, all
  0 bytes. Never written.
- Project_Vera/neural_network/ — main.py and README.md both 0 bytes;
  subfolders (preprocessing/, training/, utils/, models/, evaluation/,
  data/) present but not checked further, likely also empty scaffolding
  from the same auto-generated project-skeleton pattern seen in
  create_project_structure.sh (Vera's Games folder).
These are NOT part of Vera's cognitive lineage — they were scaffolded
and abandoned before any real content was added. Safe to leave archived
without further review unless you specifically remember writing content
into them.