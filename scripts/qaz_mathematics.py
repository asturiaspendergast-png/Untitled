"""QAZ Academy Mathematics track.

Lessons carry `engine:<skill>` tags wherever the existing placement/workbook
engine can assess the skill.  The bridge is verified against placement.js.
"""

from __future__ import annotations

from typing import Any

from qaz_common import TRACK_COLOURS, finalize, lesson, module, wire_prerequisites


# Every QAZ mathematics lesson names at least one workbook subject. The bridge
# build validates these names against math_engine/src/workbook_catalog.json, so
# a rename in the generator cannot silently leave a lesson orphaned.
WORKBOOK_MAP: dict[str, list[str]] = {
    "MATH-L0-01-01": ["Place Value & Number Sense"],
    "MATH-L0-01-02": ["Place Value & Number Sense"],
    "MATH-L0-01-03": ["Place Value & Number Sense", "Applied mathematics"],
    "MATH-L0-02-01": ["Arithmetic — Order of Operations"],
    "MATH-L0-02-02": ["Arithmetic — Order of Operations"],
    "MATH-L0-02-03": ["Algebra", "Arithmetic — Order of Operations"],
    "MATH-L0-03-01": ["Arithmetic — Order of Operations"],
    "MATH-L0-03-02": ["Arithmetic — Order of Operations"],
    "MATH-L0-03-03": ["Prime Factorization"],
    "MATH-L0-04-01": ["Fractions & Decimals"],
    "MATH-L0-04-02": ["Fractions & Decimals"],
    "MATH-L0-04-03": ["Fractions & Decimals", "Percents & Ratios"],
    "MATH-L1-01-01": ["Percents & Ratios"],
    "MATH-L1-01-02": ["Percents & Ratios"],
    "MATH-L1-01-03": ["Percents & Ratios"],
    "MATH-L1-02-01": ["Integers & Inequalities"],
    "MATH-L1-02-02": ["Integers & Inequalities", "Arithmetic — Order of Operations"],
    "MATH-L1-02-03": ["Algebra"],
    "MATH-L1-03-01": ["Algebra"],
    "MATH-L1-03-02": ["Algebra"],
    "MATH-L1-03-03": ["Algebra"],
    "MATH-L1-04-01": ["Geometry"],
    "MATH-L1-04-02": ["Algebra", "Precalculus"],
    "MATH-L1-04-03": ["Algebra", "Systems of Linear Equations"],
    "MATH-L2-01-01": ["Geometry"],
    "MATH-L2-01-02": ["Geometry"],
    "MATH-L2-01-03": ["Geometry"],
    "MATH-L2-02-01": ["Geometry", "Square Roots & Radicals"],
    "MATH-L2-02-02": ["Square Roots & Radicals"],
    "MATH-L2-02-03": ["Geometry", "Square Roots & Radicals"],
    "MATH-L2-03-01": ["Precalculus"],
    "MATH-L2-03-02": ["Precalculus"],
    "MATH-L2-03-03": ["Precalculus"],
    "MATH-L2-04-01": ["Systems of Linear Equations"],
    "MATH-L2-04-02": ["Systems of Linear Equations"],
    "MATH-L2-04-03": ["Integers & Inequalities", "Systems of Linear Equations"],
    "MATH-L3-01-01": ["Algebra — Quadratic Equations"],
    "MATH-L3-01-02": ["Algebra — Quadratic Equations"],
    "MATH-L3-01-03": ["Algebra — Quadratic Equations"],
    "MATH-L3-02-01": ["Exponents & Logarithms"],
    "MATH-L3-02-02": ["Exponents & Logarithms"],
    "MATH-L3-02-03": ["Exponents & Logarithms"],
    "MATH-L3-03-01": ["Trigonometry"],
    "MATH-L3-03-02": ["Trigonometry"],
    "MATH-L3-03-03": ["Trigonometry"],
    "MATH-L3-04-01": ["Sequences & Series"],
    "MATH-L3-04-02": ["Sequences & Series"],
    "MATH-L3-04-03": ["Proof & Logic", "Discrete mathematics"],
    "MATH-L4-01-01": ["Calculus"],
    "MATH-L4-01-02": ["Calculus"],
    "MATH-L4-01-03": ["Calculus", "Optimization"],
    "MATH-L4-02-01": ["Integrals", "Calculus"],
    "MATH-L4-02-02": ["Integrals", "Calculus"],
    "MATH-L4-02-03": ["Integrals", "Calculus"],
    "MATH-L4-03-01": ["Probability"],
    "MATH-L4-03-02": ["Statistics"],
    "MATH-L4-03-03": ["Statistics", "Probability"],
    "MATH-L4-04-01": ["Linear algebra"],
    "MATH-L4-04-02": ["Linear algebra", "Systems of Linear Equations"],
    "MATH-L4-04-03": ["Linear algebra"],
    "MATH-L5-01-01": ["Multivariable Calculus"],
    "MATH-L5-01-02": ["Optimization", "Multivariable Calculus"],
    "MATH-L5-01-03": ["Multivariable Calculus"],
    "MATH-L5-02-01": ["Differential equations"],
    "MATH-L5-02-02": ["Differential equations"],
    "MATH-L5-02-03": ["Differential equations", "Numerical mathematics"],
    "MATH-L5-03-01": ["Mathematical logic", "Proof & Logic"],
    "MATH-L5-03-02": ["Discrete mathematics", "Proof & Logic"],
    "MATH-L5-03-03": ["Proof & Logic", "Discrete mathematics"],
    "MATH-L5-04-01": ["Numerical mathematics"],
    "MATH-L5-04-02": ["Numerical mathematics"],
    "MATH-L5-04-03": ["Optimization", "Numerical mathematics"],
    "MATH-L5-05-01": ["Real analysis", "Calculus"],
    "MATH-L5-05-02": ["Abstract algebra", "Proof & Logic"],
    "MATH-L5-05-03": ["Number theory", "Mathematical logic"],
    "MATH-L5-06-01": ["Complex analysis", "Calculus"],
    "MATH-L5-06-02": ["Applied mathematics", "Probability"],
    "MATH-L5-06-03": ["Applied mathematics", "Optimization"],
    "MATH-L5-07-01": ["Geometry", "Calculus"],
    "MATH-L5-07-02": ["Discrete mathematics", "Mathematical research"],
    "MATH-L5-07-03": ["Geometry", "Calculus"],
    "MATH-L5-08-01": ["Proof & Logic", "Mathematical research"],
    "MATH-L5-08-02": ["Mathematical logic", "Proof & Logic"],
    "MATH-L5-08-03": ["Mathematical logic", "Mathematical research"],
    "MATH-L5-09-01": ["Probability", "Linear algebra"],
    "MATH-L5-09-02": ["Probability", "Statistics"],
    "MATH-L5-09-03": ["Discrete mathematics", "Statistics"],
}


def _insert_after(modules: list[dict[str, Any]], target_id: str, additions: list[dict[str, Any]]) -> None:
    for index, item in enumerate(modules):
        if item["id"] == target_id:
            modules[index + 1:index + 1] = additions
            return
    raise ValueError(f"insertion target not found: {target_id}")


def build() -> dict[str, Any]:
    modules: list[dict[str, Any]] = []

    # ------------------------------------------------------------------ L0
    modules.append(module(
        "MATH-L0-01", "Place Value and Number Sense", "L0", "number",
        "A number's value depends on position, and estimation is a form of reasoning, not a guess.",
        [
            "Read and write numbers in base 10.",
            "Compare and order numbers.",
            "Round to a stated place.",
            "Estimate a sum or difference and justify the estimate.",
        ],
        "Build a place-value chart for four numbers, then order a mixed set and explain one rounding decision.",
        "A place-value chart, an ordered set and an estimation check with a reasonable range.",
        ["openstax-math", "ck12", "khan-academy"],
        [
            lesson("MATH-L0-01", 1, "Place Value",
                   "Each digit's value is its face value multiplied by a power of ten.",
                   "Build three numbers with place-value cards and write each in expanded form.",
                   "Three expanded forms and one number with a zero in a non-trivial place.",
                   minutes=35, tags=["number", "engine:a1_add"]),
            lesson("MATH-L0-01", 2, "Compare, Order and Round",
                   "Comparison is a relation; rounding is a choice about which precision matters.",
                   "Order eight numbers, then round them to the nearest ten and hundred.",
                   "An ordered list and a rounding table with one case where rounding changes the order.",
                   minutes=35, tags=["number", "estimation"]),
            lesson("MATH-L0-01", 3, "Estimation and Reasonableness",
                   "An estimate is an argument about magnitude; it should be close enough to catch a wrong answer.",
                   "Estimate five sums before calculating, then compare and explain each miss.",
                   "An estimate/actual table and a one-paragraph reasonableness check.",
                   minutes=35, tags=["estimation", "number-sense"]),
        ],
    ))

    modules.append(module(
        "MATH-L0-02", "Addition and Subtraction", "L0", "number",
        "Algorithms are compressed reasoning; a learner who can explain the regrouping can repair the error.",
        [
            "Recall addition and subtraction facts.",
            "Use column algorithms with regrouping.",
            "Solve a one-step word problem.",
            "Check an answer with an inverse operation.",
        ],
        "Solve ten mixed problems, then audit three errors by finding the first incorrect place-value step.",
        "A worked set, an error audit and a corrected problem for each error type.",
        ["openstax-math", "ck12"],
        [
            lesson("MATH-L0-02", 1, "Facts and Strategies",
                   "Number facts are anchors; strategies such as making ten turn unknown facts into known ones.",
                   "Solve twenty facts using three named strategies and mark the ones that still need recall.",
                   "A strategy log and a short list of facts to revisit.",
                   minutes=30, tags=["addition", "engine:a1_add", "engine:a1_sub"]),
            lesson("MATH-L0-02", 2, "Column Algorithms",
                   "Regrouping is the exchange of one unit for ten in the next place.",
                   "Solve six multi-digit problems and annotate every regroup.",
                   "Six worked problems with regroup arrows and one inverse-operation check.",
                   minutes=40, tags=["addition", "engine:a2_addcol", "engine:a2_subcol"]),
            lesson("MATH-L0-02", 3, "Word Problems and Inverse Checks",
                   "A word problem is a story with a quantity hidden; the inverse operation is the proof.",
                   "Write two word problems for the same equation and solve one with an inverse check.",
                   "Two problems, a diagram and a checked solution.",
                   minutes=40, tags=["word-problems", "inverse"]),
        ],
    ))

    modules.append(module(
        "MATH-L0-03", "Multiplication and Division", "L0", "number",
        "Multiplication is repeated equal groups; division asks how many groups or how many in each group.",
        [
            "Model multiplication as equal groups or arrays.",
            "Recall multiplication facts to 12 × 12.",
            "Divide with and without remainders.",
            "Find factors and recognise primes.",
        ],
        "Build an array model for six facts, then use factor pairs to decide whether four numbers are prime.",
        "An array set, a factor-pair table and a primality argument for each number.",
        ["openstax-math", "ck12"],
        [
            lesson("MATH-L0-03", 1, "Equal Groups and Arrays",
                   "An array shows both dimensions of multiplication and makes commutativity visible.",
                   "Draw arrays for 3×4 and 4×3, then explain why the area is the same.",
                   "Two arrays, a written comparison and one real-world array example.",
                   minutes=35, tags=["multiplication", "engine:a1_mul", "engine:a2_mul2"]),
            lesson("MATH-L0-03", 2, "Division and Remainders",
                   "A remainder is a quantity left after making whole groups; it changes the meaning of the answer.",
                   "Solve six division problems and write the remainder as a fraction and as a sentence.",
                   "Six worked problems with remainder interpretations.",
                   minutes=40, tags=["division", "engine:a1_div", "engine:a2_div1"]),
            lesson("MATH-L0-03", 3, "Factors and Primes",
                   "A prime has exactly two factors; a composite can be decomposed into primes.",
                   "List factor pairs for ten numbers and identify the primes with a divisibility argument.",
                   "A factor table and a prime/composite classification.",
                   minutes=40, tags=["factors", "primes", "engine:f_gcflcm"]),
        ],
    ))

    modules.append(module(
        "MATH-L0-04", "Fractions and Decimals", "L0", "number",
        "A fraction is a relation between a part and a whole; a decimal is another notation for the same rational quantity.",
        [
            "Represent a fraction as a part of a whole.",
            "Find equivalent fractions and simplify.",
            "Add and subtract fractions with like and unlike denominators.",
            "Convert between fractions, decimals and percentages.",
        ],
        "Build a fraction wall, use it to add three pairs, then convert each result to a decimal and a percent.",
        "A fraction wall, three worked sums and a conversion table with one repeating decimal noted.",
        ["openstax-math", "ck12", "khan-academy"],
        [
            lesson("MATH-L0-04", 1, "Equivalent Fractions",
                   "Multiplying numerator and denominator by the same non-zero number changes the form, not the value.",
                   "Build a fraction wall and find three equivalent fractions for 1/2 and 2/3.",
                   "The wall and a written equivalence argument.",
                   minutes=40, tags=["fractions", "engine:a3_simplify"],
                   why=(
                       "Two fractions that look different can name the same quantity. 1/2, 2/4 and 50/100 "
                       "mark the same point on a number line. Multiplying numerator and denominator by the "
                       "same non-zero number cuts every part into finer pieces without adding or removing "
                       "any of them: the count goes up, the size of each piece goes down, and the total is "
                       "unchanged. Dividing by a common factor is the same move backwards. This is why an "
                       "answer can be simplified without changing it, and why unlike denominators can be "
                       "made alike at all."
                   ),
                   example=(
                       "**Example 1 — build an equivalent fraction.** Write 2/3 with denominator 12. "
                       "Since 12 = 3 x 4, multiply numerator and denominator by 4: "
                       "2/3 = (2 x 4)/(3 x 4) = 8/12. Check by cross-multiplication: 2 x 12 = 24 and "
                       "3 x 8 = 24, so the two fractions are equal.\n\n"
                       "**Example 2 — simplify.** Reduce 18/24. The greatest common divisor of 18 and 24 "
                       "is 6, so divide both by 6: 18/24 = 3/4. Check: 18 x 4 = 72 and 24 x 3 = 72.\n\n"
                       "**Example 3 — decide equivalence.** Are 4/6 and 6/9 the same value? Simplify both: "
                       "4/6 = 2/3 and 6/9 = 2/3, so yes. Cross-check: 4 x 9 = 36 and 6 x 6 = 36.\n\n"
                       "**The general test.** a/b = c/d exactly when a x d = b x c, provided b and d are "
                       "not zero. Use the cross product to check, and the common factor to explain."
                   ),
                   terms=[
                       ("equivalent fractions", "fractions that name the same value, related by multiplying or dividing numerator and denominator by the same non-zero number"),
                       ("numerator", "the number above the line, counting how many equal parts are taken"),
                       ("denominator", "the number below the line, naming how many equal parts the whole is divided into"),
                       ("simplest form", "the equivalent fraction whose numerator and denominator share no common factor greater than 1"),
                       ("cross-multiplication", "comparing a/b with c/d by checking a x d = b x c"),
                   ]),
            lesson("MATH-L0-04", 2, "Add and Subtract Fractions",
                   "Unlike denominators require a common unit before the numerators can be combined.",
                   "Add three pairs with unlike denominators and simplify each result.",
                   "Three worked sums with the common-denominator step visible.",
                   minutes=45, tags=["fractions", "engine:a3_addlike", "engine:a3_addunlike"],
                   why=(
                       "Adding fractions means adding counts of equal-sized parts. 2/3 and 1/4 are "
                       "counts of different units, so their numerators cannot be combined yet: the "
                       "answer is not 3/7, for the same reason 2 metres plus 1 foot is not 3 of "
                       "anything. A common denominator renames both fractions in the same unit. The "
                       "numerators then count that unit, and only then may they be added or "
                       "subtracted. The least common denominator is the least common multiple of the "
                       "denominators; it keeps the numbers small, but any common denominator gives "
                       "the same value. After combining, simplify and check the result by estimation."
                   ),
                   example=(
                       "**Example 1 — unlike denominators.** Add 2/3 + 1/4. The least common multiple "
                       "of 3 and 4 is 12, so 2/3 = 8/12 and 1/4 = 3/12. Then 8/12 + 3/12 = 11/12. "
                       "Check: 2/3 + 1/4 is about 0.667 + 0.250 = 0.917, and 11/12 is about 0.917. "
                       "Because 11 is prime and does not divide 12, 11/12 is already simplest.\n\n"
                       "**Example 2 — mixed numbers.** Add 1 1/2 + 2 2/3. The denominators 2 and 3 "
                       "meet at 6, so 1/2 = 3/6 and 2/3 = 4/6. Add the whole parts (1 + 2 = 3) and the "
                       "fractions (3/6 + 4/6 = 7/6 = 1 1/6) to get 4 1/6. Check by estimation: "
                       "1.5 + 2.667 = 4.167, and 4 1/6 is about 4.167.\n\n"
                       "**Example 3 — subtraction can go below zero.** Subtract 3/4 - 5/6. The least "
                       "common multiple of 4 and 6 is 12, so 3/4 = 9/12 and 5/6 = 10/12. Then "
                       "9/12 - 10/12 = -1/12. The negative sign is meaningful: the result is below "
                       "zero, not an error. Check: 0.75 - 0.833 = -0.083, and -1/12 is about -0.083.\n\n"
                       "**The general rule.** For b and d nonzero, a/b + c/d = (a x d + c x b)/(b x d). "
                       "Using the least common denominator is the same rule with smaller numbers. "
                       "Always simplify, and always check the magnitude by estimation."
                   ),
                   terms=[
                       ("common denominator", "a shared denominator that rewrites fractions as counts of the same unit"),
                       ("least common denominator", "the least common multiple of the denominators, which keeps the renamed numerators small"),
                       ("least common multiple", "the smallest positive number that is a multiple of each of the given numbers"),
                       ("mixed number", "a whole number and a proper fraction written together, such as 1 4/15"),
                       ("simplest form", "the equivalent fraction whose numerator and denominator share no common factor greater than 1"),
                   ]),
            lesson("MATH-L0-04", 3, "Decimals and Percents",
                   "A percent is a fraction with denominator 100; a decimal is a base-10 representation of the same value.",
                   "Convert eight values across fraction, decimal and percent forms and order them.",
                   "A conversion table and an ordered list with one common error explained.",
                   minutes=45, tags=["decimals", "percents", "engine:a4_decadd", "engine:a4_percentof"],
                   why=(
                       "Three notations, one value. 3/4, 0.75 and 75% are the same rational quantity "
                       "written for different purposes: a fraction shows the part-to-whole relation, a "
                       "decimal records it in base ten, and a percent rescales it to 100 so comparisons "
                       "sound like 'per hundred'. The percent sign is not decoration: % means /100, so "
                       "75% = 75/100 = 0.75. A decimal's first place after the point is tenths and the "
                       "second is hundredths, so dividing by 100 moves the point two places left and "
                       "multiplying by 100 moves it two places right. Most errors are one-place moves, "
                       "or treating 0.5% as 0.5 instead of 0.005. Convert, then check the magnitude: "
                       "0.6% must be a very small number, not a little more than half."
                   ),
                   example=(
                       "**Example 1 — fraction to decimal to percent.** Convert 3/8. Divide: "
                       "3 / 8 = 0.375, a terminating decimal because the remainder reaches zero. "
                       "Multiply by 100: 0.375 x 100 = 37.5, so 3/8 = 0.375 = 37.5%. Check: "
                       "37.5/100 = 0.375 and 8 x 0.375 = 3.\n\n"
                       "**Example 2 — a small percent.** Write 0.6% as a decimal and a fraction. "
                       "0.6% = 0.6/100. Dividing by 100 moves the point two places left: 0.006. As a "
                       "fraction, 0.6/100 = 6/1000 = 3/500. Check: 3 / 500 = 0.006. The answer is near "
                       "zero, as a fraction of one percent must be.\n\n"
                       "**Example 3 — compare mixed notations.** Order 7%, 0.7 and 7/10. Convert to "
                       "decimals: 7% = 0.07, 0.7 stays 0.7, and 7/10 = 0.7. Therefore "
                       "7% < 0.7 = 7/10. Comparing the written numbers without converting would wrongly "
                       "put 7 above 0.7.\n\n"
                       "**The moves.** Percent to decimal: divide by 100. Decimal to percent: multiply "
                       "by 100. Fraction to decimal: divide numerator by denominator. Decimal to "
                       "fraction: use the place value (0.375 = 375/1000) and simplify. Always state "
                       "which direction you moved and check the magnitude."
                   ),
                   terms=[
                       ("decimal", "a base-ten numeral whose digits after the point record tenths, hundredths, thousandths and so on"),
                       ("percent", "a fraction with denominator 100; the symbol % means /100"),
                       ("place value", "the meaning a digit has because of its position in the numeral"),
                       ("terminating decimal", "a decimal that ends because the division reaches remainder zero"),
                       ("repeating decimal", "a decimal in which a digit or block repeats forever, written with a bar or ellipsis"),
                   ]),
        ],
    ))

    # ------------------------------------------------------------------ L1
    modules.append(module(
        "MATH-L1-01", "Ratios and Proportional Reasoning", "L1", "number",
        "A ratio compares quantities; a proportion asserts that two ratios describe the same relationship.",
        [
            "Write and simplify ratios.",
            "Solve a proportion by scaling.",
            "Use unit rates to compare offers.",
            "Distinguish proportional from additive change.",
        ],
        "Compare three real product offers by unit rate, then write a proportion for the best and worst deal.",
        "A unit-rate table, two proportions and a recommendation with a caveat.",
        ["openstax-math", "ck12", "khan-academy"],
        [
            lesson("MATH-L1-01", 1, "Ratios and Unit Rates",
                   "A unit rate normalises a comparison to one unit, making unlike offers comparable.",
                   "Simplify six ratios and calculate the unit rate for three products.",
                   "A ratio table and a unit-rate comparison.",
                   minutes=45, tags=["ratios", "engine:a4_ratio"],
                   why=(
                       "A ratio compares two quantities by division: 3 cups of flour to 2 cups of milk "
                       "is 3:2, and the order matters. A rate is a ratio with different units, such as "
                       "240 km in 3 hours. A unit rate rewrites that rate as an amount per one unit — "
                       "80 km per hour — which is what makes unlike offers comparable. Totals alone "
                       "cannot rank 3 kg for $7.50 against 5 kg for $11.00; prices per kilogram can. "
                       "Simplifying a ratio divides both parts by the same non-zero factor, exactly as "
                       "equivalent fractions do, so the relationship is unchanged. The common error is "
                       "dividing the wrong quantity, or reading a part-to-part ratio as a fraction of "
                       "the whole. Keep the labels attached and say the units out loud."
                   ),
                   example=(
                       "**Example 1 — simplify a ratio.** Simplify 18:24. The greatest common divisor "
                       "of 18 and 24 is 6, so 18:24 = 3:4. Check: 18/24 = 3/4, and 18 x 4 = 24 x 3 = 72.\n\n"
                       "**Example 2 — compare unit prices.** A 3 kg bag costs $7.50, so its unit price "
                       "is 7.50 / 3 = $2.50 per kg. A 5 kg bag at $11.00 is 11.00 / 5 = $2.20 per kg. "
                       "The larger bag is cheaper per kilogram even though its total price is higher. "
                       "Check: 3 x 2.50 = 7.50 and 5 x 2.20 = 11.00.\n\n"
                       "**Example 3 — speed as a rate.** A train covers 240 km in 3 hours, so its unit "
                       "rate is 240 / 3 = 80 km/h. At that rate it covers 80 x 4.5 = 360 km in 4.5 "
                       "hours. Check: 360 / 4.5 = 80.\n\n"
                       "**The move.** Write the ratio with labels, divide both quantities by the same "
                       "factor to simplify, and divide the measured quantity by the unit quantity to "
                       "get a unit rate. A bare number cannot tell dollars per kilogram from kilograms "
                       "per dollar, so never drop the units."
                   ),
                   terms=[
                       ("ratio", "a comparison of two quantities by division, written a:b or a/b; order matters"),
                       ("rate", "a ratio whose two quantities have different units, such as kilometres per hour"),
                       ("unit rate", "a rate rewritten as an amount per one unit of the second quantity"),
                       ("unit price", "the cost of one unit of an item, found by dividing total cost by quantity"),
                       ("simplest form", "a ratio whose parts share no common factor greater than 1"),
                   ]),
            lesson("MATH-L1-01", 2, "Proportions and Scaling",
                   "Scaling preserves a relationship only when every part is multiplied by the same factor.",
                   "Solve four proportions by scaling and check one with cross-multiplication.",
                   "Four worked proportions and a scaling diagram.",
                   minutes=45, tags=["proportion", "scaling"],
                   why=(
                       "A proportion asserts that two ratios describe the same relationship: "
                       "3/4 = x/12. Scaling solves it. If 4 is multiplied by 3 to reach 12, the "
                       "numerator must be multiplied by the same 3, so x = 9. The equation is "
                       "equivalent fractions applied to an unknown, not a separate trick. "
                       "Cross-multiplication is the compact check: a/b = c/d exactly when "
                       "a x d = b x c, provided b and d are nonzero. The common error is adding the "
                       "same amount to both parts instead of multiplying; 3 + 3 over 4 + 3 does not "
                       "preserve 3/4. The scaling factor must touch every quantity, and the units on "
                       "each side must match. A proportion is a claim about a relationship, so "
                       "finish by substituting the answer back."
                   ),
                   example=(
                       "**Example 1 — solve by scaling.** Solve 3/4 = x/12. Since 4 x 3 = 12, "
                       "multiply the numerator by the same 3: x = 3 x 3 = 9. Check by "
                       "cross-multiplication: 3 x 12 = 36 and 4 x 9 = 36.\n\n"
                       "**Example 2 — scale a recipe.** A recipe uses 2 cups of flour to 3 cups of "
                       "milk for 12 muffins. For 30 muffins the scaling factor is 30 / 12 = 2.5, so "
                       "flour = 2 x 2.5 = 5 cups and milk = 3 x 2.5 = 7.5 cups. Check the ratio: "
                       "5/7.5 = 2/3, the same relationship as 2/3.\n\n"
                       "**Example 3 — scale a map.** A map uses 1 cm to represent 5 km. A measured "
                       "7.5 cm represents 7.5 x 5 = 37.5 km. Check: 37.5 / 5 = 7.5, so the scale is "
                       "unchanged.\n\n"
                       "**The move.** Name the two ratios with units, find the factor that takes one "
                       "known quantity to its partner, apply that same factor to the other quantity, "
                       "and substitute back to check. Cross-multiplication is a check, not a "
                       "substitute for understanding which quantity scales."
                   ),
                   terms=[
                       ("proportion", "an equation stating that two ratios are equal"),
                       ("scaling factor", "the number every quantity in a ratio is multiplied by to preserve the relationship"),
                       ("equivalent ratios", "ratios that describe the same relationship, related by multiplying or dividing both parts by the same non-zero factor"),
                       ("cross-multiplication", "checking a/b = c/d by testing a x d = b x c, with b and d nonzero"),
                       ("scale drawing", "a drawing in which every length is multiplied by the same factor"),
                   ]),
            lesson("MATH-L1-01", 3, "Percent Change",
                   "Percent change compares the change to the original amount, not the new amount.",
                   "Calculate the percent increase and decrease for four scenarios, including one with a negative result.",
                   "A percent-change table and a note on the base amount.",
                   why=(
                       "Percent change compares the change to the original amount, not the new "
                       "amount. If a $40 item rises to $50, the change is $10 and the percent "
                       "increase is 10/40 = 25%, not 10/50 = 20%. The original amount is the base. "
                       "The same formula handles a fall: (new - old) / old x 100 is negative when "
                       "the value decreases, and the sign carries the direction. Successive changes "
                       "do not add, because each percentage uses the result of the previous one as "
                       "its base. A 20% rise followed by a 20% fall ends at 0.96 of the start, a 4% "
                       "net decrease, not a return. Percentages are ratios with denominator 100, so "
                       "they compose by multiplying growth factors. Identify the base before "
                       "computing, and reverse a change by dividing by its factor."
                   ),
                   example=(
                       "**Example 1 — percent increase.** A price rises from $40 to $50. The change "
                       "is 50 - 40 = 10, and 10 / 40 = 0.25, so the increase is 25%. Check: "
                       "40 x 1.25 = 50.\n\n"
                       "**Example 2 — percent decrease.** A value falls from 80 to 60. The change is "
                       "60 - 80 = -20, and -20 / 80 = -0.25, so the change is a 25% decrease. Check: "
                       "80 x 0.75 = 60.\n\n"
                       "**Example 3 — successive changes multiply.** Start at 100. A 20% rise gives "
                       "120; a 20% fall from 120 removes 24 and leaves 96. The factors multiply: "
                       "1.2 x 0.8 = 0.96, a 4% net decrease. Check: 96 / 100 = 0.96.\n\n"
                       "**Example 4 — reverse a change.** After a 25% increase a price is $75. The "
                       "new price is 125% of the original, so the original is 75 / 1.25 = $60. Check: "
                       "60 x 1.25 = 75.\n\n"
                       "**The rule.** Percent change = (new - old) / old x 100, with old not zero. "
                       "An increase of r uses the factor 1 + r; a decrease uses 1 - r. To undo a "
                       "change, divide by its factor. State the base every time, because the same "
                       "difference is a different percentage on a different base."
                   ),
                   terms=[
                       ("percent change", "the change divided by the original amount, expressed as a percentage of that base"),
                       ("base amount", "the original or reference quantity against which a change is measured"),
                       ("percent increase", "a positive percent change, computed as (new - old) / old x 100"),
                       ("percent decrease", "a negative percent change, whose magnitude is the fall relative to the original amount"),
                       ("growth factor", "the multiplier 1 + r for an increase or 1 - r for a decrease; successive changes multiply their factors"),
                   ],
                   minutes=45, tags=["percent", "engine:a4_percentwhat"]),
        ],
    ))

    modules.append(module(
        "MATH-L1-02", "Integers and Algebraic Expressions", "L1", "algebra",
        "Signed numbers extend the number line; expressions are recipes for calculation that can be combined before substituting.",
        [
            "Add, subtract, multiply and divide integers.",
            "Apply order of operations with signs and exponents.",
            "Translate a phrase into an expression.",
            "Evaluate and simplify an expression.",
        ],
        "Write and evaluate three expressions for a real cost scenario, then test a sign error and repair it.",
        "Three expressions with substitution, a sign-error audit and a corrected evaluation.",
        ["openstax-math", "khan-academy", "ck12"],
        [
            lesson("MATH-L1-02", 1, "Signed Arithmetic",
                   "A negative sign flips direction; multiplying by a negative flips direction again.",
                   "Model six signed operations on a number line, then verify with rules.",
                   "A number-line set and a rule table.",
                   minutes=45, tags=["integers", "engine:b1_intaddsub", "engine:b1_intmul"]),
            lesson("MATH-L1-02", 2, "Order of Operations with Signs",
                   "Grouping, exponents, multiplication/division and addition/subtraction are ranked, not read left to right.",
                   "Evaluate six expressions with nested signs and identify the first wrong step in a worked example.",
                   "Six evaluations and one error diagnosis.",
                   minutes=45, tags=["order-of-operations", "engine:b1_orderops"]),
            lesson("MATH-L1-02", 3, "Expressions and Substitution",
                   "An expression is a structure; substitution is only valid if every occurrence of the variable is replaced.",
                   "Translate four phrases, simplify two expressions and evaluate one at three values.",
                   "Four translations, two simplified expressions and an evaluation table.",
                   minutes=45, tags=["expressions", "engine:b1_evaluate"]),
        ],
    ))

    modules.append(module(
        "MATH-L1-03", "Linear Equations", "L1", "algebra",
        "Solving an equation is a sequence of reversible operations that preserves equality while isolating the unknown.",
        [
            "Solve one- and two-step equations.",
            "Solve equations with variables on both sides.",
            "Check a solution by substitution.",
            "Translate a word problem into an equation.",
        ],
        "Solve eight equations of increasing structure, then write one word problem for each solution type.",
        "Eight solved equations with checks and two original word problems.",
        ["openstax-math", "khan-academy", "libretexts-math"],
        [
            lesson("MATH-L1-03", 1, "One- and Two-Step Equations",
                   "Undo addition before multiplication; keep the equation balanced at every step.",
                   "Solve six equations and annotate the inverse operation at each step.",
                   "Six worked solutions with operation labels.",
                   minutes=45, tags=["equations", "engine:b1_onestep", "engine:b2_twostep"]),
            lesson("MATH-L1-03", 2, "Variables on Both Sides",
                   "Collecting variables on one side is a choice that should reduce the number of terms, not increase it.",
                   "Solve four equations with variables on both sides and compare two solution routes.",
                   "Four solutions and a route-comparison note.",
                   minutes=50, tags=["equations", "engine:b2_bothsides"]),
            lesson("MATH-L1-03", 3, "From Words to Equations",
                   "A word problem becomes tractable when the unknown is named and the relationship is written before solving.",
                   "Write and solve three word problems, including one with a boundary condition.",
                   "Three equations, their solutions and a check in the original context.",
                   minutes=50, tags=["word-problems", "modelling"]),
        ],
    ))

    modules.append(module(
        "MATH-L1-04", "Coordinates and Linear Patterns", "L1", "algebra",
        "A linear relationship has a constant rate of change; its graph is the set of all pairs that satisfy that rate.",
        [
            "Plot and read points in the coordinate plane.",
            "Identify slope and intercept from a table or graph.",
            "Write a linear rule from two points.",
            "Interpret slope in a real context.",
        ],
        "Collect four data points from a real or simulated context, fit a line by hand and interpret the slope and intercept.",
        "A scatter plot, a fitted line, the equation and a contextual interpretation.",
        ["openstax-math", "khan-academy", "phet"],
        [
            lesson("MATH-L1-04", 1, "The Coordinate Plane",
                   "Coordinates are an ordered pair; reversing them changes the point.",
                   "Plot eight points across four quadrants and identify one reflection and one distance.",
                   "A labelled plot and a reflection/distance calculation.",
                   minutes=40, tags=["coordinates", "engine:c2_distance"]),
            lesson("MATH-L1-04", 2, "Slope and Intercept",
                   "Slope is a rate of change; the intercept is the value when the input is zero.",
                   "Calculate slope from two points and from a table, then identify the intercept.",
                   "A slope table and one contextual interpretation.",
                   minutes=45, tags=["linear", "engine:c2_slope"]),
            lesson("MATH-L1-04", 3, "Linear Models",
                   "A linear model is a claim that the rate of change is approximately constant over the modelled range.",
                   "Fit a line to four points, write the equation and state one reason the model may fail outside the data.",
                   "A plot, equation and scope limitation.",
                   minutes=50, tags=["modelling", "linear"]),
        ],
    ))

    # ------------------------------------------------------------------ L2
    modules.append(module(
        "MATH-L2-01", "Measurement and Geometry", "L2", "geometry",
        "Measurement connects a formula to a unit; geometry explains why the formula has the shape it does.",
        [
            "Compute perimeter, area and volume with units.",
            "Use angle relationships in polygons and parallel lines.",
            "Choose the correct formula for a composite figure.",
            "Check a measurement for unit and scale errors.",
        ],
        "Measure a real room or object, compute area and volume, and compare the estimate with a second method.",
        "A measurement sheet, two independent calculations and a unit/scale audit.",
        ["openstax-math", "ck12", "phet"],
        [
            lesson("MATH-L2-01", 1, "Perimeter, Area and Volume",
                   "Perimeter is a length, area is a square measure and volume is a cubic measure; units must match.",
                   "Compute the perimeter, area and volume of three figures and label every unit.",
                   "Three worked figures with dimensional labels.",
                   minutes=50, tags=["measurement", "engine:c1_rectperim", "engine:c1_rectarea"]),
            lesson("MATH-L2-01", 2, "Angles and Polygons",
                   "Angle relationships are constraints; a diagram that violates them cannot be to scale.",
                   "Find missing angles in two polygons and one parallel-line diagram.",
                   "Three diagrams with the angle relationship named at each step.",
                   minutes=50, tags=["geometry", "engine:c1_triangle_angle"]),
            lesson("MATH-L2-01", 3, "Composite Figures",
                   "A composite figure is decomposed into parts whose formulas are known; overlapping regions must be subtracted.",
                   "Compute the area of a composite figure two ways and resolve the difference.",
                   "Two solutions and a reconciliation note.",
                   minutes=55, tags=["geometry", "decomposition"]),
        ],
    ))

    modules.append(module(
        "MATH-L2-02", "Pythagoras and Right Triangles", "L2", "geometry",
        "The Pythagorean theorem is a relationship among areas; the square root is the operation that recovers a side length.",
        [
            "State and apply the Pythagorean theorem.",
            "Simplify and estimate radicals.",
            "Use the converse to test for a right triangle.",
            "Apply the theorem to distance and real contexts.",
        ],
        "Build a physical or digital proof of the theorem, then use it to solve three distance problems.",
        "A proof artefact, three solutions and one case where the converse rejects a right angle.",
        ["openstax-math", "libretexts-math", "phet"],
        [
            lesson("MATH-L2-02", 1, "The Theorem and Its Converse",
                   "The theorem relates the squares on the legs to the square on the hypotenuse; the converse tests the relationship.",
                   "Verify the theorem for two triples and use the converse to classify three triangles.",
                   "A verification table and a classification with reasons.",
                   minutes=50, tags=["pythagoras", "engine:c2_pyth_hyp", "engine:c2_pyth_leg"]),
            lesson("MATH-L2-02", 2, "Radicals and Exact Answers",
                   "Simplifying a radical extracts perfect-square factors; an exact answer is often more informative than a decimal.",
                   "Simplify six radicals and estimate each to one decimal place.",
                   "A simplification table with exact and approximate columns.",
                   minutes=50, tags=["radicals", "engine:b4_radical"]),
            lesson("MATH-L2-02", 3, "Distance and Applications",
                   "Distance in the plane is a Pythagorean relationship in disguise.",
                   "Derive the distance formula from a right triangle and solve three distance problems.",
                   "A derivation, three solutions and a unit check.",
                   minutes=55, tags=["distance", "engine:c2_distance"],
                   deep="qaz_academy/lessons/mathematics/MATH-L2-02-03.md"),
        ],
    ))

    modules.append(module(
        "MATH-L2-03", "Functions and Transformations", "L2", "functions",
        "A function assigns exactly one output to each input; its graph is a picture of that assignment.",
        [
            "Evaluate and interpret function notation.",
            "Identify domain, range and intercepts.",
            "Compare linear and quadratic growth.",
            "Apply a transformation to a parent graph.",
        ],
        "Model a real pattern with a function, graph it and compare the model with a second candidate.",
        "A function, graph, domain/range statement and a model-comparison paragraph.",
        ["openstax-math", "khan-academy", "libretexts-math"],
        [
            lesson("MATH-L2-03", 1, "Function Notation",
                   "f(x) is an output, not a product; the notation names the rule and the input.",
                   "Evaluate four functions at three inputs and solve one backward problem.",
                   "An evaluation table and one inverse solution.",
                   minutes=50, tags=["functions", "engine:b4_function"]),
            lesson("MATH-L2-03", 2, "Domain, Range and Graphs",
                   "The domain is the set of allowed inputs; the range is the set of produced outputs.",
                   "Find domain and range for three functions from their graphs and equations.",
                   "A table and one restricted-domain justification.",
                   minutes=50, tags=["functions", "domain-range"]),
            lesson("MATH-L2-03", 3, "Transformations",
                   "A transformation changes a parent graph in a predictable way; the order of transformations matters.",
                   "Graph a parent function and three transformations, then describe each shift in words.",
                   "Four graphs and a transformation description table.",
                   minutes=55, tags=["functions", "transformations"]),
        ],
    ))

    modules.append(module(
        "MATH-L2-04", "Systems and Inequalities", "L2", "algebra",
        "A system is a set of constraints that must hold at once; its solution is the intersection of their truth sets.",
        [
            "Solve a system by graphing, substitution and elimination.",
            "Interpret no-solution and infinite-solution cases.",
            "Graph a linear inequality.",
            "Model a constraint problem with a system.",
        ],
        "Solve the same system three ways and design a two-constraint budget problem with a feasible region.",
        "Three solution methods, a comparison note and a shaded feasible region.",
        ["openstax-math", "khan-academy", "libretexts-math"],
        [
            lesson("MATH-L2-04", 1, "Graphing and Substitution",
                   "A graph shows the intersection; substitution turns the system into one equation.",
                   "Solve two systems by graphing and substitution, including one with no solution.",
                   "Two solutions and a no-solution explanation.",
                   minutes=55, tags=["systems", "engine:b3_system"]),
            lesson("MATH-L2-04", 2, "Elimination and Special Cases",
                   "Elimination adds equations to remove a variable; inconsistent systems produce a contradiction.",
                   "Solve three systems by elimination and classify each as unique, none or infinite.",
                   "Three solutions and a classification table.",
                   minutes=55, tags=["systems", "elimination"]),
            lesson("MATH-L2-04", 3, "Inequalities and Feasible Regions",
                   "An inequality describes a half-plane; a system describes the overlap of half-planes.",
                   "Graph a two-variable budget constraint and test three candidate points.",
                   "A shaded region and a point-test table.",
                   minutes=55, tags=["inequalities", "engine:b2_inequality"]),
        ],
    ))

    # ------------------------------------------------------------------ L3
    modules.append(module(
        "MATH-L3-01", "Quadratics", "L3", "algebra",
        "A quadratic can be read as a product, a graph or a completed square; each form reveals a different property.",
        [
            "Factor a quadratic where possible.",
            "Solve by completing the square and the quadratic formula.",
            "Interpret the discriminant.",
            "Model a projectile or area problem with a quadratic.",
        ],
        "Solve one quadratic four ways and explain which method is most informative for each question.",
        "Four solution routes, a discriminant analysis and one applied model.",
        ["openstax-math", "libretexts-math", "khan-academy"],
        [
            lesson("MATH-L3-01", 1, "Factoring and Roots",
                   "Factoring turns a product into a set of zero conditions; a product is zero only if a factor is zero.",
                   "Factor six quadratics and solve each by the zero-product property.",
                   "Six factorisations with root checks.",
                   minutes=55, tags=["quadratics", "factoring", "engine:b3_factor"]),
            lesson("MATH-L3-01", 2, "Completing the Square",
                   "Completing the square rewrites a quadratic as a shifted square, exposing the vertex and the roots.",
                   "Complete the square for three quadratics and derive the quadratic formula once.",
                   "Three completed-square forms and the formula derivation.",
                   minutes=60, tags=["quadratics", "engine:b4_quadratic"]),
            lesson("MATH-L3-01", 3, "The Discriminant and Models",
                   "The discriminant classifies the roots without solving; the model's domain decides whether those roots mean anything.",
                   "Classify four quadratics by discriminant, then solve one applied problem and reject an invalid root.",
                   "A discriminant table and an applied solution with a rejected root.",
                   minutes=60, tags=["quadratics", "modelling"],
                   deep="qaz_academy/lessons/mathematics/MATH-L3-01-03.md"),
        ],
    ))

    modules.append(module(
        "MATH-L3-02", "Exponentials and Logarithms", "L3", "functions",
        "Exponential growth multiplies by a constant factor; a logarithm reverses that operation and turns multiplicative change into additive change.",
        [
            "Apply exponent laws.",
            "Convert between exponential and logarithmic form.",
            "Solve exponential growth and decay problems.",
            "Use log scales to compare magnitudes.",
        ],
        "Model a doubling and a halving process, then compare them on a log scale and explain what the straight line means.",
        "Two models, a log-scale plot and a comparison paragraph.",
        ["openstax-math", "libretexts-math", "khan-academy"],
        [
            lesson("MATH-L3-02", 1, "Exponent Laws",
                   "Exponent laws are shortcuts for repeated multiplication; each law has a domain where it is valid.",
                   "Simplify eight expressions and identify one law that fails for a negative base.",
                   "Eight simplifications and a counterexample.",
                   minutes=55, tags=["exponents", "algebra"]),
            lesson("MATH-L3-02", 2, "Logarithms",
                   "A logarithm answers “what exponent produces this value?”",
                   "Convert six equations between forms and evaluate four logs without a calculator.",
                   "A conversion table and a log evaluation set.",
                   minutes=55, tags=["logarithms", "engine:b5_log"]),
            lesson("MATH-L3-02", 3, "Growth, Decay and Log Scales",
                   "A constant percentage change produces exponential behaviour; a log scale makes equal ratios equal distances.",
                   "Model one growth and one decay process, then plot both on a log scale.",
                   "Two equations, a plot and an interpretation of the slope.",
                   minutes=60, tags=["growth", "log-scale"]),
        ],
    ))

    modules.append(module(
        "MATH-L3-03", "Trigonometry", "L3", "trigonometry",
        "Trigonometric functions connect angles to ratios and, through the unit circle, to periodic change.",
        [
            "Use SOH-CAH-TOA in right triangles.",
            "Convert between degrees and radians.",
            "Use the unit circle for exact values.",
            "Model a periodic situation with a trigonometric function.",
        ],
        "Solve three right-triangle problems, then model one periodic process and interpret its amplitude and period.",
        "Three triangle solutions, a periodic model and a graph with labelled features.",
        ["openstax-math", "libretexts-math", "phet"],
        [
            lesson("MATH-L3-03", 1, "Right-Triangle Ratios",
                   "Sine, cosine and tangent are ratios relative to a chosen angle, not fixed sides.",
                   "Solve four right triangles using the correct ratio and check with Pythagoras.",
                   "Four solutions with the ratio choice justified.",
                   minutes=55, tags=["trigonometry", "engine:c4_trigratio"]),
            lesson("MATH-L3-03", 2, "Radians and the Unit Circle",
                   "A radian is an arc-length ratio; the unit circle turns angle into coordinates.",
                   "Convert six angles and find exact sine/cosine for four unit-circle points.",
                   "A conversion table and a unit-circle diagram.",
                   minutes=60, tags=["trigonometry", "engine:c4_radians", "engine:c4_trigval"]),
            lesson("MATH-L3-03", 3, "Periodic Models",
                   "Amplitude, period, phase and midline describe a periodic model before any data are fitted.",
                   "Model a daily temperature cycle, graph it and interpret each parameter.",
                   "A function, a graph and a parameter interpretation.",
                   minutes=60, tags=["trigonometry", "modelling"]),
        ],
    ))

    modules.append(module(
        "MATH-L3-04", "Sequences and Series", "L3", "algebra",
        "A sequence is a function on the natural numbers; a series is the accumulated sum of that function.",
        [
            "Write arithmetic and geometric sequences.",
            "Find a closed form and a recurrence.",
            "Sum a finite arithmetic or geometric series.",
            "Use induction to prove a summation claim.",
        ],
        "Model a savings plan with both an arithmetic and a geometric sequence, then compare the long-run totals.",
        "Two models, a summation derivation and an induction proof for one closed form.",
        ["openstax-math", "libretexts-math", "mit-ocw-math"],
        [
            lesson("MATH-L3-04", 1, "Arithmetic and Geometric Sequences",
                   "An arithmetic sequence adds a constant; a geometric sequence multiplies by a constant.",
                   "Generate four sequences, classify them and write both a recurrence and a closed form.",
                   "A sequence table with both forms.",
                   minutes=55, tags=["sequences", "engine:b5_sequence"]),
            lesson("MATH-L3-04", 2, "Finite Series",
                   "A series is a sum; pairing terms can turn a long sum into a short formula.",
                   "Derive the sum of an arithmetic series and compute two geometric sums.",
                   "Two derivations and a worked application.",
                   minutes=60, tags=["series", "summation"]),
            lesson("MATH-L3-04", 3, "Induction and Proof",
                   "Induction proves a statement for all natural numbers by proving a base case and a transition.",
                   "Prove a summation formula by induction and identify the inductive hypothesis.",
                   "A complete induction proof with the base and step labelled.",
                   minutes=60, tags=["proof", "induction"]),
        ],
    ))

    # ------------------------------------------------------------------ L4
    modules.append(module(
        "MATH-L4-01", "Limits and Derivatives", "L4", "calculus",
        "A derivative is a limit of average rates; it turns a local question about change into a function.",
        [
            "Evaluate limits and identify continuity.",
            "Differentiate polynomial, product, quotient and chain forms.",
            "Interpret a derivative as a rate.",
            "Solve an optimisation or related-rates problem.",
        ],
        "Model a real quantity, differentiate it, find a maximum and justify why the critical point is the global maximum on the interval.",
        "A model, derivative, critical-point analysis and a written justification.",
        ["openstax-math", "libretexts-math", "mit-ocw-math"],
        [
            lesson("MATH-L4-01", 1, "Limits and Continuity",
                   "A limit describes approach, not arrival; continuity requires the limit and the function value to agree.",
                   "Evaluate six limits graphically and algebraically, then classify three discontinuities.",
                   "A limit table and a discontinuity classification.",
                   minutes=65, tags=["calculus", "engine:d1_limit"]),
            lesson("MATH-L4-01", 2, "Derivative Rules",
                   "Derivative rules are local linear approximations composed into a calculus.",
                   "Differentiate eight functions using power, product, quotient and chain rules.",
                   "Eight derivatives with the rule named at each step.",
                   minutes=70, tags=["calculus", "engine:d1_derivative"]),
            lesson("MATH-L4-01", 3, "Optimisation and Related Rates",
                   "A critical point is a candidate; the interval and the second derivative decide whether it is the answer.",
                   "Solve one optimisation and one related-rates problem with a diagram and units.",
                   "Two complete solutions with a candidate test.",
                   minutes=70, tags=["calculus", "optimisation"],
                   deep="qaz_academy/lessons/mathematics/MATH-L4-01-03.md"),
        ],
    ))

    modules.append(module(
        "MATH-L4-02", "Integrals", "L4", "calculus",
        "An integral accumulates infinitely many small contributions; the fundamental theorem says accumulation and differentiation are inverse processes.",
        [
            "Compute antiderivatives.",
            "Evaluate definite integrals.",
            "Interpret an integral as area or accumulation.",
            "Use substitution and integration by parts.",
        ],
        "Derive an area formula by integration and check it against a geometric formula for two shapes.",
        "Two derivations, a definite-integral evaluation and a geometric consistency check.",
        ["openstax-math", "libretexts-math", "mit-ocw-math"],
        [
            lesson("MATH-L4-02", 1, "Antiderivatives",
                   "An antiderivative reverses differentiation up to a constant.",
                   "Find six antiderivatives and verify each by differentiating the result.",
                   "Six antiderivatives with verification.",
                   minutes=65, tags=["calculus", "engine:d2_indefinite"]),
            lesson("MATH-L4-02", 2, "Definite Integrals and Area",
                   "A definite integral is a signed accumulation over an interval.",
                   "Evaluate four definite integrals and interpret the sign of one.",
                   "Four evaluations and a signed-area explanation.",
                   minutes=70, tags=["calculus", "engine:d2_definite"]),
            lesson("MATH-L4-02", 3, "Substitution and Parts",
                   "Integration techniques reverse differentiation rules; choosing a technique is pattern recognition.",
                   "Solve four integrals, two by substitution and two by parts.",
                   "Four solutions with the technique choice justified.",
                   minutes=70, tags=["calculus", "integration"]),
        ],
    ))

    modules.append(module(
        "MATH-L4-03", "Probability and Statistics", "L4", "data",
        "Probability models uncertainty; statistics reasons backward from data to plausible models.",
        [
            "Apply probability rules and conditional probability.",
            "Describe a distribution with centre and spread.",
            "Construct and interpret a confidence interval.",
            "Distinguish correlation from causation.",
        ],
        "Analyse a small dataset: describe it, plot it, compute a confidence interval and write a cautious conclusion.",
        "A dataset report with descriptive statistics, a plot and a limitations section.",
        ["openstax-math", "libretexts-math", "khan-academy"],
        [
            lesson("MATH-L4-03", 1, "Probability Rules",
                   "Probability is a measure on outcomes; conditional probability changes the sample space.",
                   "Solve five probability problems, including one conditional and one independence check.",
                   "Five solutions with the sample space stated.",
                   minutes=60, tags=["probability", "engine:e_prob"]),
            lesson("MATH-L4-03", 2, "Describing Data",
                   "Centre and spread answer different questions; a mean without a spread can mislead.",
                   "Compute mean, median, range and standard deviation for two datasets and compare them.",
                   "A summary table and a comparison paragraph.",
                   minutes=60, tags=["statistics", "engine:e_mean"]),
            lesson("MATH-L4-03", 3, "Inference and Causation",
                   "A confidence interval quantifies uncertainty about a parameter; an association does not identify a cause.",
                   "Compute a confidence interval for a small sample and write a conclusion that does not overclaim.",
                   "An interval, a conclusion and a causal-limitation note.",
                   minutes=65, tags=["statistics", "inference"]),
        ],
    ))

    modules.append(module(
        "MATH-L4-04", "Linear Algebra", "L4", "linear-algebra",
        "Linear algebra studies vector spaces and the linear maps between them; matrices are coordinates for those maps.",
        [
            "Perform vector and matrix operations.",
            "Solve a linear system with row reduction.",
            "Compute determinants and interpret invertibility.",
            "Find eigenvalues and explain their geometric meaning.",
        ],
        "Represent a small transformation as a matrix, compute its determinant and eigenvectors, and interpret the result geometrically.",
        "A matrix representation, determinant, eigenpair and geometric interpretation.",
        ["openstax-math", "libretexts-math", "mit-ocw-math"],
        [
            lesson("MATH-L4-04", 1, "Vectors and Matrices",
                   "A matrix is a linear map in coordinates; matrix multiplication composes maps.",
                   "Add and multiply matrices, then verify one composition with a diagram.",
                   "A matrix operation set and a composition check.",
                   minutes=65, tags=["linear-algebra", "engine:d3_matadd"]),
            lesson("MATH-L4-04", 2, "Determinants and Systems",
                   "A determinant measures how a linear map scales area; zero means the map collapses a dimension.",
                   "Compute three determinants and use one to classify a system.",
                   "Three determinants and a system classification.",
                   minutes=65, tags=["linear-algebra", "engine:d3_det2"]),
            lesson("MATH-L4-04", 3, "Eigenvalues and Eigenvectors",
                   "An eigenvector is a direction a linear map does not rotate; its eigenvalue is the scaling along that direction.",
                   "Find eigenpairs for a 2×2 matrix and verify them geometrically.",
                   "A characteristic equation, eigenpairs and a sketch.",
                   minutes=70, tags=["linear-algebra", "eigenvalues"]),
        ],
    ))

    # ------------------------------------------------------------------ L5
    modules.append(module(
        "MATH-L5-01", "Multivariable Calculus", "L5", "calculus",
        "In several variables, change has a direction; the gradient points uphill and the Jacobian describes a local linear map.",
        [
            "Compute partial derivatives and gradients.",
            "Use Lagrange multipliers for constrained optimisation.",
            "Evaluate a double integral over a simple region.",
            "Interpret divergence and curl geometrically.",
        ],
        "Optimise a two-variable model with a constraint, then verify the result with a contour plot.",
        "A gradient, constraint equations, a contour plot and an interpretation.",
        ["openstax-math", "libretexts-math", "mit-ocw-math"],
        [
            lesson("MATH-L5-01", 1, "Partial Derivatives and Gradient",
                   "A partial derivative holds other variables fixed; the gradient collects all first-order change.",
                   "Compute gradients for three functions and interpret one at a point.",
                   "Three gradients and a directional interpretation.",
                   minutes=75, tags=["calculus", "multivariable"]),
            lesson("MATH-L5-01", 2, "Constrained Optimisation",
                   "A constraint reduces the feasible set; Lagrange multipliers find where the objective's gradient is parallel to the constraint's.",
                   "Solve one constrained optimisation and check the boundary.",
                   "A Lagrange solution with a contour plot.",
                   minutes=80, tags=["calculus", "optimisation"]),
            lesson("MATH-L5-01", 3, "Multiple Integrals and Vector Fields",
                   "A multiple integral accumulates over an area or volume; divergence and curl describe source and circulation.",
                   "Evaluate one double integral and interpret divergence at two points.",
                   "An integral evaluation and a vector-field sketch.",
                   minutes=80, tags=["calculus", "vector-calculus"]),
        ],
    ))

    modules.append(module(
        "MATH-L5-02", "Differential Equations", "L5", "analysis",
        "A differential equation describes a rate relationship; its solution is a family of functions, and an initial condition selects one.",
        [
            "Classify and solve first-order separable equations.",
            "Solve a linear second-order equation.",
            "Interpret a phase line or direction field.",
            "Use a numerical method when no closed form is available.",
        ],
        "Model a cooling or population process, solve it, and compare the analytic and numerical solutions.",
        "A model, analytic solution, direction field and numerical error table.",
        ["openstax-math", "libretexts-math", "mit-ocw-math"],
        [
            lesson("MATH-L5-02", 1, "First-Order Equations",
                   "Separation of variables works when the equation can be written as a product of one-variable factors.",
                   "Solve three separable equations and apply one initial condition.",
                   "Three general solutions and one particular solution.",
                   minutes=75, tags=["differential-equations"]),
            lesson("MATH-L5-02", 2, "Second-Order Linear Equations",
                   "A second-order linear equation needs two independent solutions and two initial conditions.",
                   "Solve two constant-coefficient equations with distinct and repeated roots.",
                   "Two solutions with the basis stated.",
                   minutes=80, tags=["differential-equations", "linear"]),
            lesson("MATH-L5-02", 3, "Direction Fields and Numerics",
                   "A direction field shows the family of solutions before any formula is found.",
                   "Sketch a direction field and compare Euler's method with the analytic solution.",
                   "A field sketch and an error table.",
                   minutes=80, tags=["differential-equations", "numerical"]),
        ],
    ))

    modules.append(module(
        "MATH-L5-03", "Discrete Mathematics and Proof", "L5", "discrete",
        "Discrete mathematics studies structures that can be counted, connected and proved; proof is the technology that makes the claims reliable.",
        [
            "Use propositional logic and quantifiers.",
            "Count with permutations and combinations.",
            "Model a graph and traverse it.",
            "Write a direct, contrapositive or contradiction proof.",
        ],
        "Build a proof portfolio: one direct proof, one contrapositive, one contradiction and one combinatorial argument.",
        "Four proofs with assumptions, definitions and conclusion clearly separated.",
        ["openstax-math", "libretexts-math", "mit-ocw-math"],
        [
            lesson("MATH-L5-03", 1, "Logic and Quantifiers",
                   "A quantifier changes the meaning of a statement; negation flips the quantifier and the predicate.",
                   "Translate six statements into logic and negate three.",
                   "A translation table and three negations.",
                   minutes=70, tags=["logic", "proof"]),
            lesson("MATH-L5-03", 2, "Combinatorics and Graphs",
                   "Counting is structured by whether order matters and whether repetition is allowed.",
                   "Solve four counting problems and model one as a graph.",
                   "Four counts with reasoning and a graph model.",
                   minutes=75, tags=["combinatorics", "graphs", "engine:f_combo", "engine:f_gcflcm"]),
            lesson("MATH-L5-03", 3, "Proof Methods",
                   "A proof is a chain of justified inferences from definitions and assumptions to the conclusion.",
                   "Write four proofs using different methods and mark every definition used.",
                   "A proof portfolio with a self-audit for gaps.",
                   minutes=80, tags=["proof", "logic"],
                   deep="qaz_academy/lessons/mathematics/MATH-L5-03-03.md"),
        ],
    ))

    modules.append(module(
        "MATH-L5-04", "Numerical Methods and Optimisation", "L5", "applied",
        "Numerical mathematics replaces an exact answer with a controlled approximation; the error bound is the answer's warranty.",
        [
            "Find roots with bisection and Newton's method.",
            "Approximate an integral numerically.",
            "Solve a linear program graphically.",
            "Apply gradient descent and diagnose instability.",
        ],
        "Implement two root-finders and one numerical integral, then compare error and cost on the same problem.",
        "Three implementations, an error/cost table and a recommendation with caveats.",
        ["openstax-math", "libretexts-math", "mit-ocw-math", "python-docs"],
        [
            lesson("MATH-L5-04", 1, "Root Finding",
                   "Bisection is robust but slow; Newton is fast but can diverge.",
                   "Implement bisection and Newton for the same function and compare iterations.",
                   "Two implementations and an iteration table.",
                   minutes=75, tags=["numerical", "root-finding"]),
            lesson("MATH-L5-04", 2, "Numerical Integration",
                   "A quadrature rule approximates area with a finite sample; the error depends on the rule and the function.",
                   "Compare trapezoid and Simpson rules on a smooth and a peaked function.",
                   "Two implementations and an error comparison.",
                   minutes=75, tags=["numerical", "integration"]),
            lesson("MATH-L5-04", 3, "Optimisation and Stability",
                   "An optimiser follows a local signal; scaling and conditioning decide whether that signal is trustworthy.",
                   "Solve a linear program graphically and run gradient descent at two learning rates.",
                   "A feasible-region solution and a convergence comparison.",
                   minutes=80, tags=["optimisation", "numerical"]),
        ],
    ))

    # ---------------------------------------------------------------- L5 additions
    modules.append(module(
        "MATH-L5-05", "Real Analysis, Algebra and Number Theory", "L5", "pure-mathematics",
        "Pure mathematics makes the assumptions visible: completeness makes limits work, algebraic structure explains which operations are possible, and number theory turns divisibility into cryptography.",
        [
            "Use completeness to prove convergence or the existence of a bound.",
            "Identify the group, ring or field axioms in a concrete structure.",
            "Prove a divisibility claim and compute a modular inverse.",
            "Explain why a cryptographic construction depends on a number-theoretic assumption.",
        ],
        "Build a proof portfolio: one ε–N convergence proof, one group-axiom audit and one modular-arithmetic computation with a check.",
        "A proof portfolio with a self-reviewed gap list and a corrected second draft.",
        ["openstax-math", "libretexts-math", "mit-ocw-math", "arxiv"],
        [
            lesson("MATH-L5-05", 1, "Completeness and Limits",
                   "Completeness is the property that separates the reals from the rationals; it is what guarantees a least upper bound and makes convergence theorems possible.",
                   "Prove that a bounded increasing sequence converges, then identify exactly where completeness is used.",
                   "A written proof, a dependency list and a counterexample in the rationals.",
                   minutes=85, tags=["real-analysis", "limits", "proof", "workbook:Real analysis"]),
            lesson("MATH-L5-05", 2, "Groups, Rings and Fields",
                   "An algebraic structure is a set with operations and axioms; the axioms decide which familiar manipulations remain valid.",
                   "Audit Z, Q and Z/6Z against the group and field axioms, and produce one non-example for each failure.",
                   "An axiom table, three examples and one counterexample per failed axiom.",
                   minutes=80, tags=["abstract-algebra", "groups", "rings", "workbook:Abstract algebra"]),
            lesson("MATH-L5-05", 3, "Primes, Modular Arithmetic and Cryptography",
                   "Modular arithmetic turns divisibility into algebra; RSA and Diffie–Hellman are number-theoretic assumptions with operational failure modes.",
                   "Compute a modular inverse with the extended Euclidean algorithm, then explain one assumption behind RSA and one misuse.",
                   "A worked inverse, a verification check and a threat-model paragraph.",
                   minutes=85, tags=["number-theory", "modular-arithmetic", "cryptography", "workbook:Number theory"]),
        ],
        requires="MATH-L5-04",
    ))

    modules.append(module(
        "MATH-L5-06", "Complex Analysis and Mathematical Modelling", "L5", "pure-mathematics",
        "Complex analysis extends calculus to a two-dimensional domain; modelling turns that machinery into a bounded claim about a system, with sensitivity and error.",
        [
            "Test analyticity with the Cauchy–Riemann equations.",
            "Evaluate a contour integral with residues.",
            "Measure information and explain a coding trade-off.",
            "Build a model, run a sensitivity analysis and state its domain.",
        ],
        "Analyse one complex integral, one coding scheme and one model sensitivity; present the assumptions separately from the results.",
        "A three-part technical note with derivations, checks and a limitations section.",
        ["openstax-math", "libretexts-math", "mit-ocw-math", "arxiv"],
        [
            lesson("MATH-L5-06", 1, "Complex Functions and Residues",
                   "Complex differentiability is far stronger than real differentiability; analytic functions have power-series structure and residues turn contour integrals into algebra.",
                   "Test f(z) = z² and f(z) = z̄ for analyticity, then evaluate one contour integral by residues.",
                   "A Cauchy–Riemann check, a residue calculation and a contour diagram.",
                   minutes=85, tags=["complex-analysis", "residues", "proof", "workbook:Complex analysis"]),
            lesson("MATH-L5-06", 2, "Information Theory and Coding",
                   "Information is uncertainty reduction; entropy sets a limit, and a code approaches it only with the right structure and block length.",
                   "Compute the entropy of a small source, then compare a fixed-length and a prefix code for the same symbols.",
                   "An entropy calculation, two code tables and an efficiency comparison.",
                   minutes=80, tags=["information-theory", "coding", "probability", "workbook:Applied mathematics"]),
            lesson("MATH-L5-06", 3, "Mathematical Modelling and Sensitivity",
                   "A model is a deliberate simplification; sensitivity analysis shows which assumptions the conclusion actually depends on.",
                   "Build a two-parameter model, vary each parameter by 10% and rank the effect on the output.",
                   "A model definition, a sensitivity table and a bounded conclusion.",
                   minutes=80, tags=["modelling", "sensitivity", "applied", "workbook:Applied mathematics"]),
        ],
        requires="MATH-L5-05",
    ))

    # ------------------------------------------------------------ v5.2 depth
    geometry_topology = module(
        "MATH-L5-07", "Geometry, Topology and Invariants", "L5", "geometry",
        "Geometry studies shape under a chosen notion of sameness; topology studies what survives continuous deformation, and invariants make that survival provable.",
        [
            "Compare Euclidean, spherical and hyperbolic geometry through the parallel postulate.",
            "Classify surfaces up to homeomorphism using invariants.",
            "Distinguish intrinsic from extrinsic curvature.",
            "Explain why a topological claim needs both a construction and an invariant.",
        ],
        "Build a surface zoo: classify five surfaces by Euler characteristic and orientability, then compute the curvature of a sphere and a cylinder.",
        "A surface classification table with invariants, a curvature calculation and a limitations note on what the invariant does not determine.",
        ["openstax-math", "mit-ocw-math", "libretexts-math"],
        [
            lesson("MATH-L5-07", 1, "From Euclid to Curved Space",
                   "The parallel postulate is a choice within an axiom system; changing it produces geometries with different angle sums and distance behaviour.",
                   "Compare triangles on a plane, a sphere and a hyperbolic surface: angle sum, parallel lines and a distance formula for each.",
                   "A three-geometry comparison table, a diagram and one calculation checked against a limiting case.",
                   minutes=70, tags=["geometry", "non-euclidean", "axioms", "engine:c1_triarea", "workbook:Geometry"],
                   why="A theorem is only true inside its axioms. Seeing the parallel postulate fail on a sphere explains why ‘the angles of a triangle sum to 180°’ is not a fact about all surfaces.",
                   example="A spherical triangle bounded by three great-circle arcs can have three right angles and angle sum 270°; the same three arcs do not bound a triangle on a flat plane.",
                   terms=[("axiom", "a starting assumption accepted without proof inside a system"), ("geodesic", "the shortest path between nearby points on a surface"), ("curvature", "a measure of how a surface deviates from flatness")]),
            lesson("MATH-L5-07", 2, "Topology: Continuity and Invariants",
                   "A homeomorphism is a continuous bijection with a continuous inverse; invariants are properties preserved by every such map.",
                   "Classify five surfaces by orientability, boundary and Euler characteristic, then prove two are not homeomorphic using one invariant.",
                   "A classification table, a proof by invariant and one pair that the invariant fails to separate.",
                   minutes=75, tags=["topology", "invariant", "surface", "workbook:Discrete mathematics", "workbook:Mathematical research"],
                   why="Without an invariant, ‘these shapes are different’ is intuition. With one, the difference is a theorem that survives every stretching and bending.",
                   example="A sphere and a torus both have no boundary, but their Euler characteristics are 2 and 0. Since Euler characteristic is a topological invariant, they cannot be homeomorphic.",
                   terms=[("homeomorphism", "a continuous bijection with continuous inverse"), ("invariant", "a property unchanged by the allowed transformations"), ("Euler characteristic", "V − E + F for a cell decomposition of a surface")]),
            lesson("MATH-L5-07", 3, "Manifolds, Curvature and the Shape of Space",
                   "Curvature can be measured from inside a surface; Gauss's Theorema Egregium makes it intrinsic, which is why a flat map cannot preserve all distances.",
                   "Compute Gaussian curvature for a sphere and a cylinder, then explain why a flat map of the earth must distort something.",
                   "Two curvature calculations, a diagram of principal curvatures and a distortion argument with one assumption stated.",
                   minutes=80, tags=["manifold", "curvature", "differential-geometry", "workbook:Geometry", "workbook:Calculus", "engine:d1_derivative"],
                   why="Intrinsic curvature explains why every flat map distorts area, angle or distance: a sphere and a plane cannot be locally isometric.",
                   example="A sphere of radius R has Gaussian curvature 1/R²; a cylinder has curvature 0 because it is intrinsically flat even though it looks curved from outside.",
                   terms=[("manifold", "a space locally resembling Euclidean space"), ("Gaussian curvature", "the product of the principal curvatures at a point"), ("isometry", "a map preserving distances")]),
        ],
        requires="MATH-L5-06",
    )
    _insert_after(modules, "MATH-L5-06", [geometry_topology])

    logic_sets = module(
        "MATH-L5-08", "Logic, Sets and Computability", "L5", "logic",
        "Mathematics is built from definitions, inference and countermodels; computability asks which of those procedures a machine can actually carry out.",
        [
            "Prove basic cardinality claims with injections and diagonal arguments.",
            "Formalise statements in propositional and predicate logic.",
            "Disprove a claim with a countermodel.",
            "Explain undecidability through reduction and a Turing-machine argument.",
        ],
        "Build a proof portfolio: one countability proof, one diagonal argument, one countermodel and one reduction showing a problem is undecidable.",
        "A proof portfolio with each claim, assumption, construction and limitation separated, plus one peer check.",
        ["openstax-math", "libretexts-math", "mit-ocw-math"],
        [
            lesson("MATH-L5-08", 1, "Sets, Relations and Functions",
                   "Cardinality compares sizes by bijection, not by containment; countability is the existence of an enumeration, and some infinite sets cannot be enumerated.",
                   "Prove that the integers are countable, then prove that the real numbers in (0,1) are uncountable by Cantor's diagonal argument.",
                   "Two complete proofs with a bijection or enumeration made explicit, and one step identified as the key assumption.",
                   minutes=75, tags=["sets", "cardinality", "proof", "workbook:Proof & Logic", "engine:f_combo"],
                   why="Two infinite sets can have different sizes. Without the bijection definition, ‘same size’ collapses into a vague comparison of containers.",
                   example="The even integers are countable because n ↦ 2n is a bijection. The reals are not countable: any proposed list can be diagonalised to produce a number missing from it.",
                   terms=[("bijection", "a one-to-one correspondence between two sets"), ("countable", "finite or in bijection with the natural numbers"), ("diagonal argument", "a construction that defeats every proposed enumeration")]),
            lesson("MATH-L5-08", 2, "Propositional and Predicate Logic",
                   "Validity is truth in every interpretation; a single countermodel is enough to refute it, and quantifier order changes meaning.",
                   "Formalise three statements, negate one quantified sentence correctly and construct a countermodel for an invalid argument.",
                   "A formalisation sheet, a truth table or countermodel and a note on one scope ambiguity.",
                   minutes=75, tags=["logic", "quantifiers", "countermodel", "workbook:Mathematical logic", "workbook:Proof & Logic"],
                   why="Natural language hides quantifier scope; formalisation forces the commitment and makes the difference between ‘everyone loves someone’ and ‘someone is loved by everyone’ visible.",
                   example="¬∀x∃y P(x,y) is equivalent to ∃x∀y ¬P(x,y). Moving the negation changes which quantifier is in charge, not merely the wording.",
                   terms=[("validity", "truth of the conclusion in every interpretation where the premises hold"), ("countermodel", "an interpretation that makes the premises true and the conclusion false"), ("quantifier scope", "the part of a formula a quantifier governs")]),
            lesson("MATH-L5-08", 3, "Computability, Halting and Gödel",
                   "A Turing machine makes ‘effective procedure’ precise; the halting problem shows that some well-defined questions have no general algorithm.",
                   "Trace a small Turing machine on two inputs, then prove a language undecidable by reduction from halting.",
                   "A machine trace table, a reduction written as a function and an explanation of why the reduction preserves the answer.",
                   minutes=85, tags=["computability", "turing-machine", "undecidability", "workbook:Mathematical logic", "workbook:Mathematical research"],
                   why="Undecidability is not a temporary shortage of cleverness; it is a theorem about every possible algorithm, which is why requirements sometimes need a bound or a restricted input class.",
                   example="If a decider for ‘does program P halt on input I?’ existed, it could be wrapped in a program that halts exactly when the decider says it does not. The contradiction is the proof.",
                   terms=[("Turing machine", "an abstract machine with finite state control and an unbounded tape"), ("decidable", "having an algorithm that always halts with yes or no"), ("reduction", "transforming one problem into another so a solution transfers")]),
        ],
        requires="MATH-L5-07",
    )
    _insert_after(modules, "MATH-L5-07", [logic_sets])

    stochastic = module(
        "MATH-L5-09", "Stochastic Processes and Information", "L5", "probability",
        "A stochastic process is a family of random variables indexed by time; information theory measures uncertainty and the cost of resolving it.",
        [
            "Compute multi-step distributions for a Markov chain.",
            "Distinguish a martingale from a random walk with drift.",
            "Measure entropy and build a prefix code.",
            "Explain what a simulation can and cannot verify.",
        ],
        "Model a three-state system as a Markov chain, simulate a random walk and build a Huffman code for a small source; compare theory with simulation.",
        "A transition matrix with a stationary distribution, a simulation check with error bounds and a code table with expected length calculation.",
        ["openstax-math", "libretexts-math", "mit-ocw-math"],
        [
            lesson("MATH-L5-09", 1, "Markov Chains and Stationary Distributions",
                   "A Markov chain assumes the future depends on the present state, not the full past; the transition matrix encodes that assumption.",
                   "Build a three-state chain, compute the two-step distribution from an initial vector and solve for a stationary distribution.",
                   "A transition matrix, a two-step calculation, a stationary distribution checked by substitution and a simulation comparison.",
                   minutes=75, tags=["markov-chain", "stationary-distribution", "probability", "engine:e_prob", "workbook:Probability", "engine:d3_matadd"],
                   why="The Markov property is a modelling claim, not a neutral fact. Naming what the state must include is the main design decision.",
                   example="If weather tomorrow depends only on today, a 2×2 matrix suffices. If it depends on the last three days, the state must be expanded to include them.",
                   terms=[("Markov chain", "a process whose next state depends only on the current state"), ("transition matrix", "a matrix of one-step probabilities between states"), ("stationary distribution", "a distribution unchanged by one transition step")]),
            lesson("MATH-L5-09", 2, "Random Walks, Martingales and Brownian Motion",
                   "A martingale has no predictable drift; a random walk can be a martingale in one scale and not another, and Brownian motion is its continuous limit.",
                   "Simulate a symmetric random walk, estimate its mean displacement, then test whether a scaled version behaves like a martingale.",
                   "Simulation code or table, an estimate with standard error and a statement of what the finite simulation does not prove.",
                   minutes=80, tags=["random-walk", "martingale", "brownian-motion", "engine:e_prob", "workbook:Statistics", "engine:e_mean"],
                   why="A martingale captures fairness: expected future value equals present value. Confusing it with ‘always returns to the start’ is a common and expensive error.",
                   example="A symmetric random walk has expected displacement 0 at every step, but the expected return time to the origin is infinite in one dimension, so ‘it must come back soon’ is false.",
                   terms=[("martingale", "a process whose conditional expectation equals its current value"), ("random walk", "a process of successive random steps"), ("Brownian motion", "a continuous-time process with independent Gaussian increments")]),
            lesson("MATH-L5-09", 3, "Entropy, Coding and Information",
                   "Entropy is the average surprise of a source; a prefix code can approach that bound but never beat it on average for a fixed source.",
                   "Compute the entropy of a four-symbol source, build a Huffman code and compare its expected length with the entropy bound.",
                   "An entropy calculation, a code tree, an expected-length calculation and one reason the code is not unique.",
                   minutes=80, tags=["entropy", "coding", "information", "engine:e_prob", "workbook:Discrete mathematics", "workbook:Statistics"],
                   why="Compression is not a trick; it is a consequence of unequal probabilities. A source with uniform symbols cannot be compressed without losing information.",
                   example="For probabilities 1/2, 1/4, 1/8, 1/8, entropy is 1.75 bits and a Huffman code assigns lengths 1, 2, 3, 3, matching the bound exactly.",
                   terms=[("entropy", "the expected information content of a random source"), ("prefix code", "a code in which no codeword is a prefix of another"), ("Huffman code", "an optimal prefix code for a known symbol distribution")]),
        ],
        requires="MATH-L5-08",
    )
    _insert_after(modules, "MATH-L5-08", [stochastic])

    wire_prerequisites(modules)

    lesson_ids = [lesson["id"] for module in modules for lesson in module["lessons"]]
    missing_map = [lesson_id for lesson_id in lesson_ids if lesson_id not in WORKBOOK_MAP]
    if missing_map:
        raise ValueError(f"mathematics lessons without a workbook target: {missing_map}")
    for block in modules:
        for item in block["lessons"]:
            for subject in WORKBOOK_MAP[item["id"]]:
                tag = f"workbook:{subject}"
                if tag not in item["tags"]:
                    item["tags"].append(tag)

    return {
        "id": "mathematics",
        "title": "Mathematics",
        "subtitle": "Number sense to analysis, proof and optimisation",
        "description": (
            "A complete mathematics ladder from place value through algebra, geometry, functions, "
            "trigonometry, calculus, linear algebra, probability and statistics to multivariable "
            "calculus, differential equations, discrete proof and numerical optimisation. Lessons bridge "
            "to the existing placement and workbook engine where a generator exists."
        ),
        "colour": TRACK_COLOURS["mathematics"],
        "progression": [
            "L0 — place value, operations, fractions, decimals",
            "L1 — ratios, integers, expressions, linear equations, coordinates",
            "L2 — geometry, Pythagoras, functions, systems/inequalities",
            "L3 — quadratics, exponentials/logs, trigonometry, sequences",
            "L4 — calculus, integrals, probability/statistics, linear algebra",
            "L5 — multivariable calculus, differential equations, discrete proof, numerical methods",
        ],
        "scope_note": (
            "The existing workbook generator covers the core through calculus, linear algebra, "
            "statistics and discrete skills; math_engine v3 adds reference sections for the gaps and "
            "a bridge file that maps every QAZ lesson to a verified engine skill where one exists."
        ),
        "status": "authored",
        "modules": finalize(modules),
    }
