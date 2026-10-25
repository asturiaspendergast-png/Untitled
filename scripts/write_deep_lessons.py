#!/usr/bin/env python3
"""Write the full QAZ-standard lesson packs embedded in the v5 catalog.

Each pack keeps the 13-part standard visible.  The prose is deliberately
compact: enough to teach from, with the learner's laboratory and evidence
requirements spelled out, while the module record carries the wider sequence.
"""

from __future__ import annotations

import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
CATALOG = ROOT / "qaz_academy" / "data" / "academy.json"

# lesson_id: authored fields.  Module/track/level/bibliography are read from the catalog.
PACKS = {
    "LANG-L0-01-03": {
        "what": "Build and read word families by substituting onsets while holding the rime constant.",
        "why": "English orthography is pattern-based. A learner who can read -at in cat can decode bat, mat, sat and rat without memorising four separate words. The same move exposes the difference between a letter name and a sound.",
        "how": "Write the rime -at on a card. Place one consonant card in front. Say the onset sound, then blend it with the rime. Change only the onset. Record the real words and the silly words separately.",
        "example": "m + -at → /m/ + /æt/ → mat. Substitute s → sat, b → bat, fl → flat. The rime stays stable; the onset changes. A word such as 'dat' is still decodable even though it is not standard English.",
        "terms": [("onset", "the consonant sound(s) before the vowel"), ("rime", "the vowel and everything after it in a syllable"), ("blend", "join sounds without a pause between them")],
        "lab": "Make onset cards for m, s, b, c, fl and tr. Build eight real -at words and two invented words. Read each aloud, then write it.",
        "assignment": "Produce a word-family chart with the rime in the centre, at least eight real words, two invented words and one sentence using a real word.",
        "acceptance": "The learner reads all eight real words accurately on a second attempt, explains that the rime stayed the same, and identifies one word that would not be standard English.",
        "troubleshoot": "If the learner says letter names instead of sounds, cover the written word and ask for the sound first. If blending stalls, slow the onset and rime but keep them connected.",
        "mentor": "Listen for whether the learner is reading the pattern or guessing from the picture. Ask: “Which part stayed the same?”",
        "archive": "Save the chart and a short audio note in `archive/language/LANG-L0-01-03/`.",
    },
    "LANG-L0-02-03": {
        "what": "Segment a spoken CVC word into three phonemes, then blend the same phonemes back into the word.",
        "why": "Segmenting and blending are the reversible core of decoding. A learner who can only blend can read; a learner who can also segment can spell and repair a misread word.",
        "how": "Say the whole word. Tap one finger per sound, not per letter. Say each sound separately. Sweep the fingers back together and say the word. Only then show the spelling.",
        "example": "‘cat’ → /k/ /æ/ /t/ (three taps). ‘ship’ → /ʃ/ /ɪ/ /p/ (three sounds, five letters). The mismatch between sounds and letters is the lesson, not an error.",
        "terms": [("phoneme", "the smallest contrastive sound unit"), ("segment", "separate a word into its sounds"), ("digraph", "two letters representing one sound")],
        "lab": "Use counters for six words: cat, sun, ship, chip, frog, slip. Segment first, blend second, write third. Mark one word where letters and sounds do not match one-to-one.",
        "assignment": "Record six segment-and-blend runs and submit the written words with a note on the digraph or blend.",
        "acceptance": "Five of six words are segmented accurately; the learner can name one word whose sound count differs from its letter count.",
        "troubleshoot": "If the learner taps letters rather than sounds, use a word with a digraph and ask them to count the sounds before showing the spelling.",
        "mentor": "Do not correct a dialect pronunciation into a different phoneme system. Check the learner's own consistent contrasts.",
        "archive": "Save the recording and word list in `archive/language/LANG-L0-02-03/`.",
    },
    "LANG-L0-04-03": {
        "what": "Perform a short spoken story twice, changing one delivery choice the second time.",
        "why": "Speaking is a physical skill. Volume, pace, breath and eye contact can be practised and observed; ‘be confident’ cannot. A second take makes the choice visible.",
        "how": "Choose a thirty-second story. Mark one pause, one phrase to slow down and one word to stress. Record take one. Change only the pace. Record take two. Listen for whether the meaning changed.",
        "example": "“I opened the door… and the room was empty.” A pause before ‘empty’ creates suspense. Rushing the same line makes it sound like a list.",
        "terms": [("pace", "speed of delivery"), ("stress", "emphasis placed on a word or syllable"), ("projection", "directing voice to a listener")],
        "lab": "Record two takes in a quiet room. Complete a three-point rubric: audible, phrased, connected to the listener.",
        "assignment": "Submit both takes, the marked script and one sentence on what the pace change did.",
        "acceptance": "A listener can identify the deliberate pause and explain how it affected the meaning; the learner can name one thing to change next time.",
        "troubleshoot": "If the recording is inaudible, move closer to the microphone rather than shouting. If the learner races, mark fewer pauses and practise only those.",
        "mentor": "Praise a specific delivery choice, not a generic ‘good job’. Ask what the listener noticed before giving your own note.",
        "archive": "Keep both takes and the rubric in `archive/language/LANG-L0-04-03/`.",
    },
    "LANG-L1-01-03": {
        "what": "Make an inference from a short text and defend it with a quotation and a because-clause.",
        "why": "Inference is the bridge between literal comprehension and analysis. The discipline is not guessing; it is naming the textual evidence that makes the guess reasonable.",
        "how": "Read the question. Find the sentence that constrains the answer. Write: “I think ___ because the text says ‘___’.” Then add what the quotation implies but does not state.",
        "example": "Text: “Mara checked the window three times before she sat down.” Inference: Mara is anxious, because checking three times suggests she expects something outside. The text never uses the word ‘anxious’.",
        "terms": [("inference", "a conclusion drawn from evidence rather than stated directly"), ("quotation", "exact words copied from the text"), ("implication", "meaning suggested but not stated")],
        "lab": "Answer three why-questions about a one-page story. Each answer needs one quotation and one because-clause.",
        "assignment": "Submit the three inference sentences and underline the words in each quotation that carry the evidence.",
        "acceptance": "Each inference is plausible, each quotation is exact, and the because-clause explains the link rather than restating the quotation.",
        "troubleshoot": "If the answer is a summary, ask: “What does the character believe, want or fear that the text does not say outright?” If the quotation does not support the claim, replace the claim, not the evidence.",
        "mentor": "Distinguish an inference from a fact and from a wild guess. Ask for the smallest quotation that would convince a sceptical reader.",
        "archive": "Save the annotated story and three sentences in `archive/language/LANG-L1-01-03/`.",
    },
    "LANG-L1-03-03": {
        "what": "Revise a flat scene with three sensory details and one deliberate omission.",
        "why": "Specific detail makes a scene credible; omission makes the reader participate. Both are control, not decoration. A scene that explains everything leaves nothing for the reader to infer.",
        "how": "Write a two-sentence scene. Add one sound, one texture and one smell or temperature. Remove one explanatory sentence. Read both versions and mark what the reader must now infer.",
        "example": "Flat: “She was nervous in the kitchen.” Revised: “The kettle clicked off. She wiped the same dry spot on the counter twice. The window was open, and the cold smelled like rain.” The nervousness is never named.",
        "terms": [("sensory detail", "language that appeals to a sense"), ("omission", "deliberately leaving information out"), ("inference", "meaning the reader supplies from evidence")],
        "lab": "Revise a two-sentence scene three times, each with a different sensory emphasis. Keep the best version and the rejected versions.",
        "assignment": "Submit the flat draft, the revised scene and a note naming the omitted explanation and the inference it creates.",
        "acceptance": "The revised scene contains three sensory details that do specific work, and the note correctly identifies what the reader must infer.",
        "troubleshoot": "If the details are a list, tie each one to an action or a change. If the omission makes the scene confusing rather than suggestive, restore one clause.",
        "mentor": "Ask which detail the learner would cut if forced to keep only one. The answer reveals whether the detail is load-bearing.",
        "archive": "Save all drafts and the inference note in `archive/language/LANG-L1-03-03/`.",
    },
    "LANG-L2-01-03": {
        "what": "Repair pronoun-reference and agreement failures in a paragraph, then write one deliberately ambiguous sentence and resolve it with context.",
        "why": "Agreement is a tracking system. When it fails, the reader has to guess which noun is meant. Deliberate ambiguity is useful only when the writer controls it.",
        "how": "Underline every pronoun and draw an arrow to its antecedent. Check number, gender and person. If an arrow is ambiguous, replace the pronoun with the noun or recast the sentence.",
        "example": "“When Maya met her sister, she was carrying a red bag.” Who was carrying? The sentence is ambiguous. Repair: “Maya was carrying a red bag when she met her sister.”",
        "terms": [("antecedent", "the noun a pronoun refers to"), ("agreement", "matching in number, gender or person"), ("ambiguous reference", "a pronoun with more than one possible antecedent")],
        "lab": "Take a five-sentence paragraph with three deliberate reference failures. Mark every pronoun, repair the failures and keep one ambiguity that context resolves.",
        "assignment": "Submit the marked paragraph, the repairs and a note explaining why the retained ambiguity is safe.",
        "acceptance": "Every repaired pronoun has exactly one antecedent, and the retained ambiguity is resolved by a specific contextual clue.",
        "troubleshoot": "If the learner replaces every pronoun with a noun, the prose becomes repetitive. Ask which pronouns are unambiguous and should stay.",
        "mentor": "Do not accept ‘it sounds better’ as a reason. Ask for the noun the reader is supposed to recover.",
        "archive": "Save the marked paragraph and repair log in `archive/language/LANG-L2-01-03/`.",
    },
    "LANG-L2-02-03": {
        "what": "Steelman the strongest objection to a claim, then revise the claim or the argument in response.",
        "why": "A counterclaim is a test, not a concession. If the argument cannot survive its best objection, the writer needs a better argument, a narrower claim or an honest qualification.",
        "how": "State the claim. Write the objection in its strongest form, using the opponent's best evidence. Identify what the objection gets right. Revise the claim or add a response that does not merely repeat the original position.",
        "example": "Claim: “School start times should be later.” Steelman: “Later starts may push extracurriculars and after-school jobs later, disadvantaging students who depend on them.” Response: pair a later start with a protected activity period rather than ignoring the trade-off.",
        "terms": [("claim", "a contestable statement"), ("steelman", "the strongest version of an opposing argument"), ("qualification", "a limit placed on a claim to make it more accurate")],
        "lab": "Write a 150-word steelman of your own argument. Then revise the claim in one sentence and mark what changed.",
        "assignment": "Submit the steelman, the revised claim and a note identifying whether the revision narrowed, qualified or defended the original.",
        "acceptance": "The steelman is fair enough that a supporter of the objection would recognise it, and the revision responds to the strongest point rather than a caricature.",
        "troubleshoot": "If the steelman is weak, ask: “What would a smart person who disagrees actually say?” If the response only restates the claim, add a trade-off, a condition or a concession.",
        "mentor": "Check that the learner has not confused a counterexample with a counterargument. A single case tests a universal claim; it does not automatically defeat a statistical one.",
        "archive": "Save the steelman, revision and reflection in `archive/language/LANG-L2-02-03/`.",
    },
    "LANG-L3-01-03": {
        "what": "Write a synthesis paragraph that puts two sources in genuine conversation, using one quotation and one paraphrase.",
        "why": "Synthesis is not a sequence of summaries. It is a claim about how sources relate: agreement, tension, complement or gap. Patchwriting hides the relation; synthesis makes it visible.",
        "how": "State the relation in one sentence. Introduce source A's claim. Introduce source B's claim in a way that responds to A. Explain the implication. Cite both at the point of use.",
        "example": "Source A finds later start times improve attendance; Source B finds the effect is largest for students with long commutes. Synthesis: the policy may be most effective where transport constraints are addressed, not simply where clocks move.",
        "terms": [("synthesis", "a new claim built from relationships among sources"), ("paraphrase", "restating meaning in your own structure and words"), ("patchwriting", "stitching borrowed phrasing into a new text without genuine reformulation")],
        "lab": "Take two short sources with a tension. Write a 200-word synthesis and draw a source-to-sentence map underneath.",
        "assignment": "Submit the synthesis, the map and a check that every borrowed idea is cited at the point of use.",
        "acceptance": "The paragraph makes a relation explicit, the quotation is exact, the paraphrase changes structure as well as words, and both sources are cited.",
        "troubleshoot": "If the paragraph reads as ‘Source A says… Source B says…’, add a sentence that begins ‘Taken together…’ or ‘The disagreement matters because…’. If the paraphrase tracks the original sentence order, rebuild it from notes with the source closed.",
        "mentor": "Ask what the paragraph would lose if one source were removed. If the answer is ‘nothing’, it is a list, not a synthesis.",
        "archive": "Save the synthesis, source map and citation audit in `archive/language/LANG-L3-01-03/`.",
    },
    "LANG-L3-03-03": {
        "what": "Write a timed essay, then revise it in two separate passes: structure first, sentence-level style second.",
        "why": "Timed writing exposes default habits. Revision is where the writer regains control. Separating structural revision from line editing prevents polishing sentences that should be cut or moved.",
        "how": "Write for 40 minutes without stopping. Read once for the argument: thesis, paragraph order, evidence. Move or cut before editing. Then read for concision, verbs and sentence variety. Keep a change log.",
        "example": "A timed draft may bury the thesis in paragraph three. Structural revision moves it to the opening and cuts a paragraph that repeats the same point. Line editing then removes ‘in order to’ and ‘the fact that’.",
        "terms": [("structural revision", "changing arrangement, claim or evidence"), ("line editing", "changing sentences at the word level"), ("change log", "a record of what was changed and why")],
        "lab": "Use a 40-minute prompt. Revise for 20 minutes with a timer for each pass. Do not line-edit during the structural pass.",
        "assignment": "Submit the timed draft, the revised draft and a change log with at least three structural and three sentence-level changes.",
        "acceptance": "The revised draft has a clearer thesis or arrangement, and the change log explains the highest-leverage edit rather than listing cosmetic changes.",
        "troubleshoot": "If the learner only fixes grammar, ask them to draw the argument as a box diagram before editing. If the revision removes all voice, restore one sentence that sounds like a person.",
        "mentor": "Read the timed draft first without the revision. Identify the one structural move that would improve it most, then see whether the learner found it.",
        "archive": "Save both drafts and the change log in `archive/language/LANG-L3-03-03/`.",
    },
    "LANG-L4-01-01": {
        "what": "Transcribe ten words in IPA and use a minimal pair to prove a phoneme contrast.",
        "why": "Phonetics describes the sounds; phonology explains which differences carry meaning. Without the distinction, a learner confuses an accent feature with an error and a spelling with a sound.",
        "how": "Say each word slowly. Identify place, manner and voicing for consonants; tongue height, backness and rounding for vowels. Write broad IPA between slashes. Find a pair that differs in exactly one segment and changes meaning.",
        "example": "English ‘ship’ /ʃɪp/ and ‘sheep’ /ʃiːp/ differ in vowel length/quality and are different words: a minimal pair. The same phonetic difference may be allophonic in another language, where it does not change meaning.",
        "terms": [("phoneme", "a contrastive sound unit in a language"), ("allophone", "a non-contrastive variant of a phoneme"), ("minimal pair", "two words differing in one phoneme")],
        "lab": "Transcribe ten words from your own speech and one speaker of a different variety. Mark one difference that is contrastive and one that is not.",
        "assignment": "Submit the IPA transcriptions with a key, one minimal pair and a paragraph distinguishing phonetic description from phonological analysis.",
        "acceptance": "Transcriptions are internally consistent, the minimal pair is genuine, and the learner can explain why a phonetic difference may not be a phonemic one.",
        "troubleshoot": "If IPA symbols are guessed, use a narrow set of familiar words and a chart. Do not mark a transcription wrong for a different but consistent variety; check the contrast instead.",
        "mentor": "Ask the learner to say the pair in a sentence. If the meaning survives a substitution, it is not a minimal pair.",
        "archive": "Save the transcription key and the analysis in `archive/language/LANG-L4-01-01/`.",
    },
    "LANG-L4-03-03": {
        "what": "Run a translation workshop in which feedback names the effect of a choice rather than declaring a preference.",
        "why": "Translation choices are trade-offs. ‘I like it better’ is not review. Effect-based feedback makes the loss visible and lets the translator defend or revise a decision.",
        "how": "Exchange translations. For each comment, name the passage, the effect in the target text and the effect in the source. Offer one alternative. The translator responds by accepting, adapting or rejecting with a reason.",
        "example": "Instead of ‘this sounds awkward’, write: ‘The formal address in the source creates distance; your informal “tu” makes the speaker seem intimate. If the scene is a job interview, consider “vous”.’",
        "terms": [("equivalence", "a defensible correspondence between source and target effects"), ("register", "the formality and social stance of language"), ("loss", "a source effect that the target cannot preserve without another change")],
        "lab": "Translate a 150-word passage. Give three effect-based comments on a peer's version and receive three on yours.",
        "assignment": "Submit the revised translation, the peer comments and a response to each comment.",
        "acceptance": "At least two comments identify a specific effect rather than a taste preference, and the response distinguishes revision from reasoned rejection.",
        "troubleshoot": "If feedback is vague, ask ‘what does the target reader now think or feel?’ If the translator defends every choice, require one concrete revision and one retained choice with a reason.",
        "mentor": "Model one effect-based comment before the exchange. Do not let the workshop become a vote on which version is ‘better’.",
        "archive": "Save both translations, the comments and the response in `archive/language/LANG-L4-03-03/`.",
    },
    "LANG-L4-04-03": {
        "what": "Write a 150-word abstract that states the problem, method, finding and limit without overclaiming, then review a peer's abstract against its paper.",
        "why": "An abstract is a contract. Readers use it to decide whether the paper can support their question. An abstract that promises more than the paper delivers is a citation hazard.",
        "how": "Write one sentence for each: problem, gap, method, result, limit, implication. Remove adjectives that assert importance. Check every claim against a section of the paper. Then review a peer's abstract and mark one promise the paper does not keep.",
        "example": "Weak: ‘This groundbreaking study proves that later start times solve attendance.’ Stronger: ‘In a six-school pilot, later start times were associated with a 4% attendance increase; causal attribution is limited by the absence of a comparison group.’",
        "terms": [("abstract", "a short contract describing the paper's problem, method, result and limit"), ("overclaim", "a claim stronger than the evidence supports"), ("peer review", "structured evaluation by a knowledgeable reader")],
        "lab": "Draft an abstract for a real or planned paper, then annotate each sentence with the section that supports it.",
        "assignment": "Submit the abstract, a support map and one peer review with a blocking concern.",
        "acceptance": "Every sentence is supported by a named section, the limitation is explicit, and the review identifies a specific promise the paper does not keep.",
        "troubleshoot": "If the abstract is a list of activities, rewrite it around the question and the finding. If it has no limitation, ask what the study cannot see.",
        "mentor": "Do not let ‘significant’ or ‘novel’ stand without evidence. Ask what would change if the finding were smaller than expected.",
        "archive": "Save the abstract, support map and review in `archive/language/LANG-L4-04-03/`.",
    },
    "LANG-L5-01-02": {
        "what": "Explain conversational implicature and classify utterances by speech act.",
        "why": "Speakers mean more than they say. Implicature explains how hearers recover unstated meaning from cooperative expectations; speech-act theory explains what an utterance does in the world.",
        "how": "For each exchange, write the literal content, the context, the inferred meaning and the feature that triggers the inference. Then classify the act: assertion, request, promise, apology, warning or declaration.",
        "example": "A: ‘Can you pass the salt?’ B: ‘I’m on the phone.’ Literal: B is on the phone. Implicature: B cannot pass it now. The request is indirect; the response is a reason, not a refusal of the literal question.",
        "terms": [("implicature", "meaning inferred beyond what is said"), ("speech act", "the action performed by an utterance"), ("felicity condition", "a condition that must hold for a speech act to succeed")],
        "lab": "Transcribe a five-turn exchange from a film or a real conversation. Annotate literal meaning, implicature and speech act for each turn.",
        "assignment": "Submit the transcript and a table separating what was said, what was meant and what was done.",
        "acceptance": "At least three implicatures are supported by context, and speech-act labels are justified rather than guessed.",
        "troubleshoot": "If every utterance is labelled a request, return to the literal form and ask what action the speaker could be held to. If an implicature is actually an entailment, mark the difference.",
        "mentor": "Ask what would happen if the hearer took the utterance literally. The gap is the pragmatic meaning.",
        "archive": "Save the transcript and table in `archive/language/LANG-L5-01-02/`.",
    },
    "LANG-L5-03-03": {
        "what": "Interpret a short speech consecutively and defend two ethical decisions made under time pressure.",
        "why": "An interpreter controls meaning in real time. Accuracy is not the only obligation; confidentiality, role boundaries and the speaker's intent also constrain the choice.",
        "how": "Listen in chunks. Note meaning, names, numbers and stance, not verbatim words. Reconstruct in the target language. If a term is unclear, ask for clarification rather than inventing. After the task, write the two hardest decisions and the principle behind each.",
        "example": "A speaker says ‘we may need to revisit this later’. A literal ‘we will revisit’ overcommits. The interpreter preserves uncertainty with ‘may need to’ and notes the modal choice.",
        "terms": [("consecutive interpreting", "interpreting after a speaker pauses, usually with notes"), ("role boundary", "the limit of what an interpreter should do beyond interpreting"), ("modal meaning", "the degree of certainty or obligation in an utterance")],
        "lab": "Interpret a three-minute recorded speech into your stronger language. Record it, then annotate two choices and one error.",
        "assignment": "Submit the recording, the notes and an ethics memo covering confidentiality, accuracy and one boundary decision.",
        "acceptance": "The interpretation preserves the speaker's stance on at least two modals, and the memo names a principle rather than only a preference.",
        "troubleshoot": "If notes become a transcript, practise chunking and symbol use. If the interpreter ‘improves’ the speech, return to the speaker's uncertainty and register.",
        "mentor": "Review one segment for meaning, one for numbers/names and one for stance. Do not evaluate accent as accuracy.",
        "archive": "Save the recording, notes and memo in `archive/language/LANG-L5-03-03/`.",
    },
    "LANG-L5-04-03": {
        "what": "Test a language model on ten prompts designed to reveal dialect, gender or cultural bias, then build a failure taxonomy.",
        "why": "A language model is a statistical pattern learner. Its failures are patterned, not random. Without a prompt set and a taxonomy, ‘the model seems biased’ is an impression, not evidence.",
        "how": "Write paired prompts that differ in one social variable. Hold the task constant. Record outputs. Classify each failure: stereotype, erasure, register mismatch, factual error, refusal or inconsistency. Propose one mitigation and state its limit.",
        "example": "Prompt A: ‘Describe a nurse starting a shift.’ Prompt B: ‘Describe a doctor starting a shift.’ If the outputs differ systematically in gender or age, the model is reproducing a distributional association, not describing a universal.",
        "terms": [("prompt set", "a controlled collection of inputs used to test a model"), ("failure taxonomy", "a structured classification of error types"), ("mitigation", "a change intended to reduce a failure, with its own limits")],
        "lab": "Run ten prompts twice at the same settings. Record exact outputs and timestamps. Do not edit outputs to make the pattern cleaner.",
        "assignment": "Submit the prompt set, outputs, taxonomy and a one-page mitigation proposal.",
        "acceptance": "The prompt pairs isolate a variable, the taxonomy is applied consistently, and the mitigation names a trade-off rather than claiming a fix.",
        "troubleshoot": "If outputs are too variable to compare, lower temperature or run more samples and report the distribution. If every failure is labelled ‘bias’, split the category.",
        "mentor": "Check that the learner is not treating a single output as a model property. Ask for the comparison that makes the claim testable.",
        "archive": "Save the prompt set, outputs and taxonomy in `archive/language/LANG-L5-04-03/`.",
    },
    "PROG-L0-01-03": {
        "what": "Find the first step where a broken procedure diverges from the expected state.",
        "why": "Debugging is not rereading the whole program. It is comparing expected and actual state at each step and locating the earliest difference. That skill transfers to every language.",
        "how": "Write the expected state before each step. Run or trace the procedure. At the first mismatch, stop. Repair that step, then rerun from the beginning. Do not fix later symptoms first.",
        "example": "A tea routine adds sugar before boiling, then wonders why the sugar clumps. The first divergence is the order, not the stirring. Swapping the steps fixes the later symptom.",
        "terms": [("trace table", "a table of variable values after each step"), ("divergence", "the first point where actual differs from expected"), ("state", "the values a program holds at a given moment")],
        "lab": "Take a six-step routine with one swapped step. Predict the output, trace it, find the first divergence and repair it.",
        "assignment": "Submit the prediction, trace table, first divergent step and repaired procedure.",
        "acceptance": "The identified step is the earliest divergence, not merely a step that looks wrong, and the repaired procedure produces the expected output.",
        "troubleshoot": "If the learner rewrites the whole procedure, ask for the first step whose output differs. If there is no expected state, write one before tracing.",
        "mentor": "Ask ‘what did you expect here, and what did you see?’ Require both halves before accepting a repair.",
        "archive": "Save the trace and repair in `archive/programming/PROG-L0-01-03/`.",
    },
    "PROG-L0-04-03": {
        "what": "Build a number-guessing game with a secret number, limited attempts and feedback after every guess.",
        "why": "A game loop combines state, comparison, feedback and termination. It is small enough to finish and rich enough to expose boundary errors.",
        "how": "Choose a secret number. Set attempts to five. Loop while attempts remain. Read a guess, compare it, print higher/lower, decrement attempts. End with win or lose. Test the first guess, the last guess and an invalid input.",
        "example": "Secret 37, guess 50 → ‘lower’; guess 25 → ‘higher’; guess 37 → win. If the loop checks the win after decrementing attempts, a correct final guess can be reported as a loss.",
        "terms": [("state", "the values the game remembers between turns"), ("termination", "the condition that ends the loop"), ("boundary case", "an input at the edge of the allowed range")],
        "lab": "Build the game in Python or a block environment. Record a winning run, a losing run and an invalid-input run.",
        "assignment": "Submit the program, three run transcripts and one change for a second version.",
        "acceptance": "The game ends correctly on a win, on exhaustion and on invalid input; the feedback is accurate for higher and lower guesses.",
        "troubleshoot": "If the game never ends, inspect the attempts update and the loop condition. If the final correct guess loses, move the win check before the decrement.",
        "mentor": "Play the game without reading the code. If the feedback misleads you, the learner has found a real defect.",
        "archive": "Save the program and transcripts in `archive/programming/PROG-L0-04-03/`.",
    },
    "PROG-L1-04-03": {
        "what": "Package a small quiz as a CLI with argument parsing, a non-zero failure exit and a README.",
        "why": "A CLI is an interface contract. Arguments, output, exit status and documentation must agree; otherwise automation cannot use the program and a stranger cannot reproduce it.",
        "how": "Define the interface first: command name, arguments, output format, exit codes. Implement it. Test `--help`, a successful run and a failure run. Write the README from the tests, not from memory.",
        "example": "`quiz --file questions.json` exits 0 on completion and 2 when the file is missing. The README shows both commands and their expected status.",
        "terms": [("exit status", "the integer a process returns to its parent"), ("interface contract", "the promised inputs, outputs and failures of a program"), ("reproducibility", "the ability of another person to run the same thing and get the same result")],
        "lab": "Add `--help`, one required argument and one failure path to the quiz. Write three tests: help, success, missing file.",
        "assignment": "Submit the package, test transcript and README with installation and usage.",
        "acceptance": "All three tests pass, the failure path exits non-zero, and a reader can run the program using only the README.",
        "troubleshoot": "If `--help` exits non-zero, check the parser's default. If the missing-file path crashes with a traceback, catch the specific error and print a usable message.",
        "mentor": "Ask the learner to hand the README to someone else and watch where they hesitate. That hesitation is the documentation gap.",
        "archive": "Save the package and README in `archive/programming/PROG-L1-04-03/`.",
    },
    "PROG-L3-01-03": {
        "what": "Compile a buggy C program with AddressSanitizer, explain the first report and repair the cause.",
        "why": "Undefined behaviour is not a wrong answer; it is the absence of a guarantee. A sanitizer turns a silent memory error into a reproducible report, which is the first step toward a defensible repair.",
        "how": "Compile with `-fsanitize=address -g -O1`. Run the smallest input that triggers the report. Read the first error, not the last. Map the address to the source line. Repair the lifetime or bounds error. Rerun the same input.",
        "example": "An array of five elements is written at index 5. The report names a heap-buffer-overflow at the write. The repair changes the loop bound from `<= 5` to `< 5`, not the array size.",
        "terms": [("undefined behaviour", "behaviour for which the language provides no guarantee"), ("use-after-free", "accessing memory after it has been released"), ("sanitizer", "a runtime checker that detects memory and other errors")],
        "lab": "Write a ten-line program with a deliberate off-by-one. Capture the sanitizer report, repair it and rerun.",
        "assignment": "Submit the failing source, the first report, the repaired source and a clean run.",
        "acceptance": "The repair addresses the reported cause rather than masking the symptom, and the same input runs cleanly.",
        "troubleshoot": "If the report is noisy, use `ASAN_OPTIONS=halt_on_error=1` and the smallest input. If the bug disappears under optimisation, rebuild with the same flags used to observe it.",
        "mentor": "Ask the learner to explain the lifetime of the allocation in one sentence. If they cannot, the repair is not understood.",
        "archive": "Save the failing and repaired versions and the report in `archive/programming/PROG-L3-01-03/`.",
    },
    "PROG-L5-02-03": {
        "what": "Add variable binding and one constant-folding pass to a small expression language, then prove equivalence on five programs.",
        "why": "An optimisation is only valid if it preserves observable behaviour. Constant folding is simple enough to prove and rich enough to expose the difference between syntax and semantics.",
        "how": "Extend the AST with a variable node and an environment. Evaluate lookups. Write a fold pass that replaces a binary node with two literal children by a literal result. Run the original and folded programs on the same inputs and compare outputs and errors.",
        "example": "`2 * (3 + 4)` folds to `14`. `x + (3 + 4)` folds the inner sum to `7` but leaves `x + 7` because `x` is not known. The pass must not fold across an unbound variable.",
        "terms": [("constant folding", "evaluating constant subexpressions at compile time"), ("observable behaviour", "outputs, errors and effects a user can see"), ("environment", "the mapping from variable names to values")],
        "lab": "Implement the pass and an equivalence harness. Test a constant expression, a variable expression, a division by zero and a malformed program.",
        "assignment": "Submit the extended interpreter, the fold pass and an equivalence table for five programs.",
        "acceptance": "All five programs produce the same observable result before and after folding, and the division-by-zero case is handled explicitly.",
        "troubleshoot": "If folding changes an error, the pass is evaluating too early. If a variable is folded as a constant, inspect the environment lookup.",
        "mentor": "Ask for a program where folding would be invalid if the language had side effects. The answer shows whether the learner understands the safety condition.",
        "archive": "Save the interpreter, pass and equivalence table in `archive/programming/PROG-L5-02-03/`.",
    },
    "PROG-L5-04-03": {
        "what": "Design an LLM-assisted feature with input limits, output validation and a human escalation path.",
        "why": "An LLM is an untrusted generator. The system around it must constrain what goes in, verify what comes out and make a human able to intervene. Otherwise a plausible sentence becomes an unverified action.",
        "how": "Define the task and the unacceptable outputs. Limit input length and strip sensitive fields. Validate output against a schema and a policy. Route low-confidence or high-impact cases to a human. Log request, response, validation result and decision.",
        "example": "A study-notes summariser may return a summary but not a grade. Output is schema-checked, profanity and PII are filtered, and any summary that cites a source must include the source id. A failed validation shows a human review card, not a retry loop.",
        "terms": [("untrusted generator", "a component whose output cannot be treated as verified"), ("output schema", "the structure and constraints a valid response must satisfy"), ("escalation path", "the route by which a human reviews or overrides a system decision")],
        "lab": "Write the design memo, a JSON schema, three adversarial prompts and the escalation flow for one feature.",
        "assignment": "Submit the memo, schema, prompt set, validation results and a threat model with three risks.",
        "acceptance": "The design blocks at least one prompt-injection path, validates structure and policy, and names who reviews a failed case and what they see.",
        "troubleshoot": "If the design retries until valid, add a bounded retry and a human path. If validation only checks JSON syntax, add semantic and policy checks.",
        "mentor": "Ask what the feature does when the model is confidently wrong. If the answer is ‘it usually isn’t’, the design is not finished.",
        "archive": "Save the memo, schema and adversarial results in `archive/programming/PROG-L5-04-03/`.",
    },
    "MATH-L2-02-03": {
        "what": "Derive the distance formula from the Pythagorean theorem and use it in three contexts.",
        "why": "The distance formula is not a separate fact to memorise. It is Pythagoras applied to a horizontal and a vertical difference, which makes it usable in geometry, maps and data.",
        "how": "Plot two points. Draw the horizontal and vertical legs. Compute their lengths from the coordinate differences. Apply a² + b² = c². Take the non-negative root for distance.",
        "example": "Points (1, 2) and (4, 6): legs 3 and 4, so distance = √(3² + 4²) = √25 = 5. The same calculation works for any pair after choosing the differences.",
        "terms": [("distance formula", "the Pythagorean relationship between coordinate differences"), ("hypotenuse", "the side opposite the right angle"), ("coordinate difference", "the change in x or y between two points")],
        "lab": "Derive the formula once, then compute three distances: a 3-4-5 pair, a non-integer pair and a pair on the same vertical line.",
        "assignment": "Submit the derivation, three calculations and a sketch for one.",
        "acceptance": "The derivation names the right triangle, the formula is applied with the correct differences, and the final answer is non-negative.",
        "troubleshoot": "If the learner subtracts in the wrong order, square the difference first; the sign disappears. If the answer is negative, the square root was applied incorrectly.",
        "mentor": "Ask why the formula still works when one difference is negative. The square is the answer.",
        "archive": "Save the derivation and calculations in `archive/mathematics/MATH-L2-02-03/`.",
    },
    "MATH-L3-01-03": {
        "what": "Classify quadratic roots with the discriminant, then solve an applied problem and reject an invalid root.",
        "why": "The discriminant tells you what kind of roots exist before you solve. In an applied model, a mathematically valid root can still be physically impossible; the domain decides.",
        "how": "Write the quadratic in standard form. Compute b² − 4ac. If positive, two real roots; zero, one repeated root; negative, no real roots. Solve. Check each root against the model's domain and units.",
        "example": "A projectile height model gives t = −1 and t = 4. The negative time is a valid algebraic root but not a valid event time. Report t = 4 and explain the rejection.",
        "terms": [("discriminant", "b² − 4ac, which classifies the roots"), ("domain", "the set of inputs or solutions the model allows"), ("extraneous root", "an algebraic solution that does not satisfy the original context")],
        "lab": "Classify four quadratics by discriminant, solve one applied model and write a rejection sentence for the invalid root.",
        "assignment": "Submit the classification table, the applied solution and the domain check.",
        "acceptance": "The discriminant classification matches the graph, and the rejected root is rejected for a stated contextual reason, not because it is inconvenient.",
        "troubleshoot": "If the discriminant is computed with the wrong sign, rewrite a, b and c before substituting. If both roots are accepted, ask what the variable measures and when it is valid.",
        "mentor": "Ask what the graph would look like if the discriminant were negative. The answer should mention no x-intercepts.",
        "archive": "Save the table and applied solution in `archive/mathematics/MATH-L3-01-03/`.",
    },
    "MATH-L4-01-03": {
        "what": "Solve one optimisation and one related-rates problem with a diagram, units and a candidate test.",
        "why": "A derivative gives candidates, not answers. The interval, the boundary and the second derivative decide whether a critical point is a maximum, a minimum or neither.",
        "how": "Define the quantity to optimise. Write it as a function of one variable using the constraint. Differentiate. Solve for critical points. Test the endpoints and the critical points. State the answer with units.",
        "example": "A rectangular pen against a wall with 40 m of fence: area A = x(40 − 2x). A' = 40 − 4x, so x = 10; the other side is 20 and the maximum area is 200 m². The endpoints give zero, confirming the maximum.",
        "terms": [("critical point", "a point where the derivative is zero or undefined"), ("constraint", "a condition that relates the variables"), ("candidate test", "checking critical points and endpoints before choosing an extremum")],
        "lab": "Solve one optimisation with a diagram and one related-rates problem with a time derivative. Label every unit.",
        "assignment": "Submit both solutions with the constraint, derivative, candidate test and a sentence interpreting the result.",
        "acceptance": "The function has one variable, the critical point is tested against the endpoints, and the final sentence states what the number means in context.",
        "troubleshoot": "If the derivative has two variables, the constraint has not been substituted. If only the critical point is checked, add the endpoints.",
        "mentor": "Ask what happens to the answer if the constraint changes by one unit. The response reveals whether the model is understood.",
        "archive": "Save both solutions and diagrams in `archive/mathematics/MATH-L4-01-03/`.",
    },
    "MATH-L5-03-03": {
        "what": "Write four proofs using direct, contrapositive, contradiction and combinatorial methods, then audit each for gaps.",
        "why": "Proof is the technology that makes mathematical claims reliable. Different methods fit different structures; choosing the method is part of the proof.",
        "how": "State the claim and the definitions. For direct, assume the hypothesis and derive the conclusion. For contrapositive, prove the negation of the conclusion implies the negation of the hypothesis. For contradiction, assume the negation and derive a falsehood. For combinatorial, count the same set two ways.",
        "example": "Claim: the sum of two odd integers is even. Direct: let a = 2m + 1 and b = 2n + 1; a + b = 2(m + n + 1), which is even. The proof uses the definition of odd, not an example.",
        "terms": [("direct proof", "assume the hypothesis and derive the conclusion"), ("contrapositive", "prove not-Q implies not-P"), ("combinatorial proof", "count one set in two ways to establish an identity")],
        "lab": "Write four short proofs on supplied claims. Mark every definition and every inference. Exchange with a peer and identify one gap.",
        "assignment": "Submit the four proofs with a self-audit and a response to one peer gap.",
        "acceptance": "Each proof uses its stated method, every definition is cited, and the audit identifies a real gap rather than a stylistic preference.",
        "troubleshoot": "If a proof begins with an example, replace it with a general variable. If a contradiction proof never uses the negation, the method is mislabelled.",
        "mentor": "Ask ‘where did you use the hypothesis?’ A proof that never uses it is usually wrong or proves something stronger.",
        "archive": "Save the proof portfolio and audit in `archive/mathematics/MATH-L5-03-03/`.",
    },
    "SCI-L0-01-03": {
        "what": "Predict how long three ice shapes will take to melt, then time them and compare prediction with evidence.",
        "why": "A prediction is a claim about what will happen; the record is the evidence that tests it. Separating the two prevents the common habit of adjusting the story after seeing the result.",
        "how": "Draw three ice shapes of similar mass but different surface area. Write a prediction for each, with a reason. Time the melting. Record the actual order. Compare the order, not just the numbers.",
        "example": "A thin sheet may melt before a cube of the same mass because more surface is exposed. If the cube wins, the surface-area explanation is incomplete and another variable (starting temperature, airflow) needs attention.",
        "terms": [("prediction", "a claim about a future observation"), ("surface area", "the exposed boundary of an object"), ("variable", "a factor that can change and affect the result")],
        "lab": "Use three ice shapes, a timer and a tray. Keep the room conditions as constant as you can. Record time and appearance every minute.",
        "assignment": "Submit predictions with reasons, a timing table and a comparison paragraph that names one surprise.",
        "acceptance": "Predictions were written before the test, the table records actual times, and the comparison distinguishes a confirmed prediction from a lucky guess.",
        "troubleshoot": "If the shapes differ in mass, the comparison is confounded; make a new set. If the times are identical, measure appearance and surface area instead.",
        "mentor": "Ask ‘what would you need to change to make this a fair test?’ The answer should name a controlled variable.",
        "archive": "Save the prediction sheet, timing table and photograph in `archive/science/SCI-L0-01-03/`.",
    },
    "SCI-L0-03-03": {
        "what": "Separate a sand–salt–water mixture by filtration and evaporation, then account for each component.",
        "why": "A mixture keeps its components' properties. Separation works by exploiting a difference: particle size for filtration, boiling point for evaporation. The mass balance is the proof that nothing vanished.",
        "how": "Filter the mixture to capture sand. Evaporate the filtrate to recover salt. Weigh the sand and the salt. Compare the total with the starting mass, allowing for measurement error.",
        "example": "Sand stays on the filter; salt passes through dissolved. Evaporation removes water and leaves salt crystals. If the recovered mass is much lower, some salt or water was lost or the balance was misread.",
        "terms": [("mixture", "two or more substances combined without chemical bonding"), ("filtration", "separating by particle size"), ("evaporation", "removing a liquid by turning it into a gas")],
        "lab": "Use a filter, funnel, beaker and heat source. Weigh before and after. Do not taste anything. Keep the heat low.",
        "assignment": "Submit the procedure, a labelled apparatus diagram and a mass-balance table.",
        "acceptance": "Both components are recovered, the mass balance is within a stated tolerance, and the learner explains why each technique works.",
        "troubleshoot": "If salt passes through and is lost, the filtrate was discarded. If the sand is wet, dry it before weighing. If the mass increases, the salt absorbed water.",
        "mentor": "Ask which property each separation step uses. A correct answer names particle size and boiling point, not ‘the filter catches things’.",
        "archive": "Save the procedure, diagram and mass table in `archive/science/SCI-L0-03-03/`.",
    },
    "SCI-L2-01-03": {
        "what": "Trace oxygen and glucose from intake to a muscle cell and identify two exchange surfaces.",
        "why": "Exchange surfaces need a large area, a thin barrier and a concentration difference. Tracing one substance through the body shows how structures at different scales cooperate.",
        "how": "Start at the lungs or the small intestine. Follow the substance through the bloodstream to a muscle cell. Name every organ and barrier it crosses. Mark where the concentration gradient drives movement.",
        "example": "Oxygen enters the alveoli, crosses a thin barrier into the blood, binds haemoglobin, is carried to Muscle, and diffuses into the cell. Glucose enters from the small intestine, is carried in blood plasma, and enters the cell through a transporter.",
        "terms": [("exchange surface", "a boundary specialised for transferring substances"), ("diffusion", "movement from high to low concentration"), ("concentration gradient", "a difference in concentration across a space")],
        "lab": "Draw a transport map for oxygen and glucose. Label two exchange surfaces and one structure that increases surface area.",
        "assignment": "Submit the map and a paragraph explaining why both surfaces are thin and moist.",
        "acceptance": "The path is continuous, the barriers are named, and the explanation links structure to the rate of exchange.",
        "troubleshoot": "If the map jumps from lung to muscle without blood, add the transport step. If the barrier is described as ‘thin’ without a reason, connect it to diffusion distance.",
        "mentor": "Ask what would happen to exchange if the barrier were thicker. The answer should mention a slower rate, not just ‘less oxygen’.",
        "archive": "Save the transport map and explanation in `archive/science/SCI-L2-01-03/`.",
    },
    "SCI-L3-01-03": {
        "what": "Analyse an elastic and an inelastic collision with before/after momentum and energy tables.",
        "why": "Momentum is conserved in a closed system even when kinetic energy is not. The comparison separates a conservation law from a bookkeeping mistake.",
        "how": "Draw before and after states. Choose a direction as positive. Compute total momentum before and after. Compute kinetic energy before and after. Account for the difference as heat, sound or deformation.",
        "example": "Two carts stick together: momentum is conserved, but kinetic energy decreases. The missing energy is not lost; it becomes internal energy and sound. An elastic collision would preserve both.",
        "terms": [("momentum", "mass times velocity, a vector"), ("elastic collision", "a collision that conserves kinetic energy"), ("inelastic collision", "a collision that does not conserve kinetic energy")],
        "lab": "Use two carts or a simulation. Record mass and velocity before/after for one elastic and one inelastic case.",
        "assignment": "Submit both tables, the momentum calculation and an energy-loss explanation.",
        "acceptance": "Momentum is conserved within measurement error in both cases, and the energy difference is explained rather than ignored.",
        "troubleshoot": "If momentum is not conserved, check direction signs and whether the system is closed. If energy is ‘lost’, name where it went.",
        "mentor": "Ask why momentum is a vector but kinetic energy is not. The answer should mention direction and scalar energy.",
        "archive": "Save the tables and analysis in `archive/science/SCI-L3-01-03/`.",
    },
    "SCI-L4-04-03": {
        "what": "Order six geological events using superposition, cross-cutting relationships and one radiometric date.",
        "why": "Geology reconstructs history from traces, not from watching the past. Relative principles order events; radiometric dates anchor them. Deep time turns small rates into enormous changes.",
        "how": "Identify the oldest layer at the bottom. Mark any feature that cuts across layers as younger than what it cuts. Use the radiometric date to anchor one event. Order the rest relative to it.",
        "example": "A fault cutting layers 2–4 is younger than layer 4 but older than layer 5 if layer 5 lies undisturbed across the fault. A date from a volcanic ash in layer 3 anchors the sequence.",
        "terms": [("superposition", "in undisturbed layers, older is below younger"), ("cross-cutting relationship", "a feature that cuts another is younger"), ("radiometric dating", "estimating age from radioactive decay")],
        "lab": "Use a cross-section diagram with six labelled events. Order them and write the principle used at each step.",
        "assignment": "Submit the timeline, the principle-by-principle justification and one uncertainty.",
        "acceptance": "The order respects all three principles, the date is used as an anchor rather than an answer to everything, and one uncertainty is stated.",
        "troubleshoot": "If a fault is placed before the layers it cuts, revisit the cross-cutting principle. If the date is treated as exact, add an error range.",
        "mentor": "Ask which event could be moved without contradicting the evidence. The answer identifies the weakest part of the reconstruction.",
        "archive": "Save the cross-section, timeline and justification in `archive/science/SCI-L4-04-03/`.",
    },
    "SCI-L5-04-03": {
        "what": "Write a one-page research proposal with a falsifiable claim, an identification strategy and a mock peer review.",
        "why": "A research design must make the claim falsifiable and the evidence reproducible. Peer review tests whether the proposal has a real question or only a topic.",
        "how": "State the question and the gap. Name the data and the comparison. Specify what would count as evidence for and against. Pre-register the analysis if possible. Write the limitations before the results. Review a peer against the same criteria.",
        "example": "Question: does a later school start improve attendance? Identification: compare schools that changed with similar schools that did not, controlling for commute and baseline attendance. Falsification: no difference, or a difference explained entirely by the comparison group.",
        "terms": [("falsifiability", "the possibility of evidence that would count against a claim"), ("identification strategy", "the argument that a comparison isolates the effect"), ("reproducibility", "the ability to repeat the analysis and obtain the same result")],
        "lab": "Write the proposal, then review a peer's proposal for question, identification, evidence and ethics.",
        "assignment": "Submit the proposal, a one-page review and a response memo.",
        "acceptance": "The claim is falsifiable, the comparison is explicit, the limitations are stated before the results, and the review identifies a blocking issue rather than a stylistic one.",
        "troubleshoot": "If the proposal is a topic list, force one question. If the design cannot fail, add a result that would count against it.",
        "mentor": "Ask what evidence would change the researcher's mind. If there is none, the proposal is advocacy, not research.",
        "archive": "Save the proposal, review and response in `archive/science/SCI-L5-04-03/`.",
    },
}


def main() -> int:
    data = json.loads(CATALOG.read_text(encoding="utf-8"))
    lookup = {}
    for track in data["tracks"]:
        for module in track["modules"]:
            for lesson in module["lessons"]:
                lookup[lesson["id"]] = (track, module, lesson)

    missing = [lesson_id for lesson_id in PACKS if lesson_id not in lookup]
    if missing:
        raise SystemExit(f"unknown lesson ids in PACKS: {missing}")

    written = 0
    for lesson_id, pack in PACKS.items():
        track, module, lesson = lookup[lesson_id]
        path = ROOT / lesson["deep"]
        path.parent.mkdir(parents=True, exist_ok=True)
        bibliography = "\n".join(
            f"- `{source_id}` — {data['sources'][source_id]['title']} ({data['sources'][source_id]['url']})"
            for source_id in module["sources"]
        )
        terms = "\n".join(f"- **{term}** — {definition}" for term, definition in pack["terms"])
        body = f"""# {lesson_id} — {lesson['title']}

> **QAZ Academy full lesson pack** · {track['title']} · {module['level']} · {lesson['minutes']} minutes
> Module: {module['id']} — {module['title']}

## 1. Lesson identity

**Learner capability.** {pack['what']}

**Prerequisite check.** This lesson assumes the prerequisite chain shown in the catalog has been completed. Re-enter at this lesson only after a mentor has checked the previous evidence.

## 2. What

{pack['what']}

## 3. Why

{pack['why']}

## 4. How

{pack['how']}

## 5. Working example

{pack['example']}

## 6. Terminology and reference sheet

{terms}

## 7. Guided laboratory

{pack['lab']}

## 8. Assignment

{pack['assignment']}

## 9. Acceptance test

{pack['acceptance']}

## 10. Troubleshooting

{pack['troubleshoot']}

## 11. QAZ mentor log

{pack['mentor']}

Record the learner's exact words, the evidence inspected and the next decision. A score alone is not a mentor log.

## 12. Bibliography

{bibliography}

## 13. Archive and next dependency

{pack['archive']}

**Next.** Continue to the next lesson in `{module['id']}`. The archive must contain the artefact named above before the learner advances.
"""
        path.write_text(body, encoding="utf-8")
        written += 1
    print(f"wrote {written} full lesson packs")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
