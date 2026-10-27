CHANGELOG -- v4.7 "Brain Expansion" pass (2026-08-11)
Full zip attached in chat (vera_live_v4.7.zip). 126 automated tests, all
passing (up from 108). brain.py grew from 468 to 610 lines. Second
script in the "personality and logic gates" focus, per Thomas's
one-script-at-a-time instruction (personality.py was first).


THE CENTERPIECE: A REAL PRODUCTION-RULE ENGINE


The old if/elif dispatch chain (treatment > humor > sympathy > greeting
> farewell > learned-match > markov > curious-followup > session-
callback > fallback) is now a genuine production system -- the classic
AI architecture from Newell & Simon (1972), the same lineage as
historical expert systems. New Rule/RuleEngine classes:


  - Rule(name, condition, action, priority): condition(context)->bool
    ("is this eligible to try?"), action(context)->Optional[str]
    ("attempt it -- returning None means eligible but didn't actually
    fire this time, not a hard failure").
  - RuleEngine evaluates rules in priority order, stopping at the
    first one whose action returns non-None, and builds a full trace
    of every rule considered along the way.
  - RuleEngine itself is generic and domain-agnostic -- it knows
    nothing about Vera or conversation, which is what makes it a real
    reusable piece of architecture rather than dressed-up conversation
    logic. Tested entirely standalone (7 dedicated tests) before ever
    touching brain.py's actual rules.


This directly satisfies "logic gates" in the literal sense: every
response is now traceable to exactly which named, inspectable rule
produced it -- see get_last_reasoning_trace() and get_last_winning_
rule(), genuine explainability (XAI), not a debug afterthought.


VERIFIED: THE REFACTOR CHANGED NOTHING FOR EXISTING BEHAVIOR
The entire dispatch chain was rebuilt from imperative if/elif into
declarative rules, mapped to preserve the EXACT original priority
order. All 108 pre-existing tests passed against the new architecture
without a single change to any of them -- real confirmation that this
was an internal architecture change, not a behavioral one.


DEEP INTEGRATION WITH THE PERSONALITY SYSTEMS FROM THE PREVIOUS PASS
(built last session but not yet consumed here):


  - _best_learned_match now gives candidates a scoring bonus via
    _working_memory_overlap_bonus() when they touch on what's
    currently active in personality.working_memory -- "what's on her
    mind" now genuinely colors "what she says," not just decoration
    sitting unused in personality.py.
  - NEW proactive_topic_initiation rule (priority 35, between markov
    and curious_followup): gated by personality.gate_should_initiate_
    topic_change() (the Extraversion/energy OCEAN gate) -- she can now
    occasionally steer conversation herself using a working-memory or
    recurring session topic, instead of only ever reacting.
  - NEW playful teasing: gated by personality.gate_should_show_
    playful_teasing() (mood + affection), appended the same way mood
    flavor already was, only for non-special-reaction response tiers.


A REAL BUG FOUND VIA LIVE/TEST INTERACTION (not a product bug -- a test
construction mistake, caught and documented rather than silently
patched): the first version of the teasing test set self.personality.
mood = "playful" ONCE before a loop of 60 respond() calls, expecting it
to persist. It didn't -- respond() calls personality.update_mood() on
EVERY turn, which re-derives mood from valence/energy and silently
overwrote the manual override back to "neutral" after the very first
iteration (confirmed directly with a 2-line repro). Fixed by using
genuine positive-sentiment input each turn instead of a manual value
that gets clobbered by the system's own real logic -- and specifically
chose the word "great" for the fix, deliberately verified to be in
POSITIVE_WORDS but NOT in PRAISE_WORDS/HUMOR_MARKERS/SYMPATHY_TRIGGER_
WORDS, since any of those would make a higher-priority rule win instead
of markov_reply, which is the tier teasing actually attaches to.


WHAT'S NEXT (one script at a time, per Thomas's instruction)
personality.py and brain.py are done for this focus. Remaining core/
scripts in rough priority order for continuing this pass: memory.py
(already substantially expanded in earlier sessions, but could gain
deeper logic-gate-style consolidation rules), subconscious_loop.py
(could gain OCEAN-trait-driven tick behavior -- e.g. Openness
influencing daydream frequency), or cognitive_regions.py (region
output could be trait-modulated beyond the existing weight config).