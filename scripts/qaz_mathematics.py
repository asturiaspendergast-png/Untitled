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
                   minutes=35, tags=["number", "engine:a1_add"],
                   why=(
                       """A numeral is not a pile of digits; each position carries a value. In base ten there are ten digit symbols, 0 through 9. Starting at the right, the places are ones, tens, hundreds, thousands, ten-thousands, and so on. Each place is ten times the place on its right: 10 ones make 1 ten, 10 tens make 1 hundred, and 10 hundreds make 1 thousand. Moving a digit one place left multiplies its value by ten; moving it one place right divides its value by ten. The digit itself is its face value. Its place value is the face value times the value of its position, so the 7 in 4,706 is worth 700, while the 4 is worth 4,000.

                       A place-value chart keeps the positions aligned. Reading from the chart gives the standard form, such as 30,508. Expanded form unpacks the same number as a sum: 30,000 + 500 + 8. The zero in the thousands place and the zero in the tens place are not decoration. They hold those columns open so the 3 stays in ten-thousands and the 5 stays in hundreds. Drop a zero and the number changes: 3,508 and 3,058 are different numbers. A zero can be a placeholder, and the number 0 itself is the count of an empty collection; neither use means that zero is nothing.

                       Regrouping is the exchange behind the written algorithm. Ten units in one place can be traded for one unit in the place to its left, and one unit can be traded for ten in the place to its right. This is why 2,000 can be rewritten as 1 thousand plus 10 hundreds, and why a column sum that reaches ten is recorded with a carry. The standard form usually uses one digit from 0 to 9 in each place, but the same quantity admits many nonstandard decompositions. A representation is correct when its values add back to the original number.

                       Two checks catch most place-value errors. First, align the digits under labelled columns and compare the expanded sum with the standard form. Second, estimate the size: 50,006 is about fifty thousand, not five thousand, because the 5 sits in the ten-thousands place. Reading the number aloud, writing the expanded form and recomposing it are three representations of one value. The next lesson compares and rounds numbers; both depend on knowing which place controls the size."""
                   ),
                   example=(
                       """**Example 1 - read 4,706 with a chart.** Label the columns thousands, hundreds, tens and ones. The digits align as 4 in thousands, 7 in hundreds, 0 in tens and 6 in ones. The face values are 4, 7, 0 and 6. Their place values are 4,000, 700, 0 and 6. The expanded form is 4,000 + 700 + 0 + 6 = 4,706. The zero holds the tens place open, so the 7 remains in hundreds; without that zero the digits would form 476, a different value.

                       **Example 2 - build 30,508 from place-value cards.** Use 3 ten-thousand cards, 0 thousand cards, 5 hundred cards, 0 ten cards and 8 one cards. Reading the cards left to right gives the digits 3, 0, 5, 0 and 8, so the standard form is 30,508. The expanded form is 30,000 + 500 + 8. If the thousands zero is left out, the digits become 3,508, three thousand five hundred eight; if the tens zero is left out, they become 3,058, three thousand fifty-eight. Say the number as thirty thousand, five hundred eight, then recompose the cards to check that the value is unchanged.

                       **Example 3 - turn an expanded sum into standard form.** Add the parts 60,000 + 4,000 + 0 + 0 + 2. The columns are ten-thousands, thousands, hundreds, tens and ones, so the digits are 6, 4, 0, 0 and 2. The standard form is 64,002. The two zeros are doing different jobs from the 6 and the 4: they mark empty hundreds and empty tens. Dropping both zeros would leave 642, which is far smaller. Recompute 60,000 + 4,000 + 2 = 64,002 as the check.

                       **Example 4 - shift a digit and exchange ten for one.** The digit 7 means 7 in the ones place, 70 in the tens place, 700 in the hundreds place and 7,000 in the thousands place. Each move one place left multiplies its value by ten, so 7,000 is 10 times 700 and 100 times 70. Now build 305 as 3 hundreds, 0 tens and 5 ones. Exchange 1 hundred for 10 tens: the representation becomes 2 hundreds + 10 tens + 5 ones. Its value is 200 + 100 + 5 = 305, the same number in a nonstandard form. The exchange changes how the value is grouped, not the value itself.

                       **Procedure.** Write the number, then label the columns from right to left. Match each digit to its face value and place value, and write the expanded sum with a term for every place, including zeros. Recompose the sum to check the standard form. To test a shift, move one digit left and multiply by ten; to test an exchange, trade ten units for one unit in the next place left. State whether the representation is standard or nonstandard, and always compare the final value with the original."""
                   ),
                   terms=[
                       ("digit", "one of the ten symbols 0, 1, 2, 3, 4, 5, 6, 7, 8 or 9 used to write a numeral"),
                       ("base-ten system", "a place-value system in which each place is ten times the place to its right"),
                       ("place", "the position of a digit in a numeral, such as ones, tens, hundreds or thousands"),
                       ("face value", "the digit itself, before its position is taken into account"),
                       ("place value", "the value a digit has because of its position: its face value multiplied by the value of the place"),
                       ("place-value chart", "a table with labelled columns that keeps each digit aligned with its place"),
                       ("standard form", "a number written with digits in their usual positions, such as 30,508"),
                       ("expanded form", "a number written as the sum of each digit's place value, such as 30,000 + 500 + 8"),
                       ("zero placeholder", "a zero that holds an empty place so the other digits keep their correct values"),
                       ("regrouping", "exchanging ten units in one place for one unit in the next place left, or the reverse"),
                   ]),
            lesson("MATH-L0-01", 2, "Compare, Order and Round",
                   "Comparison is a relation; rounding is a choice about which precision matters.",
                   "Order eight numbers, then round them to the nearest ten and hundred.",
                   "An ordered list and a rounding table with one case where rounding changes the order.",
                   minutes=35, tags=["number", "estimation"],
                   why=(
                       """Comparison is a relation between values, not a guess based on how a numeral looks. Align whole numbers by their place-value columns and start at the highest place. If the digits differ, the larger digit names the larger number. If they match, move one place right and repeat. For whole numbers written without leading zeros, a number with more digits is larger, but that shortcut is not the comparison rule. The symbols are < for is less than, > for is greater than, and = for is equal to; the open end faces the larger value. Thus 4,982 < 5,003 because 4 thousands is less than 5 thousands, even though 982 looks larger than 003. Likewise, 5,307 < 5,370 because the tens digits decide the comparison: 0 is less than 7.

                       Ordering places numbers on a number line from least to greatest. Ascending order starts with the smallest value and ends with the largest; descending order does the reverse. To order a set, compare the highest place first and break ties one place at a time. Writing the numbers in aligned columns makes the deciding place visible. After sorting, check every neighbouring pair: each value should be no larger than the one after it in ascending order. A number line gives a second check because values increase from left to right.

                       Rounding replaces a number with the nearest multiple of a chosen place. The rounding place is the digit to keep. Look only at the digit immediately to its right, called the test digit. If the test digit is 0, 1, 2, 3 or 4, keep the rounding digit and replace every place to its right with zero. If the test digit is 5, 6, 7, 8 or 9, add one to the rounding digit, carry if it was 9, and again replace the places to the right with zero. For 4,672, the nearest ten is 4,670, the nearest hundred is 4,700 and the nearest thousand is 5,000. Each answer is the closest multiple of that place.

                       A test digit of 5 is the exact halfway case: the number is equally close to the multiple below and the multiple above. The usual school convention is to round halfway values up. That is a convention, not a consequence of place value, so it should be stated when it matters. A rounded answer is approximate and can be written with the symbol ≈; it is not equal to the original number. Rounding can make distinct values look equal: 1,249 and 1,251 both round to 1,250 at the nearest ten. It can therefore hide a difference, but it cannot reverse the exact order. Use exact values to decide an exact order, and use rounded values only for the precision the question requests."""
                   ),
                   example=(
                       """**Example 1 - compare 5,307 and 5,370.** Align the digits: both numbers have 5 thousands and 3 hundreds. The tens digits are 0 and 7, and 0 < 7, so 5,307 < 5,370. The ones digits, 7 and 0, do not decide the comparison because the tens place already differs. Read the symbol as is less than. As a second check, compare 4,982 with 5,003: the thousands digits are 4 and 5, so 4,982 < 5,003 even though the remaining digits of 4,982 look larger. The highest place where the digits differ controls the answer.

                       **Example 2 - order four numbers.** Put 3,098, 3,809, 3,890 and 3,908 in ascending order. All four have 3 thousands. Their hundreds digits are 0, 8, 8 and 9, so 3,098 comes first. Between 3,809 and 3,890, the hundreds digits match at 8, but the tens digits are 0 and 9, so 3,809 < 3,890. The last number is 3,908 because its hundreds digit 9 is larger than 8. The ascending order is 3,098 < 3,809 < 3,890 < 3,908. The descending order reverses the list. Check neighbouring pairs after sorting instead of trusting the first pass.

                       **Example 3 - round 4,672 to three places.** To round to the nearest ten, the rounding place is the 7 in the tens column and the test digit is the 2 in the ones column. Since 2 < 5, keep the 7 and write 0 in the ones place: 4,672 ≈ 4,670. To round to the nearest hundred, the rounding place is the 6 in the hundreds column and the test digit is the 7 in the tens column. Since 7 ≥ 5, increase the 6 to 7 and zero the tens and ones: 4,672 ≈ 4,700. To round to the nearest thousand, the rounding place is the 4 in the thousands column and the test digit is the 6 in the hundreds column. Since 6 ≥ 5, increase the 4 to 5 and zero the hundreds, tens and ones: 4,672 ≈ 5,000. The differences from the original are 2, 28 and 328, and each rounded value is the closest multiple of its place.

                       **Example 4 - rounding can create a tie.** Round 1,295 and 1,304 to the nearest ten. For 1,295, the rounding place is the 9 in the tens column and the test digit is 5. Increasing 9 would make 10 tens, so the tens digit becomes 0, 1 is carried into the hundreds place, and the 2 hundreds become 3 hundreds: 1,295 ≈ 1,300. For 1,304, the tens digit is 0 and the test digit is 4, so the tens digit stays 0 and the ones place becomes 0: 1,304 ≈ 1,300. Both rounded values are 1,300 even though 1,295 < 1,304 exactly. Rounding has erased a real difference, not reversed it. If the question asks which number is larger, compare the exact values rather than the rounded ones.

                       **Procedure.** Align numbers in a place-value chart and compare from the left, stopping at the first differing digit. Use <, > or = and say the relation in words. To sort, put the values on a number line or in aligned columns, then check every neighbouring pair. To round, underline the rounding place, circle the test digit immediately to its right, keep or increase the rounding digit using the 0-to-4 and 5-to-9 rules, and fill every place to the right with zero. State the precision, use ≈ for the rounded value, and check which of the two neighbouring multiples is closer."""
                   ),
                   terms=[
                       ("compare", "decide whether one value is less than, greater than or equal to another"),
                       ("less than", "the relation a < b, meaning a has a smaller value than b"),
                       ("greater than", "the relation a > b, meaning a has a larger value than b"),
                       ("equal", "the relation a = b, meaning the two expressions name the same value"),
                       ("ascending order", "an ordering from the smallest value to the largest value"),
                       ("descending order", "an ordering from the largest value to the smallest value"),
                       ("number line", "a line on which numbers are placed so that values increase from left to right"),
                       ("rounding", "replacing a number with the nearest multiple of a chosen place, producing an approximate value"),
                       ("rounding place", "the place value to which a number is being rounded; its digit is kept or increased"),
                       ("test digit", "the digit immediately to the right of the rounding place, which decides whether to keep or increase the rounding digit"),
                   ]),
            lesson("MATH-L0-01", 3, "Estimation and Reasonableness",
                   "An estimate is an argument about magnitude; it should be close enough to catch a wrong answer.",
                   "Estimate five sums before calculating, then compare and explain each miss.",
                   "An estimate/actual table and a one-paragraph reasonableness check.",
                   minutes=35, tags=["estimation", "number-sense"],
                   why=(
                       """An estimate is a reasoned approximation, not a guess. It starts by choosing a place value that makes the numbers easy to handle while keeping their size. Rounding each addend to the same place is the most common method: 4,873 + 3,149 becomes 4,900 + 3,100 = 8,000. Front-end estimation uses the leading digits first, 4,000 + 3,000 = 7,000, and then adjusts for the remaining digits. A friendly number such as 400 for 398 or 2,000 for 1,987 can make the arithmetic quick without moving the estimate far. The method and the chosen precision belong in the answer; “about 8,000” means more when it says “to the nearest hundred.”

                       Every rounded estimate has a direction. If both addends are rounded up, the estimate is high; if both are rounded down, it is low; if one rises and one falls, their changes can partly cancel. For 398 + 207, rounding to 400 + 200 gives 600, while the exact sum is 605. The first addend rose by 2, the second fell by 7, so the estimate is 5 low. Compensation is the deliberate adjustment for these changes. Compute error as exact minus estimate and state the direction: an underestimate is below the exact value, and an overestimate is above it. The size of the error matters as well as its sign.

                       A single estimate can be supported by a range. Round a number down and up to the same precision to get bounds. For 398 + 207 at the nearest ten, 398 lies between 390 and 400, and 207 lies between 200 and 210. Adding the lower bounds gives 590 and adding the upper bounds gives 610, so the exact sum must lie between those values. The exact 605 is inside. The range is a stronger check than one estimate because a claim outside it is certainly wrong at that precision. Differences follow the same idea, but direction needs care: rounding the number being subtracted up makes the estimate smaller. For 812 - 296, 800 - 300 = 500, while the exact difference is 516; both roundings push the estimate down.

                       Reasonableness is the final test: compare a claimed result with the estimate, the range and the size of the quantities. A claim far outside the range is rejected; a claim inside is consistent, not proved. For 4,873 + 3,149, an estimate of 8,000 and a nearest-hundred range of 7,900 to 8,100 reject 1,022 and 8,222. They do not reject 8,032, which is wrong by 10. Estimation catches place-value, regrouping and magnitude errors, but it cannot replace the exact calculation. Make the estimate first, compute exactly, and then state whether the exact answer is reasonable and what the check did or did not establish."""
                   ),
                   example=(
                       """**Example 1 - estimate a sum to the nearest hundred.** For 4,873 + 3,149, round each addend to the nearest hundred: 4,873 becomes 4,900 and 3,149 becomes 3,100. The estimate is 4,900 + 3,100 = 8,000. The exact sum is 4,873 + 3,149 = 8,022, so the estimate is 22 low. The rounded changes explain the miss: 4,873 rose by 27 and 3,149 fell by 49, a net change of -22. A nearest-hundred range is 4,800 + 3,100 = 7,900 to 4,900 + 3,200 = 8,100, and 8,022 lies inside it. The estimate and the range both say that 8,000 is the right size.

                       **Example 2 - five sums, five checks.** Estimate each sum to the nearest hundred, then compute the exact value and the error. For 398 + 207, the estimate is 400 + 200 = 600 and the exact sum is 605, so the estimate is 5 low. For 512 + 389, the estimate is 500 + 400 = 900 and the exact sum is 901, one low. For 1,246 + 2,781, the estimate is 1,200 + 2,800 = 4,000 and the exact sum is 4,027, 27 low. For 6,875 + 1,198, the estimate is 6,900 + 1,200 = 8,100 and the exact sum is 8,073, so it is 27 high. For 9,950 + 4,075, the estimate is 10,000 + 4,100 = 14,100 and the exact sum is 14,025, so it is 75 high. All five estimates are within 75 of the exact value. The signs differ because some rounded changes cancel and others reinforce: in the last row, 9,950 is halfway and rounds up by 50, while 4,075 rounds up by 25.

                       **Example 3 - build a range.** Use the nearest ten to bound 398 + 207. The first addend is between 390 and 400; the second is between 200 and 210. The lower bound of the sum is 390 + 200 = 590, and the upper bound is 400 + 210 = 610. The exact sum must therefore be between 590 and 610, and the exact calculation gives 605. The estimate 600 is inside the range and close to the exact value, but the range is the stronger evidence: any claim below 590 or above 610 is impossible at this precision. The range is not a proof of the exact value; 605 still has to be computed.

                       **Example 4 - a reasonable-looking wrong answer.** A learner claims 4,873 + 3,149 = 8,032. The nearest-hundred estimate is 8,000, and the nearest-hundred range is 7,900 to 8,100, so the claim passes both checks. The exact sum is 8,022, however, so the claim is 10 too high. By contrast, 1,022 is below the range and 8,222 is above it, so both are rejected immediately. Estimation is a filter for gross place-value and magnitude errors, not a proof of the last few units. A result that passes the estimate must still be computed exactly or checked by another exact method.

                       **Procedure.** Choose a rounding place that keeps the numbers easy but preserves their size. Round every addend to that same place, or use the leading digits and then adjust for the rest. Compute the estimate before the exact answer, mark it with ≈, then compute the exact value and the error. State whether the estimate is high or low and explain which rounding changes caused it. For a stronger check, round down and up to form a range and reject any claim outside it. Remember that a claim inside the range is only consistent, not proved. For differences, watch the direction: rounding the number being subtracted up makes the estimate smaller."""
                   ),
                   terms=[
                       ("estimate", "a reasoned approximation of a value, made by a stated method rather than an arbitrary guess"),
                       ("exact value", "the value obtained by carrying out the full calculation without approximation"),
                       ("reasonableness", "the test of whether a result is consistent with an estimate, a range and the size of the quantities"),
                       ("friendly number", "a nearby number that is easier to compute with, such as 400 for 398 or 2,000 for 1,987"),
                       ("front-end estimation", "estimating with the leading place values first and then adjusting for the remaining digits"),
                       ("compensation", "adjusting an estimate to account for how rounding changed the original numbers"),
                       ("error", "the difference between an exact value and an estimate, with the direction stated"),
                       ("underestimate", "an estimate that is below the exact value"),
                       ("overestimate", "an estimate that is above the exact value"),
                       ("range", "the interval between a lower bound and an upper bound that contains the exact value"),
                   ]),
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
                   minutes=30, tags=["addition", "engine:a1_add", "engine:a1_sub"],
                   why=(
                       """Number facts are the small sums and differences that can be recalled without counting from one. Knowing 8 + 5 = 13 and 13 - 8 = 5 leaves attention free for the larger problem. Facts are connected, not a list of unrelated entries. The inverse relationship means every addition fact generates a fact family: 7 + 5 = 12 also gives 5 + 7 = 12, 12 - 7 = 5 and 12 - 5 = 7. Addition is commutative; subtraction is not. The family is a web of related facts, not a rule that every arrangement is valid.

                       Strategies turn unknown facts into known anchors. Counting on is efficient when one addend is small: 9 + 2 is two steps after 9. Doubles use 6 + 6 = 12; near doubles adjust by one or two: 6 + 7 = 13 and 8 + 9 = 17. Make ten uses a number bond to complete ten: 8 + 5 = 8 + 2 + 3 = 10 + 3 = 13. The same move works backward through ten for subtraction: 13 - 5 = 13 - 3 - 2 = 10 - 2 = 8. Compensation adjusts a nearby fact: 9 + 6 = 10 + 6 - 1 = 15. Choose a strategy that reduces the number of steps and explains why the answer is right.

                       Fluency means accurate, efficient and flexible recall, not speed alone. A learner who pauses to rebuild 8 + 5 with a ten-frame is using a valid strategy; the goal is to make the anchor automatic over time. Practice should be selective. Record the fact, the strategy and whether it was recalled or rebuilt. Mark the few facts that still need work, then revisit them with spaced practice while keeping the known facts warm. Practising only the easy facts creates fluency on the easy set, not on the unknown ones.

                       A 20-fact check can use three named strategies: make ten, near doubles and fact families. Classify each fact, mark the ones that required a strategy or a count, and choose a small review set. The mark is evidence, not a failure. Rechecking after a day is more informative than repeating the same sheet immediately, because immediate repetition can reflect short-term memory rather than durable recall. The test is whether the fact can be produced accurately and explained when the context changes."""
                   ),
                   example=(
                       """**Example 1 - make ten in both directions.** For 8 + 5, bond 5 as 2 + 3 because 8 + 2 = 10. Then 8 + 5 = 8 + 2 + 3 = 10 + 3 = 13. Check with the inverse: 13 - 5 = 8. To subtract through ten, bond 5 as 3 + 2 because 13 - 3 = 10; then 13 - 5 = 13 - 3 - 2 = 10 - 2 = 8. The same number bond links the addition and the subtraction.

                       **Example 2 - doubles and near doubles.** 6 + 6 = 12, so 6 + 7 is one more: 13. 8 + 8 = 16, so 8 + 9 is one more: 17. 5 + 5 = 10, so 5 + 6 is 11. A near double is not a guess; it is a known double plus or minus a small adjustment. The adjustment must be added or subtracted exactly once.

                       **Example 3 - one fact family.** Start with 7 + 5 = 12. Addition commutes, so 5 + 7 = 12. The inverse operations give 12 - 7 = 5 and 12 - 5 = 7. The four facts use the same three numbers and are checked by substituting: 12 - 7 = 5 because 7 + 5 = 12. A statement such as 8 - 5 = 3 is not in this family because it uses a different total and different parts.

                       **Example 4 - a 20-fact strategy log.** Use make ten for eight facts: 8 + 5 = 13, 9 + 6 = 15, 5 + 8 = 13, 9 + 7 = 16, 7 + 5 = 12, 8 + 4 = 12, 7 + 4 = 11 and 6 + 9 = 15. Use near doubles for four facts: 7 + 6 = 13, 6 + 7 = 13, 8 + 9 = 17 and 5 + 6 = 11. Use fact families for eight subtraction facts: 13 - 5 = 8, 13 - 8 = 5, 15 - 6 = 9, 15 - 9 = 6, 12 - 5 = 7, 12 - 7 = 5, 14 - 6 = 8 and 14 - 8 = 6. That is 8 + 4 + 8 = 20 facts. Mark 9 + 7, 15 - 6 and 14 - 8 as facts that still needed rebuilding; each has a related fact already known. Revisit those three after a day and keep the rest warm with a short mixed check.

                       **Procedure.** First look for a ten, a double or a fact family. Bond the number that completes ten, or adjust a double by the exact difference. For subtraction, go back through ten or use the related addition fact. Write the fact family when it helps, but do not pretend subtraction commutes. In a practice log, record the fact, the strategy and a mark for facts that were not recalled. Review only the marked facts at the next session, then retest a mixed sample. Accuracy comes first; speed is a by-product of secure recall, not the definition of fluency."""
                   ),
                   terms=[
                       ("number fact", "a small addition or subtraction result that can be recalled quickly and used as a building block"),
                       ("addend", "one of the numbers being added; in 7 + 5, the addends are 7 and 5"),
                       ("sum", "the result of an addition"),
                       ("difference", "the result of a subtraction"),
                       ("doubles", "an addition fact with two equal addends, such as 6 + 6 = 12"),
                       ("near doubles", "a fact close to a double, found by adjusting the double by one or two, such as 6 + 7 = 13"),
                       ("make ten", "completing a ten by splitting one addend, then adding the remaining part"),
                       ("number bond", "a split of a number into two parts that add to it, such as 5 = 2 + 3"),
                       ("fact family", "the related addition and subtraction facts using the same three numbers, such as 7 + 5 = 12 and 12 - 5 = 7"),
                       ("inverse operations", "operations that undo each other, such as addition and subtraction"),
                   ]),
            lesson("MATH-L0-02", 2, "Column Algorithms",
                   "Regrouping is the exchange of one unit for ten in the next place.",
                   "Solve six multi-digit problems and annotate every regroup.",
                   "Six worked problems with regroup arrows and one inverse-operation check.",
                   minutes=40, tags=["addition", "engine:a2_addcol", "engine:a2_subcol"],
                   why=(
                       """The column algorithm is place value made visible. Write each number so that digits with the same place value line up: ones under ones, tens under tens, hundreds under hundreds. Add or subtract one column at a time, starting on the right. The rightmost position is the ones place, and every move left is a move to a place worth ten times as much. Aligning by the right edge works for whole numbers, but the reason is place value, not the edge itself.

                       In addition, add the digits in a column plus any carry from the column on its right. If the total is 10 or more, write the ones digit and carry 1 to the next column left. For 47 + 38, the ones column gives 7 + 8 = 15: write 5 and carry 1 ten. The tens column is then 4 + 3 + 1 = 8, so the sum is 85. The carry is one ten because ten ones make one ten. A carry moves left, never right, because a larger place contains ten of the smaller place.

                       In subtraction, if the top digit is less than the bottom digit, decompose one unit from the column on the left into ten units in the current column. Borrowing can pass through zeros. For 603 - 278, the ones column cannot do 3 - 8. The tens digit is 0, so take 1 hundred from the 6 hundreds: the hundreds become 5 and the tens become 10. Then take 1 ten from those 10 tens: the tens become 9 and the ones become 13. Now 13 - 8 = 5, 9 - 7 = 2 and 5 - 2 = 3, giving 325. The zero had nothing to lend; the exchange came from farther left, and the annotations must show that chain.

                       Exact checks matter more than speed. Addition can be checked by subtracting one addend from the sum; subtraction can be checked by adding the difference to the number subtracted. An estimate catches a wrong order of magnitude. Common errors include misaligning columns, forgetting a carry, borrowing from a zero without going farther left, and always subtracting the smaller digit from the larger regardless of which number is on top. Write the regroup arrows above the columns, finish the calculation, and then check with the inverse or an estimate. A correct-looking digit string is not evidence until it survives one of those checks."""
                   ),
                   example=(
                       """**Example 1 - addition with one carry.** Add 47 + 38. Align ones under ones and tens under tens. In the ones column, 7 + 8 = 15: write 5 and carry 1 ten above the tens column. In the tens column, 4 + 3 + 1 = 8. The sum is 85. Check by subtracting an addend: 85 - 38 = 47, which returns the other addend.

                       **Example 2 - addition with two carries.** Add 356 + 287. The ones column gives 6 + 7 = 13: write 3 and carry 1 ten. The tens column gives 5 + 8 + 1 = 14: write 4 and carry 1 hundred. The hundreds column gives 3 + 2 + 1 = 6. The sum is 643. A rounded estimate, 400 + 300 = 700, confirms the magnitude. Check: 643 - 287 = 356.

                       **Example 3 - subtraction through zero.** Subtract 603 - 278. The ones column needs 3 - 8, which is not possible without regrouping. The tens digit is 0, so borrow from the hundreds: 6 hundreds become 5 hundreds and 0 tens become 10 tens. Then borrow 1 ten: 9 tens remain and the ones become 13. Now subtract: 13 - 8 = 5, 9 - 7 = 2, 5 - 2 = 3. The difference is 325. Check by adding: 325 + 278 = 603.

                       **Example 4 - six problems with every regroup annotated.** For 47 + 38, the ones sum is 15: write 5, carry 1, and the answer is 85. For 356 + 287, the ones sum is 13 and the tens sum is 14: carry from both columns, and the answer is 643. For 1,406 + 2,378, the ones sum is 14: carry 1 ten, and the answer is 3,784. For 52 - 27, borrow 1 ten to make 12 ones; 12 - 7 = 5 and 4 - 2 = 2, so the difference is 25. For 603 - 278, borrow through the zero as in Example 3; the answer is 325. For 4,002 - 1,568, borrow through both zeros: 4,002 becomes 3 thousands, 9 hundreds, 9 tens and 12 ones; subtract to get 2,434. The inverse checks are 85 - 38 = 47, 643 - 287 = 356, 3,784 - 2,378 = 1,406, 25 + 27 = 52, 325 + 278 = 603 and 2,434 + 1,568 = 4,002.

                       **Procedure.** Align the numbers by place value, with the ones column on the right. Work from right to left. In addition, write the ones digit of each column total and carry the ten to the next column. In subtraction, decompose one unit from the left when the top digit is too small, showing every exchange through any zeros. Record each carry or borrow above the columns. After the last column, check addition by subtraction and subtraction by addition, and compare the result with a rounded estimate. State the regroup that caused any correction rather than erasing the first attempt."""
                   ),
                   terms=[
                       ("column algorithm", "a written procedure that works one place-value column at a time, starting from the right"),
                       ("place-value column", "a vertical column containing all digits with the same place value"),
                       ("align", "write numbers so that digits with the same place value sit in the same column"),
                       ("regroup", "exchange one unit in a place for ten units in the place to its right, or the reverse"),
                       ("carry", "the unit moved to the next column left when a column total is 10 or more"),
                       ("borrow", "taking one unit from a column on the left and writing it as ten units in the current column before subtracting"),
                       ("decompose", "rewrite one larger unit as ten smaller units without changing the total value"),
                       ("sum", "the result of an addition"),
                       ("difference", "the result of a subtraction"),
                       ("inverse operation", "an operation that undoes another, such as subtraction undoing addition"),
                   ]),
            lesson("MATH-L0-02", 3, "Word Problems and Inverse Checks",
                   "A word problem is a story with a quantity hidden; the inverse operation is the proof.",
                   "Write two word problems for the same equation and solve one with an inverse check.",
                   "Two problems, a diagram and a checked solution.",
                   minutes=40, tags=["word-problems", "inverse"],
                   why=(
                       """A word problem is a situation with quantities, a relationship and a question. The numbers are not instructions to add or subtract by themselves. Start by naming what is known, what is asked, and the unit attached to each quantity. Then represent the relationship with a bar model. In a part-part-whole model, two parts make a total. In a start-change-result model, a starting quantity changes by adding or removing something and produces a result. In a comparison model, a larger quantity, a smaller quantity and a difference are related. The model shows which quantity is hidden before any calculation begins.

                       For part-part-whole, total = part + part. If the total is unknown, add the parts; if one part is unknown, subtract the known part from the total. For a start-change-result situation, start plus an increase equals result, or start minus a decrease equals result. If the start is unknown, the inverse operation may be needed to recover it. “More” often describes a comparison rather than an instruction to add: if Maya has 84 stickers and has 27 more than Leo, then Leo has 84 - 27 = 57. “Left” often describes removal, but the model, not a keyword, decides the operation. Write the equation with a symbol or blank for the unknown, such as 500 - ? = 238.

                       Solve the equation, then answer the question in a sentence with the correct unit. The inverse operation is an independent check: check addition by subtraction and subtraction by addition. Substitute the answer into the original relationship, not merely into a copy of the calculation. For 500 - 238 = 262, the check is 262 + 238 = 500. For 274 + 126 = 400, the check is 400 - 126 = 274. An estimate or a bar model gives a second check on magnitude. If the inverse check fails, locate the first divergence: the model, the equation, the regrouping or the final subtraction.

                       Word problems can contain information that is not needed. Decide which quantities belong to the relationship and state why the others do not. A one-step problem needs one relationship, not every operation suggested by the nouns. The check proves that the arithmetic matches the equation; it does not prove that the equation matches the real world. State the assumption behind the model when it matters, keep the units visible, and make the final sentence answer the question that was asked rather than restating the calculation."""
                   ),
                   example=(
                       """**Example 1 - result unknown.** A library has 268 books and receives 147 more. How many books does it have now? The bar model has two parts, 268 and 147, with the total unknown. The equation is 268 + 147 = 415. Check by subtracting a part: 415 - 147 = 268, which returns the original quantity. The answer is 415 books.

                       **Example 2 - change unknown.** A shop had 500 cards and sold some. There are 238 left. How many were sold? The total 500 is known, one part 238 is known, and the sold part is unknown. The equation is 500 - ? = 238, so ? = 500 - 238 = 262. Check by adding the part back: 262 + 238 = 500. The answer is 262 cards sold.

                       **Example 3 - start unknown.** After 126 tickets were used, 274 remain. How many tickets were there at the start? The start is unknown, 126 were removed, and 274 remain. The equation is ? - 126 = 274, so ? = 274 + 126 = 400. Check by subtracting the change: 400 - 126 = 274. The answer is 400 tickets.

                       **Example 4 - one relationship, two stories.** The equation 245 + 178 = 423 can describe a library with 245 fiction books and 178 nonfiction books, or a theater with 245 seats on one side and 178 on the other. Both stories ask for the total. The same relationship also answers a missing-part story: a box has 423 tiles, 245 are red, and the rest are blue; the blue part is 423 - 245 = 178. A different story says 423 markers are in a box and 178 are taken; the remaining number is 423 - 178 = 245, not 423 + 178. The question and the model decide the operation. Every answer is checked by the inverse: 423 - 178 = 245 and 245 + 178 = 423.

                       **Procedure.** Read the story twice: once for the situation, once for the question. Name the known quantities, the unknown and the units. Draw a bar model and label the parts or the start, change and result. Write an equation with a blank or symbol for the unknown. Solve it, then answer in a complete sentence. Check with the inverse operation and an estimate, and state what the check proves. If a keyword suggests an operation that the model does not support, trust the relationship and explain the mismatch."""
                   ),
                   terms=[
                       ("word problem", "a situation described in language that contains quantities, a relationship and a question to answer"),
                       ("quantity", "a number together with what it counts or measures, such as 268 books or 500 cards"),
                       ("unknown", "the quantity the problem asks for, represented by a blank or a symbol in an equation"),
                       ("equation", "a statement that two expressions have the same value, used to represent the problem's relationship"),
                       ("bar model", "a diagram that shows a total and its parts, or a start, change and result, so the unknown is visible"),
                       ("part-part-whole", "a relationship in which two parts combine to make a total"),
                       ("operation", "a rule that combines values, such as addition or subtraction"),
                       ("inverse operation", "an operation that undoes another, such as subtraction undoing addition"),
                       ("check", "an independent verification that the answer satisfies the original relationship"),
                       ("unit", "the thing being counted or measured, such as books, cards, tickets or seats"),
                   ]),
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
                   minutes=35, tags=["multiplication", "engine:a1_mul", "engine:a2_mul2"],
                   why=(
                       """Multiplication is a compact way to describe equal groups. Three groups of four make 3 × 4 = 12, and the same total can be written as repeated addition: 4 + 4 + 4 = 12. The numbers being multiplied are factors, and the result is the product. The equal-groups condition is essential: every group must contain the same number. A picture with groups of 4, 5 and 4 is not three groups of 4, even though all the objects can still be counted. Multiplication describes the structure, not just the total.

                       An array turns equal groups into rows and columns. A 3-by-4 array has 3 rows with 4 objects in each row, so its product is 12. Rotate the same array a quarter turn: it now has 4 rows with 3 objects in each row. The arrangement has changed, but the number of objects has not, so 3 × 4 = 4 × 3 = 12. This is commutativity for multiplication. The two stories are not identical: “3 groups of 4” and “4 groups of 3” group the objects differently, but they have the same product.

                       The dimensions of an array are its number of rows and columns. Their product is the total number of cells. A 2-by-6 egg carton holds 2 × 6 = 12 eggs; turned the other way, it is 6 rows of 2, which also gives 12. Arrays also prepare division: if 12 tiles fill 3 equal rows, each row has 4 tiles, so 12 ÷ 3 = 4. That inverse relationship is the next lesson. For now, the key is that the total, the row count and the column count describe one rectangle.

                       Multiplication is not the same as adding the two factors. Six rows of four chairs contain 6 × 4 = 24 chairs, not 6 + 4 = 10. The factors describe groups and group size; the product counts all the objects. Check an array by counting, by repeated addition, or by rotating it. Equal rows are required for a rectangular array. If one row has a different length, the shape is not a rectangle and a single multiplication fact does not describe it. State the grouping, the two factors and the product, and keep the unit attached to the answer."""
                   ),
                   example=(
                       """**Example 1 - three equal groups.** Put 4 counters in each of 3 bags. The repeated addition is 4 + 4 + 4 = 12, and the multiplication is 3 × 4 = 12. The factors are 3 and 4; the product is 12. The first factor counts the groups and the second counts the size of each group. Reversing the factors gives 4 × 3 = 12, which describes 4 groups of 3. The product is the same, but the grouping story is different.

                       **Example 2 - rotate an array.** Draw 3 rows with 4 dots in each row. Count by rows: 4 + 4 + 4 = 12, so 3 × 4 = 12. Rotate the paper a quarter turn. The same dots now form 4 rows with 3 dots in each row, so 4 × 3 = 12. No dot was added or removed; only the viewing direction changed. This is why multiplication commutes, and why both factors describe dimensions of the same rectangle.

                       **Example 3 - an egg carton.** A carton has 2 rows of 6 eggs. Its dimensions are 2 by 6, and 2 × 6 = 12 eggs. Turn the carton: it has 6 rows of 2, and 6 × 2 = 12. The array check is a direct count of the 12 cups. A real carton is a physical model of the same product, not a different multiplication rule.

                       **Example 4 - when the rows are not equal.** A tray is described as 3 rows containing 4, 5 and 4 muffins. The total is 4 + 5 + 4 = 13, but there is no single factor for the row size: the rows are not equal. Writing 3 × 4 = 12 would ignore the middle row, and 3 × 5 = 15 would invent muffins. The shape is not a rectangular array. If one muffin is removed from the middle row, the tray becomes 3 rows of 4 and the multiplication 3 × 4 = 12 applies. Equal groups are a condition for multiplication, not an optional decoration.

                       **Procedure.** Identify the groups and check that each group has the same size. Write the repeated addition, then replace it with a multiplication equation. For an array, label the rows and columns and multiply the dimensions. Rotate the array to show the commutative partner, and keep the unit attached to the product. If the rows are unequal, do not force a multiplication fact: count the total directly or regroup into equal groups. Check by counting the array in the other direction and by repeated addition."""
                   ),
                   terms=[
                       ("equal groups", "groups that each contain the same number of objects"),
                       ("multiplication", "an operation that combines a number of equal groups into a product"),
                       ("factor", "one of the numbers being multiplied; the factors describe the group count and group size"),
                       ("product", "the result of a multiplication"),
                       ("repeated addition", "adding the same number several times, such as 4 + 4 + 4 for 3 groups of 4"),
                       ("array", "a rectangular arrangement of objects in equal rows and columns"),
                       ("row", "a horizontal line of objects in an array"),
                       ("column", "a vertical line of objects in an array"),
                       ("commutativity", "the property that changing the order of the factors does not change the product, as in 3 × 4 = 4 × 3"),
                       ("dimensions", "the number of rows and columns that describe an array"),
                   ]),
            lesson("MATH-L0-03", 2, "Division and Remainders",
                   "A remainder is a quantity left after making whole groups; it changes the meaning of the answer.",
                   "Solve six division problems and write the remainder as a fraction and as a sentence.",
                   "Six worked problems with remainder interpretations.",
                   minutes=40, tags=["division", "engine:a1_div", "engine:a2_div1"],
                   why=(
                       """Division undoes multiplication. The expression 12 ÷ 3 = 4 can mean “share 12 equally among 3 groups, so each group gets 4” or “make groups of 3 from 12 items, so there are 4 groups.” The total being divided is the dividend, the number dividing it is the divisor, and the result is the quotient. Equal sharing and grouping look different, but both answer the same division fact and both can be checked by multiplication: 3 × 4 = 12.

                       When the dividend is not a multiple of the divisor, the quotient counts whole groups and the remainder counts what is left. For 14 ÷ 3, four groups of 3 use 12 items, leaving 2. The division equation is 14 = 3 × 4 + 2, or 14 ÷ 3 = 4 remainder 2. The remainder must be less than the divisor; if it were 3 or more, another whole group could be made. The remainder has the same unit as the dividend, not the divisor, and it is not a second quotient.

                       A remainder can also be written as a fraction of the next group: 14 ÷ 3 = 4 2/3, because 2 is two-thirds of another group of 3. That fractional answer is a valid number, but a physical context may not allow a fraction of a bag, box or person. If the question asks how many whole groups can be filled, report the quotient. If it asks how many groups are needed to hold everything, add one group when the remainder is not zero. The context decides which interpretation answers the question.

                       Check every division with divisor × quotient + remainder = dividend, and confirm that the remainder is less than the divisor. An exact division has remainder 0 and is called divisible. Division is not commutative: 12 ÷ 3 is not 3 ÷ 12, and a divisor of zero is undefined. Arrays show the same distinction: 12 counters form a complete 3-by-4 rectangle, while 14 counters make 4 full rows of 3 with 2 counters left over. The leftover is evidence, not an error to hide."""
                   ),
                   example=(
                       """**Example 1 - exact division.** Divide 12 by 3. Make 3 equal groups: each group gets 4, so 12 ÷ 3 = 4 with remainder 0. The array is 3 rows of 4, and the inverse check is 3 × 4 = 12. Because no counters remain, 12 is divisible by 3.

                       **Example 2 - a nonzero remainder.** Divide 14 by 3. Three groups of 4 use 12 counters, leaving 2, so 14 ÷ 3 = 4 remainder 2. The relationship is 14 = 3 × 4 + 2. The remainder 2 is less than the divisor 3. As a fraction, 14 ÷ 3 = 4 2/3 because the 2 leftover counters form two-thirds of another group of 3. The inverse check is 3 × 4 + 2 = 14.

                       **Example 3 - quotient versus number of groups needed.** Seventeen cookies are packed 4 to a bag. Four bags hold 16 cookies, leaving 1 cookie. The quotient is 4 and the remainder is 1, so there are 4 full bags and 1 cookie left. If every cookie must be packed, a fifth bag is needed. The arithmetic answer is 4 remainder 1; the contextual answer depends on whether the question asks for full bags or for enough bags to hold all the cookies.

                       **Example 4 - six division checks.** Compute and check each quotient and remainder: 12 ÷ 3 = 4 remainder 0; 14 ÷ 3 = 4 remainder 2; 17 ÷ 4 = 4 remainder 1; 23 ÷ 5 = 4 remainder 3; 35 ÷ 6 = 5 remainder 5; and 50 ÷ 7 = 7 remainder 1. The checks are 3 × 4 + 0 = 12, 3 × 4 + 2 = 14, 4 × 4 + 1 = 17, 5 × 4 + 3 = 23, 6 × 5 + 5 = 35 and 7 × 7 + 1 = 50. Their fraction forms are 4, 4 2/3, 4 1/4, 4 3/5, 5 5/6 and 7 1/7. In every case the remainder is smaller than the divisor; if it were not, another whole group could be made.

                       **Procedure.** Identify the dividend and divisor, and decide whether the situation means sharing or grouping. Build equal groups or an array until no whole group can be made. Record the quotient and the leftover remainder, then write dividend = divisor × quotient + remainder. Check that the remainder is less than the divisor. If a fraction is requested, write the remainder over the divisor. For a word problem, reread the question to decide whether the quotient or the next whole group answers it."""
                   ),
                   terms=[
                       ("division", "an operation that splits a total into equal groups or finds how many groups of a given size fit"),
                       ("dividend", "the total being divided, such as 14 in 14 ÷ 3"),
                       ("divisor", "the number of groups or the size of each group in a division, such as 3 in 14 ÷ 3"),
                       ("quotient", "the whole-number result of a division, counting complete groups or the size of each equal share"),
                       ("remainder", "the amount left after the largest possible whole groups are made; it must be less than the divisor"),
                       ("equal sharing", "division in which a total is distributed equally among a known number of groups"),
                       ("grouping", "division in which the total is measured into groups of a known size"),
                       ("inverse operation", "an operation that undoes another; multiplication undoes division"),
                       ("divisible", "having remainder zero when divided by a given divisor"),
                       ("fractional part", "the remainder written over the divisor, representing a part of the next whole group"),
                   ]),
            lesson("MATH-L0-03", 3, "Factors and Primes",
                   "A prime has exactly two factors; a composite can be decomposed into primes.",
                   "List factor pairs for ten numbers and identify the primes with a divisibility argument.",
                   "A factor table and a prime/composite classification.",
                   minutes=40, tags=["factors", "primes", "engine:f_gcflcm"],
                   why=(
                       """A factor is a number that divides another number with no remainder. Factors occur in pairs because multiplication commutes: 1 × 18 = 18, 2 × 9 = 18 and 3 × 6 = 18, so the factor pairs of 18 are (1,18), (2,9) and (3,6). Every whole number greater than 1 has at least the factors 1 and itself. A prime has exactly two different factors, 1 and itself. A composite has more than two factors. The number 1 has only one factor, so it is neither prime nor composite; 2 is prime and is the only even prime. Every even number greater than 2 has 2 as a factor and is therefore composite.

                       Factor pairs are symmetric around the square root. To list every factor of a number, test 1, 2, 3 and so on until the pairs start to repeat; there is no need to test beyond the square root. For 36, the pairs are 1 × 36, 2 × 18, 3 × 12, 4 × 9 and 6 × 6. Once 6 meets itself, the later pairs would only reverse the earlier ones. Divisibility tests speed up the search: a number is divisible by 2 if it is even, by 3 if its digit sum is a multiple of 3, and by 5 if its last digit is 0 or 5. For larger primes, divide directly.

                       Composite numbers can be broken into prime factors. For example, 36 = 2 × 18 = 2 × 2 × 9 = 2 × 2 × 3 × 3 = 2² × 3². The order of the factors does not matter, and the prime factorization is unique apart from that order. This is the Fundamental Theorem of Arithmetic. A prime factorization is a compact fingerprint of a composite number and a useful check on a factor list.

                       Common errors are calling 1 prime, calling 2 composite, assuming every odd number is prime, or stopping after finding one factor. Odd composites such as 9, 15, 21 and 27 show why a number must be tested, not classified by appearance. A ten-number audit should list the factor pairs, count the factors, classify the number, and defend a prime claim by testing every prime up to the square root. The classification is only as good as the factor search behind it."""
                   ),
                   example=(
                       """**Example 1 - factor pairs of 18.** Test factors in order: 1 × 18 = 18, 2 × 9 = 18 and 3 × 6 = 18. The factors are 1, 2, 3, 6, 9 and 18, so 18 has six factors and is composite. The pairs stop when the next candidate would repeat a factor already used. An odd number of factors would signal a perfect square, but 18 is not one.

                       **Example 2 - a perfect square and its prime factorization.** For 36, the pairs are 1 × 36, 2 × 18, 3 × 12, 4 × 9 and 6 × 6. The factor 6 repeats in the middle, so 36 is a perfect square, 6². Its factor list is 1, 2, 3, 4, 6, 9, 12, 18 and 36. Factoring further gives 36 = 2 × 2 × 3 × 3 = 2² × 3². The prime factorization multiplies back to 36 and uses only primes.

                       **Example 3 - testing a prime claim.** Is 97 prime? Its square root is between 9 and 10, so it is enough to test the primes 2, 3, 5 and 7. It is odd, so 2 does not divide it; its digit sum is 9 + 7 = 16, not a multiple of 3; it does not end in 0 or 5; and 7 × 13 = 91 while 7 × 14 = 98, so 7 does not divide it. No prime up to the square root divides 97, so 97 is prime. By contrast, 91 looks similar but 91 = 7 × 13, so 91 is composite.

                       **Example 4 - a ten-number factor audit.** The factor pairs are: 12 = 1×12, 2×6, 3×4; 17 = 1×17; 24 = 1×24, 2×12, 3×8, 4×6; 29 = 1×29; 36 = 1×36, 2×18, 3×12, 4×9, 6×6; 47 = 1×47; 49 = 1×49, 7×7; 51 = 1×51, 3×17; 60 = 1×60, 2×30, 3×20, 4×15, 5×12, 6×10; and 97 = 1×97. The primes are 17, 29, 47 and 97. The composites are 12, 24, 36, 49, 51 and 60. Factor counts confirm the classification: primes have exactly two factors, while each composite has at least three.

                       **Procedure.** Start with 1 and the number itself, then test factors in increasing order. Write each divisor with its partner, and stop when the pair meets or passes the square root. Apply divisibility tests for 2, 3 and 5; divide directly for other primes. Count the factors and classify: one factor means neither prime nor composite, exactly two means prime, and more than two means composite. For a composite, continue until every factor in the product is prime, then check by multiplying the prime factorization back to the original number."""
                   ),
                   terms=[
                       ("factor", "a number that divides another number with no remainder"),
                       ("factor pair", "two factors whose product is the given number, such as 6 and 7 for 42"),
                       ("product", "the result of multiplying factors"),
                       ("prime number", "a whole number greater than 1 with exactly two different factors, 1 and itself"),
                       ("composite number", "a whole number greater than 1 with more than two factors"),
                       ("prime factorization", "a product of prime factors equal to a composite number, such as 36 = 2² × 3²"),
                       ("divisible", "having remainder zero when divided by a given number"),
                       ("divisibility test", "a quick rule for checking whether one number divides another, such as the digit-sum test for 3"),
                       ("square root", "a number that, when multiplied by itself, gives the stated number"),
                       ("perfect square", "a number made by multiplying an integer by itself, such as 36 = 6²"),
                   ]),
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
                       "**Example 4 — diagnose an invalid rename.** A learner writes 1/2 = 4/5 because "
                       "1 + 3 = 4 and 2 + 3 = 5. Cross-multiply: 1 x 5 = 5 and 2 x 4 = 8, so the "
                       "fractions are not equal. Adding the same amount to both parts changes the "
                       "proportion; only multiplying or dividing both parts by the same non-zero "
                       "factor preserves the value. A correct rename is 1/2 = 3/6.\n\n"
                       "**The general test.** a/b = c/d exactly when a x d = b x c, provided b and d are "
                       "not zero. Use the cross product to check, and the common factor to explain."
                   ),
                   terms=[
                       ("equivalent fractions", "fractions that name the same value, related by multiplying or dividing numerator and denominator by the same non-zero number"),
                       ("numerator", "the number above the line, counting how many equal parts are taken"),
                       ("denominator", "the number below the line, naming how many equal parts the whole is divided into"),
                       ("simplest form", "the equivalent fraction whose numerator and denominator share no common factor greater than 1"),
                       ("cross-multiplication", "comparing a/b with c/d by checking a x d = b x c"),
                       ("common factor", "a number that divides two or more numbers with no remainder"),
                       ("greatest common divisor", "the largest common factor of two or more numbers, used to simplify a fraction in one step"),
                       ("non-zero denominator", "the condition that a fraction's denominator cannot be zero, because division by zero is undefined"),
                       ("proper fraction", "a fraction whose numerator is less than its denominator, so its value is between 0 and 1"),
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
                       "**Example 4 — borrow from the whole.** Subtract 3 1/4 - 1 5/6. Rename with "
                       "denominator 12: 3 3/12 - 1 10/12. The fractional parts cannot be subtracted "
                       "directly, so borrow one whole: 3 3/12 = 2 15/12. Then 2 15/12 - 1 10/12 = "
                       "1 5/12. Check by adding back: 1 5/12 + 1 10/12 = 2 15/12 = 3 1/4.\n\n"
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
                       ("improper fraction", "a fraction whose numerator is at least its denominator, such as 19/15"),
                       ("equivalent fractions", "fractions that name the same value and can be combined only after matching denominators"),
                       ("estimate", "a nearby value used to check whether an exact answer has the right magnitude"),
                       ("fraction bar", "the line in a/b that means division of a by b"),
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
                       "**Example 4 — a repeating decimal.** Write 5/6 as a decimal and a percent. "
                       "Dividing 5 by 6 gives 0.8333..., because the remainder 2 repeats. The block 3 "
                       "repeats forever, so write 0.8 with a bar over the 3, and 83 1/3%. Check: "
                       "(5/6) x 6 = 5; the decimal never terminates, so the bar is required.\n\n"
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
                       ("fraction", "a quotient written as a/b, where b is not zero"),
                       ("decimal place", "the position after the decimal point that names tenths, hundredths, thousandths and so on"),
                       ("bar notation", "a bar over the repeating block of digits in a decimal"),
                       ("rational number", "a number that can be written as a fraction of two integers with a nonzero denominator"),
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
                       "**Example 4 — part-to-part versus part-to-whole.** A paint mix uses 3 litres "
                       "of blue to 2 litres of yellow. The whole is 3 + 2 = 5 litres, so blue is 3/5 "
                       "of the mixture, while the blue-to-yellow ratio is 3:2. Check: yellow is 2/5, "
                       "and 3/5 + 2/5 = 1. The two answers describe different comparisons.\n\n"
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
                       ("part-to-part ratio", "a ratio comparing one part of a whole with another part, such as blue to yellow"),
                       ("part-to-whole ratio", "a ratio comparing one part with the total, such as blue to the full mixture"),
                       ("equivalent ratios", "ratios that describe the same relationship, related by multiplying or dividing both parts by the same nonzero factor"),
                       ("proportion", "an equation stating that two ratios are equal"),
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
                       "**Example 4 — test a table for proportionality.** A recipe uses 2 cups of "
                       "flour to 3 cups of milk. The rows (2,3), (4,6) and (6,10) look plausible, but "
                       "the ratios are 1.5, 1.5 and about 1.667. The last row breaks the proportion: "
                       "6 cups of flour need 6 x 1.5 = 9 cups of milk, not 10. Adding 4 to both "
                       "quantities would also fail. Check: 6/9 = 2/3.\n\n"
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
                       ("direct proportion", "a relationship in which both quantities are multiplied by the same factor"),
                       ("constant of proportionality", "the fixed ratio y/x in a direct proportion"),
                       ("additive change", "a change made by adding the same amount, which does not preserve a ratio"),
                       ("unit rate", "a rate expressed per one unit, useful for checking a scaled result"),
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
                       ("multiplier", "the factor 1 + r or 1 - r that applies a percent change in one multiplication"),
                       ("original amount", "the base value before a change; the denominator of percent change"),
                       ("final amount", "the value after a change, equal to the original multiplied by the growth factor"),
                       ("percentage point", "the arithmetic difference between two percentages, not a percent change of a percent"),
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
                   minutes=45, tags=["integers", "engine:b1_intaddsub", "engine:b1_intmul"],
                   why=(
                       "Signed numbers extend the number line to the left of zero. The sign records "
                       "direction as well as size: +5 and -5 are the same distance from zero in "
                       "opposite directions. Adding a positive number moves right; adding a negative "
                       "number moves left. Subtracting a number is adding its opposite, so subtracting "
                       "-3 moves right by 3. Multiplication and division combine two directions: the "
                       "product is positive when the signs agree and negative when they differ. This is "
                       "not a slogan to memorise. One model of (-4) x (-3) is removing four groups of "
                       "-3 from zero, which adds 12. A negative sign in front of a group, as in "
                       "-(-5), means take the opposite, so it becomes +5. Exponents are repeated "
                       "multiplication, which is why (-2)^2 = 4 but (-2)^3 = -8. Keep the scope of the "
                       "sign rule clear: it applies to multiplication and division, not to addition. "
                       "-5 + -3 is -8, while (-5) x (-3) is +15."
                   ),
                   example=(
                       "**Example 1 — add on the number line.** Start at -7 and add 3. Move three "
                       "units right: -7, -6, -5, -4. So -7 + 3 = -4. Check with the inverse: "
                       "-4 - 3 = -7.\n\n"
                       "**Example 2 — subtract a negative.** 2 - (-5). Subtracting -5 is the same as "
                       "adding its opposite, +5: 2 + 5 = 7. On the number line, the distance from -5 "
                       "to 2 is 7 units. Check by substitution: 7 + (-5) = 2.\n\n"
                       "**Example 3 — multiply two negatives.** (-4) x (-3) = 12. The factors have the "
                       "same sign, so the product is positive. Check by division: 12 / (-3) = -4, "
                       "which returns the other factor.\n\n"
                       "**Example 4 — exponents repeat multiplication.** (-2)^2 = (-2) x (-2) = 4, "
                       "while (-2)^3 = (-2) x (-2) x (-2) = -8. An even number of negative factors "
                       "gives a positive product; an odd number gives a negative product.\n\n"
                       "**The rules.** For addition, same signs add magnitudes and keep the sign; "
                       "different signs subtract the smaller magnitude from the larger and keep the "
                       "sign of the larger. For subtraction, add the opposite. For multiplication and "
                       "division, same signs give positive, different signs give negative. Zero is "
                       "neither positive nor negative, and division by zero is undefined. Check every "
                       "result by substituting it back or by using an inverse operation."
                   ),
                   terms=[
                       ("integer", "a whole number, its negative, or zero; no fractional or decimal part"),
                       ("opposite", "the number the same distance from zero on the other side of the number line, so that a + (-a) = 0"),
                       ("absolute value", "the distance of a number from zero, written |a| and never negative"),
                       ("sign", "whether a number is positive, negative or zero; the sign is part of the number's direction"),
                       ("sign rule", "for multiplication or division, same signs give a positive result and different signs give a negative result"),
                       ("additive inverse", "the opposite of a number; adding it gives zero"),
                       ("multiplicative inverse", "the reciprocal of a nonzero number; multiplying by it gives one"),
                       ("quotient", "the result of a division"),
                       ("zero pair", "two numbers such as 3 and -3 whose sum is zero"),
                   ]),
            lesson("MATH-L1-02", 2, "Order of Operations with Signs",
                   "Grouping, exponents, multiplication/division and addition/subtraction are ranked, not read left to right.",
                   "Evaluate six expressions with nested signs and identify the first wrong step in a worked example.",
                   "Six evaluations and one error diagnosis.",
                   minutes=45, tags=["order-of-operations", "engine:b1_orderops"],
                   why=(
                       "Order of operations is a shared convention that makes one expression mean one "
                       "thing. Grouping symbols come first, then exponents, then multiplication and "
                       "division from left to right, then addition and subtraction from left to right. "
                       "Multiplication and division share a rank; so do addition and subtraction. In "
                       "8 / 4 x 2, dividing first gives 2 x 2 = 4, while multiplying first gives "
                       "8 / 8 = 1, a different value. Signs create two traps. A minus sign can mean "
                       "subtraction, as in 5 - 3, or the opposite of a number, as in -3. An exponent "
                       "attaches to its base: (-3)^2 = 9 because the negative base is grouped, while "
                       "-3^2 = -(3^2) = -9 because the exponent applies to 3 before the unary minus. "
                       "Parentheses mark that boundary. Work from the innermost group outward, rewrite "
                       "one operation per line, and keep each sign attached to its number. A final "
                       "answer without a trace is hard to diagnose; the first incorrect step is the "
                       "useful error."
                   ),
                   example=(
                       "**Example 1 — multiplication before addition.** Evaluate -3 + 4 x (-2). "
                       "Multiply first: 4 x (-2) = -8. Then add: -3 + (-8) = -11. A common error is "
                       "to add -3 and 4 first, getting 1 x (-2) = -2; that changes the expression.\n\n"
                       "**Example 2 — exponent before subtraction.** Evaluate (-2)^3 - 3 x (-4). The "
                       "exponent gives (-2)^3 = -8. The product is 3 x (-4) = -12. Subtract: "
                       "-8 - (-12) = -8 + 12 = 4. Check by reversing the subtraction: "
                       "4 + 3 x (-4) = 4 - 12 = -8.\n\n"
                       "**Example 3 — innermost group first.** Evaluate -2 x (3 - (-5)). The "
                       "parentheses contain 3 - (-5) = 3 + 5 = 8. Then multiply: -2 x 8 = -16. Check "
                       "by dividing: -16 / (-2) = 8.\n\n"
                       "**Example 4 — the exponent's base.** Evaluate -3^2 + 4. There are no "
                       "parentheses around -3, so the exponent applies to 3 first: 3^2 = 9. Then apply "
                       "the unary minus: -9 + 4 = -5. By contrast, (-3)^2 + 4 = 9 + 4 = 13. The "
                       "parentheses change the base.\n\n"
                       "**The procedure.** Scan for the innermost grouping symbols and evaluate inside "
                       "them. Evaluate powers next, then multiplication and division left to right, then "
                       "addition and subtraction left to right. Rewrite the expression after each step. "
                       "Check by substituting the result back into the previous line, and diagnose an "
                       "error at the first step where the values diverge."
                   ),
                   terms=[
                       ("order of operations", "the agreed ranking of grouping, exponents, multiplication/division and addition/subtraction"),
                       ("grouping symbols", "parentheses or brackets that mark a sub-expression to evaluate first"),
                       ("exponent", "a superscript that records repeated multiplication; in 3^2 the exponent is 2"),
                       ("base", "the number or grouped expression that an exponent applies to"),
                       ("unary minus", "a minus that means 'the opposite of' rather than subtraction, as in -3 or -(-5)"),
                       ("left-to-right rule", "when operations share a rank, evaluate them in the order written"),
                       ("nested grouping", "grouping symbols inside other grouping symbols, evaluated from the innermost outward"),
                       ("negative base", "a base enclosed with its minus sign, as in (-3)^2, so the exponent applies to the negative number"),
                       ("evaluate", "replace an expression with its single numerical value"),
                       ("expression", "a combination of numbers, operations and grouping symbols without an equals sign"),
                   ]),
            lesson("MATH-L1-02", 3, "Expressions and Substitution",
                   "An expression is a structure; substitution is only valid if every occurrence of the variable is replaced.",
                   "Translate four phrases, simplify two expressions and evaluate one at three values.",
                   "Four translations, two simplified expressions and an evaluation table.",
                   minutes=45, tags=["expressions", "engine:b1_evaluate"],
                   why=(
                       "An expression is a recipe, not an answer. 3x + 5 says multiply x by 3, then "
                       "add 5. The variable is a placeholder; substituting means replacing every "
                       "occurrence with the same value and preserving the operations. If x = 4, "
                       "3x + 5 = 17; if x = -2, 3(-2) + 5 = -1. Parentheses matter when the value is "
                       "negative: 3x with x = -2 is 3(-2), not 3 - 2. Simplifying combines like terms, "
                       "which have the same variable and exponent. 4x + 3 - 2x + 7 becomes 2x + 10, "
                       "but 3x + 5 cannot become 8x because 5 is not an x-term. Substitution is also a "
                       "check: a simplified expression must produce the same value as the original for "
                       "every substituted value. Evaluate inside grouping first, then exponents, then "
                       "multiplication and division, then addition and subtraction, keeping each sign "
                       "attached to its term."
                   ),
                   example=(
                       "**Example 1 — substitute a negative value.** Evaluate 3x + 5 at x = -2. "
                       "Replace x with (-2): 3(-2) + 5 = -6 + 5 = -1. The parentheses keep the "
                       "multiplication visible; writing 3 - 2 would subtract instead of multiply and "
                       "produce 1.\n\n"
                       "**Example 2 — combine like terms.** Simplify 4x + 3 - 2x + 7. The x-terms "
                       "are 4x and -2x, giving 2x; the constants are 3 + 7 = 10, so the result is "
                       "2x + 10. Check at x = 2: the original gives 8 + 3 - 4 + 7 = 14, and the "
                       "simplified form gives 4 + 10 = 14.\n\n"
                       "**Example 3 — evaluate a grouped expression.** Evaluate 2(x - 3)^2 at x = 1. "
                       "Inside the parentheses: 1 - 3 = -2. Square: (-2)^2 = 4. Multiply: 2 x 4 = 8. "
                       "Check by expanding: 2(x^2 - 6x + 9) = 2x^2 - 12x + 18, which at x = 1 gives "
                       "2 - 12 + 18 = 8.\n\n"
                       "**Example 4 — translate the structure.** 'Five less than three times a number "
                       "n' is 3n - 5, not 5 - 3n; the order follows the phrase. 'The sum of n and "
                       "four, doubled' is 2(n + 4), not 2n + 4. At n = -1, 3n - 5 = -8, while "
                       "2(n + 4) = 6. Parentheses encode which operation happens first.\n\n"
                       "**The procedure.** Name the variable. Replace every occurrence with the same "
                       "value in parentheses. Evaluate grouping, exponents, multiplication and division, "
                       "then addition and subtraction. To simplify, combine only like terms and keep "
                       "the rest. Check by substituting one value into both the original and simplified "
                       "forms; they must agree."
                   ),
                   terms=[
                       ("variable", "a letter or symbol standing for a number that may change"),
                       ("expression", "a combination of numbers, variables and operations without an equals sign"),
                       ("term", "a part of an expression separated by plus or minus signs"),
                       ("coefficient", "the number multiplying a variable in a term, such as 3 in 3x"),
                       ("like terms", "terms with the same variable and exponent; only their coefficients combine"),
                       ("substitution", "replacing a variable with a value, using parentheses when the value is negative or grouped"),
                       ("distributive property", "a(b + c) = ab + ac, used to remove a bracket before collecting terms"),
                       ("constant term", "a term with no variable, such as 7 in 2x + 7"),
                       ("evaluate", "substitute given values and compute the expression's single value"),
                       ("algebraic expression", "an expression containing at least one variable"),
                   ]),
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
                   minutes=45, tags=["equations", "engine:b1_onestep", "engine:b2_twostep"],
                   why=(
                       "An equation is a balance: the two sides have the same value. Solving means "
                       "isolating the variable by undoing operations in reverse order. In 2x + 5 = 17, "
                       "x is multiplied by 2, then 5 is added. Undo the addition first: subtract 5 from "
                       "both sides, leaving 2x = 12. Then undo the multiplication: divide both sides by "
                       "2, giving x = 6. Dividing by 2 first is not wrong as an equation move, but it "
                       "leaves x + 2.5 = 8.5 and more work; subtracting 5 from only one side breaks the "
                       "balance entirely. Apply each inverse operation to the whole side, not just the "
                       "term beside x. For a negative coefficient, keep the sign attached: in "
                       "-3x + 4 = 13, subtract 4 to get -3x = 9, then divide by -3 to get x = -3. "
                       "Substitute the value into the original equation as a check: "
                       "-3(-3) + 4 = 13. A solution is a value that makes the equation true; the check "
                       "is part of the solution, not decoration."
                   ),
                   example=(
                       "**Example 1 — one step.** Solve x + 7 = 12. The inverse of adding 7 is "
                       "subtracting 7. Subtract 7 from both sides: x = 5. Check: 5 + 7 = 12.\n\n"
                       "**Example 2 — two steps.** Solve 2x + 5 = 17. Subtraction undoes the addition: "
                       "2x = 12. Division undoes the multiplication: x = 6. Check: 2(6) + 5 = 17. "
                       "Dividing first would give x + 2.5 = 8.5; subtracting 2.5 then gives the same "
                       "x = 6, but the route is longer.\n\n"
                       "**Example 3 — a negative coefficient.** Solve -3x + 4 = 13. Subtract 4 from "
                       "both sides: -3x = 9. Divide both sides by -3: x = -3. Check: "
                       "-3(-3) + 4 = 9 + 4 = 13. The negative sign belongs to the coefficient, so it "
                       "must be divided as well, not dropped.\n\n"
                       "**Example 4 — undoing division.** Solve x/4 - 2 = 3. Add 2 to both sides: "
                       "x/4 = 5. Multiply both sides by 4: x = 20. Check: 20/4 - 2 = 5 - 2 = 3.\n\n"
                       "**The procedure.** List the operations applied to the variable. Undo them in "
                       "reverse order, applying each inverse to both entire sides. Keep the equation "
                       "balanced after every line. Substitute the result into the original equation and "
                       "state whether it makes the equation true. If the check fails, find the first line "
                       "where the two sides stopped being equal."
                   ),
                   terms=[
                       ("equation", "a statement that two expressions have the same value"),
                       ("solution", "a value of the variable that makes the equation true"),
                       ("inverse operation", "the operation that undoes another, such as subtraction for addition or division for multiplication"),
                       ("isolate the variable", "use inverse operations to leave the variable alone on one side of the equation"),
                       ("balance", "the requirement that every operation be applied to both entire sides of an equation"),
                       ("coefficient", "the number multiplying the variable, including its sign"),
                       ("one-step equation", "an equation solvable by a single inverse operation"),
                       ("two-step equation", "an equation requiring two inverse operations, usually undoing addition or subtraction before multiplication or division"),
                       ("equivalent equations", "equations with exactly the same solution set, produced by valid operations on both sides"),
                       ("linear equation", "an equation in which the variable appears to the first power and no variable is multiplied by another"),
                   ]),
            lesson("MATH-L1-03", 2, "Variables on Both Sides",
                   "Collecting variables on one side is a choice that should reduce the number of terms, not increase it.",
                   "Solve four equations with variables on both sides and compare two solution routes.",
                   "Four solutions and a route-comparison note.",
                   minutes=50, tags=["equations", "engine:b2_bothsides"],
                   why=(
                       "An equation can contain the unknown in both expressions. Collecting the variable "
                       "terms on one side turns it into a one- or two-step equation. In "
                       "5x - 3 = 2x + 9, subtract 2x from both sides: 3x - 3 = 9. Then add 3 and divide "
                       "by 3 to get x = 4. Subtracting 5x instead is also valid: -3 = -3x + 9, so "
                       "-12 = -3x and x = 4. Both routes preserve equality; subtracting 2x leaves a "
                       "positive coefficient and fewer sign changes. The goal is not to move every term, "
                       "but to collect: for an equation with one solution, only one variable term should "
                       "remain after the variable step. If the variable terms cancel, the result is a "
                       "statement about constants. A false statement such as 2 = 7 means no solution; a "
                       "true statement such as 6 = 6 means every real number works. Expand any bracket "
                       "containing the variable before collecting, and check the result in the original "
                       "equation, because a simplified line can hide a sign error."
                   ),
                   example=(
                       "**Example 1 — collect to the side with the smaller coefficient.** Solve "
                       "5x - 3 = 2x + 9. Subtract 2x from both sides: 5x - 2x - 3 = 9, so "
                       "3x - 3 = 9. Add 3: 3x = 12. Divide by 3: x = 4. Check both sides of the "
                       "original: 5(4) - 3 = 17 and 2(4) + 9 = 17. Subtracting 5x instead gives "
                       "-3 = -3x + 9, then -12 = -3x, then x = 4. It is valid, but it leaves a negative "
                       "coefficient and more sign-sensitive arithmetic. Choosing the move that leaves a "
                       "positive coefficient is a convenience, not a rule.\n\n"
                       "**Example 2 — compare two routes.** Solve 2x + 7 = 5x - 8. Route A subtracts "
                       "2x: 7 = 3x - 8, then 15 = 3x, so x = 5. Route B subtracts 5x: "
                       "-3x + 7 = -8, then -3x = -15, so x = 5. Check: 2(5) + 7 = 17 and "
                       "5(5) - 8 = 17. Both routes are valid. Route A avoids a negative coefficient; "
                       "Route B requires dividing by -3. A route-comparison note should name the "
                       "operation applied to both sides and say why one route was chosen.\n\n"
                       "**Example 3 — expand before collecting.** Solve 4(x - 1) = x + 11. Expand the "
                       "left side: 4x - 4 = x + 11. Subtract x: 3x - 4 = 11. Add 4: 3x = 15. Divide by "
                       "3: x = 5. Check: 4(5 - 1) = 16 and 5 + 11 = 16. The bracket must be expanded "
                       "before collecting because the x inside is multiplied by 4, not merely added.\n\n"
                       "**Example 4 — when the variables cancel.** Solve 3x + 2 = 3x + 7. Subtract 3x "
                       "from both sides: 2 = 7. This is false for every x, so the equation has no "
                       "solution. Now solve 2(x + 3) = 2x + 6. Expand: 2x + 6 = 2x + 6. Subtract 2x: "
                       "6 = 6. This is true for every real number, so the equation is an identity and every "
                       "real number is a solution. The two cases look similar after collecting, but the "
                       "constant statement decides: false means no solution; true means every value "
                       "works. Do not write x = 2 = 7 or x = 6 = 6.\n\n"
                       "**The procedure.** Expand grouping. Subtract or add a variable term on both sides, "
                       "preferably the move that leaves a positive coefficient. Move constants, then divide "
                       "by the remaining coefficient. Check in the original equation. If the variable "
                       "disappears, classify the constant statement instead of forcing a value for x."
                   ),
                   terms=[
                       ("variable term", "a term containing the unknown, such as 5x or -2x"),
                       ("collect", "combine like terms so the variable appears in as few terms as possible"),
                       ("expand", "multiply out a bracket before collecting terms"),
                       ("identity", "an equation that is true for every value of the variable"),
                       ("contradiction", "an equation that is true for no value of the variable"),
                       ("solution set", "the collection of all values that make an equation true"),
                       ("coefficient", "the number multiplying a variable in a term, including its sign"),
                       ("like terms", "terms with the same variable and exponent; only their coefficients combine"),
                       ("linear equation", "an equation in which the variable appears to the first power"),
                       ("equivalent equations", "equations with exactly the same solution set"),
                   ]),
            lesson("MATH-L1-03", 3, "From Words to Equations",
                   "A word problem becomes tractable when the unknown is named and the relationship is written before solving.",
                   "Write and solve three word problems, including one with a boundary condition.",
                   "Three equations, their solutions and a check in the original context.",
                   minutes=50, tags=["word-problems", "modelling"],
                   why=(
                       "Word problems are hard because the relationship is in prose, not because the "
                       "arithmetic is harder. Name the unknown with a symbol and units: let m be miles. "
                       "Translate each phrase into an expression. A fixed charge plus a per-unit charge "
                       "becomes 3.50 + 1.25m. The sentence 'the ride cost $16' supplies the equals sign. "
                       "Once written, solve and check in context: a solution outside the domain (a "
                       "negative length, more guests than seats, a fractional ticket) is not a valid "
                       "answer. Define variables before writing equations, and state units. If two "
                       "quantities are compared, one equation can set them equal. Translate 'is', "
                       "'costs' and 'totals' to '='; 'per' often signals multiplication; 'more than' "
                       "signals addition; 'twice' signals multiplication. Avoid translating word order "
                       "literally: '3 more than twice w' is 2w + 3, not 2(w + 3). A boundary condition "
                       "is not optional; it decides whether the algebra's number answers the question."
                   ),
                   example=(
                       "**Example 1 — fixed charge plus rate.** A taxi charges $3.50 plus $1.25 per mile. "
                       "A ride costs $16.00. Let m be the distance in miles, with m >= 0. The fare is "
                       "3.50 + 1.25m, and the total supplies the equation 3.50 + 1.25m = 16.00. Subtract "
                       "3.50: 1.25m = 12.50. Divide by 1.25: m = 10. Check: "
                       "3.50 + 1.25(10) = 16.00. The ride was 10 miles; the units match and m is "
                       "nonnegative.\n\n"
                       "**Example 2 — set two plans equal.** Plan A costs $18 per month plus $2 per class. "
                       "Plan B costs $30 per month plus $1 per class. Let c be the number of classes. "
                       "The costs are 18 + 2c and 30 + c. Set them equal: 18 + 2c = 30 + c. Subtract c: "
                       "18 + c = 30, so c = 12. Check: 18 + 2(12) = 42 and 30 + 12 = 42. At 12 classes "
                       "both plans cost $42. The equation finds the boundary between the plans, not "
                       "automatically the better plan: below 12 classes Plan A is cheaper, above 12 Plan B "
                       "is cheaper.\n\n"
                       "**Example 3 — translate a geometry relationship.** A rectangle is 3 cm longer than "
                       "twice its width. Its perimeter is 36 cm. Let w be the width in centimetres; then "
                       "the length is 2w + 3. Perimeter gives 2(w + 2w + 3) = 36. Simplify: "
                       "2(3w + 3) = 36, then 6w + 6 = 36, then 6w = 30, so w = 5. The length is "
                       "2(5) + 3 = 13 cm. Check: 2(5 + 13) = 36. The domain requires w > 0, and 5 is "
                       "valid.\n\n"
                       "**Example 4 — a boundary condition changes the answer.** A hall charges a fixed "
                       "$150 plus $8 per guest. The budget is $350, but the room holds at most 20 guests. "
                       "Let g be the number of guests. The budget equation is 150 + 8g = 350, so 8g = 200 "
                       "and g = 25. Algebra gives 25, but the capacity boundary is g <= 20, so 25 is "
                       "outside the domain. At capacity, 150 + 8(20) = 310, which is within budget. The "
                       "greatest feasible number is 20 guests. The equation answered a different question: "
                       "how many guests would use the entire budget.\n\n"
                       "**The procedure.** Write what the variable means, including units and any obvious "
                       "boundary. Translate each quantity into an expression, then use the relationship to "
                       "write an equation. Solve it. Check the arithmetic in the original equation, then "
                       "check the result against the units and the boundary. If the value is outside the "
                       "domain, state why it is rejected and answer the question that was actually asked."
                   ),
                   terms=[
                       ("unknown", "the quantity a problem asks you to find"),
                       ("variable definition", "a symbol together with the quantity, units and allowed values it represents"),
                       ("translate", "convert a phrase or relationship into an algebraic expression or equation"),
                       ("fixed charge", "an amount paid once, independent of the quantity purchased"),
                       ("boundary condition", "a limit from the situation that a solution must satisfy"),
                       ("domain", "the set of values the variable may take in the context of the problem"),
                       ("variable", "a symbol standing for a quantity that may change"),
                       ("coefficient", "the number multiplying a variable in a term"),
                       ("per-unit rate", "the cost or amount for one unit, such as dollars per mile"),
                       ("linear equation", "an equation in which the variable appears to the first power"),
                   ]),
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
                   minutes=40, tags=["coordinates", "engine:c2_distance"],
                   why=(
                       "A point on a plane needs two independent pieces of information: horizontal "
                       "position and vertical position. The ordered pair (3, -2) means x = 3 and "
                       "y = -2; (-2, 3) is a different point. The first coordinate moves along the "
                       "x-axis, right for positive and left for negative. The second moves along the "
                       "y-axis, up for positive and down for negative. The axes are not quadrants: the "
                       "four quadrants are the regions between them, numbered counterclockwise from the "
                       "upper right. Their sign patterns are I (+, +), II (-, +), III (-, -) and "
                       "IV (+, -). A point on an axis belongs to no quadrant. Reflections flip one "
                       "sign: across the x-axis the y-coordinate changes sign, across the y-axis the "
                       "x-coordinate changes sign, and through the origin both change. Distance along a "
                       "horizontal or vertical line is the absolute difference between the coordinates, "
                       "not the signed difference. Coordinates are a language; reversing the pair "
                       "changes the location."
                   ),
                   example=(
                       "**Example 1 — read eight points.** Start at the origin (0, 0). Move right or "
                       "left by the x-coordinate, then up or down by the y-coordinate.\n\n"
                       "| Point | Quadrant or axis |\n|---|---|\n"
                       "| (3, 2) | I |\n"
                       "| (-3, 2) | II |\n"
                       "| (-3, -2) | III |\n"
                       "| (3, -2) | IV |\n"
                       "| (5, 0) | x-axis |\n"
                       "| (0, -4) | y-axis |\n"
                       "| (-2, 5) | II |\n"
                       "| (4, -3) | IV |\n\n"
                       "The four symmetric points make the sign pattern visible. The points (5, 0) and "
                       "(0, -4) lie on axes, so they are not in a quadrant.\n\n"
                       "**Example 2 — reflect one point three ways.** Reflect (3, -2) across the x-axis: "
                       "the horizontal position stays, the vertical sign flips, giving (3, 2). Reflect "
                       "across the y-axis: the vertical position stays, the horizontal sign flips, giving "
                       "(-3, -2). Reflect through the origin: both signs flip, giving (-3, 2). The "
                       "reflected point is the same distance from the axis, on the opposite side.\n\n"
                       "**Example 3 — distance on a row or column.** Find the distance between "
                       "(-2, 1) and (4, 1). Both points have y = 1, so the segment is horizontal. The "
                       "horizontal difference is 4 - (-2) = 6, and the distance is |6| = 6 units. For "
                       "(1, -3) and (1, 2), the x-coordinates match, the vertical difference is "
                       "2 - (-3) = 5, and the distance is 5 units. Subtract in either order and take the "
                       "absolute value.\n\n"
                       "**Example 4 — a diagonal preview.** The distance from (0, 0) to (3, 4) is not "
                       "3 + 4 = 7. The horizontal and vertical moves form a right triangle with legs 3 "
                       "and 4. Using a^2 + b^2 = c^2: 3^2 + 4^2 = 9 + 16 = 25, so c = 5. The distance "
                       "is 5 units. Axis-aligned distance is a single subtraction; diagonal distance needs "
                       "the two legs and the Pythagorean relationship.\n\n"
                       "**The procedure.** Begin at the origin. Move by the x-coordinate, then the "
                       "y-coordinate. Label the point with its ordered pair and classify it by signs. For "
                       "a reflection, change the sign of the coordinate belonging to the axis being "
                       "crossed; for the origin, change both. For distance, subtract the coordinates that "
                       "vary and take the absolute value. Check the plot: the point must sit in the region "
                       "implied by its signs."
                   ),
                   terms=[
                       ("ordered pair", "two coordinates written in a fixed order, (x, y), locating one point"),
                       ("x-coordinate", "the first number in an ordered pair; positive is right, negative is left"),
                       ("y-coordinate", "the second number in an ordered pair; positive is up, negative is down"),
                       ("origin", "the point (0, 0) where the axes meet"),
                       ("quadrant", "one of the four regions between the axes, numbered I to IV counterclockwise from the upper right"),
                       ("reflection", "a flip across an axis or through the origin that changes the sign of one or both coordinates"),
                       ("x-axis", "the horizontal number line in the coordinate plane"),
                       ("y-axis", "the vertical number line in the coordinate plane"),
                       ("coordinates", "the ordered pair of numbers locating a point"),
                       ("distance", "the non-negative length between two points"),
                   ]),
            lesson("MATH-L1-04", 2, "Slope and Intercept",
                   "Slope is a rate of change; the intercept is the value when the input is zero.",
                   "Calculate slope from two points and from a table, then identify the intercept.",
                   "A slope table and one contextual interpretation.",
                   minutes=45, tags=["linear", "engine:c2_slope"],
                   why=(
                       "Slope measures how much the output changes per one-unit change in the input. "
                       "It is a rate, not just a number. From (1, 3) to (4, 9), y rises 6 while x runs "
                       "3, so the slope is 6/3 = 2: the output increases by 2 for each additional unit "
                       "of input. Subtract the coordinates in the same order. Reversing both "
                       "differences leaves the slope unchanged, but reversing only one changes its "
                       "sign. A line that falls from left to right has negative slope; a horizontal "
                       "line has slope 0; a vertical line has undefined slope because the run is zero. "
                       "The y-intercept is the output when the input is zero. In y = mx + b, b is that "
                       "starting value and (0, b) is where the graph crosses the y-axis. In context, "
                       "slope carries units of output per input and the intercept carries output units. "
                       "A linear model claims the rate stays constant; if the rate changes, a line can "
                       "only be a local approximation."
                   ),
                   example=(
                       "**Example 1 — slope from two points.** Find the slope and y-intercept of the "
                       "line through (1, 3) and (4, 9). Use m = (y2 - y1)/(x2 - x1): "
                       "(9 - 3)/(4 - 1) = 6/3 = 2. The rise is 6 and the run is 3. Substitute "
                       "(1, 3) into y = mx + b: 3 = 2(1) + b, so b = 1. The equation is y = 2x + 1. "
                       "Check the other point: 2(4) + 1 = 9. Reversing both differences gives "
                       "(3 - 9)/(1 - 4) = -6/-3 = 2, the same slope; reversing only one would give -2.\n\n"
                       "**Example 2 — slope from a table.** The table gives x = 0, 2, 4, 6 and "
                       "y = 5, 9, 13, 17. Each increase of 2 in x produces an increase of 4 in y, so "
                       "m = 4/2 = 2. At x = 0, y = 5, so the y-intercept is 5. The equation is "
                       "y = 2x + 5. Check x = 6: 2(6) + 5 = 17. Constant first differences are the "
                       "table's evidence for a constant rate.\n\n"
                       "**Example 3 — interpret both parameters.** A delivery van has value "
                       "V = 24,000 - 3,000t after t years. The slope is -3,000 dollars per year: the "
                       "van loses $3,000 of value each year. The intercept is 24,000 dollars, the value "
                       "when t = 0, or the value when new. After 4 years, V = 24,000 - 12,000 = 12,000. "
                       "The negative sign is part of the rate and must be interpreted, not dropped.\n\n"
                       "**Example 4 — horizontal and vertical lines.** The line y = 3 has slope 0: y does "
                       "not change as x changes, and the y-intercept is 3. The line x = 2 is vertical: "
                       "its run is 0, so its slope is undefined. It has no y-intercept because it never "
                       "crosses the y-axis, and it cannot be written as y = mx + b. 'No slope' is not "
                       "the same as 'slope 0'.\n\n"
                       "**The procedure.** Identify two points or two rows with constant spacing. "
                       "Subtract y-values and x-values in the same order, then divide rise by run. Check "
                       "the sign against the graph. Find b by substituting one point into y = mx + b. "
                       "State the equation, then attach units to m and b in context. If the run is zero, "
                       "stop: the slope is undefined, not infinite in ordinary arithmetic."
                   ),
                   terms=[
                       ("slope", "the change in output divided by the change in input between two points"),
                       ("rise", "the vertical change between two points"),
                       ("run", "the horizontal change between two points"),
                       ("y-intercept", "the output value when the input is zero; the point (0, b) on a graph"),
                       ("slope-intercept form", "the equation y = mx + b, where m is the slope and b is the y-intercept"),
                       ("rate of change", "how one quantity changes per unit change in another"),
                       ("x-intercept", "the input where a graph crosses the x-axis, found by setting y = 0"),
                       ("linear equation", "an equation whose graph is a straight line"),
                       ("zero slope", "the slope of a horizontal line, where the output does not change"),
                       ("undefined slope", "the slope of a vertical line, where the run is zero"),
                   ]),
            lesson("MATH-L1-04", 3, "Linear Models",
                   "A linear model is a claim that the rate of change is approximately constant over the modelled range.",
                   "Fit a line to four points, write the equation and state one reason the model may fail outside the data.",
                   "A plot, equation and scope limitation.",
                   minutes=50, tags=["modelling", "linear"],
                   why=(
                       "A linear model is not the data; it is a claim that the output changes at an "
                       "approximately constant rate over a stated range. Four points may be close to a "
                       "line without lying on it; a fitted line summarizes the trend and need not pass "
                       "through every point. Its slope estimates change per input unit, and its intercept "
                       "estimates the output at input zero. A residual, actual minus predicted, measures "
                       "the vertical miss. Small, patternless residuals support the model; growing or "
                       "curved residuals suggest the linear claim is wrong. Interpolation stays inside "
                       "the observed range. Extrapolation goes beyond it and assumes the same rate "
                       "continues, which is often the weakest claim. State the range and one failure "
                       "mode. A model can be useful inside its scope and false outside it."
                   ),
                   example=(
                       "**Example 1 — fit four points.** A plant is 3.0 cm at week 0, 5.1 cm at "
                       "week 1, 7.0 cm at week 2 and 8.8 cm at week 3. A line through (0, 3) and "
                       "(2, 7) has m = (7 - 3)/(2 - 0) = 2 cm per week and b = 3 cm, so "
                       "h = 2w + 3. Its predictions are 3, 5, 7 and 9 cm. This is one reasonable "
                       "line, not a uniquely correct one.\n\n"
                       "**Example 2 — interpret.** The slope is 2 cm per week: about 2 cm of growth "
                       "each week. The intercept is 3 cm: the height at week 0, not the growth. At "
                       "week 1.5, h = 2(1.5) + 3 = 6 cm. Because 1.5 is inside 0 to 3, this is "
                       "interpolation.\n\n"
                       "**Example 3 — residuals.** Actual minus predicted gives 0, +0.1, 0 and "
                       "-0.2 cm. The largest absolute miss is 0.2 cm; the residuals are small and "
                       "show no clear curve, so the line is plausible inside the observed range. No "
                       "line passes through all four points because they are not exactly collinear.\n\n"
                       "**Example 4 — scope.** At week 10 the model predicts 23 cm, but the data stop "
                       "at week 3. This is extrapolation. It assumes the same growth continues; growth "
                       "may slow as the plant matures, the pot may limit roots, or the season may "
                       "change. The scope is 0 <= w <= 3, and 23 cm is a hypothesis, not a "
                       "measurement.\n\n"
                       "**Procedure.** Plot the points and test whether a straight trend is "
                       "plausible. Choose a line, compute slope and intercept, and write the equation "
                       "with units. Compute residuals and look for a pattern. State the observed "
                       "range, classify estimates as interpolation or extrapolation, and name one "
                       "reason the rate may change outside that range."
                   ),
                   terms=[
                       ("linear model", "a claim that an output changes at an approximately constant rate over a stated range"),
                       ("fitted line", "a line chosen to summarize a trend, not necessarily passing through the data points"),
                       ("residual", "the actual output minus the output predicted by the model"),
                       ("interpolation", "an estimate inside the observed range of the input"),
                       ("extrapolation", "an estimate outside the observed range of the input"),
                       ("scope", "the range of inputs over which a model is claimed to be useful"),
                       ("slope", "the change in output per one-unit change in input"),
                       ("intercept", "the output value when the input is zero"),
                       ("trend", "the overall direction of a data relationship, which a fitted line summarises"),
                   ]),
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
                   minutes=50, tags=["measurement", "engine:c1_rectperim", "engine:c1_rectarea"],
                   why=(
                       "Perimeter, area and volume answer different questions. Perimeter is the "
                       "one-dimensional distance around a boundary and is measured in centimetres or "
                       "metres. Area covers a two-dimensional region and is measured in square units. "
                       "Volume fills three dimensions and is measured in cubic units. A number without "
                       "a unit is not a complete measurement. For a rectangle, P = 2(l + w) and "
                       "A = lw. For a triangle, A = 1/2 bh, where the base and height are "
                       "perpendicular; the base and height do not determine the perimeter because the "
                       "side lengths are still unknown. For a rectangular prism, V = lwh, which is "
                       "also base area times height. Convert every length to the same unit before "
                       "multiplying. A length conversion is squared in an area and cubed in a volume: "
                       "1 m = 100 cm, so 1 m^2 = 10,000 cm^2 and 1 m^3 = 1,000,000 cm^3. Dimensions "
                       "provide a check: adding lengths keeps a length, multiplying two lengths gives "
                       "a square measure, and multiplying three gives a cubic measure."
                   ),
                   example=(
                       "**Example 1 - rectangle.** A rectangle is 8 cm by 5 cm. Perimeter: "
                       "P = 2(8 + 5) = 26 cm. Area: A = 8 x 5 = 40 cm^2. The perimeter is a length; "
                       "the area is a square measure. Doubling the side lengths would double the "
                       "perimeter but multiply the area by four, not two.\n\n"
                       "**Example 2 - triangle.** A triangle has base 12 cm and perpendicular height "
                       "7 cm. Area: A = 1/2 x 12 x 7 = 42 cm^2. The perimeter cannot be found from "
                       "the base and height alone: the two slanted side lengths are missing. Base and "
                       "height determine area, not boundary length.\n\n"
                       "**Example 3 - rectangular prism.** A box is 6 cm by 4 cm by 3 cm. Its base "
                       "area is 6 x 4 = 24 cm^2; multiplying by the height gives V = 24 x 3 = 72 cm^3, "
                       "the same as 6 x 4 x 3. The answer is cubic because three lengths are "
                       "multiplied.\n\n"
                       "**Example 4 - convert before multiplying.** A rectangle is 1.2 m by 50 cm. "
                       "Convert 50 cm to 0.5 m. Then P = 2(1.2 + 0.5) = 3.4 m and "
                       "A = 1.2 x 0.5 = 0.6 m^2. In centimetres the sides are 120 cm and 50 cm, so "
                       "A = 6,000 cm^2; 0.6 m^2 x 10,000 = 6,000 cm^2, which agrees. Mixing metres "
                       "and centimetres without converting would produce a meaningless number.\n\n"
                       "**Procedure.** Name the figure and the quantity requested. Convert all lengths "
                       "to one unit. Choose the formula and verify that its dimensions match the "
                       "answer: boundary -> length, covering -> square, filling -> cubic. Compute, "
                       "attach the unit, and check the magnitude against an estimate."
                   ),
                   terms=[
                       ("perimeter", "the one-dimensional distance around a closed boundary"),
                       ("area", "the two-dimensional amount of surface inside a boundary, measured in square units"),
                       ("volume", "the three-dimensional space inside a solid, measured in cubic units"),
                       ("square unit", "the area of a square with one unit on each side, such as cm^2"),
                       ("cubic unit", "the volume of a cube with one unit on each edge, such as cm^3"),
                       ("rectangular prism", "a box with six rectangular faces, with volume lwh"),
                       ("dimensions", "the lengths that describe a figure, such as length, width and height"),
                       ("unit conversion", "rewriting a measurement in a different unit without changing its value"),
                       ("perpendicular height", "the height meeting a base at a right angle, used in area formulas"),
                   ]),
            lesson("MATH-L2-01", 2, "Angles and Polygons",
                   "Angle relationships are constraints; a diagram that violates them cannot be to scale.",
                   "Find missing angles in two polygons and one parallel-line diagram.",
                   "Three diagrams with the angle relationship named at each step.",
                   minutes=50, tags=["geometry", "engine:c1_triangle_angle"],
                   why=(
                       "Angle relationships are constraints, not suggestions. Angles on a straight "
                       "line total 180 degrees, angles around a point total 360 degrees, and a "
                       "triangle's interior angles total 180 degrees. A polygon with n sides can be "
                       "split into n - 2 triangles from one vertex, so its interior angles total "
                       "(n - 2) x 180 degrees; a quadrilateral is the n = 4 case, with 360 degrees. "
                       "If supplied angles violate these totals, no such figure exists, and no drawing "
                       "can rescue it. Parallel lines cut by a transversal create equal corresponding "
                       "and alternate interior angles, while co-interior angles on the same side total "
                       "180 degrees. A regular polygon has equal sides and equal interior angles, so "
                       "divide the total by n. A diagram is an illustration, not a measurement: never "
                       "infer an angle from how it looks, and never assume lines are parallel unless "
                       "the problem states it. Mark the relationship at each step."
                   ),
                   example=(
                       "**Example 1 - triangle.** A triangle has interior angles 48 degrees and "
                       "63 degrees. The known total is 48 + 63 = 111 degrees. Since the interior "
                       "angles total 180 degrees, x = 180 - 111 = 69 degrees. Check: "
                       "48 + 63 + 69 = 180. A triangle labelled 100, 90 and 20 degrees would total "
                       "210 degrees and cannot exist, no matter how it is drawn.\n\n"
                       "**Example 2 - quadrilateral.** A quadrilateral has angles 95, 110, 78 and x "
                       "degrees. The known total is 95 + 110 + 78 = 283 degrees. A quadrilateral's "
                       "interior angles total 360 degrees, so x = 360 - 283 = 77 degrees. Check: "
                       "283 + 77 = 360. The same n - 2 rule gives (4 - 2) x 180 = 360.\n\n"
                       "**Example 3 - parallel lines.** Two parallel lines are cut by a transversal. "
                       "A marked angle is 115 degrees. Its co-interior partner on the same side of the "
                       "transversal is x, so x = 180 - 115 = 65 degrees. Its alternate interior partner "
                       "is y, and alternate interior angles are equal, so y = 115 degrees. Check: "
                       "65 + 115 = 180. If the lines were not stated to be parallel, none of these "
                       "equalities would be licensed.\n\n"
                       "**Example 4 - regular hexagon.** A hexagon has n = 6 sides. Its interior angle "
                       "sum is (6 - 2) x 180 = 4 x 180 = 720 degrees. In a regular hexagon every "
                       "interior angle is equal, so each is 720 / 6 = 120 degrees. Its exterior angle "
                       "is 180 - 120 = 60 degrees, and six exterior angles total 360 degrees, which "
                       "checks. Regularity is an extra condition: the sum alone does not make all "
                       "angles equal.\n\n"
                       "**Procedure.** Mark every known angle and identify the polygon or the parallel "
                       "line configuration. Name the relationship before writing an equation: triangle "
                       "sum, polygon sum, equal alternate interior angles, or supplementary co-interior "
                       "angles. Solve, then check the total or the pair. Count sides carefully for the "
                       "polygon formula, and state explicitly when a diagram is only schematic."
                   ),
                   terms=[
                       ("interior angle", "an angle inside a polygon at one of its vertices"),
                       ("polygon", "a closed plane figure made of straight sides that do not cross"),
                       ("transversal", "a line that crosses two or more other lines"),
                       ("alternate interior angles", "interior angles on opposite sides of a transversal between two lines; equal when the lines are parallel"),
                       ("co-interior angles", "interior angles on the same side of a transversal between two lines; supplementary when the lines are parallel"),
                       ("regular polygon", "a polygon with all sides equal and all interior angles equal"),
                       ("interior angle sum", "the total of a polygon's interior angles, (n - 2) x 180 degrees"),
                       ("corresponding angles", "angles in matching positions on the same side of a transversal"),
                       ("supplementary angles", "two angles whose measures add to 180 degrees"),
                       ("triangle angle sum", "the interior angles of a triangle total 180 degrees"),
                   ]),
            lesson("MATH-L2-01", 3, "Composite Figures",
                   "A composite figure is decomposed into parts whose formulas are known; overlapping regions must be subtracted.",
                   "Compute the area of a composite figure two ways and resolve the difference.",
                   "Two solutions and a reconciliation note.",
                   minutes=55, tags=["geometry", "decomposition"],
                   why=(
                       "A composite figure has no single area formula. It is handled by decomposing it "
                       "into rectangles, triangles or other shapes whose formulas are already known. "
                       "The decomposition must cover every region exactly once. There are two reliable "
                       "strategies: split the figure into non-overlapping parts and add, or enclose it "
                       "in a larger shape and subtract the missing parts. An L-shape can be split "
                       "vertically or horizontally; both routes must give the same area. If two "
                       "rectangles overlap, adding their areas counts the intersection twice, so "
                       "subtract it once. If the routes disagree, look for a gap, an overlap or an "
                       "unconverted unit before changing the arithmetic. Area is reported in square "
                       "units. Perimeter is different: only the outer boundary counts, and internal "
                       "cut lines are not part of it. A diagram is schematic, so calculate from the "
                       "labelled lengths rather than appearance."
                   ),
                   example=(
                       "**Example 1 - split an L-shape.** A room is a 10 m by 8 m rectangle with a "
                       "4 m by 3 m rectangular cutout at one corner. Split the remaining shape into a "
                       "6 m by 8 m rectangle and a 4 m by 5 m rectangle: 48 + 20 = 68 m^2.\n\n"
                       "**Example 2 - check the L-shape two other ways.** The cutout removes 12 m^2 "
                       "from the 80 m^2 outer rectangle, so 80 - 12 = 68 m^2. A horizontal split gives "
                       "10 x 5 = 50 and 6 x 3 = 18, again 68 m^2. All three accounts agree because they "
                       "cover the same region exactly once.\n\n"
                       "**Example 3 - do not double-count an overlap.** Two rectangles have areas "
                       "6 x 4 = 24 m^2 and 4 x 3 = 12 m^2, and their 2 m by 2 m intersection lies "
                       "inside both. Adding gives 36 m^2, but the overlap has been counted twice. "
                       "Subtract it once: 36 - 4 = 32 m^2. The union is 32 m^2, not 36 m^2. The "
                       "subtraction is licensed only because the overlap dimensions are known.\n\n"
                       "**Example 4 - rectangle plus triangle.** A shed has a 6 m by 4 m rectangular "
                       "body and a triangular roof with base 6 m and perpendicular height 3 m. "
                       "Rectangle: 24 m^2. Triangle: 1/2 x 6 x 3 = 9 m^2. Total: 33 m^2. The roof "
                       "height is perpendicular to the base, not the slanted roof edge. The perimeter "
                       "cannot be completed from these labels because the two roof slopes are unknown.\n\n"
                       "**Procedure.** Sketch the figure and label every relevant length. Choose a "
                       "decomposition, then mark each part so that no region is missed or counted "
                       "twice. Compute each part in the same unit, add non-overlapping parts or "
                       "subtract cutouts and overlaps, and attach square units. Recompute by a "
                       "different decomposition and reconcile the two results. Estimate first so a "
                       "unit or scale error is visible."
                   ),
                   terms=[
                       ("composite figure", "a shape made by combining two or more simpler shapes"),
                       ("decompose", "split a figure into simpler parts whose areas can be calculated"),
                       ("overlapping region", "the intersection counted by more than one part and therefore subtracted once"),
                       ("cutout", "a region removed from a larger shape and subtracted from its area"),
                       ("additive method", "split the figure into non-overlapping parts and add their areas"),
                       ("subtractive method", "enclose the figure in a larger shape and subtract the missing regions"),
                       ("area", "the two-dimensional space enclosed by a boundary, measured in square units"),
                       ("perimeter", "the one-dimensional distance around a boundary"),
                       ("right triangle", "a triangle with one 90-degree angle, used for perpendicular heights"),
                   ]),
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
                   minutes=50, tags=["pythagoras", "engine:c2_pyth_hyp", "engine:c2_pyth_leg"],
                   why=(
                       "The Pythagorean theorem applies to a right triangle: a^2 + b^2 = c^2, where a "
                       "and b are the legs and c is the hypotenuse, opposite the right angle. The "
                       "hypotenuse is always the longest side, so identify it before substituting. The "
                       "theorem is a relationship among areas: the squares on the two legs together "
                       "have the same area as the square on the hypotenuse. Its converse runs the "
                       "logic backward. For a triangle whose longest side is c, if c^2 = a^2 + b^2 the "
                       "triangle is right; if c^2 < a^2 + b^2 it is acute; if c^2 > a^2 + b^2 it is "
                       "obtuse. The comparison is valid only when c is the longest side. A table of "
                       "two triples verifies those examples but does not prove the theorem for every "
                       "right triangle. Lengths are positive, so reject a negative square root. Keep "
                       "exact squares until the final root when possible."
                   ),
                   example=(
                       "**Example 1 - verify two triples.** For sides 3, 4 and hypotenuse 5: "
                       "3^2 + 4^2 = 9 + 16 = 25 = 5^2. For sides 5, 12 and hypotenuse 13: "
                       "5^2 + 12^2 = 25 + 144 = 169 = 13^2. Both satisfy the theorem. The table "
                       "confirms these two cases; a general proof needs an argument that covers every "
                       "right triangle, not two examples.\n\n"
                       "**Example 2 - find the hypotenuse.** A right triangle has legs 6 cm and 8 cm. "
                       "c^2 = 6^2 + 8^2 = 36 + 64 = 100, so c = 10 cm. The positive root is required "
                       "because a length cannot be negative. Check: 6^2 + 8^2 = 10^2.\n\n"
                       "**Example 3 - find a missing leg.** A right triangle has hypotenuse 13 m and "
                       "one leg 5 m. Then 5^2 + b^2 = 13^2, so 25 + b^2 = 169 and b^2 = 144. Thus "
                       "b = 12 m; the negative root is rejected. Check: 5^2 + 12^2 = 25 + 144 = 169. "
                       "The hypotenuse is not a leg; substituting 13 as a leg would reverse the "
                       "equation.\n\n"
                       "**Example 4 - classify by the converse.** Order each triple so c is longest. "
                       "For 6, 8, 10: 36 + 64 = 100 = 10^2, so it is right. For 5, 6, 8: "
                       "25 + 36 = 61 < 64 = 8^2, so the angle opposite 8 is obtuse and the triangle "
                       "is obtuse. For 4, 5, 6: 16 + 25 = 41 > 36 = 6^2, so all three angles are "
                       "acute and the triangle is acute. Equality, less-than and greater-than give "
                       "three different classifications.\n\n"
                       "**Procedure.** Identify the right angle and hypotenuse, or order the three "
                       "sides with the longest last. Substitute the legs and hypotenuse into "
                       "a^2 + b^2 = c^2. Solve, taking the positive root for a length. For the "
                       "converse, compare c^2 with a^2 + b^2: equal means right, c^2 smaller means "
                       "acute, c^2 larger means obtuse. Check the result against the diagram and the "
                       "triangle inequality."
                   ),
                   terms=[
                       ("right triangle", "a triangle with one interior angle of 90 degrees"),
                       ("leg", "one of the two sides that form the right angle"),
                       ("hypotenuse", "the side opposite the right angle; the longest side of a right triangle"),
                       ("Pythagorean theorem", "the relationship a^2 + b^2 = c^2 for the legs and hypotenuse of a right triangle"),
                       ("converse", "the reverse conditional: if the side squares satisfy the relationship, the triangle is right"),
                       ("acute triangle", "a triangle with all three interior angles less than 90 degrees"),
                       ("obtuse triangle", "a triangle with one interior angle greater than 90 degrees"),
                       ("Pythagorean triple", "three whole numbers that satisfy a^2 + b^2 = c^2"),
                       ("square root", "the non-negative number whose square is the given number"),
                       ("right angle", "an angle of exactly 90 degrees"),
                   ]),
            lesson("MATH-L2-02", 2, "Radicals and Exact Answers",
                   "Simplifying a radical extracts perfect-square factors; an exact answer is often more informative than a decimal.",
                   "Simplify six radicals and estimate each to one decimal place.",
                   "A simplification table with exact and approximate columns.",
                   minutes=50, tags=["radicals", "engine:b4_radical"],
                   why=(
                       "The square root of n is the nonnegative number whose square is n. Simplifying "
                       "a radical extracts the largest perfect-square factor: sqrt(a^2 b) = a sqrt(b) "
                       "for nonnegative a. The result is exact; a decimal is only an approximation. "
                       "Choose the largest square factor to avoid repeated steps: 72 = 36 x 2 gives "
                       "6 sqrt(2) directly, while 4 x 18 needs another extraction. Coefficients "
                       "multiply outside the radical. Only like radicals can be added or subtracted: "
                       "3 sqrt(2) + 2 sqrt(2) = 5 sqrt(2), but sqrt(18) + sqrt(8) is not sqrt(26); "
                       "simplify each term first. Estimate a radical by bounding it between consecutive "
                       "perfect squares, such as 7^2 = 49 < 50 < 64 = 8^2. Refine only as far as the "
                       "question needs. In geometry, take the positive root for a length. A simplified "
                       "radical has no perfect-square factor greater than 1 under the radical."
                   ),
                   example=(
                       "**Example 1 - extract the largest square.** Simplify sqrt(72). Since "
                       "72 = 36 x 2 and 36 is a perfect square, sqrt(72) = sqrt(36) x sqrt(2) = "
                       "6 sqrt(2). Check by squaring: (6 sqrt(2))^2 = 36 x 2 = 72. The decimal "
                       "sqrt(72) is about 8.5, but 6 sqrt(2) is the exact form.\n\n"
                       "**Example 2 - six-radical table.**\n\n"
                       "| Radical | Exact form | Approximate |\n|---|---|---:|\n"
                       "| sqrt(32) | 4 sqrt(2) | 5.7 |\n"
                       "| sqrt(50) | 5 sqrt(2) | 7.1 |\n"
                       "| sqrt(18) | 3 sqrt(2) | 4.2 |\n"
                       "| sqrt(48) | 4 sqrt(3) | 6.9 |\n"
                       "| sqrt(75) | 5 sqrt(3) | 8.7 |\n"
                       "| sqrt(80) | 4 sqrt(5) | 8.9 |\n\n"
                       "Each exact form uses the largest perfect-square factor: 32 = 16 x 2, "
                       "50 = 25 x 2, 18 = 9 x 2, 48 = 16 x 3, 75 = 25 x 3 and 80 = 16 x 5.\n\n"
                       "**Example 3 - estimate without a calculator.** Estimate sqrt(50) to one decimal "
                       "place. Since 7^2 = 49 and 8^2 = 64, the root lies between 7 and 8 and is close "
                       "to 7. Now 7.1^2 = 50.41 and 7.05^2 = 49.70, so the root is between 7.05 and "
                       "7.1. To one decimal place it is 7.1. The exact form is 5 sqrt(2).\n\n"
                       "**Example 4 - add only like radicals.** Simplify sqrt(18) + sqrt(8). First "
                       "write sqrt(18) = 3 sqrt(2) and sqrt(8) = 2 sqrt(2). The radicals are alike, so "
                       "add the coefficients: 3 sqrt(2) + 2 sqrt(2) = 5 sqrt(2), about 7.1. Adding the "
                       "radicands gives sqrt(26), about 5.1, which is not equal; radicals are not "
                       "added by adding the numbers underneath.\n\n"
                       "**Procedure.** Find the largest perfect-square factor of the radicand. Split "
                       "the root, evaluate the square root of the perfect square, and write the "
                       "coefficient outside. Check by squaring the result. For an estimate, bracket "
                       "between perfect squares, test one decimal place, and round only at the end. Add "
                       "or subtract radicals only after simplifying and confirming that the radicands "
                       "match."
                   ),
                   terms=[
                       ("square root", "a nonnegative number whose square equals the radicand"),
                       ("radical expression", "an expression containing a root, such as sqrt(18)"),
                       ("radicand", "the number or expression under the radical sign"),
                       ("perfect square", "a number that is the square of an integer, such as 1, 4, 9, 16 or 25"),
                       ("simplest radical form", "a radical with no perfect-square factor greater than 1 in the radicand"),
                       ("like radicals", "radicals with the same index and radicand, which can be added or subtracted"),
                       ("coefficient", "the number multiplying a radical, as in 3 sqrt(2)"),
                       ("approximation", "a decimal or rounded value close to, but not equal to, the exact value"),
                       ("product property of square roots", "sqrt(ab) = sqrt(a) sqrt(b) for non-negative a and b"),
                   ]),
            lesson("MATH-L2-02", 3, "Distance and Applications",
                   "Distance in the plane is a Pythagorean relationship in disguise.",
                   "Derive the distance formula from a right triangle and solve three distance problems.",
                   "A derivation, three solutions and a unit check.",
                   minutes=55, tags=["distance", "engine:c2_distance"],
                   deep="qaz_academy/lessons/mathematics/MATH-L2-02-03.md",
                   why=(
                       "The distance formula is Pythagoras applied to coordinates. The horizontal "
                       "difference x2 - x1 and the vertical difference y2 - y1 are the legs of a right "
                       "triangle, and the segment between the points is the hypotenuse. Squaring each "
                       "difference removes its sign, so subtracting in either order gives the same "
                       "distance. The result is d = sqrt((x2 - x1)^2 + (y2 - y1)^2), with the positive "
                       "root because distance is non-negative. Keep an exact radical when the "
                       "question asks for exact distance, and label any decimal as an approximation. "
                       "The formula assumes a Euclidean plane and coordinates in the same unit; it "
                       "does not compute a route along streets or repair mismatched units. Check that "
                       "the answer is at least the larger leg and no greater than the sum of the legs."
                   ),
                   example=(
                       "**Derivation.** For P(x1, y1) and Q(x2, y2), the horizontal leg is "
                       "|x2 - x1| and the vertical leg is |y2 - y1|. By the Pythagorean theorem, "
                       "PQ^2 = (x2 - x1)^2 + (y2 - y1)^2, so "
                       "PQ = sqrt((x2 - x1)^2 + (y2 - y1)^2).\n\n"
                       "**Example 1 - a 3-4-5 pair.** Between (1, 2) and (4, 6), the differences are "
                       "3 and 4. Then d = sqrt(3^2 + 4^2) = sqrt(25) = 5 units. Reversing both "
                       "differences gives -3 and -4, whose squares are still 9 and 16.\n\n"
                       "**Example 2 - a non-integer distance.** Between (0, 0) and (2, 3), "
                       "d = sqrt(2^2 + 3^2) = sqrt(13), about 3.6 units. The exact form is sqrt(13); "
                       "3.6 is only an approximation.\n\n"
                       "**Example 3 - a vertical segment.** Between (4, -1) and (4, 5), the horizontal "
                       "difference is 0 and the vertical difference is 6. Thus d = sqrt(0^2 + 6^2) = "
                       "6 units, the same as the absolute difference of the y-coordinates.\n\n"
                       "**Unit audit.** If both coordinates are in metres, the distance is in metres. "
                       "If one coordinate is in centimetres and the other in metres, convert first; "
                       "the formula cannot repair mixed units."
                   ),
                   terms=[
                       ("distance formula", "d = sqrt((x2 - x1)^2 + (y2 - y1)^2), the Pythagorean relationship between coordinate differences"),
                       ("coordinate difference", "the change in x or y between two points; it is squared in the distance formula"),
                       ("hypotenuse", "the side opposite the right angle; here, the segment joining the two points"),
                       ("right triangle", "a triangle with one 90-degree angle, formed by the horizontal and vertical legs"),
                       ("exact form", "a simplified radical such as sqrt(13), not replaced by a rounded decimal"),
                       ("approximation", "a decimal close to the exact value, reported only to the needed precision"),
                       ("Pythagorean theorem", "a^2 + b^2 = c^2 for a right triangle with hypotenuse c"),
                       ("coordinate plane", "the plane formed by perpendicular x- and y-axes"),
                       ("unit consistency", "using the same unit for every coordinate before calculating"),
                   ]),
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
                   minutes=50, tags=["functions", "engine:b4_function"],
                   why=(
                       "A function assigns exactly one output to each allowed input. f(x) means the "
                       "output of the rule f at input x, not f multiplied by x. The name f identifies "
                       "the rule; x is a placeholder. To evaluate f(3), replace every occurrence of x "
                       "in the rule with 3 and compute. Different inputs may produce the same output, "
                       "and a constant function does so deliberately. To solve f(x) = 13, write the "
                       "rule as an equation and undo the operations. An input-output table records "
                       "several evaluations at once. Function notation is a naming convention, not "
                       "multiplication; f(2) is not f times 2."
                   ),
                   example=(
                       "**Example 1 - a four-function table.** For x = -1, 0 and 4: "
                       "f(x) = 3x - 2 gives -5, -2 and 10; g(x) = x^2 + 1 gives 2, 1 and 17; "
                       "h(x) = |x - 3| gives 4, 3 and 1; p(x) = 7 gives 7, 7 and 7. Each column is "
                       "one input, and each entry is the output of that named rule.\n\n"
                       "**Example 2 - solve backward.** If f(x) = 3x - 2 and f(x) = 13, then "
                       "3x - 2 = 13. Add 2: 3x = 15. Divide by 3: x = 5. Check "
                       "f(5) = 15 - 2 = 13. The backward problem asks for the input that produces a "
                       "given output.\n\n"
                       "**Example 3 - notation is not multiplication.** For h(x) = |x - 3|, "
                       "h(-2) = |-2 - 3| = 5 and h(2) = |2 - 3| = 1. The notation h(-2) does not mean "
                       "h times -2. Substituting a negative input requires parentheses so the sign "
                       "is included in the calculation.\n\n"
                       "**Example 4 - a contextual rule.** A delivery charge is C(n) = 4n + 10 "
                       "dollars for n items. C(6) = 24 + 10 = 34 dollars. If C(n) = 50, then "
                       "4n + 10 = 50, so 4n = 40 and n = 10 items. The input and output carry "
                       "different units.\n\n"
                       "**Procedure.** Identify the function name and the input. Substitute the input "
                       "for every x, using parentheses for negatives. Follow the order of operations. "
                       "For a backward problem, set the rule equal to the output and solve. State the "
                       "input and output with their units, and check by substituting the result."
                   ),
                   terms=[
                       ("function", "a rule that assigns exactly one output to each allowed input"),
                       ("input", "the value substituted into a function, often denoted x"),
                       ("output", "the value a function produces for an input, written f(x)"),
                       ("function notation", "the notation f(x), naming the rule f and its input x"),
                       ("evaluate", "substitute a specific input and compute the output"),
                       ("backward problem", "find the input that produces a given output by solving an equation"),
                       ("domain", "the set of allowed inputs to a function"),
                       ("range", "the set of outputs a function actually produces"),
                       ("function rule", "the expression or procedure that assigns an output to each input"),
                   ]),
            lesson("MATH-L2-03", 2, "Domain, Range and Graphs",
                   "The domain is the set of allowed inputs; the range is the set of produced outputs.",
                   "Find domain and range for three functions from their graphs and equations.",
                   "A table and one restricted-domain justification.",
                   minutes=50, tags=["functions", "domain-range"],
                   why=(
                       "The domain is the set of allowed inputs; the range is the set of outputs the "
                       "function actually produces. A formula alone does not state its domain. A "
                       "polynomial usually accepts every real input, a fraction excludes values that "
                       "make the denominator zero, and an even root requires a non-negative radicand. "
                       "On a graph, the domain is the horizontal coverage and the range is the "
                       "vertical coverage; endpoints and asymptotes must be stated. The vertical line "
                       "test decides whether a graph is a function: if any vertical line meets the "
                       "graph more than once, one input has multiple outputs. Context can restrict the "
                       "domain to whole or non-negative values, which changes the range. State the "
                       "domain first, then derive the range from the outputs that are actually "
                       "produced."
                   ),
                   example=(
                       "**Example 1 - a line.** For f(x) = 2x + 1, every real x is allowed and every "
                       "real y is produced. Domain: all real numbers. Range: all real numbers. The "
                       "graph continues in both directions, so there is no endpoint to exclude.\n\n"
                       "**Example 2 - a parabola.** For g(x) = x^2, every real x is allowed. The "
                       "square is never negative and reaches 0 at x = 0, so the range is y >= 0. "
                       "Domain: all real numbers; range: y >= 0. The graph has a minimum at (0, 0), "
                       "not a maximum.\n\n"
                       "**Example 3 - a square root.** For h(x) = sqrt(x - 3), the radicand must be "
                       "non-negative: x - 3 >= 0, so x >= 3. The principal square root is non-negative, "
                       "so the range is y >= 0. The graph starts at (3, 0). An input such as x = 2 is "
                       "excluded because sqrt(-1) is not real.\n\n"
                       "**Example 4 - a restricted context.** A ticket cost is C(n) = 8n + 15 dollars "
                       "for n tickets. Since tickets are counted in whole non-negative numbers, the "
                       "domain is n = 0, 1, 2, ...; the graph is a set of points, not a continuous "
                       "line. The range is 15, 23, 31, ... dollars. Negative n is meaningless even "
                       "though the formula could evaluate it.\n\n"
                       "**Procedure.** Identify excluded inputs from denominators, even roots and "
                       "context. State the domain. Inspect the graph or rule for the smallest and "
                       "largest produced outputs, including whether endpoints are included. Use the "
                       "vertical line test before calling a graph a function. Write domain and range "
                       "with inequalities or interval notation and justify every exclusion."
                   ),
                   terms=[
                       ("domain", "the set of inputs for which a function is defined"),
                       ("range", "the set of outputs a function actually produces"),
                       ("restricted domain", "a domain limited by division, roots or the meaning of the context"),
                       ("vertical line test", "a graph is a function only if no vertical line meets it more than once"),
                       ("interval notation", "a compact way to write a continuous set of values, such as [3, infinity)"),
                       ("discrete domain", "a domain made of separate values, such as whole numbers, rather than a continuous interval"),
                       ("function", "a rule assigning exactly one output to each allowed input"),
                       ("endpoint", "a point where a graph starts or stops, which may be included or excluded"),
                       ("asymptote", "a line the graph approaches without necessarily meeting"),
                   ]),
            lesson("MATH-L2-03", 3, "Transformations",
                   "A transformation changes a parent graph in a predictable way; the order of transformations matters.",
                   "Graph a parent function and three transformations, then describe each shift in words.",
                   "Four graphs and a transformation description table.",
                   minutes=55, tags=["functions", "transformations"],
                   why=(
                       "A transformation changes a parent graph by a predictable rule. Changes outside the "
                       "function affect outputs: f(x) + k shifts the graph up by k, -f(x) reflects it "
                       "across the x-axis, and a f(x) stretches it vertically by a factor of a when a > 1. "
                       "Changes inside the function affect inputs and often feel reversed: f(x - h) "
                       "shifts the graph right by h, f(-x) reflects it across the y-axis, and f(bx) "
                       "compresses it horizontally by a factor of 1/b. Order matters when several "
                       "vertical changes are combined. In 2f(x) + 3, the outputs are doubled first and "
                       "then increased by 3; in 2(f(x) + 3), the outputs are increased first and then "
                       "doubled, which adds 6 rather than 3. For a f(x - h) + k, shift horizontally by "
                       "h, stretch vertically by a, then shift vertically by k. Track anchor points and "
                       "the vertex, not just the shape."
                   ),
                   example=(
                       "**Example 1 - the parent graph.** For f(x) = x^2, the table is x = -2, -1, 0, "
                       "1, 2 and y = 4, 1, 0, 1, 4. The vertex is (0, 0) and the graph opens upward. "
                       "Every transformation can be checked by tracking this vertex and one or two "
                       "symmetric points.\n\n"
                       "**Example 2 - a vertical shift.** y = f(x) + 3 = x^2 + 3 adds 3 to every output. "
                       "The vertex moves from (0, 0) to (0, 3), and the points (-2, 4) and (2, 4) move "
                       "to (-2, 7) and (2, 7). The shape and horizontal position are unchanged. A "
                       "subtraction would shift the graph down instead.\n\n"
                       "**Example 3 - a horizontal shift.** y = f(x - 2) = (x - 2)^2 replaces x by "
                       "x - 2. The vertex moves from (0, 0) to (2, 0), so the graph shifts right 2, "
                       "not left. Check x = 0: (0 - 2)^2 = 4, the same height the parent had at x = -2. "
                       "For f(x + 3), the shift is left 3 because x + 3 = x - (-3).\n\n"
                       "**Example 4 - a combined transformation.** y = 2(x - 1)^2 + 3 starts from x^2. "
                       "Shift right 1: vertex (1, 0). Stretch vertically by 2: the points one unit from "
                       "the vertex rise from 1 to 2. Shift up 3: vertex (1, 3), and x = 0 and x = 2 "
                       "both give y = 5. The order is horizontal shift, vertical stretch, vertical "
                       "shift. By contrast, 2((x - 1)^2 + 3) gives vertex (1, 6), because the upward "
                       "shift is doubled. The parentheses change the result.\n\n"
                       "**Procedure.** Identify the parent function and its anchor points. Read inside "
                       "changes as input changes and outside changes as output changes. Apply the "
                       "horizontal shift, then the vertical stretch or reflection, then the vertical "
                       "shift. Recompute the vertex and two symmetric points. Check the direction of "
                       "each shift against a sample input, especially when the inside sign looks "
                       "backward."
                   ),
                   terms=[
                       ("transformation", "a rule that changes a parent graph's position, orientation or shape"),
                       ("parent function", "the basic function before shifts, reflections or stretches"),
                       ("translation", "a shift of every point by the same horizontal or vertical amount"),
                       ("reflection", "a flip across an axis, caused by a negative outside or inside the function"),
                       ("vertical stretch", "a multiplication of every output by a factor greater than 1"),
                       ("order of transformations", "the sequence in which horizontal shifts, stretches, reflections and vertical shifts are applied"),
                       ("vertical compression", "a vertical scaling by a factor between 0 and 1"),
                       ("horizontal stretch", "a scaling that widens a graph by replacing x with x/b for b > 1"),
                       ("rigid transformation", "a translation or reflection that preserves shape and size"),
                   ]),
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
                   minutes=55, tags=["systems", "engine:b3_system"],
                   why=(
                       "A system of equations asks for values that make both equations true at the same "
                       "time. On a graph, each linear equation is a line; a solution is a point where "
                       "the lines intersect. Parallel lines never meet, so they represent no solution. "
                       "If the two equations describe the same line, every point on that line is a "
                       "solution, so there are infinitely many. Substitution turns a system into one "
                       "equation: solve one equation for a variable, substitute that expression into "
                       "the other equation, and solve. Substitute into the other equation, not back "
                       "into the one just rearranged, or the result is a tautology. After finding one "
                       "value, back-substitute to find the other and check the ordered pair in both "
                       "original equations. A graph gives a quick visual estimate; substitution gives "
                       "an exact value. The two methods must agree."
                   ),
                   example=(
                       "**Example 1 - graphing.** Solve y = 2x + 1 and y = -x + 4. The first line "
                       "passes through (0, 1) and (1, 3); the second passes through (0, 4) and "
                       "(1, 3). They intersect at (1, 3). Check: 3 = 2(1) + 1 and 3 = -1 + 4. The "
                       "intersection is the one ordered pair that satisfies both equations.\n\n"
                       "**Example 2 - substitution.** Solve x + y = 5 and 2x - y = 1. From the first "
                       "equation, y = 5 - x. Substitute into the second, not the first: "
                       "2x - (5 - x) = 1. Then 3x - 5 = 1, so 3x = 6 and x = 2. Back-substitute: "
                       "y = 5 - 2 = 3. The solution is (2, 3). Check: 2 + 3 = 5 and 4 - 3 = 1.\n\n"
                       "**Example 3 - no solution.** Solve y = 2x + 1 and y = 2x - 3. Both lines have "
                       "slope 2, so they are parallel. Substitution gives 2x + 1 = 2x - 3, then "
                       "1 = -3, a contradiction. No ordered pair can satisfy both equations, so the "
                       "system has no solution. Do not force a value for x from a false statement.\n\n"
                       "**Example 4 - infinitely many solutions.** Solve y = 2x + 1 and 2y = 4x + 2. "
                       "Substitute y into the second: 2(2x + 1) = 4x + 2, so 4x + 2 = 4x + 2 and "
                       "0 = 0. The equations describe the same line; every point on it is a solution. "
                       "A true identity means infinitely many solutions, not one arbitrary point.\n\n"
                       "**Procedure.** Put both equations in a convenient form. For graphing, make a "
                       "small table for each line, plot and read the intersection. For substitution, "
                       "isolate one variable, substitute into the other equation, solve, then "
                       "back-substitute. Check in both original equations. If the variables cancel, "
                       "classify the constant statement: false means no solution, true means infinitely "
                       "many."
                   ),
                   terms=[
                       ("system of equations", "two or more equations that must be satisfied at the same time"),
                       ("solution of a system", "an ordered pair that satisfies every equation in the system"),
                       ("substitution", "replacing a variable with an equivalent expression from another equation"),
                       ("intersection point", "the point where two graphed lines meet; it satisfies both equations"),
                       ("parallel lines", "coplanar lines with the same slope and different intercepts; they never intersect"),
                       ("coincident lines", "two equations that describe the same line, producing infinitely many solutions"),
                       ("linear equation", "an equation whose graph is a straight line"),
                       ("consistent system", "a system with at least one solution"),
                       ("inconsistent system", "a system with no solution"),
                       ("dependent system", "a consistent system whose equations describe the same line, giving infinitely many solutions"),
                   ]),
            lesson("MATH-L2-04", 2, "Elimination and Special Cases",
                   "Elimination adds equations to remove a variable; inconsistent systems produce a contradiction.",
                   "Solve three systems by elimination and classify each as unique, none or infinite.",
                   "Three solutions and a classification table.",
                   minutes=55, tags=["systems", "elimination"],
                   why=(
                       "Elimination is based on adding equal quantities to equal quantities: if two "
                       "equations are true, their left sides can be added and their right sides can be "
                       "added while equality is preserved. Align the x, y and constant terms. Choose a "
                       "variable to remove, then multiply one or both entire equations by nonzero "
                       "constants so the chosen coefficients become opposites. Add the equations; that "
                       "variable cancels. Solve the remaining equation, back-substitute into an original "
                       "equation, and check both. Multiply every term, not just the variable term. If "
                       "both variables cancel, the constant statement classifies the system: a false "
                       "statement such as 0 = -2 means no solution and parallel lines; a true statement "
                       "such as 0 = 0 means infinitely many solutions and coincident lines. Elimination "
                       "often avoids fractions, but it does not remove the need to classify the result."
                   ),
                   example=(
                       "**Example 1 - add opposite coefficients.** Solve 2x + 3y = 12 and "
                       "4x - 3y = 6. The y-coefficients are opposites. Add the equations: 6x = 18, so "
                       "x = 3. Substitute into the first: 2(3) + 3y = 12, so 3y = 6 and y = 2. Check "
                       "the second: 4(3) - 3(2) = 12 - 6 = 6. The unique solution is (3, 2).\n\n"
                       "**Example 2 - multiply one equation.** Solve 3x + 2y = 16 and x - y = 2. "
                       "Multiply the second equation by 2: 2x - 2y = 4. Add to the first: 5x = 20, so "
                       "x = 4. Substitute into x - y = 2: 4 - y = 2, so y = 2. Check the first: "
                       "3(4) + 2(2) = 16. The unique solution is (4, 2).\n\n"
                       "**Example 3 - no solution.** Solve 2x + y = 5 and 4x + 2y = 12. Multiply the "
                       "first equation by 2: 4x + 2y = 10. Subtracting the second gives 0 = -2, which "
                       "is false. The lines are parallel, so there is no solution. Do not divide by a "
                       "variable or invent a value for x.\n\n"
                       "**Example 4 - infinitely many solutions.** Solve 2x + y = 5 and "
                       "4x + 2y = 10. Multiplying the first by 2 gives exactly the second: "
                       "4x + 2y = 10. The variables cancel and leave 0 = 0, a true statement. The "
                       "equations describe the same line, so there are infinitely many solutions.\n\n"
                       "| System | Result after elimination | Classification |\\n|---|---|---|\\n"
                       "| 2x + 3y = 12; 4x - 3y = 6 | 6x = 18 | one solution: (3, 2) |\\n"
                       "| 3x + 2y = 16; x - y = 2 | 5x = 20 | one solution: (4, 2) |\\n"
                       "| 2x + y = 5; 4x + 2y = 12 | 0 = -2 | no solution |\\n"
                       "| 2x + y = 5; 4x + 2y = 10 | 0 = 0 | infinitely many solutions |\n\n"
                       "**Procedure.** Write both equations with like terms aligned. Choose the variable "
                       "whose coefficients are easiest to make opposite. Multiply entire equations by "
                       "nonzero constants, add, and solve the resulting equation. Back-substitute into an "
                       "original equation. If both variables vanish, read the constant statement: false "
                       "means inconsistent, true means coincident. Check the ordered pair in both "
                       "originals when a unique solution exists."
                   ),
                   terms=[
                       ("elimination", "adding or subtracting equivalent equations to remove a variable"),
                       ("opposite coefficients", "coefficients of the same variable that sum to zero, allowing that variable to cancel"),
                       ("equivalent equations", "equations with the same solution set, produced by multiplying both sides by the same nonzero value"),
                       ("inconsistent system", "a system with no solution, often represented by parallel lines"),
                       ("consistent system", "a system with at least one solution"),
                       ("coincident lines", "two equations describing the same line, producing infinitely many solutions"),
                       ("linear equation", "an equation whose graph is a straight line"),
                       ("no solution", "the result when all variable terms cancel and leave a false statement"),
                       ("infinitely many solutions", "the result when all variable terms cancel and leave a true identity"),
                       ("back-substitution", "putting a solved value into another original equation to find the remaining variable"),
                   ]),
            lesson("MATH-L2-04", 3, "Inequalities and Feasible Regions",
                   "An inequality describes a half-plane; a system describes the overlap of half-planes.",
                   "Graph a two-variable budget constraint and test three candidate points.",
                   "A shaded region and a point-test table.",
                   minutes=55, tags=["inequalities", "engine:b2_inequality"],
                   why=(
                       "A linear inequality in two variables describes a half-plane. Replace the "
                       "inequality with an equality to draw the boundary line. Use a solid line for "
                       "<= or >= because the boundary is included, and a dashed line for < or > because "
                       "it is excluded. Test a point that is not on the boundary: if its coordinates "
                       "make the inequality true, shade the side containing that point; otherwise "
                       "shade the other side. A system's feasible region is the overlap of all its "
                       "half-planes, not the union. A candidate point is feasible only if it satisfies "
                       "every constraint. Non-negativity constraints such as x >= 0 and y >= 0 often "
                       "frame a budget region and exclude otherwise valid algebraic points. Shade the "
                       "intersection, label the boundary and test points explicitly."
                   ),
                   example=(
                       "**Example 1 - one half-plane.** Graph y <= 2x + 1. The boundary y = 2x + 1 "
                       "is solid because equality is allowed. Test (0, 0): 0 <= 1 is true, so shade "
                       "the side containing the origin. The point (2, 0) is feasible because "
                       "0 <= 5; (0, 3) is not because 3 <= 1 is false.\n\n"
                       "**Example 2 - a system.** Graph x + y <= 5 with x >= 0 and y >= 0. The "
                       "boundary x + y = 5 meets the axes at (5, 0) and (0, 5); the axes bound the "
                       "other two sides. The feasible region is the triangle with vertices (0, 0), "
                       "(5, 0) and (0, 5). Test (1, 1): 2 <= 5, feasible. Test (4, 3): 7 <= 5, not "
                       "feasible. Test (5, 0): 5 <= 5, feasible on the boundary.\n\n"
                       "**Example 3 - a budget region.** A budget is 3x + 5y <= 30 with x >= 0 and "
                       "y >= 0. The boundary meets the axes at (10, 0) and (0, 6), so the feasible "
                       "region is a triangle. Test (4, 3): 12 + 15 = 27 <= 30, feasible. Test (6, 3): "
                       "18 + 15 = 33 > 30, not feasible. Test (0, 6): 0 + 30 = 30, feasible on the "
                       "boundary. The three-point table records both the substitution and the "
                       "decision.\n\n"
                       "**Example 4 - a strict boundary.** Graph y > x - 2. The boundary is dashed "
                       "because points on y = x - 2 are excluded. Test (0, 0): 0 > -2 is true, so "
                       "shade above the line. The point (0, -3) is not feasible because -3 > -2 is "
                       "false, and (0, -2) is on the excluded boundary.\n\n"
                       "**Procedure.** Rearrange each constraint into a convenient form. Draw its "
                       "boundary with the correct solid or dashed style. Test a point not on the "
                       "boundary and shade the half-plane. Repeat for every constraint; the feasible "
                       "region is the overlap. Check candidate points in every inequality, state "
                       "whether each is interior, boundary or outside, and label the vertices of the "
                       "final region."
                   ),
                   terms=[
                       ("linear inequality", "a statement comparing two linear expressions with <, <=, > or >="),
                       ("boundary line", "the line obtained by replacing an inequality with equality; it separates the half-planes"),
                       ("half-plane", "one side of a boundary line, representing all points that satisfy a linear inequality"),
                       ("feasible region", "the overlap of all half-planes in a system of inequalities"),
                       ("constraint", "a condition that a feasible point must satisfy, such as a budget limit or non-negativity"),
                       ("test point", "a point not on a boundary line used to decide which half-plane satisfies an inequality"),
                       ("linear equation", "an equation whose graph is a straight line"),
                       ("solution set", "all points that satisfy an inequality or system"),
                       ("system of inequalities", "two or more inequalities whose feasible region is their overlap"),
                       ("solid boundary", "a boundary included in the solution because the inequality uses <= or >="),
                   ]),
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
                   "Factoring rewrites a sum as a product; the zero-product property then turns that product into a set of zero conditions.",
                   "Factor six quadratics and solve each by the zero-product property.",
                   "Six factorisations with root checks.",
                   minutes=55, tags=["quadratics", "factoring", "engine:b3_factor"],
                   why=(
                       "A quadratic is an equation of degree two. Factoring rewrites a sum as a product: "
                       "x^2 - 5x + 6 becomes (x - 2)(x - 3). The zero-product property then says a "
                       "product is zero only when at least one factor is zero, so the equation splits "
                       "into x - 2 = 0 or x - 3 = 0. The roots are the inputs that make the quadratic "
                       "zero; they are also the x-intercepts of its graph. For x^2 + bx + c, find two "
                       "numbers whose product is c and whose sum is b. When the leading coefficient is "
                       "not 1, multiply a and c, find factors of ac that add to b, split the middle "
                       "term, and group. Always arrange the equation with zero on one side before "
                       "factoring; a product equal to a nonzero number does not split the same way. "
                       "Do not divide both sides by a variable, because that discards the root where "
                       "the variable is zero. Check every root in the original equation, not in the "
                       "factored form alone."
                   ),
                   example=(
                       "**Example 1 - a monic quadratic.** Solve x^2 - 5x + 6 = 0. Find two numbers "
                       "with product 6 and sum -5: -2 and -3. So x^2 - 5x + 6 = (x - 2)(x - 3). "
                       "The zero-product property gives x - 2 = 0 or x - 3 = 0, so x = 2 or x = 3. "
                       "Check: 2^2 - 5(2) + 6 = 4 - 10 + 6 = 0, and "
                       "3^2 - 5(3) + 6 = 9 - 15 + 6 = 0.\n\n"
                       "**Example 2 - a non-monic quadratic.** Solve 2x^2 + 7x + 3 = 0. Here "
                       "a = 2, b = 7 and c = 3, so ac = 6. The factors 6 and 1 add to 7. Split "
                       "the middle term: 2x^2 + 6x + x + 3 = 2x(x + 3) + 1(x + 3) = "
                       "(2x + 1)(x + 3). Therefore x = -1/2 or x = -3. Check -1/2: "
                       "2(1/4) + 7(-1/2) + 3 = 0.5 - 3.5 + 3 = 0. Check -3: "
                       "18 - 21 + 3 = 0.\n\n"
                       "**Example 3 - difference of squares.** Solve x^2 - 49 = 0. This is a "
                       "difference of two squares: x^2 - 7^2 = (x - 7)(x + 7). So x = 7 or "
                       "x = -7. Check both: 49 - 49 = 0.\n\n"
                       "**Example 4 - factor out the common term first.** Solve 3x^2 - 12x = 0. "
                       "The common factor is 3x, so 3x(x - 4) = 0. Thus x = 0 or x = 4. "
                       "Dividing by x at the start would lose x = 0; factor instead. Check 0 and 4 "
                       "in the original equation.\n\n"
                       "**Procedure.** Move every term to one side so the equation equals zero. "
                       "Factor out the greatest common factor. For a trinomial, find the product-sum "
                       "pair, or split the middle term when a is not 1. Apply the zero-product "
                       "property, solve each linear factor, and substitute every candidate root into "
                       "the original equation."
                   ),
                   terms=[
                       ("quadratic", "a polynomial equation of degree two, written ax^2 + bx + c = 0 with a not equal to zero"),
                       ("factor", "a quantity that multiplies with another to produce a given expression; factoring rewrites a sum as a product"),
                       ("root", "an input that makes the quadratic equal zero; also an x-intercept of its graph"),
                       ("zero-product property", "if a product is zero, at least one factor is zero; used to split a factored equation"),
                       ("difference of squares", "a^2 - b^2 = (a - b)(a + b)"),
                       ("greatest common factor", "the largest factor shared by every term, factored out before other methods"),
                       ("coefficient", "the number multiplying a power of the variable"),
                       ("trinomial", "a polynomial with three terms, such as x^2 - 5x + 6"),
                       ("binomial", "a polynomial with two terms, such as x - 2"),
                       ("standard form", "the form ax^2 + bx + c = 0 with terms ordered by degree"),
                   ]),
            lesson("MATH-L3-01", 2, "Completing the Square",
                   "Completing the square rewrites a quadratic as a shifted square, exposing the vertex and the roots.",
                   "Complete the square for three quadratics and derive the quadratic formula once.",
                   "Three completed-square forms and the formula derivation.",
                   minutes=60, tags=["quadratics", "engine:b4_quadratic"],
                   why=(
                       "Completing the square turns part of a quadratic into a perfect square. Starting with "
                       "x^2 + bx, take half of b, square it, and add it: x^2 + bx + (b/2)^2 = "
                       "(x + b/2)^2. Adding that number changes the expression, so either subtract it "
                       "outside the square or add it to both sides of an equation. The result is a shifted "
                       "square plus a constant, which exposes the vertex and makes the square-root "
                       "property available. For a(x - h)^2 + k, the vertex is (h, k); the sign inside the "
                       "square is opposite the x-coordinate. If a is not 1, factor a from the x terms "
                       "before completing the square inside the parentheses, remembering that the "
                       "balancing term is multiplied by a. A square is never negative, so a positive "
                       "square plus a positive constant has no real roots. The same rearrangement, applied "
                       "to ax^2 + bx + c = 0, derives the quadratic formula. Keep the equation balanced, "
                       "use exact fractions, and check every root in the original equation."
                   ),
                   example=(
                       "**Example 1 - solve a monic quadratic.** Solve x^2 + 6x + 5 = 0. Move the "
                       "constant: x^2 + 6x = -5. Half of 6 is 3, and 3^2 = 9, so add 9 to both sides: "
                       "x^2 + 6x + 9 = 4. The left side is (x + 3)^2, so (x + 3)^2 = 4. Taking both "
                       "square roots gives x + 3 = 2 or x + 3 = -2, so x = -1 or x = -5. Check: "
                       "(-1)^2 + 6(-1) + 5 = 0 and (-5)^2 + 6(-5) + 5 = 0.\n\n"
                       "**Example 2 - read the vertex.** Rewrite x^2 - 4x + 7 in vertex form. Half of "
                       "-4 is -2, and (-2)^2 = 4. Add and subtract 4: x^2 - 4x + 4 + 7 - 4 = "
                       "(x - 2)^2 + 3. The vertex is (2, 3). The square is never negative, so the "
                       "minimum value is 3 and the graph has no x-intercepts.\n\n"
                       "**Example 3 - when a is not 1.** Rewrite 2x^2 + 8x + 3 in vertex form. Factor "
                       "2 from the x terms: 2(x^2 + 4x) + 3. Half of 4 is 2, and 2^2 = 4, so add and "
                       "subtract 4 inside the parentheses: 2(x^2 + 4x + 4) - 8 + 3 = 2(x + 2)^2 - 5. "
                       "The balancing term is 2 * 4 = 8 because it is inside the factor 2. The vertex is "
                       "(-2, -5).\n\n"
                       "**Example 4 - derive the formula.** Start with ax^2 + bx + c = 0 and divide by "
                       "a: x^2 + (b/a)x + c/a = 0. Move the constant: x^2 + (b/a)x = -c/a. Half of "
                       "b/a is b/(2a), whose square is b^2/(4a^2); add it to both sides. The left side "
                       "becomes (x + b/(2a))^2 and the right side becomes (b^2 - 4ac)/(4a^2). Taking "
                       "both square roots gives x + b/(2a) = ±sqrt(b^2 - 4ac)/(2a), so "
                       "x = (-b ± sqrt(b^2 - 4ac))/(2a). For x^2 + 3x - 1 = 0, this gives "
                       "x = (-3 ± sqrt(13))/2, approximately 0.303 and -3.303.\n\n"
                       "**Procedure.** Move the constant to the other side, or add and subtract the "
                       "square within the expression. Halve the coefficient of x, square it, and apply "
                       "it consistently. Write the perfect square, then read the vertex or use the "
                       "square-root property. When a is not 1, factor it from the x terms first. Use "
                       "exact fractions, check the vertex against the graph, and substitute every root "
                       "into the original equation."
                   ),
                   terms=[
                       ("completing the square", "rewriting a quadratic as a perfect square plus a constant by adding the square of half the x coefficient"),
                       ("perfect-square trinomial", "an expression of the form x^2 + 2dx + d^2, which factors as (x + d)^2"),
                       ("vertex form", "the form a(x - h)^2 + k, which displays the vertex (h, k)"),
                       ("vertex", "the turning point of a parabola; its minimum or maximum"),
                       ("axis of symmetry", "the vertical line x = h through the vertex, reflecting one side of the parabola onto the other"),
                       ("square-root property", "if u^2 = d and d >= 0, then u = ±sqrt(d); if d < 0, there is no real solution"),
                       ("quadratic", "a polynomial equation of degree two"),
                       ("coefficient", "the number multiplying a power of the variable, including the leading coefficient a"),
                       ("quadratic formula", "x = (-b +/- sqrt(b^2 - 4ac))/(2a) for ax^2 + bx + c = 0"),
                       ("minimum value", "the least output of a quadratic that opens upward, found at its vertex"),
                   ]),
            lesson("MATH-L3-01", 3, "The Discriminant and Models",
                   "The discriminant classifies the roots without solving; the model's domain decides whether those roots mean anything.",
                   "Classify four quadratics by discriminant, then solve one applied problem and reject an invalid root.",
                   "A discriminant table and an applied solution with a rejected root.",
                   minutes=60, tags=["quadratics", "modelling"],
                   why=(
                       """The discriminant is the expression under the square root in the quadratic formula:
                       D = b² - 4ac. It classifies the roots before any root is computed. In standard
                       form ax² + bx + c = 0 with a not equal to zero, a positive discriminant gives two
                       distinct real roots because the square root is a positive real number and the ±
                       produces two values; a zero discriminant makes the ± term vanish, so the formula
                       returns the single repeated root -b/(2a); a negative discriminant has no real
                       square root, so there are no real roots and the parabola does not meet the x-axis.
                       The graph's number of x-intercepts matches these three cases: two, one or none.
                       The discriminant does not by itself give the roots, and its sign must not be
                       confused with the sign of a, which controls whether the parabola opens upward or
                       downward. An applied model adds a domain: a root can satisfy the equation and still
                       be invalid if it falls outside the quantities the model allows, such as negative
                       time, negative length or a probability outside [0,1]. Compute the discriminant in
                       standard form, state the classification, solve, and then check each root against
                       the model's domain and units."""
                   ),
                   example=(
                       """**Example 1 - a repeated root.** Solve x² - 6x + 9 = 0. Here a = 1, b = -6
                       and c = 9, so D = (-6)² - 4(1)(9) = 36 - 36 = 0. A zero discriminant means one
                       repeated real root. Factor: (x - 3)² = 0, so x = 3. The graph touches the x-axis
                       at (3, 0) and turns around; it does not cross.

                       **Example 2 - no real roots.** Classify 2x² + 3x + 5 = 0. D = 3² - 4(2)(5) =
                       9 - 40 = -31. A negative discriminant means no real roots. Completing the square
                       shows why: 2x² + 3x + 5 = 2(x + 3/4)² + 31/8. The square is never negative and
                       31/8 is positive, so the expression can never equal zero.

                       **Example 3 - two real roots.** Solve x² - 4x - 5 = 0 and relate the result to
                       its graph. D = (-4)² - 4(1)(-5) = 16 + 20 = 36 > 0, so there are two distinct
                       real roots. Factor: (x - 5)(x + 1) = 0, so x = 5 or x = -1. The graph crosses
                       the x-axis at (-1, 0) and (5, 0).

                       **Example 4 - reject a root outside the model.** A ball's height is
                       h(t) = -5t² + 15t + 20 metres after t seconds. Set h(t) = 0:
                       -5t² + 15t + 20 = 0. The discriminant is 15² - 4(-5)(20) = 225 + 400 = 625,
                       so there are two real roots. Divide by -5: t² - 3t - 4 = 0, so
                       (t - 4)(t + 1) = 0 and t = 4 or t = -1. The model begins at launch, so t >= 0.
                       Reject t = -1 because negative elapsed time is outside the model's domain. The
                       ball hits the ground at t = 4 seconds. Check: -5(16) + 15(4) + 20 = 0.

                       **Procedure.** Write the quadratic in standard form and identify a, b and c.
                       Compute D = b² - 4ac. Classify: D > 0 gives two distinct real roots; D = 0
                       gives one repeated real root; D < 0 gives no real roots. Solve by factoring,
                       completing the square or the quadratic formula. Check each root in the original
                       equation and against the model's domain and units. Relate the classification to
                       the graph's number of x-intercepts."""
                   ),
                   terms=[
                       ("discriminant", "the expression b² - 4ac under the square root in the quadratic formula; its sign classifies the roots"),
                       ("standard form", "ax² + bx + c = 0 with a not equal to zero, the form required before reading a, b and c"),
                       ("repeated root", "a root of multiplicity two, occurring when the discriminant is zero and the parabola touches the x-axis"),
                       ("distinct real roots", "two different real solutions, occurring when the discriminant is positive"),
                       ("no real roots", "the case when the discriminant is negative and the parabola never meets the x-axis"),
                       ("parabola", "the U-shaped graph of a quadratic function"),
                       ("x-intercept", "a point where a graph meets the x-axis; for a quadratic, the real roots give its x-intercepts"),
                       ("domain", "the set of inputs or solutions a model allows"),
                       ("extraneous root", "an algebraic solution that does not satisfy the original equation or the model's domain"),
                       ("quadratic formula", "x = (-b ± sqrt(b² - 4ac))/(2a), which produces the roots from the coefficients"),
                   ]),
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
                   minutes=55, tags=["exponents", "algebra"],
                   why=(
                       "An exponent records repeated multiplication: a^n means n copies of a multiplied "
                       "together. The product law a^m * a^n = a^(m+n) follows by counting those copies; "
                       "the quotient law a^m / a^n = a^(m-n) follows by cancelling, provided a is not "
                       "zero. The power-of-a-power law (a^m)^n = a^(mn) follows by multiplying m copies "
                       "n times, while a power of a product or quotient distributes over each factor. A "
                       "zero exponent gives 1 for any nonzero base, and a negative exponent gives a "
                       "reciprocal because dividing by a^n leaves a^-n. These laws require matching bases "
                       "for products and quotients: 2^3 * 3^2 cannot be collapsed into a single power. "
                       "The exponent applies only to what it immediately follows unless parentheses group "
                       "a product: (3x)^2 = 9x^2, but 3x^2 means 3(x^2). Fractional exponents are roots, "
                       "so an even root needs a non-negative radicand. With a negative base, signs "
                       "alternate with parity, and the power-of-a-power law can fail when a fractional "
                       "exponent is involved: ((-3)^2)^(1/2) = 3, while (-3)^(2 * 1/2) = -3. State the "
                       "domain before simplifying."
                   ),
                   example=(
                       "**Example 1 - same-base product.** Simplify 2^3 * 2^4. The bases match, so add "
                       "the exponents: 2^(3+4) = 2^7 = 128. Expand to check: 8 * 16 = 128.\n\n"
                       "**Example 2 - quotient and domain.** Simplify x^5 / x^2 for x != 0. Subtract the "
                       "exponents: x^(5-2) = x^3. Check x = 2: 32 / 4 = 8 = 2^3. The restriction x != 0 "
                       "is part of the answer because the original denominator is zero there.\n\n"
                       "**Example 3 - power of a product.** Simplify (3x^2)^3. Distribute the exponent: "
                       "3^3 * (x^2)^3 = 27x^6. Check x = 2: (3 * 4)^3 = 12^3 = 1728 and "
                       "27 * 64 = 1728. The coefficient 3 is cubed, and the inner exponent 2 is "
                       "multiplied by 3.\n\n"
                       "**Example 4 - zero and negative exponents.** Simplify (2^-3 * 2^5) / 2^0. "
                       "Combine the numerator: 2^(-3+5) = 2^2. Since 2^0 = 1, the result is 2^2 = 4. "
                       "Equivalently, 2^(-3+5-0) = 2^2. The base is nonzero, so the zero exponent is 1; "
                       "0^0 is undefined.\n\n"
                       "**Counterexample - a negative base.** The power-of-a-power law is safe for "
                       "integer exponents, but not for every fractional exponent. Compute "
                       "((-3)^2)^(1/2) = sqrt(9) = 3, while (-3)^(2 * 1/2) = (-3)^1 = -3. The even "
                       "root returns the non-negative value, so the two orders disagree. State the "
                       "domain and check before cancelling a fractional exponent across a negative "
                       "base.\n\n"
                       "**Procedure.** Identify the base and whether the operation is multiplication, "
                       "division or a power. Apply the matching law only when the bases are the same, or "
                       "distribute a power over a product or quotient. Convert negative exponents to "
                       "reciprocals and set every denominator nonzero. For fractional exponents, check "
                       "the root's domain. Verify with a numerical substitution and state the restriction."
                   ),
                   terms=[
                       ("base", "the factor being raised to a power"),
                       ("exponent", "the number of repeated factors, or the power to which the base is raised"),
                       ("product law", "a^m * a^n = a^(m+n) when the bases are the same"),
                       ("quotient law", "a^m / a^n = a^(m-n) when a is nonzero"),
                       ("power-of-a-power law", "(a^m)^n = a^(mn) for integer exponents; fractional exponents need a domain check"),
                       ("negative exponent", "a^-n = 1/a^n for a nonzero"),
                       ("zero exponent", "a^0 = 1 for a nonzero; 0^0 is undefined"),
                       ("rational exponent", "a^(m/n) = the nth root of a^m, with domain restrictions for even roots"),
                       ("power of a product law", "(ab)^n = a^n b^n for factors raised to the same power"),
                       ("power of a quotient law", "(a/b)^n = a^n / b^n, with b not zero"),
                   ]),
            lesson("MATH-L3-02", 2, "Logarithms",
                   "A logarithm answers “what exponent produces this value?”",
                   "Convert six equations between forms and evaluate four logs without a calculator.",
                   "A conversion table and a log evaluation set.",
                   minutes=55, tags=["logarithms", "engine:b5_log"],
                   why=(
                       "A logarithm reverses an exponential: log_b x = y exactly when b^y = x. The "
                       "base b is the factor being raised to a power, and x is the positive result. "
                       "Reading a logarithm therefore means asking what exponent on b produces x: "
                       "log_2 32 = 5 because 2^5 = 32. The conversion is the definition, not a "
                       "separate rule to memorise. The inverse identities log_b(b^x) = x and "
                       "b^(log_b x) = x say the same thing from two directions. The domain is "
                       "stricter than exponentiation: b must be positive and not 1, and x must be "
                       "positive. A power of a positive base is always positive, so no real exponent "
                       "can produce 0 or a negative argument; log_2(-8) is undefined. The base 1 is "
                       "also excluded because 1^y = 1 for every y, so it cannot identify a unique "
                       "exponent. Every valid base gives log_b 1 = 0 and log_b b = 1. Common "
                       "logarithms use base 10 and natural logarithms use base e; the notation "
                       "changes, not the definition. Exact values come from recognising powers, "
                       "including fractional and negative exponents, which is why a calculator is "
                       "not needed for log_4 2 = 1/2 or log_5(1/125) = -3. Always name the base "
                       "and argument before converting, and check that the result satisfies the "
                       "original exponential equation."
                   ),
                   example=(
                       "**Example 1 - exponential to logarithmic.** Rewrite 2^5 = 32. The base is 2 "
                       "and the exponent is 5, so log_2 32 = 5. Check: 2^5 = 32.\n\n"
                       "**Example 2 - logarithmic to exponential.** Rewrite log_3(1/9) = -2. The "
                       "base is 3 and the logarithm's value is the exponent: 3^-2 = 1/9. Check: "
                       "3^-2 = 1/3^2 = 1/9.\n\n"
                       "**Example 3 - two more conversions.** 10^-3 = 0.001 becomes "
                       "log_10 0.001 = -3. Also log_5 1 = 0 becomes 5^0 = 1. In each direction, "
                       "the base stays the base, the exponent becomes the log value, and the result "
                       "becomes the argument.\n\n"
                       "**Example 4 - exact evaluation and domain.** log_4 64 = 3 because "
                       "4^3 = 64. log_5(1/125) = -3 because 5^-3 = 1/125, and log_4 2 = 1/2 "
                       "because 4^(1/2) = 2. Domain checks come first: log_2(-8) is undefined "
                       "because 2^y is positive for every real y, and log_1 7 is undefined "
                       "because 1^y = 1 for every y. The definition requires b > 0, b != 1 and "
                       "x > 0.\n\n"
                       "**Procedure.** Identify the base and argument. Rewrite log_b x = y as "
                       "b^y = x, or reverse it. Express the argument as a power of the base, using "
                       "negative or fractional exponents when needed. Check by substitution and "
                       "confirm b > 0, b != 1 and x > 0."
                   ),
                   terms=[
                       ("logarithm", "the exponent y such that b^y = x; written log_b x = y"),
                       ("base (of a logarithm)", "the positive number b, not equal to 1, that is raised to the logarithm's value"),
                       ("argument", "the positive value x whose logarithm is taken"),
                       ("exponential form", "the equation b^y = x"),
                       ("logarithmic form", "the equation log_b x = y"),
                       ("common logarithm", "log x = log_10 x, using base 10"),
                       ("natural logarithm", "ln x = log_e x, using base e"),
                       ("inverse relationship", "log_b(b^x) = x for every real x, and b^(log_b x) = x for x > 0"),
                       ("exponent", "the power to which a base is raised"),
                       ("domain restriction", "a condition on the base or argument required for the expression to be defined"),
                   ]),
            lesson("MATH-L3-02", 3, "Growth, Decay and Log Scales",
                   "A constant percentage change produces exponential behaviour; a log scale makes equal ratios equal distances.",
                   "Model one growth and one decay process, then plot both on a log scale.",
                   "Two equations, a plot and an interpretation of the slope.",
                   minutes=60, tags=["growth", "log-scale"],
                   why=(
                       "Constant percentage change means multiplying by the same factor at every step, not "
                       "adding the same amount. An exponential model y = y0 b^t records that: y0 is the "
                       "starting value, b is the factor per time step, and t counts equal steps. If b > 1 "
                       "the quantity grows; if 0 < b < 1 it decays. A 5% increase is b = 1.05, while a "
                       "15% decrease leaves 85%, so b = 0.85; the rate is applied to the current value, "
                       "not to the original value every year. Logarithms turn this multiplication into "
                       "addition: log y = log y0 + t log b. On a log scale, equal ratios therefore occupy "
                       "equal distances, and an exponential process plots as a straight line. The slope "
                       "is log b: positive means growth, negative means decay, and a slope of log 2 means "
                       "doubling per step while -log 2 means halving. A straight line on a log plot is "
                       "evidence of exponential change, not linear change; a linear process would curve "
                       "on that plot. The intercept is log y0. Because logarithms require positive "
                       "arguments, a log scale cannot display zero or negative values. State the units, "
                       "the time step and the domain, and check the model by taking a ratio of "
                       "consecutive values."
                   ),
                   example=(
                       "**Example 1 - growth model.** A town starts with 20,000 people and grows 5% per "
                       "year. A 5% increase multiplies by 1 + 0.05 = 1.05, so P(t) = 20000(1.05)^t. "
                       "Check: P(0) = 20000, P(1) = 21000, P(2) = 22050. Each year's value is 1.05 "
                       "times the previous value, not 5% of the original 20,000.\n\n"
                       "**Example 2 - decay model.** A machine worth $12,000 loses 15% of its value "
                       "each year. Keeping 85% means multiplying by 0.85, so V(t) = 12000(0.85)^t. "
                       "Check: V(1) = 10200 and V(2) = 8670. The ratio V(2)/V(1) = 0.85, so the model "
                       "decays by the same factor each year.\n\n"
                       "**Example 3 - solve for time.** At 5% growth, solve 1.05^t = 2. Taking "
                       "natural logs gives t = ln 2 / ln 1.05, approximately 14.2 years, the doubling "
                       "time. At 15% decay, solve 0.85^t = 0.5: t = ln 0.5 / ln 0.85, approximately "
                       "4.27 years, the half-life. Check by substitution: 1.05^14.2 is approximately 2 "
                       "and 0.85^4.27 is approximately 0.5.\n\n"
                       "**Example 4 - a log-scale comparison.** Let G(t) = 100 * 2^t and "
                       "D(t) = 100 * (1/2)^t. At t = 0 both are 100; at t = 1 they are 200 and 50; at "
                       "t = 2 they are 400 and 25. On a base-10 log plot, log10 G = 2 + 0.301t and "
                       "log10 D = 2 - 0.301t. Both are straight lines. Equal time steps add or subtract "
                       "log10 2, approximately 0.301, so equal ratios occupy equal vertical distances. "
                       "The positive slope is doubling; the negative slope is halving. A linear process "
                       "would curve on this plot.\n\n"
                       "**Procedure.** Write y = y0 b^t, choosing b = 1 + r for growth or b = 1 - r for "
                       "decay. Check the ratio between consecutive values. Solve for a target time with "
                       "logarithms. Plot log y against t, read the slope as log b, and state the units, "
                       "time step and positive domain."
                   ),
                   terms=[
                       ("exponential model", "y(t) = y0 b^t, where b is the constant factor per equal time step"),
                       ("initial value", "y0 = y(0), the value at the start of the model"),
                       ("growth factor", "b > 1, with b = 1 + r for a decimal growth rate r"),
                       ("decay factor", "0 < b < 1, with b = 1 - r for a decimal decay rate r"),
                       ("doubling time", "the time needed to multiply by 2; ln 2 / ln b for growth"),
                       ("half-life", "the time needed to multiply by 1/2; ln 0.5 / ln b for decay"),
                       ("log scale", "an axis where equal distances represent equal ratios, not equal differences"),
                       ("log-plot slope", "the change in log y per unit time; for y = y0 b^t it equals log b"),
                       ("exponential growth", "growth by a constant factor greater than 1 per equal time step"),
                       ("exponential decay", "decay by a constant factor between 0 and 1 per equal time step"),
                   ]),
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
                   minutes=55, tags=["trigonometry", "engine:c4_trigratio"],
                   why=(
                       "A right triangle contains one 90° angle and two acute angles. The hypotenuse is "
                       "the side opposite the right angle and is always the longest side. For a chosen "
                       "acute angle, the opposite side lies across from it and the adjacent side is "
                       "the other leg, the one between the angle and the right angle. Those labels "
                       "change when the chosen angle changes: the same leg can be opposite one acute "
                       "angle and adjacent to the other. Similar right triangles have equal acute "
                       "angles and proportional sides, so every side ratio depends only on the angle, "
                       "not on the triangle's size. That invariant is what sine, cosine and tangent "
                       "name: sin θ = opposite/hypotenuse, cos θ = adjacent/hypotenuse and "
                       "tan θ = opposite/adjacent, remembered as SOH-CAH-TOA. For an acute angle all "
                       "three ratios are positive; sine and cosine are less than 1 because the "
                       "hypotenuse is longest, and tangent can be any positive value. In this lesson "
                       "angles are measured in degrees, so a calculator must be in degree mode. "
                       "Inverse functions reverse the direction: a known ratio produces an angle. "
                       "Exact values come from the 30-60-90 and 45-45-90 triangles, while decimals "
                       "should be rounded only at the end. A completed solution names the angle, "
                       "labels the sides relative to it, chooses the ratio that connects the known "
                       "and unknown quantities, and checks the result with Pythagoras. Without that "
                       "check, a plausible number is not yet evidence."
                   ),
                   example=(
                       "**Example 1 - angle and hypotenuse.** A right triangle has a 30° angle and "
                       "hypotenuse 10 cm. Relative to 30°, the unknown legs are opposite and "
                       "adjacent. sin 30° = opposite/10, so opposite = 10 sin 30° = 10(1/2) = 5 cm. "
                       "cos 30° = adjacent/10, so adjacent = 10 cos 30° = 10(√3/2) = 5√3 cm, "
                       "approximately 8.66 cm. The other acute angle is 60°. Check: "
                       "5² + (5√3)² = 25 + 75 = 100 = 10², and the hypotenuse is the longest side.\n\n"
                       "**Example 2 - leg and hypotenuse.** A right triangle has opposite side 7 and "
                       "hypotenuse 25 relative to angle θ. sin θ = 7/25, so θ = sin^-1(0.28), "
                       "approximately 16.26°. The adjacent side is "
                       "sqrt(25² - 7²) = sqrt(625 - 49) = sqrt(576) = 24. The other acute angle is "
                       "approximately 73.74°. Check: 7² + 24² = 49 + 576 = 625 = 25².\n\n"
                       "**Example 3 - angle and adjacent side.** A straight ramp rises at 12° to the "
                       "horizontal over a horizontal run of 6 m. The height gained is opposite the "
                       "12° angle, so tan 12° = height/6 and height = 6 tan 12°, approximately "
                       "1.28 m. The ramp length is the hypotenuse: cos 12° = 6/length, so "
                       "length = 6/cos 12°, approximately 6.13 m. The other acute angle is 78°. "
                       "Check before rounding: sqrt(6² + (6 tan 12°)²) = 6/cos 12°, because "
                       "1 + tan²θ = 1/cos²θ. The rounded values agree within the rounding error.\n\n"
                       "**Example 4 - two legs.** A right triangle has opposite side 9 and adjacent "
                       "side 12 relative to angle θ. tan θ = 9/12 = 0.75, so θ = tan^-1(0.75), "
                       "approximately 36.87°. The hypotenuse is sqrt(9² + 12²) = sqrt(81 + 144) = "
                       "sqrt(225) = 15, and the other acute angle is approximately 53.13°. Check: "
                       "9² + 12² = 15².\n\n"
                       "**Procedure.** Draw and label the triangle relative to the known angle. List "
                       "the known and unknown sides, then choose sine, cosine or tangent so that the "
                       "equation contains one unknown. Solve, use an inverse function when the angle "
                       "is unknown, and find any remaining side with Pythagoras or a second ratio. "
                       "Check the triangle, keep units, and state the angle mode and rounding."
                   ),
                   terms=[
                       ("similar triangles", "triangles with equal corresponding angles and proportional corresponding sides"),
                       ("hypotenuse", "the side opposite the right angle; the longest side of a right triangle"),
                       ("opposite side", "the leg across from the chosen acute angle"),
                       ("adjacent side", "the leg between the chosen acute angle and the right angle"),
                       ("sine", "sin θ = opposite/hypotenuse for an acute angle θ"),
                       ("cosine", "cos θ = adjacent/hypotenuse for an acute angle θ"),
                       ("tangent", "tan θ = opposite/adjacent for an acute angle θ"),
                       ("inverse trigonometric function", "a function that returns an angle from a side ratio, such as sin^-1"),
                       ("angle of elevation", "the angle between a horizontal line and a line of sight directed upward"),
                       ("angle of depression", "the angle between a horizontal line and a line of sight directed downward"),
                   ]),
            lesson("MATH-L3-03", 2, "Radians and the Unit Circle",
                   "A radian is an arc-length ratio; the unit circle turns angle into coordinates.",
                   "Convert six angles and find exact sine/cosine for four unit-circle points.",
                   "A conversion table and a unit-circle diagram.",
                   minutes=60, tags=["trigonometry", "engine:c4_radians", "engine:c4_trigval"],
                   why=(
                       "One radian is the central angle that intercepts an arc equal in length to the "
                       "radius, so θ = s/r. Arc length and radius have the same units, which makes the "
                       "radian measure dimensionless. A full turn is the circumference 2πr divided by r, "
                       "so 2π radians equal 360°, π radians equal 180°, and π/2 radians equal 90°. "
                       "Convert degrees to radians by multiplying by π/180, and radians to degrees by "
                       "multiplying by 180/π; multiplying by the reciprocal goes the wrong way. The unit "
                       "circle is x² + y² = 1, centred at the origin. An angle in standard position has "
                       "its vertex at the origin and its initial side on the positive x-axis; positive "
                       "angles turn counterclockwise and negative angles turn clockwise. Where the "
                       "terminal side meets the circle is the terminal point (cos θ, sin θ): cosine is "
                       "the horizontal coordinate and sine is the vertical coordinate. This definition "
                       "extends the right-triangle ratios beyond acute angles because the coordinates "
                       "carry the signs. The exact coordinates at π/6, π/4, π/3 and the quadrantal "
                       "angles come from 30-60-90 and 45-45-90 triangles; the reference angle gives the "
                       "magnitude and the quadrant gives the sign. Because every terminal point lies on "
                       "x² + y² = 1, cos²θ + sin²θ = 1, and tan θ = sin θ/cos θ wherever cos θ is not "
                       "zero. Adding or subtracting 2π produces a coterminal angle with the same "
                       "terminal point. Arc length uses s = rθ only when θ is in radians. A conversion "
                       "table, a labelled diagram and a substitution check keep the signs and units "
                       "visible."
                   ),
                   example=(
                       "**Example 1 - convert six angles.** A full turn is 360° = 2π radians, so "
                       "degrees to radians uses the factor π/180. The six conversions are 0° = 0, "
                       "30° = π/6, 45° = π/4, 60° = π/3, 90° = π/2 and 180° = π. Reverse the factor "
                       "to recover degrees: π/6 = 30°, π/4 = 45° and π/3 = 60°. Check the addition: "
                       "30° + 60° = 90° becomes π/6 + π/3 = π/2, and 180° = π.\n\n"
                       "**Example 2 - four unit-circle points.** For π/6, the reference angle is π/6 "
                       "in quadrant I, so (cos, sin) = (√3/2, 1/2). For 3π/4, the reference angle is "
                       "π/4 in quadrant II; x is negative and y is positive, so the point is "
                       "(-√2/2, √2/2). For 7π/6, the reference angle is π/6 in quadrant III; both "
                       "coordinates are negative, so the point is (-√3/2, -1/2). For 5π/3, the "
                       "reference angle is π/3 in quadrant IV; x is positive and y is negative, so the "
                       "point is (1/2, -√3/2). Check each one on x² + y² = 1: 3/4 + 1/4 = 1, "
                       "1/2 + 1/2 = 1, 3/4 + 1/4 = 1 and 1/4 + 3/4 = 1.\n\n"
                       "**Example 3 - arc length.** A circle has radius 12 cm and a central angle of "
                       "150°. Convert first: 150 × π/180 = 5π/6 radians. Then s = rθ = 12(5π/6) = "
                       "10π cm, approximately 31.42 cm. Check by the fraction of the circumference: "
                       "150/360 = 5/12, and (5/12)(2π × 12) = 10π cm. The formula s = rθ would give a "
                       "different number if 150 were left in degrees.\n\n"
                       "**Example 4 - negative and coterminal angles.** For θ = -π/3, add one full "
                       "turn: -π/3 + 2π = 5π/3. That angle is in quadrant IV with reference angle π/3, "
                       "so its unit-circle point is (1/2, -√3/2). Therefore cos(-π/3) = 1/2, "
                       "sin(-π/3) = -√3/2 and tan(-π/3) = -√3. Check: (1/2)² + (-√3/2)² = 1.\n\n"
                       "**Procedure.** Convert to radians before using arc length or calculus. Draw "
                       "the angle in standard position, identify its quadrant and reference angle, "
                       "then attach the correct signs to the exact coordinates. Check x² + y² = 1 and "
                       "use a coterminal angle between 0 and 2π when the given angle is negative or "
                       "larger than a full turn."
                   ),
                   terms=[
                       ("radian", "the central angle that intercepts an arc equal in length to the radius; θ = s/r"),
                       ("degree", "one 360th of a full turn; 360° = 2π radians"),
                       ("arc length", "the distance along a circle's arc; s = rθ when θ is in radians"),
                       ("unit circle", "the circle x² + y² = 1 centred at the origin"),
                       ("standard position", "an angle with its vertex at the origin and initial side on the positive x-axis"),
                       ("terminal point", "the point where the terminal side meets the unit circle; its coordinates are (cos θ, sin θ)"),
                       ("reference angle", "the acute angle between the terminal side and the nearest x-axis"),
                       ("coterminal angles", "angles that share a terminal side and differ by an integer multiple of 2π"),
                       ("sine", "the y-coordinate of the unit-circle terminal point; sin θ"),
                       ("cosine", "the x-coordinate of the unit-circle terminal point; cos θ"),
                   ]),
            lesson("MATH-L3-03", 3, "Periodic Models",
                   "Amplitude, period, phase and midline describe a periodic model before any data are fitted.",
                   "Build two sinusoidal models from a graph and a table, then interpret their amplitude, period and midline.",
                   "Two equations, a labelled graph and a one-paragraph interpretation.",
                   minutes=60, tags=["trigonometry", "modelling"],
                   why=(
                       """A periodic function repeats its values at regular intervals. The sinusoidal family
                       y = A cos(B(t - C)) + D gives each repeating feature a name. The amplitude is the
                       absolute value of A: half the vertical distance between a maximum and a minimum.
                       The midline is y = D, the horizontal centre of the oscillation. The period is
                       2π/|B| when t is measured in radians, the length of one complete cycle; the
                       frequency is 1/period, the number of cycles per unit time. The phase shift C moves
                       the graph horizontally, while D moves it vertically. For a positive cosine, the
                       maximum occurs at t = C; a sine model starts at the midline and rises instead.
                       Choose sine or cosine from the starting condition, not from habit. Build a model
                       from data by finding the maximum and minimum, averaging them for the midline,
                       halving their difference for the amplitude, and using the time between adjacent
                       extrema to find half a period. A graph can be checked by substituting a known
                       maximum, minimum or midline point. Always state the units and the domain: a
                       periodic extension is a modelling assumption, not evidence that the pattern
                       continues forever."""
                   ),
                   example=(
                       """**Example 1 - read the parameters.** For y = 5 cos(π(t - 2)/8) + 10, compare
                       with y = A cos(B(t - C)) + D: A = 5, B = π/8, C = 2 and D = 10. The amplitude is
                       5, the period is 2π/(π/8) = 16, the midline is y = 10, and the phase shift is 2
                       units right. The maximum is 15 at t = 2; the minimum is 5 at t = 10, half a period
                       later, because cos(π) = -1. The graph rises 5 units above and falls 5 units below
                       the midline.

                       **Example 2 - build a tide model.** A tide is high at 4.2 m at t = 2 hours and low
                       at 1.0 m at t = 8 hours. The high-to-low interval is half a period, so T = 12
                       hours and B = 2π/12 = π/6. The amplitude is (4.2 - 1.0)/2 = 1.6 m and the midline
                       is (4.2 + 1.0)/2 = 2.6 m. Put the maximum at t = 2:
                       h(t) = 2.6 + 1.6 cos(π(t - 2)/6). Check h(2) = 4.2, h(8) = 1.0 and h(14) = 4.2.

                       **Example 3 - solve within a cycle.** A Ferris wheel has radius 10 m, centre
                       height 12 m, and one revolution every 40 s. At t = 0 the rider is at the lowest
                       point. The height is h(t) = 12 - 10 cos(πt/20): the negative cosine starts at the
                       minimum, and B = 2π/40 = π/20. At h = 17, cos(πt/20) = -1/2, so the first two
                       angles are 2π/3 and 4π/3. Thus t = 40/3 ≈ 13.3 s and t = 80/3 ≈ 26.7 s. Check:
                       12 - 10(-1/2) = 17.

                       **Example 4 - model a daily cycle.** The temperature is 8°C at 04:00 and 20°C at
                       16:00, with a 24-hour cycle. The amplitude is 6°C and the midline is 14°C. With
                       B = 2π/24 = π/12 and the maximum at t = 16,
                       T(t) = 14 + 6 cos(π(t - 16)/12). Check T(16) = 20 and T(4) = 8. At 10:00,
                       T(10) = 14 + 6 cos(-π/2) = 14°C; the temperature is also 14°C at 22:00.

                       **Procedure.** Find the maximum, minimum, period and starting point. Compute the
                       amplitude as half the vertical span, the midline as the average of the extrema,
                       and B from the period. Choose sine or cosine from the initial condition, insert
                       the phase shift, and add the midline. Check a maximum, a minimum and a midline
                       point, then use the model only inside its stated units and domain."""
                   ),
                   terms=[
                       ("periodic function", "a function whose values repeat at regular intervals"),
                       ("cycle", "one complete repetition of a periodic pattern"),
                       ("amplitude", "half the vertical distance between the maximum and minimum; the absolute value of A in a sinusoidal model"),
                       ("period", "the length of one complete cycle; 2π divided by the absolute value of B when the input is in radians"),
                       ("frequency", "the number of cycles per unit time, equal to 1 divided by the period"),
                       ("midline", "the horizontal line halfway between the maximum and minimum; y = D in a sinusoidal model"),
                       ("sinusoidal model", "a model of the form A cos(B(t - C)) + D or A sin(B(t - C)) + D"),
                       ("phase shift", "the horizontal translation C in a sinusoidal model; a positive cosine reaches its maximum at t = C"),
                       ("vertical shift", "the midline offset D, which moves the graph up or down without changing its amplitude"),
                       ("angular frequency", "the coefficient B that controls the period; larger B compresses the graph horizontally"),
                   ]),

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
                   minutes=55, tags=["sequences", "engine:b5_sequence"],
                   why=(
                       """A sequence is an ordered list a_1, a_2, a_3, ... indexed by the positive
                       integers. An arithmetic sequence has a constant common difference
                       d = a_{n+1} - a_n, so its closed form is a_n = a_1 + (n - 1)d and its
                       recurrence is a_{n+1} = a_n + d. A geometric sequence has a constant common
                       ratio r = a_{n+1}/a_n when the terms are nonzero, so
                       a_n = a_1 r^(n - 1) and a_{n+1} = r a_n. Arithmetic change is linear;
                       geometric change is exponential. A ratio between 0 and 1 gives decay, a ratio
                       above 1 gives growth, and a negative ratio alternates sign. Find the difference
                       or ratio from more than one consecutive pair, because one pair alone does not
                       establish a pattern. Not every sequence is one of these types: the squares
                       1, 4, 9, 16 have constant second differences but neither a constant first
                       difference nor a constant ratio. The recurrence describes the next term from
                       the previous one; the closed form computes a distant term directly. Check n = 1
                       and one later term, and be careful with the exponent n - 1. State the index
                       domain, the units and the meaning of the first term."""
                   ),
                   example=(
                       """**Example 1 - arithmetic from a closed form.** For a_n = 7 + 4(n - 1), the
                       first five terms are 7, 11, 15, 19 and 23. The common difference is d = 4 and
                       a_1 = 7, so the recurrence is a_1 = 7, a_{n+1} = a_n + 4. The 20th term is
                       a_20 = 7 + 4(19) = 83. Check backwards: a_20 - a_19 = 83 - 79 = 4.

                       **Example 2 - geometric growth and a threshold.** The sequence 3, 6, 12, 24, ...
                       has common ratio r = 2 because 6/3 = 12/6 = 2. With a_1 = 3,
                       a_n = 3 · 2^(n - 1) and a_{n+1} = 2a_n. The 10th term is
                       a_10 = 3 · 2^9 = 3 · 512 = 1536. The 9th term is 768, so the first term above
                       1000 is a_10.

                       **Example 3 - classify, then write the form.** The sequence 5, 9, 13, 17 has
                       common difference 4, so it is arithmetic with a_n = 4n + 1. The sequence
                       5, 15, 45, 135 has common ratio 3, so it is geometric with
                       a_n = 5 · 3^(n - 1). The sequence 1, 4, 9, 16 has differences 3, 5, 7 and
                       ratios 4, 2.25, about 1.78; it is neither. The squares fit a_n = n², but a finite
                       list can be fitted by more than one rule, so classify from the constant
                       difference or ratio rather than from a single guessed pattern.

                       **Example 4 - compare salary offers.** Both offers start at $40,000. Offer A
                       adds $2,000 per year: A_n = 40000 + 2000(n - 1). Offer B multiplies by 1.04:
                       B_n = 40000(1.04)^(n - 1). In year 10, A = $58,000 and B ≈ $56,932, so A is
                       higher. In year 20, A = $78,000 and B ≈ $84,274, so B has overtaken it. The
                       arithmetic offer adds a fixed amount; the geometric offer compounds, so its
                       long-run growth is faster.

                       **Procedure.** Find the first term and test consecutive differences and ratios.
                       If the difference is constant, use a_n = a_1 + (n - 1)d. If the ratio is
                       constant, use a_n = a_1 r^(n - 1). Write the recurrence as well, then check n = 1
                       and a later term. For an application, say what the index counts, keep the units,
                       and distinguish linear from exponential growth before making a comparison."""
                   ),
                   terms=[
                       ("sequence", "an ordered list of terms indexed by the positive integers"),
                       ("term", "one entry in a sequence, such as a_1 or a_5"),
                       ("index", "the positive integer n that names the position of a term"),
                       ("arithmetic sequence", "a sequence with a constant common difference between consecutive terms"),
                       ("common difference", "the constant d = a_{n+1} - a_n in an arithmetic sequence"),
                       ("geometric sequence", "a sequence with a constant common ratio between consecutive nonzero terms"),
                       ("common ratio", "the constant r = a_{n+1}/a_n in a geometric sequence"),
                       ("recurrence relation", "a rule that gives the next term from one or more previous terms"),
                       ("closed form", "a formula that gives a_n directly from its index n"),
                       ("growth pattern", "the distinction between arithmetic linear change, which adds, and geometric exponential change, which multiplies"),
                   ]),

            lesson("MATH-L3-04", 2, "Finite Series",
                   "A series is a sum; pairing terms can turn a long sum into a short formula.",
                   "Derive the sum of an arithmetic series and compute two geometric sums.",
                   "Two derivations and a worked application.",
                   minutes=60, tags=["series", "summation"],
                   why=(
                       """A series is the sum of the terms of a sequence. For a finite series, write
                       S_n = a_1 + a_2 + ... + a_n, or use summation notation with an index. An
                       arithmetic series has a constant difference, so pairing the first term with
                       the last, the second with the second-last, and so on gives pairs with the same
                       sum. Reversing the series and adding it to itself gives
                       2S_n = n(a_1 + a_n), so S_n = n/2(a_1 + a_n). Substituting
                       a_n = a_1 + (n - 1)d gives S_n = n/2(2a_1 + (n - 1)d). A geometric series has a
                       constant ratio. Subtract rS_n from S_n: most terms cancel, leaving
                       S_n(1 - r) = a_1(1 - r^n), so S_n = a_1(1 - r^n)/(1 - r) for r not equal to 1.
                       If r = 1, every term equals a_1 and S_n = n a_1; the fraction is undefined, so
                       that case must be handled separately. When the last term is given, find the
                       number of terms before summing: n = (a_n - a_1)/d + 1 for an arithmetic
                       series. A series is not the same object as its sequence: the sequence lists
                       terms, while the series adds them. Check a formula with a small n or by direct
                       addition, keep the upper index visible, and state the units of an applied
                       total."""
                   ),
                   example=(
                       """**Example 1 - pair an arithmetic series.** Find 3 + 7 + 11 + ... + 99. The
                       difference is 4, so there are n = (99 - 3)/4 + 1 = 25 terms. The average of
                       the first and last terms is (3 + 99)/2 = 51, and S_25 = 25 × 51 = 1275. Check
                       by pairing: 3 + 99 = 102, 7 + 95 = 102, and so on; 12 pairs contribute
                       12 × 102 = 1224, and the middle term 51 gives 1275.

                       **Example 2 - use the first term and difference.** Find the sum of the first
                       20 terms of 7, 11, 15, ... . Here a_1 = 7 and d = 4, so
                       a_20 = 7 + 4(19) = 83. Then S_20 = 20/2(7 + 83) = 10 × 90 = 900. The
                       equivalent formula gives S_20 = 20/2(2 × 7 + 19 × 4) = 10(14 + 76) = 900.

                       **Example 3 - subtract a shifted geometric sum.** Evaluate
                       3 + 6 + 12 + ... + 1536. The ratio is 2, and 1536 = 3 × 2^9, so this is a
                       10-term series. Use S_n = a_1(1 - r^n)/(1 - r):
                       S_10 = 3(1 - 2^10)/(1 - 2) = 3(1 - 1024)/(-1) = 3069. Check that the last
                       term is 3 × 2^9 = 1536 and that the exponent is n = 10, not 9.

                       **Example 4 - total a salary offer.** Two 20-year offers both start at
                       $40,000. Offer A adds $2,000 each year, so its last salary is
                       40,000 + 2,000(19) = 78,000 and its total is
                       S_A = 20/2(40,000 + 78,000) = $1,180,000. Offer B multiplies by 1.04 each
                       year: S_B = 40,000(1.04^20 - 1)/(0.04) ≈ $1,191,123. The geometric offer
                       pays about $11,123 more over 20 years, even though the arithmetic offer is
                       higher early on. The total is a sum of terms, not the final term alone.

                       **Procedure.** Identify whether the series is arithmetic or geometric. For
                       arithmetic, find n, the first term and either the last term or the common
                       difference, then use S_n = n/2(a_1 + a_n). For geometric, identify a_1, r and
                       n, handle r = 1 separately, and use
                       S_n = a_1(1 - r^n)/(1 - r). Check with a small case or a direct partial sum,
                       and state the index limits and units."""
                   ),
                   terms=[
                       ("series", "the sum of the terms of a sequence"),
                       ("finite series", "a series with finitely many terms, ending at an upper index"),
                       ("summation notation", "the compact notation for a sum, using an index and upper and lower limits"),
                       ("index of summation", "the variable that names each term in a summation and moves through its limits"),
                       ("partial sum", "the sum of the first n terms of a sequence, written S_n"),
                       ("arithmetic series", "the sum of an arithmetic sequence; S_n = n/2(a_1 + a_n)"),
                       ("geometric series", "the sum of a geometric sequence; S_n = a_1(1 - r^n)/(1 - r) for r not equal to 1"),
                       ("common ratio", "the constant multiplier between consecutive terms of a geometric sequence"),
                       ("term count", "the number of terms in a finite series; for arithmetic terms, n = (a_n - a_1)/d + 1"),
                       ("closed form for a sum", "a formula that evaluates a series directly from its first term, ratio or difference, and number of terms"),
                   ]),

            lesson("MATH-L3-04", 3, "Induction and Proof",
                   "Induction proves a statement for all natural numbers by proving a base case and a transition.",
                   "Prove a summation formula by induction and identify the inductive hypothesis.",
                   "A complete induction proof with the base and step labelled.",
                   minutes=60, tags=["proof", "induction"],
                   why=(
                       """A proof by induction establishes a statement P(n) for every integer n in
                       a stated domain, usually n ≥ 1. The proof has two obligations. The base case
                       verifies P at the first value, often P(1). The inductive step fixes an
                       arbitrary k in the domain, assumes P(k), and proves P(k+1) without assuming
                       any special value of k. The assumption P(k) is the inductive hypothesis. If
                       both obligations hold, the principle of mathematical induction concludes
                       P(n) for every n in the domain. The argument is not circular: the hypothesis
                       is a conditional premise used once to reach the next case, not a claim that
                       the conclusion is already true. The natural numbers have no gaps beyond the
                       base, so a verified first case and a transition that works at every allowed
                       k cover all of them. State the predicate, the domain, the base, the
                       hypothesis and the step explicitly. In the step, show the algebra that
                       connects the k case to the k+1 case; writing “and so it holds for k+1” is
                       not a proof. The transition must work for the first allowed k, not only for
                       a large example. A statement may be true from some later threshold; then the
                       base must be that threshold. Checking several cases without a general step
                       proves only those cases. Assuming P(k+1) while trying to prove it is
                       circular. Strong induction assumes P at every value from the base through k;
                       it is useful when the next case depends on more than the immediately
                       previous one. Induction proves a claim you already suspect; it does not
                       discover the formula. Keep the domain visible, because a true inequality or
                       divisibility claim can fail for small n."""
                   ),
                   example=(
                       """**Example 1 - sum of the first n odd numbers.** Claim: for every n ≥ 1,
                       1 + 3 + 5 + ... + (2n - 1) = n². Base: n = 1 gives 1 = 1². Inductive
                       hypothesis: assume for some k ≥ 1 that
                       1 + 3 + ... + (2k - 1) = k². Step: the next odd number is
                       2(k + 1) - 1 = 2k + 1, so the sum to k + 1 is
                       k² + 2k + 1 = (k + 1)². The algebra uses the hypothesis exactly once. By
                       induction, the claim holds for every n ≥ 1. Check n = 4:
                       1 + 3 + 5 + 7 = 16 = 4².

                       **Example 2 - divisibility.** Claim: 3 divides n³ - n for every n ≥ 1.
                       Base: n = 1 gives 1 - 1 = 0 = 3 · 0. Hypothesis: assume
                       k³ - k = 3m for some integer m. Step:
                       (k + 1)³ - (k + 1) = k³ + 3k² + 3k + 1 - k - 1
                       = (k³ - k) + 3(k² + k) = 3m + 3(k² + k) = 3(m + k² + k). Since
                       m + k² + k is an integer, 3 divides the k + 1 case. By induction, the
                       claim holds for every n ≥ 1. Check n = 4: 64 - 4 = 60 = 3 · 20.

                       **Example 3 - an inequality with a threshold.** Claim: 2^n > n² for every
                       n ≥ 5. Base: n = 5 gives 32 > 25. Hypothesis: assume 2^k > k² for some
                       k ≥ 5. Step: 2^(k + 1) = 2 · 2^k > 2k². For k ≥ 5,
                       2k² - (k + 1)² = k² - 2k - 1 = (k - 1)² - 2 > 0, so
                       2k² > (k + 1)². Therefore 2^(k + 1) > (k + 1)². By induction, the claim
                       holds for every n ≥ 5. Note that the claim is false at n = 2 (4 = 4),
                       n = 3 (8 < 9) and n = 4 (16 = 16), while it is true at n = 1. That is why
                       the base must be 5 and the domain must be stated.

                       **Example 4 - diagnose a flawed induction.** Claim: every horse in a group
                       of n horses has the same colour, for every n ≥ 1. Base: n = 1 is trivial.
                       Step: assume any group of k horses is monochromatic. Take k + 1 horses and
                       remove one; the remaining k are monochromatic. Remove a different one; those
                       k are also monochromatic. The two groups overlap, so all k + 1 horses have
                       the same colour. The flaw appears at k = 1: removing one horse from a pair
                       leaves a group of one, and removing the other leaves the other group of one.
                       Two singleton groups need not overlap, so there is no common horse to force
                       equal colours. The transition from P(1) to P(2) therefore fails, and the
                       universal claim is false: two horses can differ. The base case is not enough;
                       the step must work for every k in the domain, including k = 1.

                       **Procedure.** Write P(n) and its domain. Verify the first allowed value. Say
                       “assume P(k) for an arbitrary k in the domain” and label that the inductive
                       hypothesis. Transform the k + 1 expression until the hypothesis appears, then
                       finish the algebra to the form P(k + 1). State the conclusion by induction,
                       and check the threshold and one small case. If a step uses an inequality or
                       divisibility fact, prove that auxiliary fact for every k in the domain; do not
                       assert it from examples. If the base is true but the step fails at the first
                       transition, repair the domain or the claim rather than hiding the gap."""
                   ),
                   terms=[
                       ("proof", "a chain of justified inferences from definitions and assumptions to a conclusion"),
                       ("predicate", "a statement P(n) that depends on an integer n and has a truth value for each n in the domain"),
                       ("base case", "the first value in the domain, verified directly to start the induction"),
                       ("inductive hypothesis", "the assumption that P(k) is true for an arbitrary fixed k in the domain"),
                       ("inductive step", "the proof that P(k) implies P(k + 1), for every allowed k, using the inductive hypothesis"),
                       ("principle of mathematical induction", "if P(base) holds and P(k) implies P(k + 1) for every k in the domain, then P(n) holds for every n in the domain"),
                       ("domain of induction", "the set of integers for which the predicate is claimed, such as n ≥ 1 or n ≥ 5"),
                       ("strong induction", "a variant that assumes P at every value from the base through k in order to prove P(k + 1)"),
                       ("counterexample", "a single case that disproves a universal claim"),
                       ("circular reasoning", "an argument that assumes the conclusion, or the very case being proved, as a premise"),
                   ]),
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
                   minutes=65, tags=["calculus", "engine:d1_limit"],
                   why=(
                       """A limit describes the value a function approaches near a, not necessarily
                       the value it takes at a. Write lim_{x→a} f(x) = L when f(x) can be made
                       arbitrarily close to L by taking x sufficiently close to a, but not equal to
                       a. “Not equal” is essential: f may be undefined at a, or f(a) may differ from
                       L, and the limit can still exist. The left-hand limit uses x < a; the
                       right-hand limit uses x > a. The two-sided limit exists exactly when both
                       one-sided limits exist and agree. Direct substitution works for polynomials
                       and for rational functions at points where the denominator is nonzero. When
                       substitution gives 0/0, the expression is indeterminate, not zero: factor and
                       cancel, multiply by a conjugate, or combine fractions before taking the
                       limit. When substitution gives a nonzero number over zero, the function is
                       unbounded near a or has different one-sided behaviour; check signs before
                       writing ∞ or saying the limit does not exist. Infinity describes unbounded
                       growth; it is not a real number. Continuity at a requires three things: f(a)
                       is defined, the two-sided limit exists, and the limit equals f(a). A
                       removable discontinuity is a hole where the limit exists but f(a) is missing
                       or different. A jump discontinuity has finite but unequal one-sided limits.
                       An infinite discontinuity has unbounded behaviour and usually a vertical
                       asymptote. A function can have a limit without being continuous, and it can
                       have a defined value without having a limit. For large |x|, divide by the
                       highest power of x to find a horizontal asymptote. Tables and graphs suggest
                       a limit; algebraic simplification and one-sided checks establish it. State
                       the domain, and do not cancel a factor that is zero at the limit point
                       without recording the restriction."""
                   ),
                   example=(
                       """**Example 1 - factor a removable hole.** Evaluate
                       lim_{x→3} (x² - 9)/(x - 3). Substitution gives 0/0. Factor the numerator:
                       (x² - 9)/(x - 3) = (x - 3)(x + 3)/(x - 3) = x + 3 for x ≠ 3. The limit is
                       3 + 3 = 6. The original function is undefined at x = 3, so its graph has a
                       hole at (3, 6); defining f(3) = 6 removes the discontinuity.

                       **Example 2 - rationalize a radical.** Evaluate
                       lim_{x→0} (√(x + 4) - 2)/x. Substitution gives 0/0. Multiply numerator and
                       denominator by the conjugate √(x + 4) + 2:
                       [(√(x + 4) - 2)(√(x + 4) + 2)]/[x(√(x + 4) + 2)]
                       = [(x + 4) - 4]/[x(√(x + 4) + 2)] = x/[x(√(x + 4) + 2)].
                       For x ≠ 0, cancel x, leaving 1/(√(x + 4) + 2). The limit is
                       1/(√4 + 2) = 1/4.

                       **Example 3 - compare one-sided limits.** Let
                       f(x) = x + 1 for x < 2, and f(x) = x² for x ≥ 2. As x approaches 2 from the
                       left, f(x) approaches 2 + 1 = 3. As x approaches 2 from the right, f(x)
                       approaches 2² = 4. The one-sided limits disagree, so the two-sided limit
                       does not exist. Also f(2) = 4, but that value cannot repair the mismatch.
                       The graph has a jump discontinuity at x = 2.

                       **Example 4 - infinite behaviour and a limit at infinity.** For
                       lim_{x→2} 1/(x - 2)², the denominator is positive and approaches 0 from
                       either side, so the reciprocal grows without bound: the limit is ∞. The
                       function is undefined at 2, and the line x = 2 is a vertical asymptote. By
                       contrast, lim_{x→2} 1/(x - 2) does not exist: it is -∞ from the left and
                       +∞ from the right. For lim_{x→∞} (3x² + 2)/(x² - 5), divide numerator
                       and denominator by x²: (3 + 2/x²)/(1 - 5/x²) → 3/1 = 3. The line y = 3 is
                       a horizontal asymptote. The symbol ∞ describes unbounded growth, not a real
                       limit.

                       **Procedure.** Try direct substitution first. If the result is finite and
                       the denominator is nonzero, that is the limit. If you get 0/0, simplify by
                       factoring, expanding, rationalizing or combining fractions, then substitute
                       again. For a piecewise function, compute each one-sided limit separately. If
                       the denominator approaches zero, check the sign on each side and distinguish
                       an infinite limit from a two-sided limit that does not exist. For x → ±∞,
                       divide by the highest power. To test continuity at a, verify that f(a) is
                       defined, the two-sided limit exists, and the two values agree. Classify a
                       failure as removable, jump or infinite, and confirm the conclusion with a
                       graph or a small table. The table is a check; the algebra is the proof."""
                   ),
                   terms=[
                       ("limit", "the value f(x) approaches as x approaches a, written lim_{x→a} f(x) = L"),
                       ("one-sided limit", "the value approached from only one side of a, either x < a or x > a"),
                       ("two-sided limit", "a limit that exists only when both one-sided limits exist and are equal"),
                       ("direct substitution", "evaluating a limit by substituting x = a when the expression is defined there"),
                       ("indeterminate form", "an expression such as 0/0 that does not determine a value until it is simplified"),
                       ("continuity at a point", "f(a) is defined, the two-sided limit exists, and the limit equals f(a)"),
                       ("removable discontinuity", "a hole where the limit exists but f(a) is undefined or differs from the limit"),
                       ("jump discontinuity", "a point where both one-sided limits are finite but unequal"),
                       ("infinite discontinuity", "a point where the function grows without bound and the graph usually has a vertical asymptote"),
                       ("asymptote", "a line the graph approaches arbitrarily closely; vertical asymptotes come from infinite limits and horizontal asymptotes from limits at infinity"),
                   ]),
            lesson("MATH-L4-01", 2, "Derivative Rules",
                   "Derivative rules are local linear approximations composed into a calculus.",
                   "Differentiate eight functions using power, product, quotient and chain rules.",
                   "Eight derivatives with the rule named at each step.",
                   minutes=70, tags=["calculus", "engine:d1_derivative"],
                   why=(
                       """A derivative is the instantaneous rate of change of a function at a
                       point, defined as the limit of the difference quotient:
                       f'(x) = lim_{h→0} [f(x + h) - f(x)]/h. The limit definition is the source
                       of every shortcut. The power rule says d/dx x^n = n x^(n - 1) for constant
                       n; the constant multiple and sum rules let you differentiate term by term.
                       The product rule is (u v)' = u'v + u v', not u'v'. The quotient rule is
                       (u/v)' = (u'v - u v')/v², with v not zero; the subtraction order matters.
                       The chain rule handles a composition: if y = f(g(x)), then
                       dy/dx = f'(g(x)) g'(x). Identify the outer function and the inner
                       function, differentiate the outer at the inner, then multiply by the inner
                       derivative. Every rule is a local linear approximation: near a point, a
                       differentiable function looks like its tangent line. A function must be
                       continuous to be differentiable, but continuity does not imply
                       differentiability; corners, cusps and vertical tangents can fail.
                       Rewrite radicals and reciprocals as powers before differentiating, and
                       simplify after differentiating when it makes the structure clearer. Label
                       the rule at each step, keep parentheses around composite inputs, and check
                       a derivative by expanding the original function when that is feasible.
                       Domain restrictions matter: a derivative can fail to exist where the
                       function is defined. Do not confuse the product rule with the chain rule,
                       and do not drop the inner derivative. The derivative of a constant is 0;
                       a linear term ax differentiates to a."""
                   ),
                   example=(
                       """**Example 1 - power and sum rules.** Differentiate
                       f(x) = 3x⁴ - 2x³ + 5x - 7. Differentiate each term:
                       d/dx(3x⁴) = 12x³, d/dx(-2x³) = -6x², d/dx(5x) = 5, and
                       d/dx(-7) = 0. Therefore f'(x) = 12x³ - 6x² + 5. The power rule lowers
                       each exponent by one and multiplies by the old exponent; the constant
                       term disappears.

                       **Example 2 - product rule.** Differentiate f(x) = (x² + 1)(3x - 4).
                       Let u = x² + 1 and v = 3x - 4, so u' = 2x and v' = 3. The product rule
                       gives f' = u'v + uv' = 2x(3x - 4) + (x² + 1)(3)
                       = 6x² - 8x + 3x² + 3 = 9x² - 8x + 3. Expand first as a check:
                       f = 3x³ - 4x² + 3x - 4, whose derivative is 9x² - 8x + 3. The two
                       methods agree.

                       **Example 3 - quotient rule.** Differentiate
                       f(x) = (2x + 1)/(x² + 3). Let u = 2x + 1 and v = x² + 3, so u' = 2 and
                       v' = 2x. Then f' = (u'v - uv')/v²
                       = [2(x² + 3) - (2x + 1)(2x)]/(x² + 3)²
                       = (2x² + 6 - 4x² - 2x)/(x² + 3)²
                       = (-2x² - 2x + 6)/(x² + 3)² = -2(x² + x - 3)/(x² + 3)². Check
                       at x = 0: the quotient is 1/3 and the derivative is 6/9 = 2/3.

                       **Example 4 - chain rule, including a radical.** Differentiate
                       f(x) = (3x² + 1)⁵. The outer function is u⁵ and the inner function is
                       u = 3x² + 1. The chain rule gives
                       f'(x) = 5(3x² + 1)⁴ · d/dx(3x² + 1) = 5(3x² + 1)⁴ · 6x
                       = 30x(3x² + 1)⁴. For g(x) = √(x² + 3x + 1), rewrite the radical as
                       (x² + 3x + 1)^(1/2). Then
                       g'(x) = (1/2)(x² + 3x + 1)^(-1/2) · (2x + 3)
                       = (2x + 3)/(2√(x² + 3x + 1)). In both cases the inner derivative is
                       part of the answer; omitting it is the most common chain-rule error.

                       **Procedure.** Identify the outermost structure before differentiating.
                       Rewrite radicals as fractional powers and reciprocals as negative powers.
                       For a sum, differentiate term by term. For a product, use u'v + uv'. For a
                       quotient, use (u'v - uv')/v² and keep the denominator squared; check the
                       subtraction order. For a composition, differentiate the outer function,
                       leave the inner function in place, and multiply by the inner derivative.
                       Simplify only after the rule is applied, and label each rule so another
                       reader can audit the step. Check a product by expanding it, check a
                       quotient at one convenient point, and check a chain rule by asking whether
                       the inner derivative appears. State any domain restriction, especially
                       where a denominator or an even root is involved."""
                   ),
                   terms=[
                       ("derivative", "the instantaneous rate of change f'(x), defined as the limit of the difference quotient"),
                       ("difference quotient", "the average rate [f(x + h) - f(x)]/h whose limit defines the derivative"),
                       ("power rule", "the rule d/dx x^n = n x^(n - 1) for constant n"),
                       ("constant multiple rule", "the rule d/dx[c f(x)] = c f'(x) for constant c"),
                       ("sum rule", "the rule that the derivative of a sum or difference is the sum or difference of the derivatives"),
                       ("product rule", "the rule (u v)' = u'v + u v' for a product of two differentiable functions"),
                       ("quotient rule", "the rule (u/v)' = (u'v - u v')/v² where v is nonzero"),
                       ("chain rule", "the rule d/dx f(g(x)) = f'(g(x)) g'(x) for a composition"),
                       ("composite function", "a function formed by applying one function to the output of another, such as f(g(x))"),
                       ("differentiability", "the property that a function has a derivative at a point; it implies continuity there but is not implied by it"),
                   ]),
            lesson("MATH-L4-01", 3, "Optimisation and Related Rates",
                   "A critical point is a candidate; the interval and the second derivative decide whether it is the answer.",
                   "Solve one optimisation and one related-rates problem with a diagram and units.",
                   "Two complete solutions with a candidate test.",
                   minutes=70, tags=["calculus", "optimisation"],
                   why=(
                       """Optimisation and related rates both begin with a relationship, but they
                       ask different questions. Optimisation seeks the largest or smallest value of
                       an objective over a feasible domain. A constraint lets you eliminate all but
                       one variable; after that, differentiate, solve for critical points, and
                       compare them with the endpoints and the domain. A zero derivative is only a
                       candidate: it may be a maximum, a minimum, or neither. On a closed
                       interval, the extreme value theorem guarantees that a continuous function
                       attains both a maximum and a minimum, and they occur at a critical point or
                       an endpoint. The second-derivative test classifies a critical point when
                       the second derivative is nonzero; otherwise use a sign chart. State units
                       and interpret the result. Related rates asks how one quantity changes with
                       time when another does. Draw the configuration at the instant in question,
                       name every quantity and rate, and write an equation relating the
                       quantities. Differentiate both sides with respect to time; the chain rule
                       supplies the rate factors. Substitute the instantaneous values after
                       differentiating, never before, because a changing quantity cannot be frozen
                       in the equation. Solve for the unknown rate and attach units and sign. A
                       negative rate means decrease. Keep constant quantities constant: a ladder's
                       length is fixed while its wall height and floor distance change. Check that
                       the sign and magnitude make sense. Both methods use the derivative as a
                       local rate, but optimisation compares candidates over a domain while
                       related rates connects two time derivatives through one equation. Do not
                       optimise a two-variable expression without applying the constraint, do not
                       assume every critical point is global, and do not differentiate after
                       substituting a changing value."""
                   ),
                   example=(
                       """**Example 1 - optimise a pen with a fixed fence.** A rectangular pen uses a
                       barn wall as one side and 40 m of fence for the other three sides. Let x be
                       the length of each side perpendicular to the wall; the side parallel to the
                       wall is 40 - 2x. The area is A(x) = x(40 - 2x) = 40x - 2x², with domain
                       0 < x < 20. Differentiate: A'(x) = 40 - 4x. Setting A' = 0 gives x = 10,
                       and the parallel side is 40 - 20 = 20 m. The area is
                       A(10) = 10 · 20 = 200 m². Since A''(x) = -4 < 0, the critical point is a
                       maximum. As x approaches 0 or 20, the area approaches 0, so this is the
                       global maximum on the feasible domain.

                       **Example 2 - optimise an open-top box.** A 12 cm square sheet has an x cm
                       square cut from each corner, and the flaps are folded up. The base is
                       12 - 2x on each side, so V(x) = x(12 - 2x)², with 0 < x < 6. Expand:
                       V = 4x³ - 48x² + 144x. Then V'(x) = 12x² - 96x + 144
                       = 12(x² - 8x + 12) = 12(x - 2)(x - 6). The only critical point inside the
                       domain is x = 2. The volume is V(2) = 2 · 8² = 128 cm³. Since
                       V''(x) = 24x - 96 and V''(2) = -48 < 0, this is a maximum. The endpoints
                       x = 0 and x = 6 give zero volume, so the critical point wins.

                       **Example 3 - a sliding ladder.** A 5 m ladder leans against a vertical
                       wall. The bottom slides away at 0.6 m/s. Let x be the distance from the
                       wall to the bottom and y the height of the top. Then x² + y² = 25.
                       When x = 3, y = 4. Differentiate with respect to time:
                       2x dx/dt + 2y dy/dt = 0, so dy/dt = -(x/y) dx/dt. Substituting
                       x = 3, y = 4 and dx/dt = 0.6 gives dy/dt = -(3/4)(0.6) = -0.45 m/s. The
                       top is falling at 0.45 m/s. The negative sign records the direction; the
                       speed is 0.45 m/s.

                       **Example 4 - an inflating balloon.** A spherical balloon inflates at
                       100 cm³/s. Its volume is V = (4/3)πr³. Differentiate with respect to time:
                       dV/dt = 4πr² dr/dt. At r = 5 cm,
                       100 = 4π(25) dr/dt = 100π dr/dt, so dr/dt = 1/π ≈ 0.318 cm/s. The
                       radius is increasing. Notice that V was differentiated while r was still a
                       variable; substituting r = 5 into V first would produce a constant and a
                       false rate of zero.

                       **Procedure.** For optimisation, draw and label the figure, write the
                       objective and the constraint, eliminate all but one variable, and state the
                       feasible domain. Differentiate, solve for critical points, evaluate the
                       objective at every critical point and endpoint, then justify the winner with
                       the second derivative or a sign chart. For related rates, draw the
                       configuration at the instant, name the variables and their rates, write the
                       relation, and differentiate both sides with respect to time before
                       substituting the instantaneous values. Solve for the requested rate, attach
                       units, and interpret the sign."""
                   ),
                   terms=[
                       ("optimisation", "finding the largest or smallest value of an objective over a feasible domain"),
                       ("objective function", "the quantity to be maximised or minimised, expressed in terms of the variables"),
                       ("constraint", "an equation or inequality that restricts the variables and relates them to one another"),
                       ("feasible domain", "the set of input values allowed by the constraints and the physical context"),
                       ("critical point", "a point where the derivative is zero or undefined"),
                       ("candidate test", "comparing critical values and endpoint values before selecting a global extremum"),
                       ("endpoint", "a boundary point of the domain where an extremum can occur even when the derivative is not zero"),
                       ("second-derivative test", "using the sign of f'' at a critical point to classify a local maximum or minimum"),
                       ("related rates", "a problem relating the time derivatives of quantities connected by an equation"),
                       ("implicit differentiation", "differentiating an equation relating variables with respect to time, applying the chain rule to each variable"),
                   ]),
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
                   minutes=65, tags=["calculus", "engine:d2_indefinite"],
                   why=(
                       """An antiderivative of f on an interval is a function F whose derivative
                       is f: F'(x) = f(x). Differentiation destroys constant information, so if F
                       is one antiderivative, every F(x) + C is also one; the graphs are vertical
                       shifts. Conversely, two antiderivatives of the same function on an interval
                       differ by a constant, because their difference has derivative zero. The
                       indefinite integral ∫f(x) dx denotes the whole family F(x) + C, not a
                       single function. Reverse the power rule by raising the exponent and
                       dividing by the new exponent: ∫x^n dx = x^(n + 1)/(n + 1) + C for
                       n ≠ -1. The exception is n = -1: ∫1/x dx = ln|x| + C on an interval not
                       containing zero. Rewrite radicals and reciprocals as powers before
                       integrating, and use the sum and constant-multiple rules term by term.
                       Always differentiate the result to verify it; the derivative of C is zero.
                       An initial condition, such as F(a) = b, selects one particular
                       antiderivative by solving for C. A second derivative requires two
                       integrations and two conditions. Keep the interval and units visible: an
                       antiderivative is local to an interval, and in motion problems velocity
                       and position have different units. Do not omit C in a general
                       antiderivative, and do not add a different constant to each term—one
                       constant represents the whole vertical shift. The definite integral is a
                       different object; it will be defined as a signed accumulation, while the
                       indefinite integral is a family of functions."""
                   ),
                   example=(
                       """**Example 1 - reverse the power rule term by term.** Find the general
                       antiderivative of f(x) = 6x² - 4x + 5. Raise each exponent by one and
                       divide by the new exponent: ∫6x² dx = 2x³, ∫-4x dx = -2x², and
                       ∫5 dx = 5x. Therefore F(x) = 2x³ - 2x² + 5x + C. Differentiate to
                       verify: F'(x) = 6x² - 4x + 5. The derivative of C is zero, so the check
                       cannot recover C; that is why the family is necessary.

                       **Example 2 - rewrite powers before integrating.** Find
                       ∫(3/x² + 2√x) dx. Rewrite the integrand as 3x^(-2) + 2x^(1/2). Then
                       ∫3x^(-2) dx = 3x^(-1)/(-1) = -3/x, and
                       ∫2x^(1/2) dx = 2x^(3/2)/(3/2) = (4/3)x^(3/2). Thus
                       F(x) = -3/x + (4/3)x^(3/2) + C. Differentiate:
                       3/x² + 2√x, because the derivative of (4/3)x^(3/2) is 2x^(1/2).

                       **Example 3 - use an initial condition.** Solve f'(x) = 4x - 3 with
                       f(1) = 5. Integrate: f(x) = 2x² - 3x + C. Substitute the condition:
                       f(1) = 2 - 3 + C = 5, so C = 6. The particular antiderivative is
                       f(x) = 2x² - 3x + 6. Check both conditions: f'(x) = 4x - 3 and
                       f(1) = 2 - 3 + 6 = 5.

                       **Example 4 - integrate twice.** Solve f''(x) = 12x with f'(0) = 2 and
                       f(1) = 5. First integrate: f'(x) = 6x² + C. The condition f'(0) = 2
                       gives C = 2, so f'(x) = 6x² + 2. Integrate again:
                       f(x) = 2x³ + 2x + D. The condition f(1) = 5 gives 2 + 2 + D = 5, so
                       D = 1. Therefore f(x) = 2x³ + 2x + 1. Verify: f'(x) = 6x² + 2,
                       f'(0) = 2, f''(x) = 12x, and f(1) = 5.

                       **Procedure.** Rewrite the integrand as a sum of powers, then reverse the
                       power rule term by term and add one constant C. Differentiate the result
                       and compare it with the original integrand. For an initial-value problem,
                       substitute the given point after integrating and solve for C. For a second
                       derivative, integrate twice and use both conditions, one for each constant.
                       State the interval and units, especially when the variable represents time
                       or a physical quantity. If the integrand contains 1/x, use ln|x| rather
                       than the power rule. Do not confuse the general family with a particular
                       solution, and do not omit the constant in a general antiderivative."""
                   ),
                   terms=[
                       ("antiderivative", "a function F whose derivative is the given function f on an interval"),
                       ("indefinite integral", "the family of all antiderivatives of f, written ∫f(x) dx = F(x) + C"),
                       ("constant of integration", "the arbitrary constant C that records the vertical shift of an antiderivative"),
                       ("general antiderivative", "the entire family F(x) + C before an initial condition is applied"),
                       ("particular antiderivative", "the single member of the family selected by an initial condition"),
                       ("initial condition", "a value such as F(a) = b used to solve for the constant of integration"),
                       ("power rule for antiderivatives", "the rule ∫x^n dx = x^(n + 1)/(n + 1) + C for n ≠ -1"),
                       ("integrand", "the function being integrated, the f(x) in ∫f(x) dx"),
                       ("differential equation", "an equation involving derivatives whose solution is a family of functions"),
                       ("second-order antiderivative", "the result of integrating a second derivative twice, requiring two conditions to fix two constants"),
                   ]),
            lesson("MATH-L4-02", 2, "Definite Integrals and Area",
                   "A definite integral is a signed accumulation over an interval.",
                   "Evaluate four definite integrals and interpret the sign of one.",
                   "Four evaluations and a signed-area explanation.",
                   minutes=70, tags=["calculus", "engine:d2_definite"],
                   why=(
                       """A definite integral accumulates a function over an interval. Partition
                       the interval into small pieces, multiply each piece's width by a sample
                       value of the function, and take a limit:
                       ∫_a^b f(x) dx = lim Σ f(x_i*) Δx. The result is a signed area: parts above
                       the x-axis count positive and parts below count negative. The fundamental
                       theorem of calculus connects this accumulation to antiderivatives: if
                       F'(x) = f(x) on the interval, then ∫_a^b f(x) dx = F(b) - F(a). The
                       constant of integration cancels because (F(b) + C) - (F(a) + C) =
                       F(b) - F(a), so a definite integral is a number, not a family. The lower
                       and upper limits matter: reversing them changes the sign, and equal limits
                       give zero. The integral is additive over adjacent intervals, so a split at
                       a zero of f separates positive and negative contributions. If f changes
                       sign, the integral gives the net signed area, not the total geometric area;
                       total area requires integrating |f| or splitting at the zeros. A definite
                       integral can be negative even though area is nonnegative. For velocity,
                       the integral is displacement, while total distance requires integrating
                       speed. The integrand should be continuous, or suitably integrable, on the
                       interval; watch for points outside its domain. Evaluate the antiderivative
                       at the upper limit first, subtract its value at the lower limit, and do not
                       attach +C to the final number. Use a geometric check when the region is a
                       rectangle, triangle or trapezium."""
                   ),
                   example=(
                       """**Example 1 - evaluate a polynomial.** Evaluate ∫_1^4 (2x + 1) dx. An
                       antiderivative is F(x) = x² + x. By the fundamental theorem,
                       F(4) - F(1) = (16 + 4) - (1 + 1) = 20 - 2 = 18. Check with geometry:
                       the graph is a trapezium with parallel vertical sides 3 and 9 and width 3,
                       so its area is (3 + 9)/2 · 3 = 18.

                       **Example 2 - integrate a radical.** Evaluate ∫_0^4 √x dx. Rewrite
                       √x = x^(1/2), so F(x) = (2/3)x^(3/2). Then
                       F(4) - F(0) = (2/3)(4^(3/2)) - 0 = (2/3)(8) = 16/3. The value is
                       positive because the graph lies above the axis on the interval.

                       **Example 3 - read a negative signed integral.** Evaluate
                       ∫_0^3 (x² - 4) dx. An antiderivative is F(x) = x³/3 - 4x. Then
                       F(3) - F(0) = (9 - 12) - 0 = -3. The function is negative on 0 < x < 2
                       and positive on 2 < x < 3. The negative part contributes -16/3 and the
                       positive part contributes 7/3, so the net signed area is -3. The total
                       geometric area is 16/3 + 7/3 = 23/3; the integral is not that total
                       because the signs cancel.

                       **Example 4 - integrate an absolute value by splitting.** Evaluate
                       ∫_0^2 |x - 1| dx. Split at x = 1, where the sign changes:
                       ∫_0^1 (1 - x) dx + ∫_1^2 (x - 1) dx. The first antiderivative is
                       x - x²/2, evaluated from 0 to 1 gives 1/2. The second is
                       x²/2 - x, evaluated from 1 to 2 gives (2 - 2) - (1/2 - 1) = 1/2.
                       The integral is 1, the total area of two triangles with base 1 and
                       height 1.

                       **Procedure.** Identify the integrand and the limits. Find an
                       antiderivative, then evaluate it at the upper limit and subtract its value
                       at the lower limit. Keep the brackets and limits visible so the subtraction
                       order is auditable. If the function changes sign, split at its zeros before
                       computing total geometric area. Use symmetry, a graph or a geometric formula
                       as a check. Reverse limits only when you also reverse the sign. State the
                       meaning of the result: an integral can be net area, displacement or another
                       accumulation, while geometric area is never negative."""
                   ),
                   terms=[
                       ("definite integral", "the signed accumulation ∫_a^b f(x) dx over an interval, a number rather than a family of functions"),
                       ("Riemann sum", "a sum of rectangle contributions f(x_i*) Δx whose limit defines the definite integral"),
                       ("limits of integration", "the lower limit a and upper limit b that specify the interval of accumulation"),
                       ("integrand", "the function f(x) being integrated"),
                       ("signed area", "area counted positive above the x-axis and negative below it"),
                       ("net area", "the value of a definite integral after positive and negative signed regions cancel"),
                       ("geometric area", "the nonnegative area between a graph and the x-axis, obtained by integrating absolute value or splitting at sign changes"),
                       ("fundamental theorem of calculus", "the theorem that ∫_a^b f(x) dx = F(b) - F(a) when F' = f"),
                       ("orientation of limits", "the rule that reversing the limits changes the sign of a definite integral"),
                       ("additivity over intervals", "the rule that ∫_a^b f + ∫_b^c f = ∫_a^c f when the intervals meet"),
                   ]),
            lesson("MATH-L4-02", 3, "Substitution and Parts",
                   "Integration techniques reverse differentiation rules; choosing a technique is pattern recognition.",
                   "Solve four integrals, two by substitution and two by parts.",
                   "Four solutions with the technique choice justified.",
                   minutes=70, tags=["calculus", "integration"],
                   why=(
                       """Substitution and integration by parts are reverse versions of the chain
                       and product rules. Substitution handles a composition whose inner
                       derivative is present. Let u = g(x), so du = g'(x) dx; rewrite the entire
                       integrand in u, integrate, then replace u by g(x) for an indefinite
                       integral. For a definite integral, change the limits with the substitution
                       and evaluate entirely in u; do not mix x-limits with a u-antiderivative.
                       Integration by parts handles a product: ∫u dv = uv - ∫v du. Choose u to
                       become simpler when differentiated and dv to be easy to integrate; LIATE
                       is a useful starting heuristic, not a law. The boundary term uv is part of
                       the answer, and a repeated application may be needed when the new integral
                       is simpler but not immediate. Powers of x paired with exponentials or
                       trigonometric functions usually call for parts; a logarithm alone can be
                       integrated by taking dv = dx. Verify every indefinite result by
                       differentiating, and check a definite result for sign and magnitude. Do
                       not forget du, the constant C, or the changed limits. A substitution that
                       leaves an x behind is incomplete; a parts choice that makes the integral
                       harder is a signal to swap u and dv. Some integrals have no elementary
                       antiderivative, so technique recognition includes knowing when to stop."""
                   ),
                   example=(
                       """**Example 1 - substitute an inner polynomial.** Evaluate
                       ∫2x(x² + 1)^5 dx. Let u = x² + 1, so du = 2x dx. The integral becomes
                       ∫u^5 du = u^6/6 + C. Back-substitute: (x² + 1)^6/6 + C. Differentiate
                       to verify: 6(x² + 1)^5(2x)/6 = 2x(x² + 1)^5.

                       **Example 2 - change the limits in a definite integral.** Evaluate
                       ∫_0^2 x√(x² + 1) dx. Let u = x² + 1, so du = 2x dx and x dx = du/2.
                       When x = 0, u = 1; when x = 2, u = 5. The integral becomes
                       (1/2)∫_1^5 u^(1/2) du = (1/2)(2/3)[u^(3/2)]_1^5
                       = (1/3)(5√5 - 1). The answer is positive because the integrand is
                       positive on the interval.

                       **Example 3 - integrate a product by parts.** Evaluate ∫x e^x dx.
                       Choose u = x and dv = e^x dx, so du = dx and v = e^x. Then
                       ∫x e^x dx = x e^x - ∫e^x dx = x e^x - e^x + C = e^x(x - 1) + C.
                       Differentiate: e^x(x - 1) + e^x = x e^x.

                       **Example 4 - integrate a logarithm by parts.** Evaluate ∫ln x dx for
                       x > 0. Choose u = ln x and dv = dx, so du = dx/x and v = x. Then
                       ∫ln x dx = x ln x - ∫1 dx = x ln x - x + C. Differentiate:
                       ln x + 1 - 1 = ln x. Taking dv = dx is the key move when the
                       integrand is a logarithm alone.

                       **Procedure.** Look for an inner function whose derivative appears in
                       the integrand; if it does, substitute and change the limits for a definite
                       integral. If the integrand is a product of unlike functions, try parts:
                       choose u to simplify under differentiation and dv to integrate easily,
                       then evaluate the boundary term. Repeat parts only when the remaining
                       integral is simpler. Check indefinite results by differentiating, and check
                       definite results against the sign and approximate size of the area. State
                       any domain restriction, especially for logarithms and even roots."""
                   ),
                   terms=[
                       ("substitution", "rewriting an integral in a new variable u = g(x) to reverse the chain rule"),
                       ("inner function", "the function g(x) whose derivative appears in the integrand during substitution"),
                       ("differential", "the expression du = g'(x) dx that converts the integral from x to u"),
                       ("change of limits", "replacing x = a and x = b with u = g(a) and u = g(b) in a definite substitution"),
                       ("integration by parts", "the rule ∫u dv = uv - ∫v du, reversing the product rule"),
                       ("boundary term", "the uv term in integration by parts, evaluated at the limits for a definite integral"),
                       ("repeated integration by parts", "applying the parts formula more than once when the remaining integral is still a product"),
                       ("LIATE heuristic", "a guideline for choosing u by logarithmic, inverse trigonometric, algebraic, trigonometric and exponential priority; not a law"),
                       ("antiderivative", "a function whose derivative is the integrand"),
                       ("verification by differentiation", "checking an indefinite integral by differentiating the result and recovering the original integrand"),
                   ]),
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
                   minutes=60, tags=["probability", "engine:e_prob"],
                   why=(
                       """A probability model starts with a sample space Ω, the set of all
                       possible outcomes, and assigns a number between 0 and 1 to every event.
                       The whole sample space has probability 1, and disjoint events add. When
                       outcomes are equally likely, an event's probability is its number of
                       outcomes divided by the size of the sample space. The complement rule,
                       P(A') = 1 - P(A), is often the shortest route when “at least one” or “not”
                       is easier to count. The addition rule,
                       P(A ∪ B) = P(A) + P(B) - P(A ∩ B), subtracts the overlap so it is not
                       counted twice; mutually exclusive events have empty intersection and need
                       no subtraction. Conditional probability restricts the sample space to B:
                       P(A|B) = P(A ∩ B)/P(B), provided P(B) > 0. This is not the same as
                       P(B|A); the condition changes the denominator and the interpretation. The
                       multiplication rule rearranges the definition:
                       P(A ∩ B) = P(A|B)P(B). Events are independent exactly when
                       P(A ∩ B) = P(A)P(B), equivalently P(A|B) = P(A) when the condition has
                       positive probability. Independence is a mathematical relationship, not a
                       claim that one event causes or excludes the other. Mutually exclusive events
                       with positive probability are not independent: if one occurs, the other
                       cannot. A two-way table organises counts and makes the relevant row,
                       column and total denominators visible. Sampling without replacement changes
                       the denominator and often the numerator, so later probabilities are
                       conditional on earlier draws. Check that every probability lies in [0,1],
                       that a union does not exceed 1, and that the sample space and event
                       definitions are stated before calculating."""
                   ),
                   example=(
                       """**Example 1 - count a sample space.** Roll two fair six-sided dice. The
                       sample space has 36 ordered outcomes. The sum is 7 in the six pairs
                       (1, 6), (2, 5), (3, 4), (4, 3), (5, 2) and (6, 1), so
                       P(sum = 7) = 6/36 = 1/6. By the complement rule,
                       P(sum ≠ 7) = 1 - 1/6 = 5/6. The order matters: (1, 6) and (6, 1) are
                       distinct outcomes in the sample space.

                       **Example 2 - subtract the overlap.** Draw one card from a standard
                       52-card deck. Let H be “heart” and K be “king.” There are 13 hearts and
                       4 kings, but the king of hearts is in both events. Therefore
                       P(H ∪ K) = P(H) + P(K) - P(H ∩ K)
                       = 13/52 + 4/52 - 1/52 = 16/52 = 4/13. Without the subtraction, the
                       king of hearts would be counted twice.

                       **Example 3 - condition on a row or column.** In a group of 100 students,
                       60 study mathematics, 45 study science, and 30 study both. The conditional
                       probability of mathematics given science is P(M|S) = 30/45 = 2/3, because
                       the denominator is now the 45 science students, not all 100. The reverse
                       conditional is P(S|M) = 30/60 = 1/2. The events are not independent:
                       P(M)P(S) = 0.60 · 0.45 = 0.27, while P(M ∩ S) = 0.30. Equivalently,
                       P(M|S) = 0.666... differs from P(M) = 0.60.

                       **Example 4 - sample without replacement.** A bag has 5 red and 3 blue
                       counters. Draw two without replacement. The first draw is red with
                       probability 5/8. Given that the first is red, 4 red and 3 blue remain, so
                       P(second red | first red) = 4/7. The multiplication rule gives
                       P(both red) = (5/8)(4/7) = 20/56 = 5/14. The second draw is conditional
                       because the first draw changed the composition of the bag.

                       **Procedure.** Define the sample space and each event before calculating.
                       Count equally likely outcomes when that model is justified. Use the
                       complement for “not” or “at least one,” and the addition rule when events
                       overlap. For a conditional probability, restrict the denominator to the
                       conditioning event. For a joint probability, multiply along a branch or use
                       the two-way table. To test independence, compare P(A ∩ B) with P(A)P(B),
                       or compare P(A|B) with P(A). Keep mutually exclusive and independent
                       separate, and update the denominator when sampling without replacement.
                       Finish by checking that the result is between 0 and 1 and that it answers
                       the event actually asked for."""
                   ),
                   terms=[
                       ("sample space", "the set Ω of all possible outcomes of an experiment"),
                       ("event", "a subset of the sample space, such as “the sum is 7”"),
                       ("probability measure", "a rule assigning each event a number in [0, 1], with P(Ω) = 1 and disjoint events adding"),
                       ("complement", "the event that A does not occur, with P(A') = 1 - P(A)"),
                       ("mutually exclusive", "events with empty intersection, so they cannot occur together"),
                       ("addition rule", "the rule P(A ∪ B) = P(A) + P(B) - P(A ∩ B)"),
                       ("conditional probability", "the probability of A given B, P(A|B) = P(A ∩ B)/P(B) when P(B) > 0"),
                       ("multiplication rule", "the rule P(A ∩ B) = P(A|B)P(B) = P(B|A)P(A)"),
                       ("independence", "the relationship P(A ∩ B) = P(A)P(B), equivalently P(A|B) = P(A) when defined"),
                       ("two-way table", "a cross-tabulation of counts or probabilities for two categorical variables"),
                   ]),
            lesson("MATH-L4-03", 2, "Describing Data",
                   "Centre and spread answer different questions; a mean without a spread can mislead.",
                   "Compute mean, median, range and standard deviation for two datasets and compare them.",
                   "A summary table and a comparison paragraph.",
                   minutes=60, tags=["statistics", "engine:e_mean"],
                   why=(
                       """Descriptive statistics turn a list of observations into a summary without
                       pretending the summary is the data. Centre answers “where is the middle?”
                       and spread answers “how far apart are the values?” The mean is the
                       arithmetic balance point, the median is the middle of the ordered values,
                       and the mode is the most frequent value or category. The mean uses every
                       observation and is pulled toward outliers; the median is resistant to them.
                       The range is the largest value minus the smallest, so one extreme value can
                       dominate it. The interquartile range, IQR = Q3 - Q1, is the spread of the
                       middle half and is more robust. Variance averages squared deviations from
                       the mean, and standard deviation is its square root, which returns to the
                       original units. For a sample, the usual formula is
                       s = sqrt(Σ(x_i - x̄)²/(n - 1)); a population variance divides by N.
                       Standard deviation is not a substitute for looking at the data: it is
                       sensitive to outliers and can hide a skewed shape. Report the sample size,
                       units and the version of the formula, and say whether the data are a sample
                       or a population. A five-number summary—minimum, Q1, median, Q3,
                       maximum—shows centre, spread and skew together. The 1.5 × IQR rule flags
                       possible outliers, but a flag is a prompt for inspection, not a verdict.
                       Two datasets can share a mean and median yet have very different spreads,
                       so a comparison must report both. A mean without a spread can make a
                       volatile process look stable and a stable one look risky."""
                   ),
                   example=(
                       """**Example 1 - centre with an outlier.** The values
                       4, 6, 6, 8, 10, 12, 40 have mean 86/7 ≈ 12.29, median 8, mode 6 and
                       range 40 - 4 = 36. The value 40 pulls the mean above six of the seven
                       observations, while the median stays at 8. Reporting only “mean 12.29”
                       would misrepresent a typical observation; the median and the outlier
                       together tell the more honest story.

                       **Example 2 - sample standard deviation.** For 2, 2, 4, 6, 6, the mean is
                       4. The deviations are -2, -2, 0, 2, 2, and their squares sum to 16.
                       With n = 5, the sample variance is 16/(5 - 1) = 4 and the sample standard
                       deviation is s = 2. The values are in the original units; the variance
                       would be in squared units.

                       **Example 3 - five-number summary and IQR.** For
                       3, 5, 7, 8, 9, 11, 13, 15, the median is (8 + 9)/2 = 8.5. The lower
                       half is 3, 5, 7, 8, so Q1 = (5 + 7)/2 = 6. The upper half is
                       9, 11, 13, 15, so Q3 = (11 + 13)/2 = 12. The IQR is 12 - 6 = 6 and
                       the range is 15 - 3 = 12. The outlier fences are
                       6 - 1.5(6) = -3 and 12 + 1.5(6) = 21; every observation lies inside,
                       so the 1.5 × IQR rule flags no outlier.

                       **Example 4 - same centre, different spread.** Dataset A is
                       2, 2, 4, 6, 6 and dataset B is 3, 3, 4, 5, 5. Both have mean 4 and
                       median 4. A has range 4 and sample standard deviation 2; B has range 2
                       and sample standard deviation 1. B is more consistent around the shared
                       centre. The matching means alone would hide that difference, which is why
                       centre and spread must be reported together.

                       **Procedure.** State n, units and whether the data are a sample or a
                       population. Order the values before finding the median and quartiles.
                       Compute the mean from the raw values, then deviations, squares, variance
                       and standard deviation. Report the range and IQR when robustness matters,
                       and inspect a dot plot or five-number summary for shape and outliers. When
                       comparing datasets, put the same statistics in a table and describe both
                       centre and spread. Round only at the end, keep units, and state a
                       limitation: a summary cannot show every cluster, gap or measurement
                       problem."""
                   ),
                   terms=[
                       ("mean", "the arithmetic average, the sum of the observations divided by n"),
                       ("median", "the middle value of ordered data, or the average of the two middle values when n is even"),
                       ("mode", "the value or category that occurs most often"),
                       ("range", "the difference between the largest and smallest observations"),
                       ("quartile", "Q1 and Q3, the medians of the lower and upper halves of ordered data"),
                       ("interquartile range", "IQR = Q3 - Q1, the spread of the middle half of the data"),
                       ("variance", "the average squared deviation from the mean; a sample variance divides by n - 1"),
                       ("standard deviation", "the square root of variance, measuring spread in the original units"),
                       ("outlier", "an observation far from the bulk of the data, often flagged by the 1.5 × IQR rule"),
                       ("five-number summary", "the minimum, Q1, median, Q3 and maximum of a dataset"),
                   ]),
            lesson("MATH-L4-03", 3, "Inference and Causation",
                   "A confidence interval quantifies uncertainty about a parameter; an association does not identify a cause.",
                   "Compute a confidence interval for a small sample and write a conclusion that does not overclaim.",
                   "An interval, a conclusion and a causal-limitation note.",
                   minutes=65, tags=["statistics", "inference"],
                   why=(
                       """Statistical inference uses a sample to say something about a population,
                       with uncertainty. A parameter is a fixed but unknown population quantity;
                       a statistic is computed from the sample. Random sampling makes the sample
                       representative in expectation, but any one sample varies. The standard
                       error of a sample mean is s/√n. For a small random sample, a confidence
                       interval for the mean uses the t distribution with n - 1 degrees of
                       freedom: x̄ ± t* s/√n. The interval is an estimate plus or minus a margin
                       of error. The confidence level describes the procedure over repeated
                       samples: about 95% of intervals built this way capture the fixed
                       parameter. It is not the probability that this particular interval
                       contains the parameter, and it is not the probability that a future
                       observation falls inside. A higher confidence level, more variability or
                       a smaller sample produces a wider interval. A confidence interval
                       addresses sampling uncertainty, not bias; a biased sample or bad
                       measurement can produce a narrow interval around the wrong value.
                       Association and causation are different claims. An observational study
                       can show that two variables move together, but confounding, reverse
                       causation and selection can explain the pattern. Random assignment in a
                       controlled experiment balances confounders in expectation and supports
                       causal language; it still has limits of compliance, blinding, scope and
                       generalisation. A cautious conclusion states the estimate, uncertainty,
                       population, design and limitations. It does not turn a correlation into
                       proof."""
                   ),
                   example=(
                       """**Example 1 - a small-sample confidence interval.** A random sample of
                       nine students studies a mean of 6.2 hours per week with sample standard
                       deviation 1.5 hours. The standard error is 1.5/√9 = 0.5. For 95%
                       confidence with 8 degrees of freedom, t* = 2.306. The margin of error is
                       2.306(0.5) = 1.153, so the interval is 6.2 ± 1.153, or about
                       [5.05, 7.35] hours. We are 95% confident in the procedure that produced
                       this interval; we do not say there is a 95% probability that the fixed
                       population mean lies between those numbers.

                       **Example 2 - confidence level changes width.** Using the same nine
                       observations, a 90% interval has t* = 1.860 and margin
                       1.860(0.5) = 0.93, giving [5.27, 7.13]. The 95% interval is wider
                       because it demands more coverage. The confidence level is a property of
                       the method across repeated samples, not a score attached to one interval.

                       **Example 3 - an association with a confounder.** An ice-cream shop
                       observes that drowning deaths rise on days with higher ice-cream sales.
                       The association is real in the data, but ice cream does not cause
                       drowning. Hot weather increases both ice-cream sales and swimming, so
                       temperature is a confounder. An observational association alone cannot
                       separate the effect of ice cream from the effect of weather.

                       **Example 4 - a randomized trial supports a scoped causal claim.** A
                       tutoring programme randomly assigns 120 volunteers to tutoring or a
                       control group. The tutored group gains 4.0 points more on average, with
                       a 95% confidence interval of [1.2, 6.8]. Because assignment was random,
                       the groups are balanced in expectation on measured and unmeasured
                       confounders, so a causal conclusion is defensible for this population:
                       “In this trial, tutoring caused an average gain of 4.0 points
                       (95% CI 1.2 to 6.8) for students like those enrolled.” The result does
                       not prove the same effect for every school, and compliance, blinding and
                       test alignment still need to be reported.

                       **Procedure.** State the population, sample, parameter and statistic.
                       Check whether the sample was random and whether the t-interval
                       assumptions are plausible. Compute the mean, sample standard deviation,
                       standard error and degrees of freedom, then use the stated confidence
                       level to find t*. Report the interval in context and interpret the
                       confidence level as a repeated-sampling property. For a causal question,
                       identify the design first: an observational association is not a causal
                       effect. Name plausible confounders, reverse causation and selection, then
                       say what design would support a stronger claim. End with a conclusion
                       that separates what was estimated, how uncertain it is, and what the study
                       cannot establish."""
                   ),
                   terms=[
                       ("population", "the entire group about which an inference is being made"),
                       ("sample", "the observed subset of the population used to compute statistics"),
                       ("parameter", "a fixed but usually unknown numerical summary of a population"),
                       ("statistic", "a numerical summary computed from a sample, such as x̄ or s"),
                       ("standard error", "the estimated standard deviation of a sample statistic; for a mean, s/√n"),
                       ("confidence interval", "an estimated range, x̄ ± t* s/√n for a mean, produced by a procedure with a stated coverage rate"),
                       ("confidence level", "the long-run proportion of intervals from repeated random samples that capture the parameter"),
                       ("t-distribution", "the sampling distribution used for a mean when the population standard deviation is unknown and the sample is small"),
                       ("confounding variable", "a variable associated with both the exposure and the outcome that can distort their apparent relationship"),
                       ("causation", "a claim that changing one factor would change another, supported by design and evidence rather than association alone"),
                   ]),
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
                   minutes=65, tags=["linear-algebra", "engine:d3_matadd"],
                   why=(
                       """A vector is an ordered list of coordinates, and a matrix is a
                       rectangular array that acts on vectors. A matrix represents a linear map:
                       it sends u + v to T(u) + T(v) and cv to cT(v), and its columns are the
                       images of the standard basis vectors. Matrix-vector multiplication is a
                       linear combination of those columns. Add matrices entrywise only when
                       their dimensions match; scalar multiplication scales every entry.
                       Matrix multiplication uses row-column dot products: an m × n matrix
                       times an n × p matrix gives an m × p matrix. The order is encoded by
                       (AB)x = A(Bx): B acts first, then A. Composition is associative but not
                       generally commutative—rotation then stretch is usually different from
                       stretch then rotation. The identity matrix leaves every vector
                       unchanged. To verify a composition, multiply the matrices, apply the
                       product to a test vector, and trace the same vector through the two
                       transformations in a diagram. A matrix can encode scaling, rotation,
                       shear, reflection, projection and systems of equations; pure translation
                       is affine rather than linear because it moves the origin. Dimension
                       compatibility, not squareness, decides whether a product exists. A zero
                       product does not imply a zero factor, and AB = AC does not generally
                       imply B = C."""
                   ),
                   example=(
                       """**Example 1 - matrix-vector multiplication.** Let
                       A = [[2, -1], [3, 0]] and v = (1, 2). Then
                       Av = (2(1) + (-1)(2), 3(1) + 0(2)) = (0, 3). The same result is the
                       column combination 1(2, 3) + 2(-1, 0) = (0, 3), which shows that the
                       columns of A are where the basis vectors are sent.

                       **Example 2 - addition and scalar multiplication.** With
                       A = [[2, -1], [3, 0]] and B = [[1, 4], [-2, 5]],
                       A + B = [[3, 3], [1, 5]]. Also
                       2A - B = [[4, -2], [6, 0]] - [[1, 4], [-2, 5]]
                       = [[3, -6], [8, -5]]. Addition is entrywise and requires equal
                       dimensions; the scalar 2 multiplies every entry of A.

                       **Example 3 - matrix multiplication is composition.** Let
                       R = [[0, -1], [1, 0]] be a 90° counterclockwise rotation and
                       S = [[2, 0], [0, 1]] be a horizontal stretch. Then
                       SR = [[0, -2], [1, 0]] and RS = [[0, -1], [2, 0]]. The products are
                       different. In SR, R acts first; in RS, S acts first. The notation is
                       read from the inside out when applied to a column vector:
                       (SR)v = S(Rv).

                       **Example 4 - verifying the composition with a diagram.** Apply both
                       products to (1, 1). For SR, rotate first: (1, 1) → (-1, 1), then
                       stretch horizontally: (-1, 1) → (-2, 1). For RS, stretch first:
                       (1, 1) → (2, 1), then rotate: (2, 1) → (-1, 2). A diagram with arrows
                       shows two different paths and two different endpoints:
                       SR: (1, 1) --R--> (-1, 1) --S--> (-2, 1);
                       RS: (1, 1) --S--> (2, 1) --R--> (-1, 2).
                       The matrix product agrees with the diagram, and the order matters.

                       **Procedure.** Record the dimensions before multiplying. For a
                       matrix-vector product, use row-column dot products or combine the
                       columns. For a matrix product, compute each entry as a row of the left
                       matrix dotted with a column of the right matrix; the inner dimensions
                       must match. Interpret AB as “B first, then A” when acting on a column
                       vector. Verify one composition by applying the product to a simple
                       vector and tracing that vector through the individual maps in a diagram.
                       Check units, orientation and the position of the origin. Use the
                       identity and associativity to simplify, but never assume commutativity
                       or cancellation without justification."""
                   ),
                   terms=[
                       ("vector", "an ordered list of coordinates, often drawn as an arrow from the origin"),
                       ("matrix", "a rectangular array of numbers that can represent a linear map"),
                       ("linear map", "a function preserving vector addition and scalar multiplication"),
                       ("matrix addition", "entrywise addition of matrices with identical dimensions"),
                       ("scalar multiplication", "multiplication of every entry of a matrix by one scalar"),
                       ("matrix multiplication", "the row-column product of an m × n matrix and an n × p matrix, giving an m × p matrix"),
                       ("composition", "applying one map after another; (AB)x = A(Bx) means B acts first"),
                       ("identity matrix", "the square matrix I with ones on the diagonal and zeros elsewhere, satisfying AI = IA = A"),
                       ("dimension compatibility", "the condition that the inner dimensions agree for a matrix product to be defined"),
                       ("non-commutative", "a property of matrix multiplication meaning AB is not generally equal to BA"),
                   ]),
            lesson("MATH-L4-04", 2, "Determinants and Systems",
                   "A determinant measures how a linear map scales area; zero means the map collapses a dimension.",
                   "Compute three determinants and use one to classify a system.",
                   "Three determinants and a system classification.",
                   minutes=65, tags=["linear-algebra", "engine:d3_det2"],
                   why=(
                       """The determinant is a single number attached to a square matrix. For a
                       2 × 2 matrix [[a, b], [c, d]], det(A) = ad - bc. Its absolute value is
                       the factor by which the map scales area, and its sign records whether
                       orientation is preserved or reversed. A 3 × 3 determinant similarly
                       measures signed volume scaling. Expand along a row or column using
                       cofactors: each entry is multiplied by the determinant of the minor
                       left after deleting its row and column, with sign (-1)^(i+j). A zero
                       determinant means the columns are linearly dependent and the map
                       collapses at least one dimension, so the matrix is singular and has no
                       inverse. A nonzero determinant means the map is invertible. For a 2 × 2
                       matrix, A⁻¹ = (1/det(A))[[d, -b], [-c, a]]. A linear system can be
                       written Ax = b, with A the coefficient matrix and [A | b] the augmented
                       matrix. If det(A) ≠ 0, the system has exactly one solution, which can
                       be found from A⁻¹b or by Cramer's rule. If det(A) = 0, there is no
                       unique solution, but the determinant alone cannot tell “none” from
                       “infinitely many”; row-reduce the augmented matrix to check
                       consistency. A consistent system with a free variable has infinitely
                       many solutions; an inconsistent row such as 0 = 5 means no solution.
                       Determinants respect det(AB) = det(A)det(B), det(Aᵀ) = det(A) and
                       det(A⁻¹) = 1/det(A), while swapping two rows changes the sign. A tiny
                       nonzero determinant indicates a nearly collapsed map and can make
                       numerical solving unstable."""
                   ),
                   example=(
                       """**Example 1 - a 2 × 2 determinant and area.** For
                       A = [[3, 1], [2, 4]], det(A) = 3(4) - 1(2) = 10. The columns
                       (3, 2) and (1, 4) span a parallelogram of area 10, so the map scales
                       area by 10. Since the determinant is nonzero, A is invertible:
                       A⁻¹ = (1/10)[[4, -1], [-2, 3]]. Multiplying A by this matrix gives the
                       identity, confirming the inverse.

                       **Example 2 - a 3 × 3 determinant.** For
                       A = [[2, 1, 0], [1, 3, 1], [0, 1, 2]], expand along the first row:
                       det(A) = 2 det([[3, 1], [1, 2]])
                       - 1 det([[1, 1], [0, 2]])
                       + 0 det([[1, 3], [0, 1]])
                       = 2(6 - 1) - 1(2 - 0) + 0 = 8. The determinant is nonzero, so the
                       columns are independent and the map scales signed volume by 8.

                       **Example 3 - a unique solution from a determinant.** Solve
                       2x + y = 5 and x + 3y = 10. The coefficient determinant is
                       D = 2(3) - 1(1) = 5. By Cramer's rule,
                       D_x = det([[5, 1], [10, 3]]) = 15 - 10 = 5 and
                       D_y = det([[2, 5], [1, 10]]) = 20 - 5 = 15. Thus x = 5/5 = 1 and
                       y = 15/5 = 3. Checking: 2(1) + 3 = 5 and 1 + 3(3) = 10.

                       **Example 4 - zero determinant still needs consistency.** The system
                       x + 2y = 3, 2x + 4y = 6 has coefficient determinant
                       1(4) - 2(2) = 0. The second equation is twice the first, so the solutions
                       are x = 3 - 2t, y = t for any real t: infinitely many. By contrast,
                       x + 2y = 3, 2x + 4y = 8 also has determinant zero, but the second
                       equation would require 6 = 8; there is no solution. The zero determinant
                       rules out uniqueness, while the augmented system decides between the two
                       remaining cases.

                       **Procedure.** Write the system as Ax = b. Compute the determinant,
                       expanding along a convenient row or column for a 3 × 3 matrix. If it is
                       nonzero, solve with an inverse or Cramer's rule and check the solution
                       in every original equation. If it is zero, form the augmented matrix
                       and row-reduce. A pivot in the constant column signals inconsistency;
                       otherwise a free variable signals infinitely many solutions. State the
                       classification explicitly, and remember that a determinant describes
                       signed area or volume scaling, not ordinary length."""
                   ),
                   terms=[
                       ("determinant", "a scalar associated with a square matrix; ad - bc for a 2 × 2 matrix, measuring signed area or volume scaling"),
                       ("minor", "the determinant left after deleting one row and one column from a matrix"),
                       ("cofactor", "a minor multiplied by the sign (-1)^(i+j), used in determinant expansion"),
                       ("invertible matrix", "a square matrix with a two-sided inverse, equivalently one whose determinant is nonzero"),
                       ("singular matrix", "a square matrix with determinant zero, whose columns are linearly dependent"),
                       ("inverse matrix", "the matrix A⁻¹ satisfying AA⁻¹ = A⁻¹A = I, when it exists"),
                       ("coefficient matrix", "the matrix of coefficients multiplying the variables in a linear system"),
                       ("augmented matrix", "the coefficient matrix with the constant column appended, used for consistency checks"),
                       ("consistent system", "a system with at least one solution"),
                       ("inconsistent system", "a system with no solution, often revealed by a row such as 0 = 5"),
                   ]),
            lesson("MATH-L4-04", 3, "Eigenvalues and Eigenvectors",
                   "An eigenvector is a direction a linear map does not rotate; its eigenvalue is the scaling along that direction.",
                   "Find eigenpairs for a 2×2 matrix and verify them geometrically.",
                   "A characteristic equation, eigenpairs and a sketch.",
                   minutes=70, tags=["linear-algebra", "eigenvalues"],
                   why=(
                       """An eigenvector of a square matrix A is a nonzero vector v whose
                       direction is preserved by the map: Av = λv for some scalar λ, the
                       eigenvalue. The map may stretch, compress or reverse the arrow, but it
                       does not rotate it onto a different line. A negative eigenvalue reverses
                       the direction, |λ| > 1 stretches, 0 < |λ| < 1 compresses, and λ = 0
                       collapses that direction. Rearranging gives (A - λI)v = 0, so a nonzero
                       eigenvector exists exactly when A - λI is singular:
                       det(A - λI) = 0. This is the characteristic equation. For a 2 × 2
                       matrix it becomes λ² - tr(A)λ + det(A) = 0, where the trace is the sum
                       of the diagonal entries. The two roots are the eigenvalues, and each
                       eigenspace is the null space of A - λI. Distinct real roots give two
                       independent directions. A repeated root may still have two independent
                       eigenvectors, but it may have only one; then the matrix is defective and
                       cannot be diagonalised. A real 2 × 2 matrix can also have complex
                       conjugate eigenvalues, as a rotation does; then there is no real
                       invariant line. Verify an eigenpair by computing Av and checking that it
                       equals λv, then sketch both v and Av on the same line through the
                       origin. If Av leaves that line, v is not an eigenvector. A basis of
                       eigenvectors diagonalises A as A = PDP⁻¹, which makes powers and
                       repeated transformations easy to analyse. Eigenvalues describe stability,
                       long-run growth and characteristic directions in systems, data and
                       differential equations."""
                   ),
                   example=(
                       """**Example 1 - distinct real eigenpairs.** For
                       A = [[4, 1], [2, 3]], tr(A) = 7 and det(A) = 10, so the characteristic
                       equation is λ² - 7λ + 10 = 0, giving λ = 5 and λ = 2. For λ = 5,
                       A - 5I = [[-1, 1], [2, -2]], so -x + y = 0 and v = (1, 1). For λ = 2,
                       A - 2I = [[2, 1], [2, 1]], so 2x + y = 0 and v = (1, -2). Check:
                       A(1, 1) = (5, 5) = 5(1, 1), and
                       A(1, -2) = (2, -4) = 2(1, -2). A sketch shows the invariant lines
                       y = x and y = -2x; each arrow stays on its line and is scaled.

                       **Example 2 - a negative eigenvalue.** For the diagonal matrix
                       A = [[3, 0], [0, -1]], the eigenvalues are 3 and -1, with eigenvectors
                       e₁ = (1, 0) and e₂ = (0, 1). The x-direction is stretched by 3; the
                       y-direction is reflected and left the same length because λ = -1.
                       Both coordinate axes are invariant lines, but the y-arrow points the
                       opposite way after the map.

                       **Example 3 - a repeated eigenvalue with one direction.** For
                       A = [[2, 1], [0, 2]], the characteristic equation is
                       (2 - λ)² = 0, so λ = 2 has algebraic multiplicity 2. But
                       A - 2I = [[0, 1], [0, 0]] forces y = 0, leaving only the eigenspace
                       spanned by (1, 0). The geometric multiplicity is 1, so the matrix is
                       defective. The map is a shear: most vectors acquire a vertical
                       component and leave their original line.

                       **Example 4 - a rotation with no real eigenvector.** For
                       A = [[0, -1], [1, 0]], tr(A) = 0 and det(A) = 1, so
                       λ² + 1 = 0. There are no real eigenvalues; the complex roots are ±i.
                       The map is a 90° rotation, and every nonzero real vector changes
                       direction. No real line through the origin is mapped to itself, so a
                       real eigenvector sketch is impossible.

                       **Procedure.** Compute the trace and determinant, write the
                       characteristic equation, and solve for the eigenvalues. For each
                       eigenvalue, solve (A - λI)v = 0 and choose a nonzero eigenvector.
                       Verify Av = λv directly and confirm that v and Av lie on the same line
                       through the origin. State the algebraic and geometric multiplicities
                       when a root repeats, and note when complex roots mean no real invariant
                       line. If two independent eigenvectors exist, form P from them and check
                       A = PDP⁻¹. Finish with a sketch of the invariant directions and a sentence
                       interpreting the scaling."""
                   ),
                   terms=[
                       ("eigenvalue", "a scalar λ for which Av = λv has a nonzero solution v"),
                       ("eigenvector", "a nonzero vector whose direction is preserved, possibly reversed, by a linear map"),
                       ("characteristic equation", "the equation det(A - λI) = 0 whose roots are the eigenvalues"),
                       ("characteristic polynomial", "the polynomial p(λ) = det(A - λI)"),
                       ("eigenspace", "the null space of A - λI, containing all eigenvectors for λ together with the zero vector"),
                       ("invariant line", "a line through the origin that a linear map sends to itself"),
                       ("trace", "the sum of the diagonal entries; for a 2 × 2 matrix it equals the sum of the eigenvalues"),
                       ("algebraic multiplicity", "the number of times an eigenvalue appears as a root of the characteristic polynomial"),
                       ("geometric multiplicity", "the dimension of the eigenspace for an eigenvalue"),
                       ("diagonalisable", "having enough independent eigenvectors to write A = PDP⁻¹ with D diagonal"),
                   ]),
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
                   minutes=75, tags=["calculus", "multivariable"],
                   why=(
                       """A function of several variables has a graph with many slopes. The
                       partial derivative with respect to x differentiates while holding the
                       other variables fixed, so f_x(a, b) is the slope of the slice in the
                       x-direction at (a, b); f_y is the slope of the perpendicular slice. The
                       gradient collects these partial derivatives into one vector,
                       ∇f = (f_x, f_y) in two variables or (f_x, f_y, f_z) in three. The
                       gradient lives in the input space, not on the graph. For a differentiable
                       function, the directional derivative in a unit direction u is
                       D_u f = ∇f · u. The gradient points in the direction of greatest
                       increase, and its magnitude is the maximum directional derivative. It is
                       perpendicular to the level curve f(x, y) = c, or the level surface in
                       three variables, because moving along a level set produces zero
                       first-order change. The tangent plane at (a, b) is
                       z = f(a, b) + f_x(a, b)(x - a) + f_y(a, b)(y - b), and the same
                       gradient is its normal vector. This plane is the linearisation of the
                       surface near the point. A critical point occurs where the gradient is
                       zero or undefined; the gradient alone does not classify it, because a
                       saddle can have a zero gradient too. When interpreting a gradient, state
                       the point, the coordinate directions and the units: a large component
                       means a steep slice in that direction, not necessarily the steepest
                       overall direction. Contour spacing gives a visual check—closely spaced
                       contours mean a large gradient. Continuous partial derivatives are
                       sufficient for differentiability, but their mere existence at a point is
                       not."""
                   ),
                   example=(
                       """**Example 1 - a polynomial gradient.** For
                       f(x, y) = x²y + 3xy², differentiate with respect to x while holding y
                       fixed: f_x = 2xy + 3y². Differentiate with respect to y while holding x
                       fixed: f_y = x² + 6xy. At (1, 2),
                       ∇f = (2(1)(2) + 3(2²), 1² + 6(1)(2)) = (4 + 12, 1 + 12) = (16, 13).
                       The value is f(1, 2) = 2 + 12 = 14. The gradient points toward the
                       greatest local increase, with maximum rate √425 = 5√17.

                       **Example 2 - an exponential gradient and a level curve.** For
                       g(x, y) = e^(xy), g_x = y e^(xy) and g_y = x e^(xy). At (0, 1),
                       ∇g = (1, 0), so the greatest increase is currently in the positive
                       x-direction and the y-component is flat to first order. The level curve
                       through the point is e^(xy) = 1, or xy = 0; near (0, 1) it is the vertical
                       line x = 0. The horizontal gradient is perpendicular to that vertical
                       level curve.

                       **Example 3 - a three-variable gradient.** For
                       h(x, y, z) = x²y + yz², h_x = 2xy, h_y = x² + z² and h_z = 2yz.
                       At (1, 2, 3), ∇h = (4, 1 + 9, 12) = (4, 10, 12). The gradient is a
                       vector in three-dimensional input space and is normal to the level
                       surface h = 20 through that point.

                       **Example 4 - directional derivative and tangent plane.** For
                       f(x, y) = x² + y² at (1, 2), ∇f = (2, 4) and f(1, 2) = 5. In the unit
                       direction u = (3/5, 4/5), the directional derivative is
                       ∇f · u = 2(3/5) + 4(4/5) = 22/5. The steepest ascent direction is
                       (2, 4)/√20 = (1, 2)/√5, with maximum rate 2√5. The tangent plane is
                       z = 5 + 2(x - 1) + 4(y - 2). The level curve through the point is the
                       circle x² + y² = 5, and the gradient is its outward normal.

                       **Procedure.** Identify the variables and the point. Differentiate one
                       variable at a time, treating the others as constants, and assemble the
                       gradient vector. Evaluate every component at the point. For a directional
                       derivative, normalize the direction before taking the dot product. Use
                       the gradient to state the steepest-ascent direction and maximum rate,
                       and write the tangent plane with the gradient as normal. Check the result
                       against a contour plot: the gradient should cross the level curve at a
                       right angle and point toward increasing values."""
                   ),
                   terms=[
                       ("partial derivative", "the derivative with respect to one variable while all other variables are held fixed"),
                       ("gradient", "the vector of all first partial derivatives of a function"),
                       ("directional derivative", "the rate of change in a specified unit direction, equal to the gradient dotted with that direction"),
                       ("level curve", "a curve f(x, y) = c in the domain where a two-variable function has a constant value"),
                       ("level surface", "a surface f(x, y, z) = c where a three-variable function has a constant value"),
                       ("tangent plane", "the plane through a surface point with the gradient as a normal vector, giving the best linear approximation there"),
                       ("linearisation", "the local affine approximation f(a) + ∇f(a) · (x - a)"),
                       ("steepest ascent", "the direction of the gradient, in which the function increases most rapidly"),
                       ("unit vector", "a vector of length 1, required when computing a directional derivative"),
                       ("critical point", "a point where the gradient is zero or undefined, candidate for a local extremum or saddle"),
                   ]),
            lesson("MATH-L5-01", 2, "Constrained Optimisation",
                   "A constraint reduces the feasible set; Lagrange multipliers find where the objective's gradient is parallel to the constraint's.",
                   "Solve one constrained optimisation and check the boundary.",
                   "A Lagrange solution with a contour plot.",
                   minutes=80, tags=["calculus", "optimisation"],
                   why=(
                       """A constrained optimisation problem asks for the largest or smallest
                       value of an objective f subject to a restriction g = c. The feasible set
                       is the part of the domain where the restriction holds. At a smooth
                       interior optimum, the level curve of f is tangent to the constraint
                       curve, so their normal vectors are parallel: ∇f = λ∇g. The scalar λ is
                       the Lagrange multiplier. This condition is necessary, not sufficient:
                       it identifies candidates, which must still be compared with boundary
                       points and checked in context. The equation gives one condition per
                       variable, and it is solved together with g = c. A constraint
                       qualification such as ∇g ≠ 0 is needed for the multiplier condition to
                       apply; a cusp or a degenerate constraint can hide an optimum. Boundaries
                       matter. If the feasible set has endpoints, corners or inequality edges,
                       evaluate the objective there separately and compare all candidate values.
                       A continuous objective on a closed, bounded feasible set attains a global
                       maximum and minimum, and those may occur only on the boundary. The
                       multiplier has a sensitivity interpretation: near the optimum, a small
                       increase in c changes the optimal value by approximately λ per unit,
                       often called a shadow price. Its sign and units must be interpreted in
                       context. With several constraints, the condition becomes a linear
                       combination of their gradients. A contour plot makes the logic visible:
                       grow or shrink the objective's level curve until it just touches the
                       constraint. The point of tangency is the candidate, while intersections
                       at the edge of the feasible set are boundary candidates."""
                   ),
                   example=(
                       """**Example 1 - a product with a sum constraint.** Maximise f(x, y) = xy
                       subject to x + y = 10 with x, y ≥ 0. Here ∇f = (y, x) and
                       ∇g = (1, 1), so y = λ and x = λ. Thus x = y, and the constraint gives
                       x = y = 5. The value is f(5, 5) = 25 and λ = 5. The boundary endpoints
                       (0, 10) and (10, 0) give f = 0, so the interior point is the global
                       maximum. On a contour plot, the hyperbola xy = 25 is tangent to the
                       line x + y = 10 at (5, 5).

                       **Example 2 - closest point to the origin.** Minimise
                       f(x, y) = x² + y² subject to x + 2y = 5. The condition
                       (2x, 2y) = λ(1, 2) gives 2x = λ and 2y = 2λ, so y = 2x. Substituting
                       into the constraint gives x + 4x = 5, hence x = 1 and y = 2. The minimum
                       value is f(1, 2) = 5, and λ = 2. Geometrically, the circle x² + y² = 5
                       is tangent to the line at (1, 2), the closest point on the line to the
                       origin.

                       **Example 3 - checking the boundary.** Maximise f(x, y) = x²y subject to
                       x + y = 6 with x, y ≥ 0. The conditions are 2xy = λ and x² = λ, so
                       2xy = x². Thus x = 0 or x = 2y. The case x = 0 lies on the boundary and
                       gives f = 0. The interior case x = 2y, together with x + y = 6, gives
                       y = 2 and x = 4. Then f(4, 2) = 32 and λ = 16. The endpoints (0, 6) and
                       (6, 0) also give 0, so (4, 2) is the global maximum.

                       **Example 4 - a Cobb-Douglas objective.** Maximise
                       f(x, y) = √(xy) subject to 2x + 3y = 12 with x, y ≥ 0. The gradients are
                       ∇f = (√y/(2√x), √x/(2√y)) and ∇g = (2, 3). Equating the ratios gives
                       3y = 2x. Substituting into the budget gives 2x + 2x = 12, so x = 3 and
                       y = 2. The maximum value is √6, with λ = √6/12. The boundary axes give
                       f = 0, so the interior tangency is the maximum. The contour xy = 6 is
                       tangent to the budget line at (3, 2).

                       **Procedure.** Write the objective and constraint, sketch or plot the
                       feasible set, and identify its boundary. Solve ∇f = λ∇g together with
                       g = c, eliminating λ or using ratios. Evaluate the objective at every
                       candidate and at all boundary endpoints or corners. Compare the values
                       and state whether the result is local or global. Check that the constraint
                       is smooth where the multiplier condition is used. Interpret λ in the
                       units of the objective per unit of the constraint, and finish with a
                       contour plot showing tangency or a boundary intersection."""
                   ),
                   terms=[
                       ("objective function", "the function f being maximised or minimised"),
                       ("constraint", "an equation or inequality that restricts the feasible choices"),
                       ("feasible set", "all points in the domain that satisfy the constraints"),
                       ("Lagrange multiplier", "the scalar λ in ∇f = λ∇g, measuring sensitivity to the constraint level"),
                       ("tangency condition", "at an interior optimum, the level curve of the objective touches the constraint curve"),
                       ("constraint qualification", "a regularity condition, often ∇g ≠ 0, needed for the Lagrange multiplier theorem"),
                       ("boundary point", "a feasible point on the edge of the feasible set, which must be checked separately"),
                       ("shadow price", "the approximate change in the optimal objective value per unit increase in the constraint level"),
                       ("stationary point", "a point where the relevant gradient condition holds and a candidate optimum is found"),
                       ("level curve", "a curve f(x, y) = c on which the objective is constant"),
                   ]),
            lesson("MATH-L5-01", 3, "Multiple Integrals and Vector Fields",
                   "A multiple integral accumulates over an area or volume; divergence and curl describe source and circulation.",
                   "Evaluate one double integral and interpret divergence at two points.",
                   "An integral evaluation and a vector-field sketch.",
                   minutes=80, tags=["calculus", "vector-calculus"],
                   why=(
                       """A double integral accumulates a quantity over a plane region, just as
                       a single integral accumulates along an interval. The Riemann sum
                       divides the region into small pieces of area ΔA, multiplies each by
                       f, and passes to the limit; for a positive height it measures signed
                       volume. Fubini's theorem lets a continuous double integral be
                       evaluated as an iterated integral, and the order can be reversed when
                       the bounds are rewritten correctly. A region is often described as
                       Type I, with y between functions of x, or Type II, with x between
                       functions of y; sketching it is the safest way to choose the order.
                       In polar coordinates the area element is dA = r dr dθ, not dr dθ,
                       because a small polar rectangle grows with radius. Triple integrals
                       extend the same accumulation to volume and average values. A vector
                       field assigns a vector to each point. The line integral ∫ F · dr adds
                       the tangential component along a curve, measuring work or
                       circulation; a surface integral of F · n measures flux, the flow
                       through the surface. Divergence is the scalar ∇ · F = P_x + Q_y + R_z.
                       Positive divergence means a local source, negative divergence a sink,
                       and zero divergence an incompressible field. Curl is the vector
                       ∇ × F; in two dimensions its scalar form Q_x - P_y measures local
                       counterclockwise rotation. These operators are local. Green's theorem
                       relates circulation around a closed plane curve to the double integral
                       of curl over the enclosed region. The divergence theorem relates flux
                       through a closed surface to the triple integral of divergence inside.
                       Stokes' theorem relates a line integral around a space curve to the
                       flux of curl through a spanning surface. These theorems are versions of
                       one boundary principle, not unrelated formulas. A field can rotate
                       without spreading, or spread without rotating. Zero curl on a simply
                       connected domain implies a conservative field, but a hole can break
                       that conclusion. To solve a problem, sketch the region or field, choose
                       coordinates and orientation, set the bounds, and integrate. State
                       whether an answer is an area, a volume, a mass, a circulation or a
                       flux, because the units reveal whether the setup is plausible."""
                   ),
                   example=(
                       """**Example 1 - a double integral over a rectangle.** Evaluate
                       ∬_R (x + 2y) dA over R = [0, 2] × [0, 1]. Integrating in y first,
                       the inner integral is xy + y² from y = 0 to y = 1, which gives x + 1.
                       Then ∫₀² (x + 1) dx = x²/2 + x evaluated from 0 to 2, which is
                       2 + 2 = 4. Reversing the order gives the same result:
                       ∫₀¹ (x²/2 + 2xy) from x = 0 to 2 is ∫₀¹ (2 + 4y) dy = 4.

                       **Example 2 - a triangular region and a change of order.** Evaluate
                       ∬_T x dA over the triangle 0 ≤ y ≤ x ≤ 1. With y first, the bounds are
                       y = 0 to y = x and x = 0 to x = 1:
                       ∫₀¹ ∫₀ˣ x dy dx = ∫₀¹ x² dx = 1/3. Reversing the order, x runs from
                       y to 1 while y runs from 0 to 1:
                       ∫₀¹ ∫_y¹ x dx dy = (1/2)∫₀¹ (1 - y²) dy = 1/2(1 - 1/3) = 1/3.
                       The two descriptions cover the same triangle, so the values agree.

                       **Example 3 - polar coordinates on a disk.** Evaluate
                       ∬_D (x² + y²) dA over the unit disk. In polar coordinates
                       x² + y² = r² and dA = r dr dθ, so the integral is
                       ∫₀^{2π} ∫₀¹ r³ dr dθ = 2π(1/4) = π/2. The extra factor r is part of
                       the area element; omitting it would give 2π/3, not π/2.

                       **Example 4 - divergence and curl at two points.** For
                       F(x, y) = (x², y), ∇ · F = 2x + 1 and
                       ∇ × F = (0 - 0)k = 0. At (1, 2), the divergence is 3, so a small
                       region there is a net source. At (-2, 1), the divergence is -3, so the
                       same field is a net sink there. The arrows near (1, 2) spread apart in
                       the x-direction, while those near (-2, 1) crowd together as x
                       increases. The curl is zero everywhere, so the field has no local
                       rotation; because the plane is simply connected, it is conservative,
                       with potential x³/3 + y²/2.

                       **Procedure.** Sketch the region and label its boundary. Decide which
                       variable to integrate first, rewrite the bounds, and include the
                       correct area or volume element, especially r in polar coordinates.
                       Evaluate the inner integral, then the outer one, and check units and
                       reasonableness. For a vector field, draw sample arrows and compute the
                       relevant partial derivatives before interpreting divergence or curl.
                       State whether the result is local or global, and check orientation
                       before applying Green's, divergence or Stokes' theorem."""
                   ),
                   terms=[
                       ("double integral", "the limit of sums of f times small areas over a plane region, giving signed volume or accumulated quantity"),
                       ("iterated integral", "a multiple integral evaluated as nested one-variable integrals with explicit bounds"),
                       ("Fubini's theorem", "a continuity condition under which a double integral can be evaluated in either order"),
                       ("polar area element", "the area element dA = r dr dθ used in polar coordinates"),
                       ("vector field", "an assignment of a vector to each point in a region"),
                       ("line integral", "the integral of a field's tangential component along a curve, measuring work or circulation"),
                       ("flux", "the flow of a vector field through a curve or surface, computed from its normal component"),
                       ("circulation", "the line integral of a vector field around a closed curve, measuring net rotation"),
                       ("divergence", "the scalar ∇ · F measuring local source strength or expansion"),
                       ("curl", "the vector ∇ × F measuring local rotation; in two dimensions its scalar is Q_x - P_y"),
                   ]),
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
                   minutes=75, tags=["differential-equations"],
                   why=(
                       """A differential equation relates an unknown function to its
                       derivatives. The order is the highest derivative present, and a
                       first-order equation involves only y and dy/dx. Its general solution
                       is a family of functions with an arbitrary constant; an initial
                       condition selects one particular member of that family. A separable
                       equation can be written as dy/dx = f(x)g(y). When g(y) is nonzero near
                       the solution, separate the variables and integrate both sides:
                       ∫ dy/g(y) = ∫ f(x) dx + C. The constant belongs on one side; adding
                       constants to both sides and renaming them is harmless but can obscure
                       the algebra. The result may be explicit, with y isolated, or implicit,
                       with y defined by a relation. Either is a solution if differentiating
                       the relation reproduces the original equation. Separation can lose
                       solutions. If g(c) = 0, the constant function y = c is an equilibrium
                       solution, and dividing by g(y) removes it from the integrated family.
                       Check those constant solutions separately and include them when the
                       initial condition selects them. An initial value problem also has an
                       interval of validity: the largest connected interval containing the
                       initial x-value on which the solution is defined and differentiable.
                       A formula may look valid algebraically while a denominator, logarithm
                       or square root fails beyond a nearby point. Solutions can blow up in
                       finite time, so the interval is part of the answer, not a cosmetic
                       detail. Always verify a candidate by substitution. A slope field gives
                       a geometric check before solving, and numerical methods help when no
                       elementary antiderivative exists. First-order linear equations such as
                       y' + P(x)y = Q(x) use an integrating factor; separable equations are a
                       special case. Exponential growth and decay, Newton cooling and simple
                       mixing models are all separable, which is why the method is worth
                       recognising quickly."""
                   ),
                   example=(
                       """**Example 1 - exponential growth.** Solve dy/dx = 2xy with y(0) = 3.
                       Separate: dy/y = 2x dx, so ln|y| = x² + C and y = Ce^{x²}. The
                       equilibrium y = 0 was lost when dividing by y. The initial condition
                       gives 3 = Ce⁰, so C = 3 and y = 3e^{x²}. This is valid for all real x,
                       and differentiating gives y' = 6x e^{x²} = 2x(3e^{x²}).

                       **Example 2 - an implicit family.** Solve dy/dx = x/y with y(0) = 2.
                       Separate: y dy = x dx, so y²/2 = x²/2 + C, or y² - x² = K. The
                       initial condition gives 4 - 0 = K, so y² - x² = 4. The positive branch
                       satisfying y(0) = 2 is y = √(x² + 4), defined for all real x. The
                       implicit relation contains both branches; the initial value selects
                       one.

                       **Example 3 - a finite-time blow-up.** Solve dy/dx = y² with y(0) = 1.
                       Separate: dy/y² = dx, so -1/y = x + C and y = -1/(x + C). The
                       equilibrium y = 0 is lost in the division. Using y(0) = 1 gives
                       1 = -1/C, so C = -1 and y = 1/(1 - x). The largest interval containing
                       x = 0 is (-∞, 1); the solution tends to infinity as x approaches 1 from
                       the left and is not defined at x = 1.

                       **Example 4 - Newton cooling.** A body at 90°C cools in a room at 20°C
                       according to dT/dt = -k(T - 20), with k > 0 and T(0) = 90. Separate:
                       dT/(T - 20) = -k dt, so ln|T - 20| = -kt + C and
                       T = 20 + Ce^{-kt}. The initial condition gives 90 = 20 + C, so C = 70
                       and T(t) = 20 + 70e^{-kt}. On t ≥ 0 the temperature decreases toward
                       the room temperature 20°C, and the solution remains above 20°C.

                       **Procedure.** Put the equation in dy/dx = f(x)g(y) form. Record every
                       constant solution g(y) = 0 before dividing. Separate, integrate both
                       sides, and keep one constant of integration. Apply the initial
                       condition to choose the constant and the correct branch. Solve
                       explicitly if possible, otherwise state the implicit relation. Find
                       the maximal interval containing the initial point, excluding zeros of
                       denominators, logarithms and square roots. Verify by differentiating
                       and check the result against a slope field or the physical behaviour."""
                   ),
                   terms=[
                       ("differential equation", "an equation involving an unknown function and one or more of its derivatives"),
                       ("order", "the highest derivative appearing in a differential equation"),
                       ("general solution", "a family of solutions containing the appropriate arbitrary constants"),
                       ("particular solution", "one member of the solution family selected by an initial condition"),
                       ("initial value problem", "a differential equation together with the value of the solution at a starting point"),
                       ("separable equation", "a first-order equation that can be written as dy/dx = f(x)g(y)"),
                       ("implicit solution", "a relation defining the solution without isolating y as an explicit formula"),
                       ("equilibrium solution", "a constant solution y = c, occurring where the rate function vanishes"),
                       ("singular solution", "a solution not obtained from the general family, often an equilibrium lost by division"),
                       ("interval of validity", "the largest connected interval containing the initial point on which the solution is defined and differentiable"),
                   ]),
            lesson("MATH-L5-02", 2, "Second-Order Linear Equations",
                   "A second-order linear equation needs two independent solutions and two initial conditions.",
                   "Solve two constant-coefficient equations with distinct and repeated roots.",
                   "Two solutions with the basis stated.",
                   minutes=80, tags=["differential-equations", "linear"],
                   why=(
                       """A second-order linear equation relates y, y' and y'' linearly. In
                       homogeneous constant-coefficient form it is ay'' + by' + cy = 0.
                       Because differentiation preserves exponentials, substitute y = e^{rx}
                       to obtain the characteristic equation ar² + br + c = 0. Its roots
                       determine the solution. Distinct real roots r₁ and r₂ give the basis
                       e^{r₁x}, e^{r₂x}; every solution is a combination of them. A repeated
                       root r gives only one exponential from the characteristic equation, so
                       a second independent solution is xe^{rx}, obtained by reduction of
                       order. Writing C₁e^{rx} + C₂e^{rx} would collapse to one constant and
                       would not cover the full solution space. Complex conjugate roots
                       α ± iβ give e^{αx}cos(βx) and e^{αx}sin(βx), the real oscillatory
                       basis. The superposition principle says that combinations of solutions
                       are solutions, and a fundamental set of two independent solutions spans
                       the whole solution space. Independence is measured by the Wronskian
                       W = y₁y₂' - y₁'y₂, which must be nonzero on the interval. Two initial
                       conditions, usually y(x₀) and y'(x₀), determine the two constants
                       uniquely when the Wronskian is nonzero. Constant-coefficient equations
                       have solutions on the whole real line unless a coefficient is singular,
                       so the interval is usually all real numbers. A nonhomogeneous equation
                       adds a particular solution to the homogeneous family; the homogeneous
                       part still supplies the two arbitrary constants. In applications,
                       distinct real roots often describe overdamped decay, repeated roots
                       critical damping, and complex roots damped oscillation. Always
                       substitute the proposed solution and its derivatives back into the
                       equation, check both initial conditions, and state the basis before
                       giving the general solution."""
                   ),
                   example=(
                       """**Example 1 - distinct real roots.** Solve y'' - 5y' + 6y = 0 with
                       y(0) = 1 and y'(0) = 0. The characteristic equation is
                       r² - 5r + 6 = (r - 2)(r - 3) = 0, so r = 2 or r = 3. The basis is
                       e^{2x}, e^{3x}, and y = C₁e^{2x} + C₂e^{3x}. The initial conditions
                       give C₁ + C₂ = 1 and 2C₁ + 3C₂ = 0. Solving gives C₁ = 3 and
                       C₂ = -2, so y = 3e^{2x} - 2e^{3x}. It satisfies y(0) = 1 and
                       y'(0) = 6 - 6 = 0.

                       **Example 2 - a repeated root.** Solve y'' - 4y' + 4y = 0 with
                       y(0) = 2 and y'(0) = 1. The characteristic equation is
                       r² - 4r + 4 = (r - 2)² = 0, so r = 2 is repeated. The basis is
                       e^{2x}, xe^{2x}, and y = (C₁ + C₂x)e^{2x}. The first condition gives
                       C₁ = 2. Differentiating gives y' = (2C₁ + C₂ + 2C₂x)e^{2x}, so
                       y'(0) = 2C₁ + C₂ = 1. Thus 4 + C₂ = 1 and C₂ = -3, giving
                       y = (2 - 3x)e^{2x}.

                       **Example 3 - complex roots.** Solve y'' + 4y = 0 with y(0) = 1 and
                       y'(0) = 2. The characteristic equation is r² + 4 = 0, so
                       r = ±2i. The real basis is cos 2x, sin 2x, and
                       y = C₁cos 2x + C₂sin 2x. The initial conditions give C₁ = 1 and
                       2C₂ = 2, so y = cos 2x + sin 2x. This is a pure oscillation with
                       period π.

                       **Example 4 - damped oscillation.** Solve y'' + 4y' + 5y = 0 with
                       y(0) = 1 and y'(0) = 0. The characteristic equation is
                       r² + 4r + 5 = 0, whose roots are -2 ± i. The basis is
                       e^{-2x}cos x, e^{-2x}sin x, and
                       y = e^{-2x}(C₁cos x + C₂sin x). The first condition gives C₁ = 1.
                       Differentiating and evaluating at 0 gives -2C₁ + C₂ = 0, so C₂ = 2.
                       Thus y = e^{-2x}(cos x + 2sin x), a damped oscillation tending to 0.

                       **Procedure.** Write the equation in standard linear form and form its
                       characteristic equation. Factor or use the quadratic formula, then
                       classify the roots. Write the corresponding basis: two exponentials
                       for distinct real roots, e^{rx} and xe^{rx} for a repeated root, or
                       damped cosine and sine for complex roots. Form the general solution
                       with two constants. Apply both initial conditions, solve the resulting
                       linear system, and state the basis and interval. Verify by substitution
                       and check the qualitative behaviour."""
                   ),
                   terms=[
                       ("second-order linear equation", "an equation involving y'' and lower derivatives, with the unknown function and its derivatives appearing linearly"),
                       ("homogeneous equation", "a linear differential equation whose right-hand side is zero"),
                       ("characteristic equation", "the quadratic ar² + br + c = 0 obtained by substituting y = e^{rx} into a constant-coefficient equation"),
                       ("fundamental set", "two linearly independent solutions whose combinations give every solution of a second-order homogeneous equation"),
                       ("Wronskian", "the determinant W = y₁y₂' - y₁'y₂, nonzero on an interval when the solutions form a fundamental set"),
                       ("repeated root", "a double root r of the characteristic equation, requiring the second solution xe^{rx}"),
                       ("complex conjugate roots", "roots α ± iβ, leading to the real basis e^{αx}cos βx and e^{αx}sin βx"),
                       ("superposition principle", "the fact that linear combinations of solutions of a homogeneous linear equation are also solutions"),
                       ("initial value problem", "a differential equation with specified values of y and y' at a starting point"),
                       ("damping", "the decay of oscillatory motion caused by a first-derivative term, classified as overdamped, critically damped or underdamped"),
                   ]),
            lesson("MATH-L5-02", 3, "Direction Fields and Numerics",
                   "A direction field shows the family of solutions before any formula is found.",
                   "Sketch a direction field and compare Euler's method with the analytic solution.",
                   "A field sketch and an error table.",
                   minutes=80, tags=["differential-equations", "numerical"],
                   why=(
                       """A first-order equation y' = f(x, y) assigns a slope to every point
                       where f is defined. A direction field, or slope field, draws a short
                       segment with that slope at a grid of points. A solution curve must be
                       tangent to every segment it crosses, so the field reveals the
                       qualitative behaviour before any formula is found. An isocline
                       f(x, y) = c connects points where the segments have the same slope;
                       the nullcline f = 0 is the isocline of horizontal segments. For an
                       autonomous equation y' = f(y), the zeros of f give equilibrium
                       solutions, and the sign of f between them tells whether nearby
                       solutions rise or fall. A direction field is evidence, not a proof:
                       it can suggest existence, uniqueness, asymptotes and blow-up, but those
                       claims still need analysis. Euler's method turns the field into a
                       numerical solution. Starting from (x₀, y₀), choose a step size h and
                       follow the tangent line: y_{n+1} = y_n + h f(x_n, y_n), with
                       x_{n+1} = x_n + h. This is explicit Euler. The local truncation error
                       per step is O(h²), while the accumulated global error over a fixed
                       interval is O(h) for a smooth field. Halving h usually roughly halves
                       the global error, but the constant and the interval matter. A table of
                       x, Euler y, exact y and absolute error makes the comparison concrete.
                       Stability is separate from accuracy. For the test equation
                       y' = -λy, Euler multiplies the error by 1 - λh at each step, so the
                       method is stable only when |1 - λh| < 1. A step that is too large can
                       oscillate or diverge even when the exact solution decays. A step that
                       is too small accumulates round-off and costs time. Improved Euler and
                       Runge-Kutta methods use extra slope samples to achieve higher order.
                       Use the direction field first, choose a step and interval explicitly,
                       compute a table, compare with an exact solution when one exists, and
                       report both the approximation and its error."""
                   ),
                   example=(
                       """**Example 1 - reading a direction field.** For y' = x + y, the
                       segment at (0, 0) has slope 0, at (1, 1) it has slope 2, and at
                       (-1, 0) it has slope -1. The isoclines are the lines x + y = c, on
                       which every segment has slope c; the nullcline x + y = 0 consists of
                       horizontal segments. A sketch shows solution curves crossing these
                       lines with the indicated slopes. The general solution is
                       y = Ce^x - x - 1, so the field's curves approach the particular line
                       y = -x - 1 only when C = 0; other solutions bend away exponentially.

                       **Example 2 - Euler versus the exact exponential.** Solve y' = y
                       numerically from y(0) = 1 on [0, 1]. With h = 0.5, Euler gives
                       y(0.5) = 1.5 and y(1) = 2.25, while e ≈ 2.71828, so the error at
                       x = 1 is about 0.468. With h = 0.25, the values are 1.25, 1.5625,
                       1.953125 and 2.441406, giving an error of about 0.277. Halving the
                       step nearly halves the final error, consistent with first-order
                       global error. The approximation is always below the exact solution
                       here because the tangent-line steps underestimate the convex
                       exponential.

                       **Example 3 - stability of a decaying solution.** For y' = -2y with
                       y(0) = 1, the exact solution is e^{-2x}. Euler with h = 0.5 gives
                       y(0.5) = 0, while the exact value is about 0.368, an error of 0.368.
                       With h = 0.25, Euler gives 0.5 then 0.25, an error of about 0.118.
                       The Euler multiplier is 1 - 2h: it is 0 at h = 0.5 and 0.5 at
                       h = 0.25. If h > 1, the multiplier has magnitude greater than 1, so
                       the numerical solution oscillates and grows even though the exact
                       solution decays.

                       **Example 4 - a logistic direction field.** For y' = y(1 - y), the
                       equilibria are y = 0 and y = 1. Between them, y' is positive, so
                       solutions rise toward 1; above 1, y' is negative, so they fall back
                       toward 1; below 0, y' is negative, so they move away from 0. The
                       isoclines satisfy y(1 - y) = c, with horizontal segments at the two
                       equilibria and maximum slope 1/4 at y = 1/2. The                       field shows the characteristic logistic approach to 1 without solving the equation.

                       **Procedure.** Plot segments at a grid of points, marking isoclines
                       and equilibria. Sketch representative solution curves through the
                       field. For a numerical solution, record f, the initial point, the
                       step size and the interval. Apply Euler's recurrence one row at a
                       time, keeping a table of x, y, exact y and error when an exact solution
                       is available. Halve the step to test convergence and check stability
                       when the equation has a decaying mode. Interpret the result with the
                       direction field and state the approximation's limitations."""
                   ),
                   terms=[
                       ("direction field", "a grid of short segments whose slopes equal f(x, y), showing the qualitative flow of solutions"),
                       ("isocline", "a curve f(x, y) = c along which all direction-field segments have the same slope c"),
                       ("solution curve", "a curve tangent to the direction field that satisfies the differential equation"),
                       ("equilibrium solution", "a constant solution y = c of an autonomous equation, occurring where f(c) = 0"),
                       ("Euler's method", "the explicit recurrence y_{n+1} = y_n + h f(x_n, y_n) for approximating a solution"),
                       ("step size", "the increment h between successive x-values in a numerical method"),
                       ("local truncation error", "the error introduced in one step, of order h² for Euler's method"),
                       ("global error", "the accumulated error at a fixed x, of order h for Euler's method"),
                       ("numerical stability", "the property that errors do not grow from step to step, often requiring a restriction on h"),
                       ("initial value problem", "a differential equation together with a starting value that selects one solution"),
                   ]),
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
                   minutes=70, tags=["logic", "proof"],
                   why=(
                       """Logic is the grammar of precise mathematical claims. A proposition
                       is a declarative sentence with exactly one truth value; questions,
                       commands and ambiguous sentences are not propositions until they are
                       made precise. Connectives build compound claims: ¬P negates P,
                       P ∧ Q asserts both, P ∨ Q asserts at least one, and P → Q is an
                       implication. The implication is false only when P is true and Q is
                       false. It is equivalent to ¬P ∨ Q and to its contrapositive
                       ¬Q → ¬P. The converse Q → P and the inverse ¬P → ¬Q are not
                       equivalent to the original. A truth table makes every case visible
                       and is the simplest proof of a logical equivalence. Quantifiers
                       extend a predicate over a domain. ∀x P(x) says that P holds for
                       every element of the domain; ∃x P(x) says that it holds for at
                       least one. The domain matters: “every number is positive” is false
                       over the integers and true over the positive integers. Negation
                       moves across a quantifier and negates the predicate:
                       ¬∀x P(x) is equivalent to ∃x ¬P(x), and ¬∃x P(x) is equivalent
                       to ∀x ¬P(x). Negating an implication is not another implication:
                       ¬(P → Q) is P ∧ ¬Q. A counterexample disproves a universal claim;
                       one example proves an existential claim but never proves a
                       universal one. Nested quantifiers must be read in order. In
                       ∀x ∃y R(x, y), the witness y may depend on x; in ∃y ∀x R(x, y),
                       one fixed y must work for every x. The two claims are different,
                       and swapping them is a common error. Universal claims about an
                       empty domain, or about a condition that never occurs, are
                       vacuously true; this is a consequence of the truth table for
                       implication, not a special convention. Translate in small pieces,
                       name the domain, keep the quantifier order, and negate by changing
                       each quantifier and negating the predicate inside."""
                   ),
                   example=(
                       """**Example 1 - the implication truth table.** Let P be “it is
                       raining” and Q be “the ground is wet.” The claim P → Q is false
                       only in the row where P is true and Q is false. Its contrapositive,
                       ¬Q → ¬P (“if the ground is not wet, it is not raining”), has the
                       same truth values. The converse Q → P (“if the ground is wet, it
                       is raining”) differs when the ground is wet for another reason, so
                       it is not equivalent to the original.

                       **Example 2 - negating quantified statements.** Let S(s, a) mean
                       “student s submitted assignment a.” “Every student submitted at
                       least one assignment” is ∀s ∃a S(s, a). Its negation is
                       ∃s ∀a ¬S(s, a): some student submitted no assignment. “Some student
                       submitted every assignment” is ∃s ∀a S(s, a); its negation is
                       ∀s ∃a ¬S(s, a): every student missed at least one. These negations
                       are not interchangeable. “No student submitted every assignment”
                       is ∀s ∃a ¬S(s, a), whose negation is ∃s ∀a S(s, a).

                       **Example 3 - quantifier order changes the claim.** Over the real
                       numbers, ∀x ∃y (y > x) is true: for any x, choose y = x + 1. The
                       reversed claim ∃y ∀x (y > x) is false, because no real number is
                       larger than every real number. In the first sentence y depends on
                       x; in the second a single y must work for all x.

                       **Example 4 - vacuous truth and a counterexample.** Over the real
                       numbers, ∀x (x² < 0 → x = 7) is true vacuously: x² < 0 is never
                       true, so the implication is true at every x. Its negation,
                       ∃x (x² < 0 ∧ x ≠ 7), is false. By contrast, ∀n ∈ Z (n² > n) is
                       false; n = 0 is a counterexample because 0² = 0 is not greater
                       than 0. Its negation, ∃n ∈ Z (n² ≤ n), is true.

                       **Procedure.** Read the sentence and identify the domain. Name each
                       predicate. Translate “all/every” with ∀ and “some/at least one”
                       with ∃. Preserve the order of quantifiers and the direction of
                       implications. Negate by changing ∀ to ∃ and ∃ to ∀, then negating
                       the predicate; for an implication, use P ∧ ¬Q. Test the result
                       with a small example, a counterexample, or a truth table."""
                   ),
                   terms=[
                       ("proposition", "a declarative statement that has exactly one truth value, true or false"),
                       ("negation", "the statement ¬P, which is true exactly when P is false"),
                       ("logical connective", "an operation such as and, or, not, implies or if and only if that combines propositions"),
                       ("implication", "the conditional P → Q, false only when P is true and Q is false"),
                       ("converse", "the conditional Q → P formed by swapping hypothesis and conclusion; not equivalent to P → Q"),
                       ("contrapositive", "the conditional ¬Q → ¬P, logically equivalent to P → Q"),
                       ("universal quantifier", "the symbol ∀, asserting that a predicate holds for every element of the domain"),
                       ("existential quantifier", "the symbol ∃, asserting that a predicate holds for at least one element of the domain"),
                       ("domain of discourse", "the set of values over which a quantified variable ranges"),
                       ("counterexample", "an element of the domain for which a universal claim is false"),
                   ]),
            lesson("MATH-L5-03", 2, "Combinatorics and Graphs",
                   "Counting is structured by whether order matters and whether repetition is allowed.",
                   "Solve four counting problems and model one as a graph.",
                   "Four counts with reasoning and a graph model.",
                   minutes=75, tags=["combinatorics", "graphs", "engine:f_combo", "engine:f_gcflcm"],
                   why=(
                       """Counting begins with two decisions: whether the objects are ordered sequences or unordered sets, and whether repetition is allowed. The multiplication principle applies when a construction has successive stages: if stage i has n_i choices, the total is the product of the n_i. The addition principle applies to disjoint cases: if every valid object falls into exactly one category, add the category counts. These principles organize a count; they do not replace a careful definition of what counts as the same object.

                       A permutation is an ordered selection without replacement: P(n, r) = n!/(n - r)! = n(n - 1)...(n - r + 1). A combination is an unordered selection: C(n, r) = n!/(r!(n - r)!). Every r-element subset has r! orderings, so P(n, r) = r! C(n, r). Choosing a committee differs from assigning its members distinct roles. With repetition, independent choices multiply: n^r ordered strings of length r. With indistinguishable objects, divide by the factorials of the repetition counts: the arrangements of a multiset are n!/(n_1! ... n_k!). Dividing removes permutations that exchange identical copies. Counting the complement is often simpler: count all objects and subtract those that violate a condition. Check a formula on a small case and ask whether it overcounts.

                       A graph records a relation: vertices are objects and edges are pairwise connections. The graph ignores geography and keeps adjacency. The degree of a vertex is the number of incident edges; each edge contributes two to the degree sum, so the sum of degrees is twice the number of edges. This handshake identity forces an even number of odd-degree vertices. A path uses distinct vertices, a cycle returns to its start, and a connected graph has a path between every pair. A tree is connected and acyclic, with |V| - 1 edges. An Euler trail uses every edge exactly once. A connected graph has an Euler circuit exactly when every vertex has even degree, and an Euler trail from one vertex to another exactly when exactly two vertices have odd degree. The condition is local even though the trail is global.

                       To count, name the objects, decide order and repetition, split into disjoint cases, count, and verify with a small case. To model with a graph, list the vertices and edges, compute every degree, test connectivity, and apply the parity criterion before searching for an Euler trail.
                       """
                   ),
                   example=(
                       """**Example 1 - order, replacement and a complement.** A four-character code uses 26 uppercase letters or 10 digits. With replacement, each position has 36 choices, so there are 36^4 = 1,679,616 codes. Without replacement, the choices fall: 36 · 35 · 34 · 33 = 1,413,720. To count codes with at least one digit, count all codes and subtract codes made only of letters: 36^4 - 26^4 = 1,679,616 - 456,976 = 1,222,640. Counting the complement avoids splitting into the cases of one, two, three or four digits.

                       **Example 2 - a committee is not a ranking.** From 10 students, the number of ways to choose a president, vice-president and secretary is P(10, 3) = 10 · 9 · 8 = 720. The number of ways to choose a three-person committee is C(10, 3) = 720/3! = 120, because each committee has 3! = 6 assignments of the three roles. More generally, P(n, r) = r! C(n, r). If two particular students refuse to serve together, subtract the committees containing both: C(8, 1) = 8, so 120 - 8 = 112 committees remain. The forbidden case is one subtraction rather than several cases.

                       **Example 3 - repeated letters and lattice paths.** The letters of BANANA are six symbols with A repeated three times, N twice and B once. The number of distinct strings is 6!/(3! 2! 1!) = 720/(6 · 2) = 60. The division is necessary because swapping the three A's, or the two N's, gives the same word. The same multinomial count describes lattice paths: from (0, 0) to (4, 3) using only right and up steps, a path is a word with four R's and three U's, so there are C(7, 4) = 35 paths, equivalently 7!/(4! 3!) = 35.

                       **Example 4 - a bridge inspection as a graph.** Let vertices A, B, C, D and E be junctions and let edges AB, AC, AD, AE, BC, CD and DE be roads. The degrees are deg(A) = 4, deg(B) = 2, deg(C) = 3, deg(D) = 3 and deg(E) = 2. Their sum is 14 = 2 · 7, matching seven edges. The graph is connected and has exactly two odd-degree vertices, C and D, so an Euler trail must start at one of them and end at the other. One such trail is C-A-B-C-D-A-E-D; it uses each edge once. No Euler circuit exists, because a circuit requires every degree to be even. Adding a road between C and D would make every degree even and create a circuit.

                       **Procedure.** Decide whether a configuration is a sequence or a set. Record whether repetition is allowed and whether objects are distinguishable. For a sequence, multiply the choices stage by stage; for a set, divide the ordered count by r! or use C(n, r). For repeated symbols, divide by the factorials of the multiplicities. If a condition says “at least one,” try the complement. Test the formula with a tiny case and confirm that no object is counted twice. To model with a graph, name the vertices and edges, compute every degree, check connectivity, and use the degree parity criterion before searching for an Euler trail. State the count or trail and verify it uses exactly the required objects.
                       """
                   ),
                   terms=[
                       ("multiplication principle", "if a construction has successive stages with n_1, ..., n_k choices, the number of constructions is their product"),
                       ("addition principle", "if valid objects fall into disjoint cases with counts n_1, ..., n_k, the total is their sum"),
                       ("factorial", "n! = n(n - 1)...1, the number of orderings of n distinct objects, with 0! = 1"),
                       ("permutation", "an ordered selection of r objects from n, counted by P(n, r) = n!/(n - r)!"),
                       ("combination", "an unordered selection of r objects from n, counted by C(n, r) = n!/(r!(n - r)!)"),
                       ("binomial coefficient", "the number C(n, r), the coefficient of x^r in (1 + x)^n and the number of r-element subsets"),
                       ("multiset permutation", "a distinct arrangement of objects with repetitions, counted by n!/(n_1! ... n_k!)"),
                       ("graph", "a set of vertices together with a set of edges, each edge joining a pair of vertices"),
                       ("degree", "the number of edges incident to a vertex, with a loop counted twice"),
                       ("Euler trail", "a trail that uses every edge of a graph exactly once, returning to its start when it is an Euler circuit"),
                   ]),

            lesson("MATH-L5-03", 3, "Proof Methods",
                   "A proof is a chain of justified inferences from definitions and assumptions to the conclusion.",
                   "Write four proofs using different methods and mark every definition used.",
                   "A proof portfolio with a self-audit for gaps.",
                   minutes=80, tags=["proof", "logic"],
                   why=(
                       """Proof is a chain of justified inferences, not a collection of plausible sentences. A theorem is a statement that has a proof; a conjecture is a statement whose truth is unknown. Before choosing a method, write the hypotheses, the conclusion, the domain, and every definition that the argument will use. A direct proof assumes the hypotheses and derives the conclusion through definitions and accepted results. A proof by contrapositive proves ¬Q → ¬P instead of P → Q; the two implications are logically equivalent. This is not a proof of the converse Q → P. A proof by contradiction assumes the negation of the whole claim and derives a contradiction. To prove P → Q, that means assuming P and ¬Q; to prove a bare existence or irrationality claim, assume its negation. A proof by cases partitions the possibilities into exhaustive cases and proves the conclusion in each. The cases may overlap, but none may be missing. An existence proof needs a witness; a uniqueness proof needs a witness and an argument that any two witnesses are equal. Mathematical induction proves a statement for all integers at or above a starting point: verify the base case, then assume the statement at n and prove it at n + 1. Strong induction may assume every earlier case. A combinatorial proof counts one finite set in two ways; define the set, justify each count, and show that the counts partition or biject the same objects. A counterexample disproves a universal claim but cannot prove one.

                       Write the method in the first line, keep assumptions visible, and distinguish “if” from “only if.” Do not divide by a quantity that might be zero, do not assume the conclusion, and do not replace an arbitrary element with a convenient one. End by stating the conclusion that was proved. A proof is complete when every transition is justified and the final sentence matches the claim.
                       """
                   ),
                   example=(
                       """**Example 1 - a direct proof.** Let a and b be odd integers. By definition, a = 2m + 1 and b = 2n + 1 for integers m and n. Then ab = (2m + 1)(2n + 1) = 4mn + 2m + 2n + 1 = 2(2mn + m + n) + 1. Since 2mn + m + n is an integer, ab has the form 2k + 1 and is odd. The proof assumes only the definitions of odd and integer multiplication, and it ends with the claimed parity.

                       **Example 2 - a proof by contrapositive.** Claim: for every integer n, if n^3 is even, then n is even. The contrapositive is: if n is odd, then n^3 is odd. Let n = 2k + 1. Then n^3 = 8k^3 + 12k^2 + 6k + 1 = 2(4k^3 + 6k^2 + 3k) + 1, which is odd. The contrapositive is true, so the original implication is true. This argument does not prove the converse, which would start from n even and conclude n^3 even.

                       **Example 3 - a proof by contradiction.** Claim: √3 is irrational. Suppose otherwise that √3 = a/b, where a and b are positive integers with gcd(a, b) = 1. Squaring gives 3b^2 = a^2, so 3 divides a^2. Because 3 is prime, 3 divides a; write a = 3k. Substituting gives 3b^2 = 9k^2, so b^2 = 3k^2. Then 3 divides b^2, hence 3 divides b. Thus 3 divides both a and b, contradicting gcd(a, b) = 1. No such reduced fraction exists, so √3 is irrational.

                       **Example 4 - a combinatorial proof.** Claim: for every integer n ≥ 1, C(n + 1, 2) = C(n, 2) + n. Let S = {1, 2, ..., n + 1}. The left side counts the two-element subsets of S. Partition these subsets according to whether they contain n + 1. A two-element subset not containing n + 1 is a pair from {1, ..., n}, giving C(n, 2). A two-element subset containing n + 1 is determined by choosing its other member from the n remaining elements, giving n. The two cases are disjoint and exhaust all pairs, so the counts add to the left side.

                       **Procedure.** Write the claim with its quantifiers and domain. Name the method and the assumptions. For a direct proof, unwind definitions and derive the conclusion. For a contrapositive, write the negated conclusion as the new hypothesis and the negated hypothesis as the new conclusion. For a contradiction, state the exact negation you assume and identify the impossible consequence. For cases, prove that the cases are exhaustive and handle each one. For induction, verify the base and use the inductive hypothesis explicitly in the step. For a combinatorial proof, define the set being counted and show that the two counts are complete and non-overlapping. Finish by checking that the last line is the original claim, not its converse or a special case.
                       """
                   ),
                   terms=[
                       ("theorem", "a mathematical statement that has been proved from definitions and accepted results"),
                       ("direct proof", "a proof that assumes the hypotheses and derives the conclusion through definitions and valid inferences"),
                       ("proof by contrapositive", "a proof of ¬Q → ¬P, which is logically equivalent to the implication P → Q"),
                       ("proof by contradiction", "a proof that assumes the negation of the claim and derives an impossible consequence"),
                       ("proof by cases", "a proof that partitions the possibilities into exhaustive cases and proves the conclusion in each"),
                       ("mathematical induction", "a proof of a statement for all integers from a base onward, using a base case and an inductive step"),
                       ("base case", "the initial value or values for which an induction argument is verified directly"),
                       ("inductive step", "the implication P(n) → P(n + 1), proved under the inductive hypothesis P(n)"),
                       ("combinatorial proof", "a proof that establishes an identity by counting the same finite set in two different ways"),
                       ("counterexample", "an example that makes a universal claim false, disproving it without proving the negation in general"),
                   ],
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
                   minutes=75, tags=["numerical", "root-finding"],
                   why=(
                       """A root of f is a solution of f(x) = 0. Root finding replaces “solve exactly” with a controlled approximation: choose a method, a starting datum, a tolerance and a stopping rule, then report the error and the cost. Bisection needs a bracket [a, b] on which f is continuous and f(a)f(b) < 0. The intermediate value theorem then guarantees a root between a and b. Evaluate the midpoint c = (a + b)/2 and keep the half whose endpoints have opposite signs. After n halvings the bracket length is at most (b - a)/2^n, and the midpoint of the current bracket is within half that width of a root. The method is robust, needs no derivative and gains about one binary digit per step, but it ignores the sizes of f and cannot start without a sign change. An even-multiplicity root touches the axis without changing sign, so bisection cannot bracket it.

                       Newton's method replaces the graph by its tangent at x_n: x_{n+1} = x_n - f(x_n)/f'(x_n). Near a simple root r with f'(r) ≠ 0, the error obeys e_{n+1} ≈ (f''(r)/(2f'(r))) e_n^2, so the number of correct digits roughly doubles. The price is locality: a bad start can jump away, cycle or converge to another root. If f'(x_n) = 0 the step is undefined; near a multiple root the convergence usually becomes linear. Newton has no bracket guarantee unless a safeguard rejects steps that leave a known interval. The secant method replaces the derivative by a finite difference and needs two starting points.

                       A residual |f(x)| is not a universal error measure: a steep function can have a small residual far from the root, and a shallow one can have a large residual nearby. Report both the step size and the residual, and use the bracket width when a bracket is available. Compare methods by function and derivative evaluations, reliable digits per evaluation, and robustness, not by iteration count alone. A hybrid starts with bisection and switches to Newton once a safe bracket and a nonzero derivative make the fast step trustworthy.
                       """
                   ),
                   example=(
                       """**Example 1 - bisection on x^2 - 2.** On [1, 2], f(1) = -1 and f(2) = 2, so a root is bracketed. The first midpoint is 1.5, where f(1.5) = 0.25, so the new bracket is [1, 1.5]. The next midpoints are 1.25, 1.375 and 1.4375, with brackets [1.25, 1.5], [1.375, 1.5] and [1.375, 1.4375]. After four halvings the bracket width is 0.0625, so every point in it is within 0.0625 of √2. The last midpoint 1.4375 has actual error about 0.0233, while √2 ≈ 1.41421356. Each additional halving reduces the bracket and the guaranteed error by a factor of two.

                       **Example 2 - Newton on the same root.** Start at x_0 = 2. Since f'(x) = 2x, the iteration is x_{n+1} = x_n - (x_n^2 - 2)/(2x_n). The iterates are 1.5, 1.41666667, 1.41421569 and 1.41421356, with errors about 0.0858, 0.00245, 2.12 × 10^-6 and 1.6 × 10^-12. Four Newton steps reach far beyond the accuracy of four bisection steps, but each Newton step needs both f and f'. The improvement is quadratic because the root is simple and the derivative is nonzero there.

                       **Example 3 - a Newton cycle.** For f(x) = x^3 - 2x + 2 and f'(x) = 3x^2 - 2, start at x_0 = 0. Then x_1 = 0 - 2/(-2) = 1. At x_1 = 1, f(1) = 1 and f'(1) = 1, so x_2 = 0. The iterates alternate 0, 1, 0, 1 and never approach the real root near -1.769. The tangent steps are well defined, so this is not a derivative-zero failure; it is a bad basin of attraction. A bracketed safeguard would reject the jump and fall back to bisection.

                       **Example 4 - a double root.** Let f(x) = (x - 1)^2. The root is 1, but f(x) ≥ 0 everywhere, so no interval has a sign change and bisection cannot start. Newton from x_0 = 2 gives x_{n+1} = x_n - (x_n - 1)^2/(2(x_n - 1)) = (x_n + 1)/2, producing 1.5, 1.25, 1.125 and 1.0625. The distance to the root halves at every step: convergence is linear, not quadratic, because the root has multiplicity two. If the multiplicity is known, the modified step x - 2f(x)/f'(x) restores quadratic convergence.

                       **Procedure.** Plot or bracket the function, verify continuity and a sign change, and record the interval. For bisection, evaluate the midpoint, keep the sign-changing half, and stop when the bracket width is below tolerance. For Newton, write the derivative, choose a start near the root, and record x_n, f(x_n), f'(x_n), the step and the residual. Stop only when both the step and residual are small, or when a bracket certifies the error. Test a poor start, a zero derivative and a multiple root. Compare the methods with an iteration table that includes evaluations, error and a stated failure mode.
                       """
                   ),
                   terms=[
                       ("root", "a value r for which f(r) = 0"),
                       ("bracket", "an interval [a, b] on which a continuous function changes sign, guaranteeing a root inside"),
                       ("bisection method", "a root-finding method that repeatedly halves a sign-changing bracket and retains the half containing the root"),
                       ("intermediate value theorem", "the theorem that a continuous function on [a, b] takes every value between f(a) and f(b)"),
                       ("Newton's method", "the tangent iteration x_{n+1} = x_n - f(x_n)/f'(x_n) for approximating a root"),
                       ("Newton step", "the correction -f(x_n)/f'(x_n) applied to the current iterate"),
                       ("quadratic convergence", "a convergence rate in which the new error is bounded by a constant times the square of the previous error"),
                       ("residual", "the value |f(x)| at an approximate root, which measures equation error rather than distance to the root"),
                       ("stopping criterion", "a rule such as a small bracket, step or residual that decides when an approximation is accepted"),
                       ("multiplicity", "the order m of a root r when f(x) = (x - r)^m g(x) and g(r) ≠ 0"),
                   ]),

            lesson("MATH-L5-04", 2, "Numerical Integration",
                   "A quadrature rule approximates area with a finite sample; the error depends on the rule and the function.",
                   "Compare trapezoid and Simpson rules on a smooth and a peaked function.",
                   "Two implementations and an error comparison.",
                   minutes=75, tags=["numerical", "integration"],
                   why=(
                       """A definite integral is a limit of Riemann sums. A quadrature rule replaces that limit with a finite weighted sample of the integrand. On [a, b], choose n subintervals of width h = (b - a)/n and nodes x_i = a + ih. The composite trapezoid rule joins consecutive samples by straight lines:
                       T_n = h[f_0/2 + f_1 + ... + f_{n-1} + f_n/2].
                       If f is twice differentiable, its error is -(b - a)h^2 f''(ξ)/12 for some ξ in the interval. The rule is exact for linear functions and its error is second order in h. The composite Simpson rule fits a parabola through each consecutive pair of panels:
                       S_n = h/3 [f_0 + 4f_1 + 2f_2 + 4f_3 + ... + 2f_{n-2} + 4f_{n-1} + f_n],
                       with n even. For a four-times differentiable f, its error is -(b - a)h^4 f^(4)(ξ)/180. Simpson is exact for polynomials through degree three and is fourth order in h.

                       The order is asymptotic, not a promise at every grid size. A narrow peak can be missed by a coarse Simpson grid, and a coarse high-order rule may be worse than the trapezoid rule even though its error decays faster once h is small enough. The error formulas also require the stated derivatives; an endpoint singularity such as sqrt(x) invalidates the fourth-order prediction even though values remain finite. Adaptive quadrature compares a rule on a panel with the same rule after subdivision. For Simpson, |S_{2n} - S_n|/15 estimates the error of S_{2n}; panels with large estimates are refined. A fair comparison reports h, the number of function evaluations, the reference value, the actual error and the observed convergence order, not just the number of panels.
                       """
                   ),
                   example=(
                       """**Example 1 - trapezoid on a parabola.** For f(x) = x^2 on [0, 1] with n = 2, h = 0.5 and the nodes are 0, 0.5 and 1. Then T_2 = 0.5[0/2 + 0.25 + 1/2] = 0.375. The exact integral is 1/3 ≈ 0.333333, so the error is 0.041667. Halving h again would reduce this error by roughly a factor of four for a smooth quadratic.

                       **Example 2 - Simpson on the same parabola.** With n = 2, S_2 = (0.5/3)[0 + 4(0.25) + 1] = (0.5/3)(2) = 1/3. Simpson is exact here because the integrand is a polynomial of degree at most three. This is not evidence that every Simpson result is exact: it reflects the rule's degree of exactness, while the trapezoid rule is exact only through degree one.

                       **Example 3 - a smooth exponential.** For f(x) = e^x on [0, 1] with n = 4, h = 0.25. The trapezoid value is 1.727221905 and the Simpson value is 1.718318842. The exact value is e - 1 ≈ 1.718281828. The errors are about 8.94 × 10^-3 for trapezoid and 3.70 × 10^-5 for Simpson. Both rules use five function values, but Simpson's fourth-order error is much smaller on this smooth integrand.

                       **Example 4 - a narrow peak.** Let f(x) = 1/(1 + 25(x - 1/2)^2) on [0, 1]. Its exact integral is (2/5) arctan(2.5) ≈ 0.47611598. With n = 4, the trapezoid value is 0.479604710, with error 0.00348873, while Simpson gives 0.449817774, with error -0.02629821. Simpson is worse at this coarse grid because the peak is poorly resolved and the high-order asymptotic has not taken over. At n = 8 Simpson still has error -0.00272961; by n = 16 its error is -2.04 × 10^-5, now better than trapezoid's -3.09 × 10^-4. Refinement or adaptivity, not the label “higher order,” decides the result.

                       **Procedure.** Choose an even n for Simpson and record h, nodes and weights. Evaluate the integrand once per node and form the weighted sum. Compare with an exact value when available; otherwise use a refined reference and report the difference. Double n and check that the error falls at the predicted rate, but plot or inspect the integrand first, because a peak or endpoint singularity can postpone or destroy the asymptotic order. For adaptive work, estimate each panel's error, refine only the expensive panels, and stop when the total estimated error meets tolerance. Report the method, n, h, evaluations, error and the reference used.
                       """
                   ),
                   terms=[
                       ("definite integral", "the signed area between a curve and an axis, defined as a limit of Riemann sums"),
                       ("quadrature", "a numerical approximation of a definite integral using a finite weighted sample of the integrand"),
                       ("trapezoid rule", "a quadrature rule that approximates each panel by a trapezoid and is exact for linear functions"),
                       ("Simpson's rule", "a composite quadrature rule that fits parabolas through pairs of panels, requires an even n, and is exact through cubics"),
                       ("composite rule", "a quadrature rule applied repeatedly on subintervals and summed over the whole interval"),
                       ("step size", "the width h = (b - a)/n of each subinterval in a composite rule"),
                       ("degree of exactness", "the largest polynomial degree that a quadrature rule integrates exactly"),
                       ("truncation error", "the difference between a quadrature rule and the exact integral, excluding floating-point round-off"),
                       ("adaptive quadrature", "a method that estimates panel errors and refines only the panels that need it"),
                       ("convergence order", "the exponent p in an error bound O(h^p) as the step size h tends to zero"),
                   ]),

            lesson("MATH-L5-04", 3, "Optimisation and Stability",
                   "An optimiser follows a local signal; scaling and conditioning decide whether that signal is trustworthy.",
                   "Solve a linear program graphically and run gradient descent at two learning rates.",
                   "A feasible-region solution and a convergence comparison.",
                   minutes=80, tags=["optimisation", "numerical"],
                   why=(
                       """Optimisation chooses a point from a feasible set to maximise or minimise an objective. A linear program has a linear objective and linear equality or inequality constraints. Its feasible region is the intersection of half-planes, a convex polygon when it is bounded and nonempty. A linear objective cannot have a strict interior maximum: along any direction that improves it, the boundary is better, and repeating that argument reaches an extreme point. Therefore an optimum occurs at a vertex, or along an entire edge whose endpoints are optimal. The graphical method plots each constraint, tests which side is feasible, lists the vertices, evaluates the objective there, and compares the values. An infeasible region has no solution; an unbounded region may still have a finite optimum, but the objective may also grow without bound and needs a separate argument.

                       Gradient descent follows the negative gradient: x_{k+1} = x_k - α ∇f(x_k). The learning rate α controls how far the local linear model is trusted. For the quadratic f(x) = (1/2)x^T A x with positive definite A, the error components are multiplied by (1 - αλ_i), where λ_i are the eigenvalues of A. The iteration is stable exactly when 0 < α < 2/λ_max. Too small a step converges slowly; too large a step overshoots, oscillates or diverges. The condition number κ = λ_max/λ_min measures the spread of curvatures. A large κ makes one direction much stiffer than another, so a single step size either crawls along the shallow direction or becomes unstable along the steep one. Rescaling variables can reduce the spread.

                       A stable step is not automatically a good answer: it may converge to a local minimum, stall at a saddle or make little progress on an ill-conditioned valley. For general objectives, use a line search or trust region, monitor the gradient norm, and stop when both the step and the gradient are small. Report the objective, gradient norm, step size and iteration count. Numerical stability concerns whether errors grow, while convergence concerns whether the iterates approach a solution; both must be checked.
                       """
                   ),
                   example=(
                       """**Example 1 - a bounded linear program.** Maximise P = 3x + 2y subject to x + y ≤ 4, x ≤ 2, y ≤ 3 and x, y ≥ 0. The feasible vertices are (0, 0), (2, 0), (2, 2), (1, 3) and (0, 3). The objective values are 0, 6, 10, 9 and 6, so the maximum is 10 at (2, 2). Both x + y = 4 and x = 2 are binding there. Checking the vertices is sufficient because the feasible region is a bounded polygon and the objective is linear.

                       **Example 2 - an unbounded feasible region.** Minimise C = 2x + 3y subject to x + y ≥ 4, x + 2y ≥ 6 and x, y ≥ 0. The feasible region is unbounded toward the upper right, but the positive objective still has a minimum. Its vertices are (0, 4), (2, 2) and (6, 0), with costs 12, 10 and 12. The minimum is 10 at (2, 2). Unboundedness of the region is not the same as unboundedness of the objective.

                       **Example 3 - one-dimensional gradient descent.** For f(x) = x^2, the gradient is 2x and the iteration is x_{k+1} = (1 - 2α)x_k. With α = 0.1, the factor is 0.8: starting at 1 gives 1, 0.8, 0.64, 0.512, a slow geometric decrease. With α = 1.1, the factor is -1.2: the iterates are 1, -1.2, 1.44, -1.728, so they oscillate and grow. The stability condition |1 - 2α| < 1 is 0 < α < 1. At α = 1 the iterates cycle between 1 and -1.

                       **Example 4 - one step, two curvatures.** For f(x, y) = x^2 + 4y^2, the gradient is (2x, 8y). With α = 0.1 and start (1, 1), the iterates are (0.8, 0.2), then (0.64, 0.04): x decreases slowly while y collapses quickly. With α = 0.3, the first step is (0.4, -1.4), then (0.16, 1.96): x still decays, but y alternates and grows. The stability limit is α < 2/8 = 0.25, set by the steep y curvature. A single learning rate cannot be chosen from the shallow direction alone.

                       **Procedure.** For a linear program, graph every boundary, shade the feasible side, list all vertices and evaluate the objective at each. Check infeasibility and unbounded directions separately. For gradient descent, write the gradient, choose a step, and record the objective, gradient norm and step at every iteration. Test a step near the stability limit, then rescale variables if one curvature dominates. For a quadratic, compute the eigenvalues when possible; otherwise use a line search. Stop only when the step and gradient are both small, and report the starting point, step size, iteration count and whether the result is local or global.
                       """
                   ),
                   terms=[
                       ("optimisation", "the problem of choosing a point from a feasible set to maximise or minimise an objective"),
                       ("objective function", "the function being maximised or minimised"),
                       ("feasible region", "the set of points satisfying all constraints of an optimisation problem"),
                       ("linear program", "an optimisation problem with a linear objective and linear constraints"),
                       ("vertex", "an extreme point of the feasible region where boundary constraints intersect"),
                       ("gradient descent", "the iteration x_{k+1} = x_k - α∇f(x_k) that moves opposite the gradient"),
                       ("learning rate", "the positive step-size parameter α that scales the gradient update"),
                       ("convex function", "a function whose graph lies below its chords, so every local minimum is global"),
                       ("condition number", "the ratio λ_max/λ_min of extreme curvatures, measuring how ill-conditioned a quadratic is"),
                       ("numerical stability", "the property that numerical errors and iterates remain bounded rather than growing"),
                   ]),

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
                   minutes=85, tags=["real-analysis", "limits", "proof", "workbook:Real analysis"],
                   why=(
                       """The real line is complete: every nonempty subset of R that is bounded above has a least upper bound in R. This is an order property, not a claim that every set has a maximum. The rationals are dense — between any two there is another — yet they have gaps. Let A = {q in Q : q > 0 and q^2 < 2}. It is nonempty and bounded above by 2 in Q, but it has no least upper bound in Q. If a rational u has u^2 < 2, a sufficiently small rational increase stays inside A; if u^2 > 2, a sufficiently small rational decrease remains above every element of A. The only possible boundary is a number whose square is 2, and no rational has that square. In R, completeness supplies that missing point, sqrt(2).

                       A sequence (a_n) converges to L when, for every ε > 0, there is an N such that |a_n - L| < ε for all n ≥ N. A sequence is Cauchy when, for every ε > 0, there is an N such that |a_m - a_n| < ε for all m, n ≥ N. The Cauchy condition never names the limit, so it can be checked from the sequence alone. R is Cauchy complete: every Cauchy sequence of reals converges. Q is not; the decimal truncations 1.4, 1.41, 1.414, ... are Cauchy in Q but have no rational limit. In an ordered field, Cauchy completeness together with the Archimedean property is equivalent to the least-upper-bound property; Cauchy completeness alone is not enough in a non-Archimedean setting.

                       The monotone convergence theorem is the clearest place to see completeness at work. If (a_n) is increasing and bounded above, let L = sup {a_n}. Completeness guarantees that L exists. For any ε > 0, L - ε is not an upper bound, so some a_N > L - ε. Monotonicity gives a_n ≥ a_N > L - ε for all n ≥ N, while a_n ≤ L by definition, hence |a_n - L| < ε. The sequence converges to L. The only completeness input is the existence of the supremum; the rest is the definition of supremum and monotonicity. Replacing R by Q can make the same proof fail at that exact line.

                       Completeness also yields the nested interval property and the Bolzano–Weierstrass theorem: every bounded real sequence has a convergent subsequence. These theorems do not say that every bounded sequence converges. The alternating sequence (-1)^n is bounded but not Cauchy, and it has two subsequential limits. A proof must check its hypotheses: monotone and bounded, or Cauchy, before invoking a convergence theorem. It must also justify passing a limit through an operation; continuity is what licenses that step, and not every operation is continuous."""
                   ),
                   example=(
                       """**Example 1 - a monotone sequence and its supremum.** Let a_n = 1 - 1/n for n ≥ 1. The terms are 0, 1/2, 2/3, 3/4, ...; they increase because a_{n+1} - a_n = 1/[n(n+1)] > 0, and a_n < 1 for every n. The set S = {a_n} is nonempty and bounded above, so completeness gives L = sup S. For ε > 0, choose N > 1/ε; then a_N = 1 - 1/N > 1 - ε, so L cannot be below 1; since 1 is an upper bound, L = 1. Equivalently, for n ≥ N, |a_n - 1| = 1/n ≤ 1/N < ε. The supremum is not attained: no finite n gives a_n = 1. This is the monotone convergence theorem in a concrete case, with completeness used only to produce the supremum.

                       **Example 2 - a rational set with no rational supremum.** Let A = {q ∈ Q : q > 0 and q^2 < 2}. It is nonempty (1 ∈ A) and bounded above in Q by 2. Suppose u ∈ Q is an upper bound. If u^2 < 2, choose a rational δ > 0 small enough that (u + δ)^2 < 2; then u + δ ∈ A, so u is not an upper bound. For instance, take δ < (2 - u^2)/(2u + 1). If u^2 = 2, then u is a rational whose square is 2, which is impossible. Hence every rational upper bound has u^2 > 2. But then for a sufficiently small rational δ > 0, v = u - δ is still positive and v^2 > 2: expanding gives v^2 = u^2 - 2uδ + δ^2 > u^2 - 2uδ, and choosing δ < (u^2 - 2)/(2u) makes this greater than 2. Thus v is a smaller rational upper bound, contradicting that u was least. So A has no least upper bound in Q. The same gap appears in the sequence of decimal truncations of sqrt(2): it increases, is bounded above, is Cauchy, and has no rational limit.

                       **Example 3 - a recurrence that produces sqrt(2).** Define x_1 = 2 and x_{n+1} = (x_n + 2/x_n)/2. The first terms are 2, 1.5, 17/12 ≈ 1.4166667 and 577/408 ≈ 1.4142157. Every term is positive, and x_n > 1: x_1 = 2, and if x > 1 then x + 2/x - 2 = ((x - 1)^2 + 1)/x > 0, so (x + 2/x)/2 > 1. If x_n^2 > 2, then x_{n+1}^2 - 2 = ((x_n^2 - 2)/(2x_n))^2 > 0, and x_{n+1} < x_n because the inequality (x_n + 2/x_n)/2 < x_n is equivalent to x_n^2 > 2. Since x_1^2 = 4 > 2, induction gives x_n^2 > 2 and x_{n+1} < x_n for every n. The sequence is decreasing and bounded below by 1, so completeness gives a limit L. Taking limits in the recurrence gives L = (L + 2/L)/2, hence L^2 = 2. Because L ≥ 1, L = sqrt(2). The limit is not assumed in advance: completeness supplies it, and the algebra identifies it. In Q the same rational terms form a Cauchy sequence with no rational limit.

                       **Example 4 - bounded is not Cauchy.** Let a_n = (-1)^n. It is bounded between -1 and 1, but |a_{n+1} - a_n| = 2 for every n. With ε = 1, no N can make all later terms within 1 of one another, so the sequence is not Cauchy. It also has no limit: the even subsequence is constantly 1 and the odd subsequence is constantly -1. Completeness guarantees that Cauchy sequences converge; it does not guarantee that bounded sequences do. Bolzano–Weierstrass supplies a convergent subsequence here, not convergence of the whole sequence.

                       **Procedure.** For an ε–N proof, simplify |a_n - L| into a function of n, choose N so the bound is below ε, and verify the condition for every n ≥ N. To prove existence of a limit without a candidate, establish monotonicity and a one-sided bound, then invoke completeness to obtain the supremum or infimum; identify that invocation explicitly. When working in Q, ask whether the object named by completeness is rational. To disprove a least upper bound in Q, produce a smaller rational upper bound from any candidate. To disprove convergence, exhibit two subsequences with different limits or show the sequence is not Cauchy. Check continuity before exchanging a limit with a function, and never apply a theorem whose hypotheses have not been verified."""
                   ),
                   terms=[
                       ("completeness", "the least-upper-bound property of the real numbers: every nonempty set bounded above has a supremum in R"),
                       ("upper bound", "a number M such that s ≤ M for every element s of a set"),
                       ("supremum", "the least upper bound of a set, written sup S"),
                       ("bounded above", "having at least one upper bound"),
                       ("monotone sequence", "a sequence that is either nondecreasing or nonincreasing"),
                       ("convergence", "the property that for every ε > 0, all sufficiently late terms lie within ε of a fixed limit"),
                       ("Cauchy sequence", "a sequence whose terms become arbitrarily close to one another: for every ε > 0, |a_m - a_n| < ε for all sufficiently large m and n"),
                       ("nested interval property", "the theorem that nested closed bounded intervals whose lengths tend to zero have exactly one common real point"),
                       ("Bolzano–Weierstrass theorem", "the theorem that every bounded sequence of real numbers has a convergent subsequence"),
                       ("Archimedean property", "the property that for every real x there is a positive integer n with n > x, ruling out infinite and infinitesimal elements"),
                   ]),
            lesson("MATH-L5-05", 2, "Groups, Rings and Fields",
                   "An algebraic structure is a set with operations and axioms; the axioms decide which familiar manipulations remain valid.",
                   "Audit Z, Q and Z/6Z against the group and field axioms, and produce one non-example for each failure.",
                   "An axiom table, three examples and one counterexample per failed axiom.",
                   minutes=80, tags=["abstract-algebra", "groups", "rings", "workbook:Abstract algebra"],
                   why=(
                       """An algebraic structure starts with a set and one or more binary operations. A binary operation on S is a rule S × S → S; closure is part of the operation, not an extra promise. A group (G, *) has four axioms: associativity, an identity e with e*g = g*e = g, every element has an inverse g^{-1} with g*g^{-1} = e, and closure. If * is also commutative, the group is abelian. These axioms are exactly what permit cancellation: if a*b = a*c, multiply on the left by a^{-1} to obtain b = c. They do not require the operation to be familiar; matrix multiplication, composition of symmetries and addition modulo n are all groups when their axioms hold.

                       A ring (R, +, ·) has an abelian group under addition, an associative multiplication, and the distributive laws a(b + c) = ab + ac and (a + b)c = ac + bc. Addition gives subtraction and additive inverses; multiplication need not be commutative, have an identity or have inverses. A commutative ring with 1 ≠ 0 and no zero divisors is an integral domain. A field is a commutative ring with 1 ≠ 0 in which every nonzero element has a multiplicative inverse. Equivalently, the nonzero elements form an abelian group under multiplication. The field axioms make addition, subtraction, multiplication and division by nonzero elements legal, but they do not make every equation solvable: x^2 + 1 = 0 has no real solution, and x^2 = 2 has no rational solution.

                       The integers Z form a ring with identity under the usual operations and an abelian group under addition. They are not a field: 2 has no inverse in Z, since 2x = 1 has no integer solution. The rationals Q form a field; every nonzero a/b has inverse b/a. The residue classes Z/6Z form a commutative ring with identity under addition and multiplication modulo 6. They are not a field because 2·3 ≡ 0 while neither factor is zero, and 2 has no inverse: 2k is always even modulo 6, never 1. In Z/5Z, by contrast, the nonzero classes 1, 2, 3 and 4 have inverses 1, 3, 2 and 4, so every nonzero element is a unit and the ring is a field. Primality of the modulus is the dividing line for Z/nZ.

                       Axioms are not decoration. They tell you which algebraic moves are valid. In a group, cancellation and unique inverses follow from the axioms. In a ring with zero divisors, cancellation by a nonzero element can fail: 2·0 ≡ 2·3 ≡ 0 in Z/6Z, but 0 ≠ 3. Before using a familiar manipulation, identify the structure and the axiom that licenses it. When an axiom fails, give a concrete counterexample; when it holds, prove it from the definitions rather than assuming the example generalizes."""
                   ),
                   example=(
                       """**Example 1 - Z is a ring, not a field.** Under addition, Z has identity 0 and inverse -n; addition is associative and commutative, so (Z, +) is an abelian group. Under multiplication, 1 is an identity and multiplication is associative and distributive over addition, so Z is a commutative ring with identity. But 2 has no inverse: if 2x = 1 with x ∈ Z, the left side is even and the right side odd. Thus Z is not a field. The units are only 1 and -1.

                       **Example 2 - Q is a field.** Addition is an abelian group with identity 0 and inverse -a/b. Multiplication of nonzero rationals is associative and commutative, with identity 1; the inverse of a/b ≠ 0 is b/a, also rational. Distributivity holds. For nonzero a/b and c/d, (a/b)(c/d) = 0 would imply ac = 0; since a and c are nonzero, ac ≠ 0. Thus Q has no zero divisors, every nonzero element is a unit, and Q is a field.

                       **Example 3 - Z/6Z is a ring with zero divisors.** The classes are 0, 1, 2, 3, 4 and 5, with addition and multiplication modulo 6. Addition has identity 0 and inverses -a; multiplication is associative, commutative and distributive. The identity is 1. But 2·3 = 6 ≡ 0, so 2 and 3 are zero divisors and cancellation by 2 fails: 2·0 ≡ 2·3. The class 2 has no inverse because 2k is even modulo 6, while 1 is odd; checking k = 0, 1, 2, 3, 4, 5 confirms none works. The units are 1 and 5. Therefore Z/6Z is neither an integral domain nor a field.

                       **Example 4 - Z/5Z is a field.** The nonzero classes are 1, 2, 3 and 4. Their inverses are 1, 3, 2 and 4 because 2·3 = 6 ≡ 1 and 4·4 = 16 ≡ 1. Every nonzero element has an inverse, multiplication is commutative and distributive over addition, and 1 ≠ 0. Hence Z/5Z is a field. The contrast with 6 is not about size: 4 is composite, and Z/4Z fails because 2·2 = 4 ≡ 0. For n > 1, the residue ring Z/nZ is a field exactly when n is prime.

                       **Procedure.** Name the set and operations, then test closure first. For a group, check associativity, identity and inverses; test cancellation only after those are established. For a ring, check that addition is an abelian group, multiplication is associative, and both distributive laws hold; identify whether there is a multiplicative identity. For a field, add commutativity of multiplication, 1 ≠ 0, and an inverse for every nonzero element. Audit finite rings with a multiplication table or modular arithmetic, and give a specific counterexample for each failed axiom. Distinguish a ring's additive identity 0 from its multiplicative identity 1; they are different elements in any field. Do not infer a general law from one example, and do not assume subtraction or division is available until the structure supplies it."""
                   ),
                   terms=[
                       ("binary operation", "a rule that assigns to each ordered pair of elements of a set a unique element of the same set"),
                       ("closure", "the property that applying the operation to two elements of the set always produces an element of the set"),
                       ("associativity", "the law (a*b)*c = a*(b*c) for all elements of the structure"),
                       ("identity element", "an element e such that e*x = x*e = x for every x in the structure"),
                       ("inverse", "for an element x, an element y such that x*y = y*x = e, where e is the identity"),
                       ("group", "a set with an associative binary operation, an identity and an inverse for every element"),
                       ("abelian group", "a group whose operation also satisfies a*b = b*a for all elements"),
                       ("ring", "a set with addition making an abelian group and associative multiplication satisfying both distributive laws; a multiplicative identity is not required under this convention"),
                       ("zero divisor", "a nonzero element a for which there is a nonzero b with ab = 0"),
                       ("field", "a commutative ring with 1 ≠ 0 in which every nonzero element has a multiplicative inverse"),
                   ]),
            lesson("MATH-L5-05", 3, "Primes, Modular Arithmetic and Cryptography",
                   "Modular arithmetic turns divisibility into algebra; RSA and Diffie–Hellman are number-theoretic assumptions with operational failure modes.",
                   "Compute a modular inverse with the extended Euclidean algorithm, then explain one assumption behind RSA and one misuse.",
                   "A worked inverse, a verification check and a threat-model paragraph.",
                   minutes=85, tags=["number-theory", "modular-arithmetic", "cryptography", "workbook:Number theory"],
                   why=(
                       """Divisibility is the arithmetic of remainders. We write a | b when b = ak for some integer k. The greatest common divisor gcd(a, b) is the largest positive integer dividing both, and the Euclidean algorithm computes it by repeated division with remainder. The algorithm also yields Bézout's identity: there are integers x and y with ax + by = gcd(a, b). A prime is an integer greater than 1 whose only positive divisors are 1 and itself; the fundamental theorem of arithmetic says every integer greater than 1 factors uniquely into primes up to order. These facts turn questions about factors into questions about integers, and then into questions about residues.

                       Modular arithmetic replaces equality by congruence: a ≡ b (mod n) when n divides a - b. The residue classes modulo n form a ring, and addition and multiplication can be performed on representatives. Division is not always available. A class a has an inverse modulo n exactly when gcd(a, n) = 1, and the extended Euclidean algorithm finds it by solving ax + ny = 1. The invertible classes form a group under multiplication, with φ(n) elements, where Euler's totient φ(n) counts integers from 1 to n that are coprime to n. Fermat's little theorem says a^(p-1) ≡ 1 (mod p) when p is prime and p does not divide a. Euler's theorem generalizes this to a^φ(n) ≡ 1 (mod n) whenever gcd(a, n) = 1.

                       RSA chooses distinct primes p and q, sets n = pq and φ(n) = (p - 1)(q - 1), and chooses a public exponent e coprime to φ(n). The private exponent is d = e^{-1} mod φ(n). Encryption is c ≡ m^e (mod n), and decryption is c^d ≡ m (mod n). Correctness follows from Euler's theorem and the Chinese remainder theorem. The public key is (n, e); p, q, φ(n) and d must remain secret. Security relies on the difficulty of recovering the private exponent, normally by factoring n or solving the RSA problem. Factoring large semiprimes is believed to be hard, but that belief is not a proof, and implementation mistakes can bypass the mathematics entirely.

                       Diffie–Hellman chooses a public group with generator g. Alice and Bob choose secrets a and b, exchange A = g^a and B = g^b, and each computes g^(ab). An eavesdropper sees g, A and B but is assumed unable to compute g^(ab) efficiently; this is the computational Diffie–Hellman assumption, related to the discrete logarithm problem. The exchange does not authenticate the parties, so an active attacker can sit in the middle unless signatures or another authenticated protocol are used. RSA without padding is deterministic and malleable, so real systems use OAEP or another approved construction, large keys, secure randomness and side-channel-resistant implementations. “The math is correct” is not the same as “the protocol is secure.”"""
                   ),
                   example=(
                       """**Example 1 - Euclid and Bézout.** Compute gcd(252, 105). The divisions are 252 = 2·105 + 42, 105 = 2·42 + 21 and 42 = 2·21 + 0, so the gcd is 21. Back-substitution gives 21 = 105 - 2·42 = 105 - 2(252 - 2·105) = 5·105 - 2·252. The coefficients 5 and -2 certify the gcd as an integer combination; this is what makes the inverse computation in the next example possible.

                       **Example 2 - a modular inverse.** Find 17^{-1} mod 101. Euclid gives 101 = 5·17 + 16 and 17 = 1·16 + 1. Back-substituting, 1 = 17 - 16 = 17 - (101 - 5·17) = 6·17 - 101. Therefore 6·17 ≡ 1 (mod 101), so the inverse is 6. Direct multiplication verifies 17·6 = 102 ≡ 1. The inverse exists because gcd(17, 101) = 1; for example, 6 has no inverse modulo 9 because gcd(6, 9) = 3.

                       **Example 3 - a toy RSA round trip.** Take p = 61, q = 53, so n = 3233 and φ(n) = 60·52 = 3120. Choose e = 17, which is coprime to 3120. The extended Euclidean algorithm gives d = 2753, and 17·2753 = 46801 = 15·3120 + 1. Encrypt m = 65: c ≡ 65^17 ≡ 2790 (mod 3233). Decrypt: 2790^2753 ≡ 65 (mod 3233). The arithmetic works, but n is tiny; an attacker can factor it immediately, and raw RSA is deterministic.

                       **Example 4 - a toy Diffie–Hellman exchange.** Let p = 23, g = 5, Alice's secret a = 6 and Bob's secret b = 15. Alice sends A = 5^6 ≡ 8 (mod 23), and Bob sends B = 5^15 ≡ 19. Alice computes 19^6 ≡ 2, and Bob computes 8^15 ≡ 2, so both share the key 2. An eavesdropper can find a or b by trying all exponents because p is small. A real protocol needs a large standardized group, fresh ephemeral secrets, authentication and a careful threat model; without authentication, a man-in-the-middle can establish separate keys with each party.

                       **Procedure.** For divisibility work, run the Euclidean algorithm until the remainder is zero, then back-substitute to obtain Bézout coefficients. To invert a modulo n, solve ax + ny = 1 and verify ax ≡ 1; if gcd(a, n) > 1, report that no inverse exists. For modular powers, use square-and-multiply and reduce the exponent with Fermat or Euler only when the hypotheses hold. For RSA, compute n and φ, verify gcd(e, φ) = 1, find d, and check a full encrypt-decrypt round trip. For Diffie–Hellman, verify both public values and both shared-secret computations. Then separate mathematical correctness from security: name the hardness assumption, the authentication mechanism, the key sizes and the failure modes. Never deploy a toy modulus, a custom protocol or an unauthenticated exchange."""
                   ),
                   terms=[
                       ("divisibility", "the relation a | b, meaning b = ak for some integer k"),
                       ("prime", "an integer greater than 1 whose only positive divisors are 1 and itself"),
                       ("greatest common divisor", "the largest positive integer that divides both of two given integers"),
                       ("congruence", "the relation a ≡ b (mod n), meaning n divides a - b"),
                       ("modular inverse", "a residue x such that ax ≡ 1 (mod n), which exists exactly when gcd(a, n) = 1"),
                       ("Euler's totient function", "the function φ(n) counting the integers from 1 to n that are coprime to n"),
                       ("Euler's theorem", "the statement that a^φ(n) ≡ 1 (mod n) whenever gcd(a, n) = 1"),
                       ("RSA", "a public-key cryptosystem whose security is tied to the difficulty of inverting modular exponentiation without the factorization of its modulus"),
                       ("Diffie–Hellman key exchange", "a protocol in which two parties combine public group elements with private exponents to derive a shared secret"),
                       ("discrete logarithm", "the problem of finding x from g^x in a group, the hardness assumption underlying many Diffie–Hellman settings"),
                   ]),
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
                   minutes=85, tags=["complex-analysis", "residues", "proof", "workbook:Complex analysis"],
                   why=(
                       """A complex function f is complex differentiable at z0 when the difference quotient [f(z) - f(z0)]/(z - z0) has the same limit as z approaches z0 from every direction in the plane. This is much stronger than real differentiability of the two coordinate functions. Writing f(x + iy) = u(x,y) + iv(x,y), differentiability at a point forces the Cauchy–Riemann equations u_x = v_y and u_y = -v_x. If u and v have continuous partial derivatives and satisfy those equations on an open set, f is analytic (holomorphic) there. Analyticity is an open-set property, not a point property: the Cauchy–Riemann equations at one point do not by themselves make a function analytic.

                       For f(z) = z², u = x² - y² and v = 2xy. Then u_x = 2x = v_y and u_y = -2y = -v_x, so f is entire, with f'(z) = 2z. For f(z) = z̄ = x - iy, u_x = 1 but v_y = -1, so the equations fail everywhere; the function is real differentiable but nowhere complex differentiable. Analytic functions are far more rigid than real differentiable functions: they are infinitely differentiable, have local power series, and their real and imaginary parts are harmonic. The maximum modulus principle and Cauchy's integral theorem follow from this structure, not from real calculus alone.

                       A contour integral ∫_C f(z) dz integrates along an oriented curve C. For a simple closed curve with positive (counterclockwise) orientation, Cauchy's theorem says the integral is zero when f is analytic on and inside the curve. A singularity is a point where f is not analytic. If f is analytic on a punctured disk around z0, its Laurent series has a principal part; the coefficient of (z - z0)^{-1} is the residue Res(f,z0). A simple pole has residue lim_{z→z0}(z - z0)f(z). A pole of order m uses a derivative: Res(f,z0) = 1/(m - 1)! lim_{z→z0} d^{m-1}/dz^{m-1}[(z - z0)^m f(z)]. A removable singularity has no principal part, and an essential singularity has infinitely many negative-power terms.

                       The residue theorem says that for a positively oriented simple closed curve C and a function analytic inside and on C except for isolated singularities, ∫_C f(z) dz = 2πi times the sum of the residues at the singularities inside C. This turns a contour integral into algebra, but only after checking the orientation, the singularities and the domain. The theorem also evaluates real integrals after a substitution such as z = e^{iθ}: a trigonometric integral over one period becomes a contour integral over the unit circle. Real methods may suggest the answer, but the residue calculation must account for every pole inside the contour and none outside it."""
                   ),
                   example=(
                       """**Example 1 - z² is entire.** For f(z) = z², write u = x² - y² and v = 2xy. Then u_x = 2x = v_y and u_y = -2y = -v_x, so the Cauchy–Riemann equations hold at every point. The partial derivatives are continuous, so f is analytic on the whole plane. Differentiating gives f'(z) = 2z. The complex derivative exists from every direction, not just along the real and imaginary axes.

                       **Example 2 - z̄ is nowhere analytic.** For g(z) = z̄ = x - iy, u = x and v = -y. Then u_x = 1, u_y = 0, v_x = 0 and v_y = -1. The equation u_x = v_y would require 1 = -1, so the Cauchy–Riemann equations fail at every point. The function is real differentiable, with real Jacobian [[1,0],[0,-1]], but it has no complex derivative anywhere. A real Jacobian is not enough; the linear map must be multiplication by a complex number.

                       **Example 3 - two simple poles.** Evaluate ∮_{|z|=2} (z + 1)/(z² + 1) dz counterclockwise. The poles are z = i and z = -i, both inside the contour. The residue at i is (i + 1)/(2i) = (1 - i)/2, and the residue at -i is (1 + i)/2. Their sum is 1, so the residue theorem gives 2πi. The individual residues are complex, but their sum is real in this example.

                       **Example 4 - a real integral by residues.** Evaluate I = ∫_0^{2π} dθ/(5 + 4cos θ). Put z = e^{iθ}, so cos θ = (z + z^{-1})/2 and dθ = dz/(iz). The denominator becomes (2z² + 5z + 2)/z, and the integral becomes (1/i)∮ dz/[(2z + 1)(z + 2)] over the unit circle. Only z = -1/2 lies inside. The residue of 1/(2z² + 5z + 2) at -1/2 is 1/(4z + 5) evaluated there, which is 1/3. Hence I = (1/i)·2πi·(1/3) = 2π/3. The pole at z = -2 is outside and contributes nothing.

                       **Procedure.** To test analyticity, write u and v, compute the four first partials, and solve the Cauchy–Riemann equations on an open set. A point where the equations hold is not enough. To integrate, draw the contour, fix its orientation and list every singularity inside it. Compute simple-pole residues by canceling the pole factor; for a pole of order m, remove the full factor and differentiate m - 1 times before taking the limit. Apply the residue theorem only after confirming that no other singularities lie inside. For a real trigonometric integral, substitute z = e^{iθ}, retain the dz/(iz) factor, factor the denominator and check which roots lie inside the unit circle. Report the orientation and the enclosed poles; a correct residue with the wrong contour is still a wrong answer."""
                   ),
                   terms=[
                       ("complex differentiability", "the existence of the limit [f(z) - f(z0)]/(z - z0) independent of the direction from which z approaches z0"),
                       ("analytic function", "a complex function that is complex differentiable on an open set around every point of its domain"),
                       ("Cauchy–Riemann equations", "the necessary conditions u_x = v_y and u_y = -v_x for a complex function f = u + iv to be complex differentiable"),
                       ("harmonic function", "a twice continuously differentiable function h with h_xx + h_yy = 0; real and imaginary parts of analytic functions are harmonic"),
                       ("contour integral", "the integral of a complex function along an oriented curve, defined by parameterizing the curve and integrating f(z(t))z'(t)"),
                       ("simple closed curve", "a closed curve with no self-intersections except at its endpoints, also called a Jordan curve"),
                       ("isolated singularity", "a point z0 at which f is not analytic but is analytic on some punctured disk 0 < |z - z0| < r"),
                       ("pole", "an isolated singularity whose Laurent principal part has only finitely many negative-power terms; its order is the highest negative power"),
                       ("residue", "the coefficient of (z - z0)^{-1} in the Laurent expansion about an isolated singularity, equal to a small positively oriented contour integral divided by 2πi"),
                       ("residue theorem", "the theorem that a positively oriented simple closed contour integral equals 2πi times the sum of the residues of the enclosed isolated singularities"),
                   ]),
            lesson("MATH-L5-06", 2, "Information Theory and Coding",
                   "Information is uncertainty reduction; entropy sets a limit, and a code approaches it only with the right structure and block length.",
                   "Compute the entropy of a small source, then compare a fixed-length and a prefix code for the same symbols.",
                   "An entropy calculation, two code tables and an efficiency comparison.",
                   minutes=80, tags=["information-theory", "coding", "probability", "workbook:Applied mathematics"],
                   why=(
                       """Information theory measures uncertainty, not meaning. A source emits symbols X with probabilities p(x). Observing a symbol with probability p supplies -log2 p bits of self-information: rare events surprise more, and certain events supply none. The entropy H(X) = -Σ p(x) log2 p(x) is the average self-information, in bits per symbol. It depends on the source distribution: a fair coin has one bit, a coin with probability 0.99 of heads has about 0.081 bits, and a uniform source on eight symbols has three bits.

                       A source code assigns binary strings to source symbols. A prefix code has no codeword that is a prefix of another, so a bitstream can be decoded without separators. The Kraft inequality Σ 2^{-ℓ_i} ≤ 1 is necessary for a binary prefix code with lengths ℓ_i, and it is also sufficient: if it holds, some prefix code with those lengths exists. Huffman coding builds an optimal prefix code by repeatedly merging the two least probable nodes. If L is the expected number of codeword bits per source symbol, the source coding theorem gives L ≥ H; the redundancy is L - H and the efficiency is H/L. Fixed-length coding uses ceil(log2 n) bits for n equally likely symbols, while variable-length coding spends fewer bits on common symbols. A code can be optimal for one distribution and poor for another.

                       A noisy channel corrupts symbols. In a binary symmetric channel (BSC), each bit flips independently with crossover probability p, and the capacity is C = 1 - H(p) bits per channel use. The noisy-channel coding theorem says that rates below C can be transmitted with arbitrarily small error using sufficiently long block codes, while rates above C cannot. Capacity is an asymptotic existence statement, not a promise that a particular short code achieves it. A repetition code sends each bit an odd number of times and decodes by majority; it lowers error probability but spends rate 1/n and leaves uncorrectable patterns. A Hamming(7,4) code carries four data bits in seven, has minimum Hamming distance three, corrects one error, and can detect two errors when used only as a detector.

                       Hamming distance is the number of positions in which two equal-length binary strings differ. A code with minimum distance d can detect d - 1 errors and correct floor((d - 1)/2). These guarantees are worst case: a decoder may fail badly when the actual error pattern exceeds them. Entropy also depends on the model. If the assumed symbol probabilities are wrong, the computed rate and efficiency are claims about the model, not the source. Compression, error correction and encryption are different jobs: a code that removes redundancy for efficiency may make the channel more fragile, and encryption without authentication does not provide integrity. State the source model, the channel model, the code rate and the acceptance criterion before comparing schemes."""
                   ),
                   example=(
                       """**Example 1 - entropy of a skewed source.** A source emits four symbols with probabilities 1/2, 1/4, 1/8 and 1/8. The self-informations are 1, 2, 3 and 3 bits, so H = (1/2)(1) + (1/4)(2) + (1/8)(3) + (1/8)(3) = 0.5 + 0.5 + 0.375 + 0.375 = 1.75 bits per symbol. A fixed-length code for four symbols uses 2 bits per symbol, so it has 0.25 bits per symbol of redundancy. The entropy is below log2 4 = 2 because the source is not uniform; the skew is exactly what a variable-length code can exploit.

                       **Example 2 - Huffman coding reaches the bound.** For the same probabilities, merge the two 1/8 symbols into a 1/4 node, merge the two 1/4 nodes into a 1/2 node, and merge the two 1/2 nodes at the root. Assigning 0, 10, 110 and 111 gives lengths 1, 2, 3 and 3. The expected length is (1/2)(1) + (1/4)(2) + (1/8)(3) + (1/8)(3) = 1.75 bits per symbol, exactly H. The Kraft sum is 1/2 + 1/4 + 1/8 + 1/8 = 1, so the code is complete and prefix-free. Compared with fixed-length coding, it saves 0.25 bits per symbol, but only because the probabilities were known and stable.

                       **Example 3 - a noisy channel and repetition.** A BSC has crossover p = 0.1. Its binary entropy is H(0.1) = -0.1 log2(0.1) - 0.9 log2(0.9) ≈ 0.469 bits, so its capacity is C = 1 - H(0.1) ≈ 0.531 bits per channel use. A threefold repetition code sends each bit three times and decodes by majority. It fails when at least two bits flip, with probability 3(0.1)^2(0.9) + (0.1)^3 = 0.027 + 0.001 = 0.028. The code rate is 1/3, below capacity, yet the residual error is still 2.8%. The theorem promises that some long block code can approach capacity; it does not certify this short repetition scheme.

                       **Example 4 - Hamming distance and a block code.** A Hamming(7,4) code carries four data bits in seven, at rate 4/7 ≈ 0.571, and has minimum Hamming distance 3. Distance 3 corrects one error, or detects two if the receiver only detects rather than corrects. Under single-error decoding at p = 0.1, the block is correct only when 0 or 1 bit flips: (0.9)^7 + 7(0.1)(0.9)^6 ≈ 0.8503. The block error probability is therefore about 0.1497. Since 0.571 exceeds the capacity 0.531 at p = 0.1, this rate cannot be asymptotically reliable on this channel. The large finite-block error is consistent with the converse, not a violation of it.

                       **Procedure.** To compute entropy, list the probabilities, check that they sum to 1, and evaluate -Σ p log2 p; report bits per source symbol. To build a Huffman code, repeatedly merge the two least probable nodes, assign 0 and 1 on each merge, then read lengths from the tree. Check the Kraft sum and calculate L = Σ p_i ℓ_i; compare L with H, not with the fixed-length code alone. To analyze a noisy channel, name the model, compute capacity if it is known, and distinguish the code rate from its error probability. For error correction, compute the minimum distance, state separately what the code can correct and what it can detect, and remember that a decoder may mis-correct beyond its guarantee. Units matter: entropy is bits per source symbol, capacity is bits per channel use, and rate is information bits per transmitted symbol."""
                   ),
                   terms=[
                       ("self-information", "the surprise -log2 p(x) in bits supplied by observing an outcome with probability p(x)"),
                       ("entropy", "the average self-information H(X) = -Σ p(x) log2 p(x), measured in bits per source symbol"),
                       ("source code", "a mapping from source symbols or blocks to finite strings over a code alphabet, intended to be losslessly decodable"),
                       ("prefix code", "a code in which no complete codeword is a prefix of another, allowing immediate left-to-right decoding"),
                       ("Kraft inequality", "the condition Σ 2^{-ℓ_i} ≤ 1 on binary codeword lengths; it is necessary and sufficient for a prefix code with those lengths to exist"),
                       ("Huffman coding", "a greedy construction of an optimal prefix code that repeatedly merges the two least probable nodes"),
                       ("source coding theorem", "the result that a lossless code for a source has expected length at least its entropy, with block codes able to approach that bound"),
                       ("binary symmetric channel", "a binary channel that flips each input bit independently with crossover probability p and otherwise leaves it unchanged"),
                       ("channel capacity", "the supremum rate at which reliable communication is possible with vanishing error; for a BSC it is C = 1 - H(p)"),
                       ("Hamming distance", "the number of positions in which two equal-length strings differ; minimum distance determines a code's worst-case detection and correction guarantees"),
                   ]),
            lesson("MATH-L5-06", 3, "Mathematical Modelling and Sensitivity",
                   "A model is a deliberate simplification; sensitivity analysis shows which assumptions the conclusion actually depends on.",
                   "Build a two-parameter model, vary each parameter by 10% and rank the effect on the output.",
                   "A model definition, a sensitivity table and a bounded conclusion.",
                   minutes=80, tags=["modelling", "sensitivity", "applied", "workbook:Applied mathematics"],
                   why=(
                       """A mathematical model is a deliberately limited representation of a system. It names state variables, parameters, equations, units, a domain and the assumptions that make the equations applicable. A saturating response such as y = ax/(b + x) provides a compact example: x is an input concentration, y is a rate, a is the asymptotic maximum rate and b is the half-saturation constant, the input at which y = a/2. The model has y(0) = 0 and y → a as x grows, so it encodes saturation rather than unlimited growth. It assumes a well-mixed steady state, positive parameters, no inhibition and a response that depends only on the current input. Those assumptions are part of the model, not decoration around it.

                       Sensitivity asks how an output responds to a parameter. The local sensitivity ∂y/∂p is the derivative at a baseline and carries units of output per unit of p. The elasticity E_p = (∂y/∂p)(p/y) = ∂ ln y / ∂ ln p is dimensionless: it approximates the percentage change in y for a 1% change in p. A one-at-a-time analysis varies one parameter while holding the others fixed. It is easy to report and easy to misread. When a perturbation is finite, the exact percentage change can be asymmetric, and when the model is nonlinear the one-at-a-time effects need not add. Ranking parameters by raw derivatives can also mislead when their units or baseline magnitudes differ; normalized elasticities make the comparison meaningful.

                       Uncertainty is not the same as sensitivity. A parameter can be influential but well measured, or weakly influential but highly uncertain. For independent input errors, first-order propagation gives σ_y^2 ≈ Σ (∂y/∂p_i)^2 σ_i^2. Correlated inputs add covariance terms, and large or strongly nonlinear uncertainties require a global method rather than a local tangent. Calibration chooses parameter values that fit observations under a stated criterion; validation tests the fitted model against independent data. A model that reproduces its calibration set has not thereby earned a claim about a new range. Report the baseline, the perturbation size, the units, the uncertainty model and whether errors are independent.

                       Sensitivity also depends on the operating point. For y = ax/(b + x), E_a = 1 everywhere, but E_b = -b/(b + x), which is near -1 when x is small and near 0 when x is large. Low-input measurements therefore identify b through the rising part of the curve, while high-input measurements identify the plateau a; fitting only the plateau can leave b weakly identified. Identifiability is a property of the model and the data, not a promise that a numerical fit converged. Structural uncertainty — the possibility that the chosen equation is wrong — is not reduced by estimating parameters more precisely. A bounded conclusion states which parameters and assumptions drive the result, where the evidence applies, and what would change the recommendation. Sensitivity analysis informs a decision; it does not turn a model into the system."""
                   ),
                   example=(
                       """**Example 1 - two parameters, one baseline.** Take y = ax/(b + x) with a = 10, b = 2 and x = 8. Then y = 80/10 = 8. The partial derivatives are ∂y/∂a = x/(b + x) = 0.8 and ∂y/∂b = -ax/(b + x)^2 = -80/100 = -0.8. Their magnitudes are equal, but their elasticities are not: E_a = (0.8)(10/8) = 1 and E_b = (-0.8)(2/8) = -0.2. A 1% increase in a changes y by about 1%, while a 1% increase in b changes y by about -0.2%. The raw derivative compares one unit of each parameter; the elasticity compares one percent.

                       **Example 2 - a 10% one-at-a-time table.** Around the same baseline, a = 9 gives y = 7.2, a -10% change, and a = 11 gives 8.8, a +10% change. For b, b = 1.8 gives 80/9.8 = 8.163265, a +2.0408% change, while b = 2.2 gives 80/10.2 = 7.843137, a -1.9608% change. The ranking by absolute percentage effect is a at 10%, then b at about 2%. The two b perturbations are not exactly symmetric because the response is curved and 10% is not infinitesimal. The local elasticity -0.2 correctly predicts the sign and approximate size, but the exact finite changes show the asymmetry that a tangent hides.

                       **Example 3 - sensitivity versus uncertainty.** At the baseline, σ_a = 0.5 and σ_b = 0.2, assumed independent. The first-order variance is (0.8)^2(0.5)^2 + (-0.8)^2(0.2)^2 = 0.16 + 0.0256 = 0.1856, so σ_y ≈ 0.431, or about 5.39% of y = 8. Although b has a 10% relative uncertainty and a has only 5%, a still dominates because its elasticity is five times larger. The calculation is local: it linearizes the model, ignores correlations and assumes small errors. A parameter can be sensitive without being uncertain, and uncertain without being influential.

                       **Example 4 - the operating point changes the answer.** For b = 2, E_b = -b/(b + x). At x = 0.5, E_b = -0.8; a 10% increase in b lowers y from 2 to about 1.85185, a drop of 7.41%. At x = 2, E_b = -0.5 and the 10% change lowers y from 5 to about 4.7619, a drop of 4.76%. At x = 98, E_b = -0.02 and the same percentage change lowers y from 9.8 to about 9.78044, a drop of only 0.20%. High-input data sit near the plateau and mostly identify a; low-input data lie on the rising part and carry more information about b. A calibration range that covers only the plateau can leave b weakly identified even if the fitted curve looks smooth.

                       **Procedure.** First write the model with variables, parameters, units, domain and assumptions. Choose a baseline that corresponds to the decision, not merely to a convenient number. Compute the output and check limiting cases such as x = 0 and x → ∞. Obtain analytic partial derivatives where possible; otherwise use a finite difference with a stated step and a convergence check. Report both absolute sensitivities and elasticities, then perturb each parameter by a stated percentage and record the exact output changes. Propagate uncertainty only after stating whether inputs are independent. Examine at least two operating points, because a local ranking can change with the baseline. Compare calibration and validation data, and finish with a bounded claim: what the model supports, over which range, and which assumption would overturn it."""
                   ),
                   terms=[
                       ("mathematical model", "a simplified mathematical representation of a system, including its variables, parameters, equations, units, domain and assumptions"),
                       ("parameter", "a quantity held fixed within one model run but estimated, assumed or varied across scenarios"),
                       ("assumption", "a condition accepted to make a model applicable or tractable; it limits what the model's conclusion can claim"),
                       ("calibration", "choosing parameter values so that model output agrees with observations under a stated criterion"),
                       ("validation", "testing a calibrated model against independent data or predictions rather than the data used to fit it"),
                       ("local sensitivity", "the partial derivative ∂y/∂p at a baseline, measured in output units per parameter unit and valid only nearby"),
                       ("elasticity", "the dimensionless relative sensitivity (∂y/∂p)(p/y), approximating the percentage change in output per 1% change in a parameter"),
                       ("one-at-a-time analysis", "varying one parameter while holding the others fixed; simple to report but blind to interactions and joint uncertainty"),
                       ("uncertainty propagation", "approximating output variance from input variances and local derivatives, with covariance terms when inputs are correlated"),
                       ("identifiability", "whether the model structure and available data determine a parameter, or only a combination of parameters, even before noise is considered"),
                   ]),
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
                   why=(
                       """Euclid's geometry begins with postulates, including the parallel postulate: through a point not on a given line there is exactly one line that never meets it. For centuries mathematicians tried to derive this statement from the other axioms. Neutral geometry keeps the earlier incidence, order and congruence assumptions but does not settle the parallel postulate: it leaves both the Euclidean case and the hyperbolic case open. Spherical geometry replaces more than the parallel postulate and is not a model of Euclid's full axiom system. These are different geometries, each with its own geodesics, distance and curvature.

                       A geodesic is a curve that is locally length-minimizing. In the Euclidean plane geodesics are straight lines. On a sphere they are arcs of great circles. In the Poincaré disk they are diameters and circular arcs meeting the boundary at right angles. Gaussian curvature K measures the intrinsic bending of a surface and has units of inverse length squared. The plane has K = 0; a sphere of radius R has constant K = 1/R²; a hyperbolic surface can have constant K = -1/R². Curvature is not merely how a surface looks from outside: it controls distances and angle sums measured inside the surface.

                       For a geodesic triangle with interior angles A, B and C, Gauss–Bonnet gives A + B + C - π = ∫_T K dA. When K is constant, the right side is K times the area. Positive curvature produces an angular excess and the area formula Area = (A + B + C - π)/K. Negative curvature produces an angular defect and Area = (π - A - B - C)/|K|. Angles must be in radians. On the unit sphere the octant triangle has three right angles, excess π/2 and area π/2; a hyperbolic triangle with three angles π/4 has defect π/4 and area π/4. The sign of K also organizes parallels: Euclidean geometry has exactly one parallel through an exterior point, spherical geometry has none because every pair of great circles meets, and hyperbolic geometry has infinitely many.

                       The distance laws make the same distinction. In the plane, c² = a² + b² - 2ab cos C. On a sphere of radius R, cos(c/R) = cos(a/R)cos(b/R) + sin(a/R)sin(b/R)cos C. On a hyperbolic surface of curvature -1/R², cosh(c/R) = cosh(a/R)cosh(b/R) - sinh(a/R)sinh(b/R)cos C. For small triangles all three reduce to the Euclidean law to first order; curvature appears at second order, which is why a small patch of a sphere or a hyperbolic surface looks flat. A theorem is true only inside its axioms and its model. Diagrams of curved spaces distort some lengths or angles, so a proof must use the metric and the curvature, not the appearance of the drawing. State the curvature, the radius or model, the geodesic convention and the unit of angle before comparing angle sums."""
                   ),
                   example=(
                       """**Example 1 - the Euclidean baseline.** A right triangle with legs 3 and 4 has hypotenuse 5, area 6 and angle sum π. Its Gaussian curvature is 0, so Gauss–Bonnet gives zero excess. Through a point not on a given line there is exactly one parallel. These facts are not universal laws of all surfaces; they are consequences of the Euclidean metric and the parallel postulate.

                       **Example 2 - a spherical octant.** On the unit sphere, take the triangle with vertices e1, e2 and e3. Its sides lie on great circles, each of length π/2, and each interior angle is π/2. The angle sum is 3π/2, so the excess is π/2. The octant is one eighth of the sphere, with area 4π/8 = π/2. Since K = 1, Gauss–Bonnet gives K·area = π/2, matching the excess. Every pair of great circles intersects, so the sphere has no parallel geodesics.

                       **Example 3 - a spherical distance calculation.** On the unit sphere, take a = π/3, b = π/4 and included angle C = π/2. The spherical law of cosines gives cos c = cos(π/3)cos(π/4) + sin(π/3)sin(π/4)cos(π/2) = (1/2)(√2/2) = √2/4. Thus c = arccos(√2/4) ≈ 1.2094. The Euclidean hypotenuse with the same numeric side lengths would be sqrt((π/3)^2 + (π/4)^2) ≈ 1.3090. Positive curvature makes this geodesic shorter, and the triangle's angle sum is greater than π.

                       **Example 4 - hyperbolic defect and parallels.** In hyperbolic geometry with K = -1, an equilateral triangle with angles π/4 has sum 3π/4 and defect π/4. Gauss–Bonnet gives (-1)·area = -π/4, so the area is π/4. Its side length is arcosh(1 + √2) ≈ 1.529. Through a point not on a geodesic there are infinitely many geodesics that do not meet the original one. The Poincaré disk can draw the configuration, but it distorts lengths; angles are preserved while geodesic distances are not ordinary Euclidean distances in the drawing.

                       **Procedure.** First identify the geometry and the sign of its curvature. Convert every angle to radians. For a geodesic triangle, compute the excess A + B + C - π or the defect π - A - B - C, then use Gauss–Bonnet with the correct curvature to obtain the area. Check the result against a familiar model such as the octant of a sphere or the Euclidean limiting case. Use the appropriate distance law and keep lengths and curvature in compatible units. Draw the model only after stating what the drawing preserves. Finally, state the parallel convention and the axiom that was changed; a correct numerical angle sum does not by itself prove which geometry you are in."""
                   ),
                   terms=[
                       ("axiom", "a starting assumption accepted without proof inside a formal system"),
                       ("parallel postulate", "the Euclidean postulate that through a point not on a line there is exactly one line through the point that never meets the original"),
                       ("neutral geometry", "the geometry obtained from the usual incidence, order and congruence assumptions without deciding the parallel postulate"),
                       ("geodesic", "a curve that is locally length-minimizing; straight lines on the plane and great-circle arcs on a sphere are examples"),
                       ("Gaussian curvature", "the intrinsic curvature K of a surface, with units of inverse length squared; a sphere of radius R has K = 1/R²"),
                       ("spherical geometry", "the constant-positive-curvature geometry of great circles on a sphere, where geodesic triangles have angle sum greater than π"),
                       ("hyperbolic geometry", "the constant-negative-curvature geometry in which geodesic triangles have angle sum less than π and infinitely many parallels exist"),
                       ("angular excess", "the positive quantity A + B + C - π for a spherical geodesic triangle, measured in radians"),
                       ("angular defect", "the positive quantity π - A - B - C for a hyperbolic geodesic triangle, measured in radians"),
                       ("Gauss–Bonnet theorem", "the identity A + B + C - π = ∫_T K dA for a geodesic triangle T; for constant K it gives area from angle excess or defect"),
                   ]),
            lesson("MATH-L5-07", 2, "Topology: Continuity and Invariants",
                   "A homeomorphism is a continuous bijection with a continuous inverse; invariants are properties preserved by every such map.",
                   "Classify five surfaces by orientability, boundary and Euler characteristic, then prove two are not homeomorphic using one invariant.",
                   "A classification table, a proof by invariant and one pair that the invariant fails to separate.",
                   minutes=75, tags=["topology", "invariant", "surface", "workbook:Discrete mathematics", "workbook:Mathematical research"],
                   why=(
                       """Topology studies properties that survive a homeomorphism: a continuous bijection whose inverse is also continuous. The informal picture of stretching without tearing or gluing is useful, but it is not the definition. A continuous bijection alone can fail to be a homeomorphism. The map f(t) = e^{2πit} from the half-open interval [0,1) onto the unit circle is continuous and bijective, yet its inverse is discontinuous at (1,0); the interval is not compact while the circle is. The inverse-continuity condition rules out this one-sided wrap. A topological invariant is a property preserved by every homeomorphism, so a difference in an invariant proves that two spaces are not homeomorphic.

                       A surface is a space locally homeomorphic to the plane, possibly with boundary. Compactness and connectedness describe the whole space; the number of boundary components records how many separate circles form its edge. Orientability records whether a consistent choice of side can be made across the surface. The Möbius band is the basic nonorientable example, and the Klein bottle is a closed nonorientable surface. For a compact surface with a finite cell decomposition, the Euler characteristic is χ = V - E + F. It is independent of the decomposition and is preserved by homeomorphism. Computing χ from different cell counts of the same surface must give the same number.

                       The classification of compact connected surfaces uses orientability, the number of boundary components and Euler characteristic. For an orientable surface of genus g with b boundary components, χ = 2 - 2g - b; the sphere has g = 0, the torus g = 1, and each additional handle lowers χ by 2. For a nonorientable surface with crosscap number k and b boundary components, χ = 2 - k - b. The projective plane has k = 1, the Klein bottle is the connected sum of two projective planes with k = 2, and the Möbius band is the nonorientable surface with k = 1 and one boundary component. A connected sum removes two open disks and glues the exposed boundary circles; for closed surfaces, χ(M # N) = χ(M) + χ(N) - 2.

                       An invariant proves separation only when two spaces have different values. Equal values do not prove homeomorphism: the torus and the Klein bottle are both closed connected surfaces with χ = 0, but one is orientable and the other is not. The annulus and the Möbius band both have χ = 0, but the annulus has two boundary components and is orientable, while the Möbius band has one boundary component and is nonorientable. For compact surfaces, orientability, boundary count and χ together are complete classification data; for more general spaces, one needs stronger invariants such as homotopy or homology groups. A proof by invariant has a fixed pattern: assume a homeomorphism, name an invariant, show that it differs, and derive a contradiction. State which invariant is being used and why it is preserved. A drawing can suggest the answer, but it cannot replace the invariant."""
                   ),
                   example=(
                       """**Example 1 - sphere versus torus.** The surface of a cube has V = 8, E = 12 and F = 6, so χ = 8 - 12 + 6 = 2. A torus made from a 3 by 3 grid with opposite sides identified has V = 9, E = 18 and F = 9, so χ = 9 - 18 + 9 = 0. Euler characteristic is a homeomorphism invariant. If the sphere and torus were homeomorphic, their Euler characteristics would be equal; since 2 ≠ 0, no homeomorphism exists. The cube is not special: any cell decomposition of the sphere gives 2.

                       **Example 2 - the torus and the Klein bottle.** Both are closed connected surfaces with χ = 0, so Euler characteristic cannot separate them. A torus is orientable, while a Klein bottle is not. In a square model, identify opposite edges in the same direction to obtain a torus, or reverse one pair to obtain a Klein bottle; the reversal creates a Möbius-like orientation flip. Orientability is a topological invariant, so the two surfaces are not homeomorphic. This is the key warning: a difference in an invariant proves separation, but equality of one invariant proves nothing.

                       **Example 3 - five surfaces in one table.** Sphere: orientable, b = 0, g = 0, χ = 2. Torus: orientable, b = 0, g = 1, χ = 0. Disk: orientable, b = 1, g = 0, χ = 1. Möbius band: nonorientable, b = 1, k = 1, χ = 0. Klein bottle: nonorientable, b = 0, k = 2, χ = 0. The formulas χ = 2 - 2g - b and χ = 2 - k - b produce these values. The sphere and torus differ by genus; the disk and Möbius band both have one boundary but differ in orientability; the Möbius band and Klein bottle are both nonorientable but differ in boundary and crosscap number.

                       **Example 4 - a continuous bijection that is not a homeomorphism.** Define f: [0,1) → S¹ by f(t) = e^{2πit}. It wraps the interval once around the circle, so it is continuous and bijective. The domain is not compact, because the sequence 1 - 1/n has no limit inside [0,1), while the circle is compact. A homeomorphism preserves compactness, so f cannot be a homeomorphism. The inverse fails at (1,0): a small arc around that point pulls back to a one-sided interval, which is not open in [0,1). Continuity of the map does not automatically give continuity of the inverse.

                       **Procedure.** To prove two spaces are not homeomorphic, choose an invariant that is easy to compute and differs. For surfaces, compute χ from a cell decomposition, count boundary components and determine orientability. To prove a positive classification, use the surface classification theorem rather than matching one number. When a map is claimed to be a homeomorphism, check continuity, bijectivity and continuity of the inverse; compactness and connectedness are quick first tests. State the model and the decomposition explicitly, and do not treat a drawing as proof of a topological invariant."""
                   ),
                   terms=[
                       ("homeomorphism", "a continuous bijection whose inverse is also continuous; it identifies two spaces as topologically the same"),
                       ("topological invariant", "a property preserved by every homeomorphism, such as compactness, connectedness, orientability or Euler characteristic"),
                       ("compactness", "the property that every open cover has a finite subcover; in Euclidean space it is equivalent to being closed and bounded"),
                       ("connectedness", "the property that a space cannot be written as the union of two disjoint nonempty open subsets"),
                       ("surface", "a space locally homeomorphic to the plane or half-plane, with a topology that makes boundary and interior meaningful"),
                       ("boundary component", "a connected component of the boundary of a surface; a disk has one and an annulus has two"),
                       ("orientability", "the existence of a consistent choice of orientation across a surface; a Möbius band is the basic nonorientable example"),
                       ("Euler characteristic", "the integer χ = V - E + F of a finite cell decomposition, independent of the decomposition and preserved by homeomorphism"),
                       ("genus", "the number of handles of a compact orientable surface, appearing in χ = 2 - 2g - b"),
                       ("connected sum", "the surface obtained by removing two open disks and gluing the resulting boundary circles; for closed surfaces χ(M # N) = χ(M) + χ(N) - 2"),
                   ]),
            lesson("MATH-L5-07", 3, "Manifolds, Curvature and the Shape of Space",
                   "Curvature can be measured from inside a surface; Gauss's Theorema Egregium makes it intrinsic, which is why a flat map cannot preserve all distances.",
                   "Compute Gaussian curvature for a sphere and a cylinder, then explain why a flat map of the earth must distort something.",
                   "Two curvature calculations, a diagram of principal curvatures and a distortion argument with one assumption stated.",
                   minutes=80, tags=["manifold", "curvature", "differential-geometry", "workbook:Geometry", "workbook:Calculus", "engine:d1_derivative"],
                   why=(
                       """A manifold is a space that looks Euclidean in a small enough neighborhood. A surface is a two-dimensional manifold: around each point, a chart identifies a patch with an open set in R², and overlapping charts are glued by smooth transition maps. The sphere, torus and cylinder are surfaces, but they are not globally the same as the plane. Dimension, charts and a metric are intrinsic data; how the surface sits in three-dimensional space is additional extrinsic information. A three-dimensional manifold has charts into R³ and can be locally flat while being globally closed, as a three-torus is.

                       A parametrized surface has a first fundamental form, or metric, that assigns lengths and angles to tangent vectors. Its second fundamental form, equivalently the shape operator, measures how the surface bends in the ambient space. At a point, the shape operator has two eigenvalues, the principal curvatures k1 and k2. Their product is Gaussian curvature K = k1k2; their average is mean curvature H = (k1 + k2)/2. For a sphere of radius R with the outward normal, k1 = k2 = 1/R, so K = 1/R² and H = 1/R. For a cylinder of radius R, the circumferential curvature is 1/R and the axial curvature is 0, so K = 0 while H = 1/(2R). The cylinder is therefore curved as an embedded object but intrinsically flat.

                       Gauss's Theorema Egregium says that Gaussian curvature is intrinsic: it is preserved by every local isometry and can be computed from the first fundamental form alone. Mean curvature is not intrinsic; it changes sign when the normal is reversed and changes under bending that preserves distances. A plane has K = 0. A cylinder can be unrolled isometrically to a strip, and a cone away from its apex can be flattened. A sphere has K = 1/R² > 0, so no open patch of it can be mapped to the plane without distorting distance. A saddle has K < 0 and bends in opposite directions. Geodesics are the intrinsically straight curves; on a cylinder they become straight lines after unrolling, so a helix is a geodesic even though it looks curved in space.

                       Gauss–Bonnet connects local curvature to global topology. For a closed orientable surface M, ∫_M K dA = 2πχ(M). A sphere has χ = 2 and total curvature 4π; a torus has χ = 0, so its positive curvature on the outside must be balanced by negative curvature on the inside. More generally, the genus determines the total curvature, not its pointwise distribution. This is why total curvature alone cannot determine a surface's shape: surfaces with the same χ share the same total curvature but may distribute it differently, and a torus has variable K with integral zero. The theorem is global and requires a closed surface; boundaries add geodesic-curvature or angle terms. For a surface in space, specifying a metric and specifying an embedding are different problems. A flat map can preserve selected features, such as angles or area, but the Theorema Egregium forbids preserving all distances when K differs."""
                   ),
                   example=(
                       """**Example 1 - a sphere of radius 2.** Parametrize the sphere by X(θ,φ) = 2(sinφ cosθ, sinφ sinθ, cosφ). Its principal curvatures are k1 = k2 = 1/2 with the outward normal. Thus K = 1/4 and H = 1/2. The area is 4πR² = 16π, so ∫K dA = (1/4)(16π) = 4π. Since χ = 2, Gauss–Bonnet gives 2πχ = 4π as well. Positive curvature is spread uniformly, and its total is fixed by the topology.

                       **Example 2 - a cylinder of radius 2.** Parametrize the cylinder by (2cosθ, 2sinθ, z). The circumferential principal curvature is 1/2 and the axial one is 0, so K = 0 and H = 1/4. The metric is 4dθ² + dz². Mapping (θ,z) to the plane coordinates (2θ,z) preserves this metric exactly. A helix (2cos 3t, 2sin 3t, t) unrolls to the straight line (6t, t), so it is a geodesic. The cylinder looks curved from outside, but its intrinsic Gaussian curvature is zero.

                       **Example 3 - a torus with R = 3 and r = 1.** For the parametrization x = (R + r cos v)cos u, y = (R + r cos v)sin u, z = r sin v, the Gaussian curvature is K = cos v/[r(R + r cos v)]. At the outer equator v = 0, K = 1/4. At the inner equator v = π, K = -1/2. At the top circle v = π/2, K = 0. The outer half is positively curved, the inner half negatively curved, and the total integral is zero because χ = 0. The sign changes are real features of the surface, not artifacts of a drawing.

                       **Example 4 - why a flat map must distort.** A sphere of radius 6371 km has K = 1/R² ≈ 2.46 × 10^-8 km^-2. The plane has K = 0. If a map preserved all distances on an open patch, it would be a local isometry and the Theorema Egregium would force the two Gaussian curvatures to agree. They do not. Therefore every flat map distorts distance somewhere. A projection may preserve angles, preserve area, or keep a chosen family of curves simple, but it cannot preserve the full metric. The obstruction is local, so it cannot be removed by choosing a clever global layout.

                       **Procedure.** State the dimension, the parametrization and the metric before computing curvature. Compute the first fundamental form for lengths and angles, then the second fundamental form or shape operator for bending. Find the principal curvatures as its eigenvalues, form K = k1k2 and H = (k1 + k2)/2, and record the chosen normal. Check signs at special points and compare with the sphere, plane and cylinder limits. Use Gauss–Bonnet to test the global integral against χ. For a map, ask which geometry it claims to preserve: distance, angle, area or geodesic. The Theorema Egregium rules out a distance-preserving flattening whenever K differs, even locally."""
                   ),
                   terms=[
                       ("manifold", "a space locally homeomorphic to Euclidean space of a fixed dimension, described by overlapping charts"),
                       ("chart", "a coordinate map identifying an open patch of a manifold with an open subset of Euclidean space"),
                       ("first fundamental form", "the metric on a surface that specifies the length of tangent vectors and the angle between them"),
                       ("principal curvatures", "the two eigenvalues k1 and k2 of the shape operator, measuring the extreme normal curvatures at a point"),
                       ("Gaussian curvature", "the product K = k1k2 of the principal curvatures, an intrinsic quantity by the Theorema Egregium"),
                       ("mean curvature", "the average H = (k1 + k2)/2 of the principal curvatures, an extrinsic quantity that changes with the embedding and normal choice"),
                       ("Theorema Egregium", "Gauss's theorem that Gaussian curvature is preserved by local isometries and can be computed from the metric alone"),
                       ("isometry", "a map between metric spaces that preserves all distances; a local isometry preserves the metric on a neighborhood"),
                       ("developable surface", "a surface with Gaussian curvature zero, locally isometric to the plane, such as a cylinder or a cone away from its apex"),
                       ("Gauss–Bonnet theorem", "for a closed orientable surface, the identity ∫K dA = 2πχ relating total Gaussian curvature to Euler characteristic"),
                   ]),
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
                   why=(
                       """A set is a collection of objects, and its elements determine it. The Cartesian product A × B is the set of ordered pairs (a,b) with a in A and b in B. A relation from A to B is a subset of A × B; a relation on A is a subset of A × A. A relation can link one element to many others, which is why a relation is more general than a function. A function f: A → B is a relation with exactly one output in B for each input in A. Its domain and codomain are part of its type, not optional annotations.

                       A relation is reflexive when every element is related to itself, symmetric when a ~ b implies b ~ a, and transitive when a ~ b and b ~ c imply a ~ c. An equivalence relation has all three properties. Its equivalence classes are disjoint, cover the set, and therefore form a partition; conversely, every partition defines an equivalence relation. Congruence modulo n is the standard example. A partial order is reflexive, antisymmetric and transitive instead; divisibility on the positive integers is a partial order, not an equivalence relation.

                       Functions are classified by how they use their codomain. An injection sends distinct inputs to distinct outputs; a surjection hits every element of the codomain; a bijection is both, and only a bijection has a two-sided inverse. Cardinality extends counting to infinite sets: |A| = |B| when a bijection A → B exists. A finite set cannot be in bijection with a proper subset, but an infinite set can. The even integers are in bijection with N via n ↦ 2n, and the integers are countable via 0, -1, 1, -2, 2, ... . The rationals are countable because N × N can be listed diagonally and every rational is a quotient of an integer pair. Density in R is a statement about order and approximation, not about cardinality.

                       Not every infinite set is countable. Cantor's diagonal argument lists proposed decimals in (0,1), then changes the nth digit of the nth number to construct a decimal that differs from every listed number. Choosing digits 1 and 2 avoids the ambiguity between terminating decimals and expansions ending in 9s. The interval (0,1) has the same cardinality as R via x ↦ tan(π(x - 1/2)), so R is uncountable. The same idea proves Cantor's theorem: for every set A, the power set P(A) has strictly larger cardinality than A, because the diagonal set {a ∈ A : a ∉ f(a)} cannot be in the image of any function f: A → P(A).

                       Cardinality proofs require an explicit map or a contradiction, not an appeal to size intuition. To prove countability, give a bijection or an enumeration and check that every element appears exactly once. To prove uncountability, assume a complete list and construct a missing object. Cantor–Schröder–Bernstein says that injections in both directions imply a bijection, which is often easier than constructing one directly, but that theorem is not a substitute for finding the maps. State domains and codomains, handle duplicates when enumerating quotients, and keep the logical roles of injection, surjection and bijection separate. The diagonal method is a general proof pattern: it defeats every proposed enumeration by changing the nth entry at the nth position."""
                   ),
                   example=(
                       """**Example 1 - congruence partitions the integers.** Define a ~ b on Z when 3 divides a - b. Reflexivity is immediate because a - a = 0. Symmetry follows by negating a - b, and transitivity follows because (a - b) + (b - c) = a - c. The equivalence classes are [0], [1] and [2], the three residue classes modulo 3. Every integer lies in exactly one class, so the relation partitions Z. This relation is not a function: one input has many related outputs.

                       **Example 2 - three functions, three behaviours.** Let f: N → N be f(n) = n + 1. It is injective, because n + 1 = m + 1 implies n = m, but it is not surjective because 0 is not in its image. Let g: Z → Z be g(n) = n + 3. It is bijective, with inverse g⁻¹(m) = m - 3. Let h: R → [0,∞) be h(x) = x². It is surjective, since every y ≥ 0 is (√y)², but it is not injective because h(2) = h(-2). A bijection is precisely a function that has a two-sided inverse.

                       **Example 3 - the integers and evens are countable.** Define f: N → Z by f(0) = 0, f(2m) = m and f(2m - 1) = -m for m ≥ 1. The values are 0, -1, 1, -2, 2, -3, 3, ...; every integer appears exactly once, so f is a bijection. The map e: N → E, e(n) = 2n, is a bijection onto the even integers, so a proper subset E has the same cardinality as N. The Hilbert hotel shift n ↦ n + 1 is another bijection from N onto its positive elements. Infinite sets can absorb new guests without changing cardinality.

                       **Example 4 - Cantor's diagonal argument.** Suppose the reals in (0,1) can be listed as x₁, x₂, x₃, ... and write xₙ = 0.dₙ₁dₙ₂dₙ₃... . Construct y = 0.e₁e₂e₃... by setting eₙ = 1 when dₙₙ ≠ 1, and eₙ = 2 when dₙₙ = 1. Then y differs from xₙ at the nth decimal place for every n, so y is not on the list. The digits 1 and 2 avoid the ambiguity between, for example, 0.4999... and 0.5000... . Therefore no enumeration of (0,1) is complete. Since x ↦ tan(π(x - 1/2)) is a bijection (0,1) → R, the real line is uncountable. The power set P(N) is also uncountable: the diagonal set differs from every proposed subset at its own index.

                       **Procedure.** To prove an equivalence relation, check reflexivity, symmetry and transitivity, then describe the classes and verify that they partition the set. To classify a function, test whether equal outputs force equal inputs (injection) and whether every codomain element has a preimage (surjection); for a bijection, give the inverse. To prove countability, construct an explicit bijection or a diagonal enumeration and prove both directions. To prove uncountability, assume a complete list and construct an object that differs at the nth position. State the domain, codomain and indexing convention. Avoid decimal ambiguity by selecting a canonical expansion or by using digits that cannot terminate in 9s."""
                   ),
                   terms=[
                       ("set", "a collection of distinct objects, with membership and subsets determined by its elements"),
                       ("relation", "a subset of a Cartesian product A × B; a relation on A is a subset of A × A"),
                       ("equivalence relation", "a relation that is reflexive, symmetric and transitive, whose classes partition the underlying set"),
                       ("function", "a relation from A to B that assigns exactly one element of B to each element of A"),
                       ("injection", "a function for which f(a) = f(a') implies a = a'; distinct inputs have distinct outputs"),
                       ("surjection", "a function whose image equals its codomain: every codomain element has at least one preimage"),
                       ("bijection", "a function that is both injective and surjective, and therefore has a two-sided inverse"),
                       ("cardinality", "the size of a set up to bijection; |A| = |B| exactly when a bijection A → B exists"),
                       ("countable", "finite, or in bijection with the natural numbers; countably infinite sets admit an explicit enumeration"),
                       ("diagonal argument", "a proof pattern that changes the nth entry of the nth listed object to construct an object missing from every proposed enumeration"),
                   ]),
            lesson("MATH-L5-08", 2, "Propositional and Predicate Logic",
                   "Validity is truth in every interpretation; a single countermodel is enough to refute it, and quantifier order changes meaning.",
                   "Formalise three statements, negate one quantified sentence correctly and construct a countermodel for an invalid argument.",
                   "A formalisation sheet, a truth table or countermodel and a note on one scope ambiguity.",
                   minutes=75, tags=["logic", "quantifiers", "countermodel", "workbook:Mathematical logic", "workbook:Proof & Logic"],
                   why=(
                       """Propositional logic treats whole declarative sentences as propositions that are either true or false. Connectives build longer formulas: ¬P negates P, P ∧ Q requires both, P ∨ Q requires at least one, and P → Q is false only when P is true and Q is false. A truth table lists every assignment of truth values and evaluates the formula under each one. A formula true under every assignment is a tautology; two formulas are logically equivalent when they have the same value in every row. The conditional is not a claim of causation. P → Q is equivalent to ¬P ∨ Q, and its contrapositive ¬Q → ¬P is equivalent to it, while the converse Q → P and inverse ¬P → ¬Q are not.

                       An argument is valid when there is no interpretation in which all premises are true and the conclusion is false. Validity is about form, not about whether the premises happen to be true. A sound argument is valid and has true premises. Modus ponens from P → Q and P concludes Q; modus tollens from P → Q and ¬Q concludes ¬P. Affirming the consequent, P → Q and Q therefore P, is invalid, as is denying the antecedent, P → Q and ¬P therefore ¬Q. A single countermodel is enough to refute a claimed validity. For propositional formulas, truth tables decide validity because there are finitely many assignments; for predicate formulas, a countermodel may require a domain and interpretations of predicates and function symbols.

                       Predicate logic adds objects, predicates and quantifiers. A predicate P(x) expresses a property of x or a relation P(x,y); its variables range over a stated domain. The universal quantifier ∀x P(x) says every element satisfies P, and the existential quantifier ∃x P(x) says at least one does. Scope determines which occurrences a quantifier binds. In ∀x(P(x) → Q(x)), the quantifier governs the whole implication; in (∀x P(x)) → Q(x), the final x is free. A variable that is not bound is free, and a formula with free variables is not a closed sentence until the context supplies values.

                       Quantifier order matters. ∀x∃y L(x,y) says every x has some y, with the witness allowed to depend on x. ∃y∀x L(x,y) says one y works for every x, which is stronger. The negation of ∀x∃y L(x,y) is ∃x∀y ¬L(x,y): the quantifiers flip and the predicate is negated. Domain restriction changes truth conditions too. “All students pass” is ∀x(S(x) → Pass(x)), not ∀x Pass(x), unless the domain contains only students. A universal implication with an empty antecedent is vacuously true. Natural language often hides scope: “All that glitters is not gold” can mean that nothing glittering is gold, or that not everything glittering is gold. Formalisation forces a choice. Validity does not establish factual truth, and a true conclusion does not repair an invalid argument."""
                   ),
                   example=(
                       """**Example 1 - a truth-table equivalence.** For P → Q and ¬P ∨ Q, the four rows are: P true Q true gives T and T; P true Q false gives F and F; P false Q true gives T and T; P false Q false gives T and T. The two columns agree, so (P → Q) ↔ (¬P ∨ Q) is a tautology. This equivalence explains why the conditional is false only in the row with a true antecedent and a false consequent.

                       **Example 2 - a countermodel.** The argument P → Q, Q, therefore P is invalid. Choose P false and Q true. Then P → Q is true because its antecedent is false, and Q is true, but the conclusion P is false. This assignment satisfies both premises and falsifies the conclusion, so it is a countermodel. By contrast, P → Q, ¬Q, therefore ¬P is valid by modus tollens: if P were true, Q would be true, contradicting ¬Q. The difference is the direction of the inference, not the truth of the conditional alone.

                       **Example 3 - quantifier order.** Let the domain be {a,b}, and let L(x,y) mean x loves y. Suppose L(a,b) and L(b,a) are true, while the self-pairs are false. Then ∀x∃y L(x,y) is true: a loves b and b loves a. But ∃y∀x L(x,y) is false: no single person is loved by both a and b. The first formula lets the loved person depend on the lover; the second requires one universal witness. Negating the first gives ∃x∀y ¬L(x,y), meaning some person loves nobody.

                       **Example 4 - scope in a proverb.** “All that glitters is not gold” can be formalised as ∀x(G(x) → ¬A(x)), meaning nothing that glitters is gold. It can also be read as ¬∀x(G(x) → A(x)), equivalent to ∃x(G(x) ∧ ¬A(x)), meaning at least one glittering thing is not gold. The first excludes all glittering gold; the second permits some. If there are no glittering objects, the first is vacuously true while the second is false, so the readings are not equivalent. The ambiguity belongs to the English sentence; the formal formulas are precise.

                       **Procedure.** State the domain before introducing predicates. Translate each connective explicitly, and distinguish the conditional from its converse and inverse. Build a truth table for propositional validity or a finite structure for a predicate countermodel. To show invalidity, give one interpretation with true premises and a false conclusion. To show validity, argue that no such interpretation exists or use a sound inference rule. When negating a quantified formula, move the negation inward one quantifier at a time, flipping ∀ to ∃ and ∃ to ∀. Track free and bound variables through the scope. Finally, separate validity from factual truth and note any natural-language ambiguity before choosing a formalisation."""
                   ),
                   terms=[
                       ("proposition", "a declarative sentence that has a truth value, true or false"),
                       ("connective", "a logical operator such as negation, conjunction, disjunction, conditional or biconditional that builds formulas from formulas"),
                       ("truth table", "a table listing every truth assignment to the atomic propositions and the resulting value of a formula"),
                       ("tautology", "a formula that is true under every possible truth assignment"),
                       ("logical equivalence", "a relation between formulas that have the same truth value under every interpretation, written with ≡"),
                       ("valid argument", "an argument for which no interpretation makes all premises true and the conclusion false"),
                       ("countermodel", "an interpretation that makes all premises true and the conclusion false, refuting validity"),
                       ("predicate", "a property or relation applied to variables, such as P(x) or R(x,y)"),
                       ("quantifier", "the universal ∀ or existential ∃ operator, ranging over a stated domain"),
                       ("scope", "the part of a formula governed by a quantifier or connective, determining which variable occurrences are bound"),
                   ]),
            lesson("MATH-L5-08", 3, "Computability, Halting and Gödel",
                   "A Turing machine makes ‘effective procedure’ precise; the halting problem shows that some well-defined questions have no general algorithm.",
                   "Trace a small Turing machine on two inputs, then prove a language undecidable by reduction from halting.",
                   "A machine trace table, a reduction written as a function and an explanation of why the reduction preserves the answer.",
                   minutes=85, tags=["computability", "turing-machine", "undecidability", "workbook:Mathematical logic", "workbook:Mathematical research"],
                   why=(
                       """An algorithm is an effective procedure: a finite, unambiguous set of instructions that a competent executor can follow without insight. A Turing machine makes this informal idea precise. It has a finite set of states, a tape divided into cells, a tape alphabet that includes a blank, and a head that reads one cell at a time. A transition δ(q,a) = (q',b,L/R) says: in state q reading a, write b, move one cell left or right, and enter q'. A configuration records the tape contents, the head position and the current state. A run is the sequence of configurations obtained by applying transitions. The machine halts when no transition applies; acceptance can be represented by a special halting state. The tape is unbounded, not completed in advance: the machine can use as many cells as its run requires. That unbounded workspace is what separates a Turing machine from a finite automaton.

                       A function is computable when some Turing machine halts with its value on every input. A language L ⊆ Σ* is decidable when some machine halts on every input and answers yes exactly for strings in L; equivalently, its characteristic function is computable. It is recognizable when a machine accepts every string in L but may loop forever on strings outside L. Decidability is stronger than recognizability. A universal Turing machine takes a description ⟨M⟩ and an input w and simulates M on w; programs and inputs can both be encoded as finite strings. This is why one machine can run another and why HALT = {⟨M,w⟩ : M halts on w} is a well-defined language. The Church–Turing thesis says that every effectively calculable function is computable by a Turing machine. It is a thesis, not a theorem, because “effective” is the informal notion being analysed; many independent models, including lambda calculus, recursive functions and register machines, define the same class.

                       The halting problem is undecidable. Suppose H decides HALT. H(⟨M,w⟩) returns “halts” or “loops” and always terminates. Build D which, on input ⟨M⟩, asks H whether M halts on ⟨M⟩. If H says “halts”, D enters an infinite loop; if H says “loops”, D halts immediately. Now run D on its own description ⟨D⟩. If D halts on ⟨D⟩, H said it loops, so D loops, a contradiction. If D loops, H said it halts, so D halts, again a contradiction. No consistent answer is possible, so H cannot exist. The proof is diagonal: D disagrees with the supposed decider on the diagonal input ⟨D⟩. It uses the same self-reference as Cantor's diagonal argument, but the rows are machines and the entries are halting behaviours.

                       Recognizability is asymmetric. HALT is recognizable: a universal machine simulates M on w and accepts if the simulation halts. That simulation may run forever on a non-halting input, which is allowed. If both L and its complement were recognizable, L would be decidable: run the two recognizers in parallel, and whichever accepts first gives the answer. Since HALT is recognizable but undecidable, its complement is not recognizable. This distinction matters in software: a tool can often confirm that a program halts by running it, but it cannot in general confirm nontermination by waiting longer.

                       Reductions transfer undecidability. A many-one reduction from A to B is a computable function f with x ∈ A exactly when f(x) ∈ B. If B were decidable, then A would be decidable by computing f and deciding B. Contrapositively, if A is undecidable and A ≤_m B, then B is undecidable. To reduce HALT to HALTε = {⟨M⟩ : M halts on ε}, map ⟨M,w⟩ to a machine M_w that erases its input, writes w and then runs M on w. Then M_w halts on ε exactly when M halts on w. The map is computable because it only edits the description; the new machine's behaviour is fixed by that construction. Reductions must preserve both yes and no answers, not merely one direction. Rice's theorem generalises the pattern: every non-trivial semantic property of the partial computable functions is undecidable, so questions such as “does this program ever return 0?” have no general decider.

                       Gödel's incompleteness theorems explain why no effective axiom system can capture all arithmetic truth. Encode symbols, formulas and proofs by natural numbers. For an effectively axiomatized theory F containing enough arithmetic, the proof predicate Prf_F(p, ⌜φ⌝) is primitive recursive, so “p is a proof of φ” is mechanically checkable. The diagonal lemma gives a sentence G with F ⊢ G ↔ ¬Prov_F(⌜G⌝), where Prov_F(x) = ∃p Prf_F(p,x). Read informally, G says “I am not provable in F”. If F is consistent, G is not provable: a proof of G would make Prov_F(⌜G⌝) provable, and the equivalence would then prove ¬G. Since G asserts exactly that it is unprovable, G is true in the standard model. If F is also Σ1-sound, ¬G is not provable either, so G is independent. The second theorem says that a consistent F of this kind cannot prove its own consistency.

                       The result does not say that truth is arbitrary or that proof is useless; it locates a specific gap between truth and provability. A complete, sound, effectively axiomatized arithmetic theory would decide halting by searching for a proof of either “M halts on w” or “M does not halt on w”, contradicting the undecidability of HALT. Gödel's diagonal construction makes the gap explicit without needing a halting oracle. Undecidability is also a theorem about every algorithm, not a statement that no program can ever answer a particular instance. Bounded model checking, termination proofs for restricted language fragments, type systems that reject some valid programs, and human-reviewed invariants are useful because they restrict the question or accept incompleteness. A sound analyser may answer “may loop” for a construct it cannot prove safe; an unsound one may promise termination without a proof. Requirements should state the input class and the acceptable errors rather than demand a general decision procedure that cannot exist."""
                   ),
                   example=(
                       """**Example 1 — tracing a binary successor.** Let M have states q0, q1 and qH, alphabet {0,1,␣}, with q0 scanning right over 0 and 1 and moving to q1 on blank. In q1, a 1 is changed to 0 and the head moves left, a 0 is changed to 1 and qH is entered while the head moves right, and a blank is changed to 1 with qH entered and the head moved right. qH has no transitions. Write a configuration as tape, state and head index, with cell 0 at the left. On 101 the tape starts as ␣101␣ at head 1. q0 scans the three bits to the blank at index 4, q1 reads the final 1, writes 0 and moves left, then reads the 0 at index 2, writes 1 and halts at qH. The final tape is ␣110␣. On 111, q1 carries through all three 1s and leaves ␣000␣, reads the blank at index 0, writes 1 and halts with tape 1000␣. The trace is a proof of this run because each row follows one transition, and every row can be checked independently.

                       **Example 2 — the halting contradiction.** Assume a total decider H for HALT. Define D(⟨M⟩) to loop forever when H(⟨M⟩,⟨M⟩) says M halts, and to halt at once when H says M loops. Ask whether D halts on ⟨D⟩. If it halts, H classified it as looping, so by construction it loops. If it loops, H classified it as halting, so by construction it halts. Both branches contradict the assumption that H is a correct decider. Therefore no such H exists. The diagonal is explicit: H's table would have a row and column for D, and D is built to flip the diagonal entry.

                       **Example 3 — reduction from HALT to HALTε.** Let HALTε = {⟨M⟩ : M halts on the empty input ε}. Given ⟨M,w⟩, construct M_w that erases whatever is on its tape, writes w, and then simulates M. The construction is a finite edit of the description and does not depend on running M. If M halts on w, then M_w reaches the simulation and halts on ε; if M loops on w, then M_w loops on ε. Thus ⟨M,w⟩ ∈ HALT exactly when ⟨M_w⟩ ∈ HALTε. If HALTε were decidable, composing its decider with the computable map ⟨M,w⟩ ↦ ⟨M_w⟩ would decide HALT. Since HALT is undecidable, HALTε is undecidable. The reduction preserves both answers; proving only that halting maps to halting would not be enough.

                       **Example 4 — why arithmetic cannot be both complete and sound.** Let F be an effectively axiomatized theory strong enough to represent primitive recursive functions, and suppose F is consistent, complete and sound. To decide whether M halts on w, enumerate proofs in F until one proves “M halts on w” or “M does not halt on w”. Completeness guarantees that one appears, effectiveness makes the search mechanical, and soundness guarantees that the answer is true. That would decide HALT, which is impossible. Gödel's diagonal lemma makes the gap sharper. Let Prov_F(x) mean that some number codes a proof of the formula with code x. The lemma gives G with F ⊢ G ↔ ¬Prov_F(⌜G⌝). If F proves G, the proof makes Prov_F(⌜G⌝) provable, so the equivalence proves ¬G, contradicting consistency. Hence F does not prove G; because G says exactly that, G is true in the standard model. If F is Σ1-sound, it cannot prove ¬G either, so G is independent. The same encoding yields the second theorem: a consistent F of this kind cannot prove its own consistency. Incompleteness is not the claim that every true sentence is unprovable; it identifies a specific sentence that escapes the system.

                       **Procedure.** To trace a machine, fix the alphabet, states and head convention, write the transition table, and record state, tape and head position after every step. To prove undecidability, assume a total decider, build the diagonal machine, and derive the contradiction from its behaviour on its own code. To use a reduction, define a computable f explicitly, prove x ∈ A exactly when f(x) ∈ B, and conclude by contrapositive. For Gödel, separate syntax from semantics: state the hypotheses of consistency, effective axiomatization and sufficient arithmetic; use Σ1-soundness when claiming independence; and never present an open conjecture as an established independent sentence."""
                   ),
                   terms=[
                       ("Turing machine", "an abstract machine with finite state control, an unbounded tape, a read/write head and a transition function"),
                       ("configuration", "a complete snapshot of a Turing machine's tape contents, head position and current state"),
                       ("computable function", "a function for which some Turing machine halts with the correct output on every input"),
                       ("decidable language", "a language whose characteristic function is computable; a machine halts with yes or no on every input"),
                       ("recognizable language", "a language accepted by a Turing machine that may loop forever on strings outside the language"),
                       ("halting problem", "the language HALT = {⟨M,w⟩ : the Turing machine M halts on input w}"),
                       ("many-one reduction", "a computable map f with x ∈ A exactly when f(x) ∈ B, written A ≤_m B"),
                       ("universal Turing machine", "a Turing machine that simulates any encoded Turing machine on an encoded input"),
                       ("Church–Turing thesis", "the claim that every effectively calculable function is computable by a Turing machine; a thesis, not a theorem"),
                       ("Gödel sentence", "a sentence G with G ↔ ¬Prov_F(⌜G⌝), true in the standard model but unprovable in a consistent effective theory F"),
                   ]),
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
                   why=(
                       """A Markov chain is a sequence X_0, X_1, ... taking values in a state space S and satisfying the Markov property: P(X_{n+1} = j | X_n = i, X_{n-1}, ..., X_0) = P(X_{n+1} = j | X_n = i) whenever the conditioning event has positive probability. The one-step probabilities form a transition matrix P with P_ij ≥ 0 and every row summing to 1. The state must contain everything about the past that affects the future. A weather model using only today's weather is Markov only if yesterday adds no predictive information once today is known. If the last three days matter, the correct state is the triple of today, yesterday and the day before, not merely today; the process on triples can be Markov even when the daily weather is not. That state-design choice is the main modelling act, and it is not settled by the data alone.

                       If π_n is a row vector of state probabilities, then π_{n+1} = π_n P and π_n = π_0 P^n. The (i,j) entry of P^n is the probability of moving from i to j in n steps, and the Chapman–Kolmogorov identity P^{m+n} = P^m P^n is ordinary matrix multiplication. A stationary distribution π satisfies πP = π with π_i ≥ 0 and sum π_i = 1. It is a left eigenvector of P with eigenvalue 1. Stationarity does not mean the chain stops moving; it means the marginal law is unchanged from one step to the next. Individual sample paths continue to fluctuate, and the stationary law is not a claim that the process is constant.

                       For a finite chain, irreducibility means every state can reach every other state with positive probability. Aperiodicity means the greatest common divisor of the return times to each state is 1. A finite irreducible aperiodic chain is ergodic: it has a unique stationary distribution, and π_n converges to it from every initial distribution. The convergence is exponentially fast when the chain has a spectral gap, though the rate depends on the chain. Without aperiodicity, a stationary distribution can exist while the law cycles forever; a deterministic three-cycle has the uniform stationary distribution but never converges. Without irreducibility, there may be many stationary distributions and the limit can depend on the starting class. Therefore πP = π alone is not a licence to claim a unique long-run law.

                       For a small chain, solve the linear equations together with normalization. For this chain the fixed-point space is one-dimensional, so one row equation is redundant; drop one equation and replace it with sum π_i = 1. Check the answer by substituting into every column and by confirming that each entry is nonnegative. Exact fractions avoid rounding ambiguity. Detailed balance, π_i P_ij = π_j P_ji for every pair, is a sufficient condition for stationarity: it says the chain is reversible with respect to π. It is not necessary, and the weather chain below is stationary but not reversible. For an ergodic finite chain, the mean return time to state i is 1/π_i, which gives another interpretation check.

                       Simulation is a check on implementation and a way to estimate quantities that are hard to compute exactly, not a proof of a limiting theorem. Run several independent batches or use batch means, discard a burn-in, and report uncertainty from the batch-level estimates. A naive binomial confidence interval on one long autocorrelated run is too narrow because successive states are dependent. Compare the interval with the algebraically computed π; a miss can indicate a coding error, insufficient burn-in or a chain that has not mixed. A simulation cannot establish irreducibility or aperiodicity, and it cannot validate the Markov assumption against data. Those are structural and modelling claims.

                       Applications include queueing, inventory, weather, credit ratings, PageRank and Markov chain Monte Carlo. In each case the transition matrix is estimated or designed, and the conclusion is only as good as the state definition, the time-homogeneity assumption and the data. A model can be stationary and still be a poor description; a good fit to observed frequencies does not prove the Markov property. Report the state space, the estimation window, the convergence diagnostic and the sensitivity to state aggregation. When the question is about a long-run average, distinguish the stationary distribution from the distribution at a particular time and from one path's empirical occupation measure."""
                   ),
                   example=(
                       """**Example 1 — a two-step weather distribution.** Let the states be S (sunny), C (cloudy) and R (rainy), with rows indexed by the current state: P = [[0.6,0.3,0.1],[0.2,0.5,0.3],[0.1,0.4,0.5]]. Every row sums to 1. Start with π0 = (1/2,3/10,1/5). Then π1 = π0P = (19/50,19/50,6/25) = (0.38,0.38,0.24). Applying P again gives π2 = π1P = (41/125,2/5,34/125) = (0.328,0.400,0.272). As an independent check, P² = [[43/100,37/100,1/5],[1/4,43/100,8/25],[19/100,43/100,19/50]], and π0P² gives the same vector. The matrix P² collects two-step transition probabilities by summing over the unobserved intermediate state; that is why the matrix product is needed.

                       **Example 2 — solving for the stationary law.** Write π = (s,c,r). The equation πP = π gives 0.4s = 0.2c + 0.1r, 0.5c = 0.3s + 0.4r and 0.5r = 0.1s + 0.3c. The first equation gives r = 4s - 2c, while the third gives r = 0.2s + 0.6c. Equating them gives 3.8s = 2.6c, so c = 19s/13. Then r = 14s/13. Thus s:c:r = 13:19:14, and normalization gives π = (13/46,19/46,14/46) = (0.28261,0.41304,0.30435). Check the first column: 0.6(13/46) + 0.2(19/46) + 0.1(14/46) = (7.8 + 3.8 + 1.4)/46 = 13/46. The other columns give 19/46 and 14/46. The chain is not reversible: π_S P_SC = 3.9/46 while π_C P_CS = 3.8/46, so detailed balance fails even though stationarity holds.

                       **Example 3 — why the convergence hypotheses matter.** The deterministic three-cycle Q = [[0,1,0],[0,0,1],[1,0,0]] has the uniform stationary distribution (1/3,1/3,1/3), because πQ rotates the coordinates and uniform is unchanged. But from (1,0,0) the law is (0,1,0) after one step, (0,0,1) after two and (1,0,0) after three. It never converges, because the chain has period 3. The reducible chain R = [[1/2,1/2,0],[1/2,1/2,0],[0,0,1]] stays in the first two states if it starts there and stays at the third state if it starts there. Its stationary distributions are (1-t)(1/2,1/2,0) + t(0,0,1) for 0 ≤ t ≤ 1, so the stationary law is not unique and the long-run answer depends on the initial class. These examples show why irreducible and aperiodic are hypotheses, not decoration.

                       **Example 4 — a simulation check with uncertainty.** For the weather chain, run 40 independent batches of 2,000 steps after a 500-step burn-in, starting at S, with random seed 2026. The batch means average to (0.28284,0.41599,0.30118) for (S,C,R). Their standard errors are (0.00267,0.00154,0.00226), giving approximate 95% intervals (0.2776,0.2881), (0.4130,0.4190) and (0.2967,0.3056). All three intervals contain the exact stationary values (0.28261,0.41304,0.30435). The batches reduce the dependence problem, but batch means are not perfectly independent and the intervals are approximate. A single long run would need an autocorrelation-aware standard error. The simulation supports the implementation and the order of magnitude; it does not prove the convergence theorem.

                       **Procedure.** Define the state so that the Markov property is credible, list the transition matrix with rows summing to 1, and state the row-vector convention. Compute π_n by repeated multiplication and use P^n when several steps are needed. Solve πP = π with normalization, then substitute into every column. Check irreducibility by a path argument, aperiodicity by return times or a positive self-loop, and uniqueness before calling π the limiting distribution. For a simulation, choose independent batches or batch means, report a burn-in and an uncertainty interval, and compare with the algebraic answer. Finally, state what the model assumes and what the evidence does not establish."""
                   ),
                   terms=[
                       ("Markov chain", "a sequence of random states whose next-state probabilities depend on the current state and not on the earlier path"),
                       ("Markov property", "the conditional law of the next state given the present is independent of the past"),
                       ("transition matrix", "the matrix P with P_ij = Pr(X_{n+1}=j | X_n=i) for a time-homogeneous chain"),
                       ("stochastic matrix", "a matrix with nonnegative entries and row sums equal to 1"),
                       ("n-step transition probability", "the (i,j) entry of P^n, giving the probability of moving from i to j in n steps"),
                       ("stationary distribution", "a probability vector π satisfying πP = π, so the marginal law is unchanged by one transition"),
                       ("irreducible", "a chain in which every state can reach every other state with positive probability"),
                       ("aperiodic", "a chain whose return times to every state have greatest common divisor 1"),
                       ("ergodic", "for a finite chain, irreducible and aperiodic; then the stationary distribution is unique and is the limiting law from every start"),
                       ("detailed balance", "the reversibility condition π_i P_ij = π_j P_ji for every pair, which implies π is stationary"),
                   ]),
            lesson("MATH-L5-09", 2, "Random Walks, Martingales and Brownian Motion",
                   "A martingale has no predictable drift; a random walk can be a martingale in one scale and not another, and Brownian motion is its continuous limit.",
                   "Simulate a symmetric random walk, estimate its mean displacement, then test whether a scaled version behaves like a martingale.",
                   "Simulation code or table, an estimate with standard error and a statement of what the finite simulation does not prove.",
                   minutes=80, tags=["random-walk", "martingale", "brownian-motion", "engine:e_prob", "workbook:Statistics", "engine:e_mean"],
                   why=(
                       """Let X_1, X_2, ... be independent with P(X_i = 1) = P(X_i = -1) = 1/2, and let S_0 = 0 and S_n = X_1 + ... + X_n. This is the simple symmetric random walk. Its mean is 0 and its variance is n, so its standard deviation grows like √n, not like n. It is a Markov chain on the integers, but its long-run behaviour differs from a finite chain: in one dimension it is null recurrent. It returns to every state with probability 1, yet the expected return time is infinite. A path can wander far before returning, and its displacement after n steps is typically of order √n. “It must return” and “it must return soon” are different claims.

                       A martingale is an adapted integrable process M_n with E[M_{n+1} | F_n] = M_n. The filtration F_n records the information available at time n. The defining equation says that the conditional forecast of tomorrow's value is today's value. It does not say that the process is bounded, stationary, or certain to revisit its starting point. The random walk S_n is a martingale because E[X_{n+1} | F_n] = 0. The quadratic process S_n² - n is also a martingale: E[(S_n + X)² - (n+1) | F_n] = S_n² + 2S_nE[X] + E[X²] - (n+1) = S_n² - n. More generally, a convex function of a martingale is a submartingale under suitable integrability, and subtracting the predictable increase produces a martingale. The exponential e^{θS_n}/(cosh θ)^n is another example for real θ.

                       Scale matters. S_n is a martingale in n. The sequence S_n/√n is not a martingale when n changes, because E[S_{n+1}/√(n+1) | F_n] = S_n/√(n+1), not S_n/√n. For a fixed horizon N, however, the process S_k/√N indexed by k = 0,...,N is a martingale in k because the denominator is constant. Normalization controls the size of fluctuations; it does not automatically preserve the fair-game property. Brownian motion is the continuous limit of the path S_{⌊Nt⌋}/√N as N grows. Donsker's theorem makes this convergence in distribution precise: finite-dimensional distributions become Gaussian by the central limit theorem, and a tightness argument controls the oscillations between the grid points.

                       Brownian motion B_t has B_0 = 0, independent increments, B_t - B_s ~ N(0,t-s), continuous paths, and covariance E[B_sB_t] = min(s,t). It is a martingale, and B_t² - t is a martingale. Its paths are continuous but almost surely nowhere differentiable; total variation is infinite, while the quadratic variation over a partition tends to t. These properties are not contradictory: continuity rules out jumps, while infinite variation and finite quadratic variation describe how violently the path oscillates at every scale. Brownian motion is an idealization, not a literal description of a price or a physical particle at every scale.

                       Simulation checks finite-dimensional claims but cannot prove an almost-sure limit. For the walk, generate independent paths, report the sample mean with standard error s/√R, and compare the sample variance with n. To see the scaling, standardize S_n/√n and check that its spread stabilizes; to approximate Brownian motion, plot S_{⌊Nt⌋}/√N. A finite simulation can reveal a coding error or a finite-sample anomaly, but no finite number of paths establishes recurrence, optional stopping, or nowhere differentiability. Those require the limit theorems and their hypotheses.

                       Optional stopping is the most common place where martingale intuition fails. If M is a martingale and τ is a stopping time, E[M_τ] = M_0 under boundedness or uniform-integrability conditions. For the symmetric walk, let τ be the first time S_n = 1. Then P(τ < ∞) = 1 and M_τ = 1, but E[M_0] = 0. The theorem does not apply because τ is unbounded and the stopped martingale is not uniformly integrable; in fact E[τ] = ∞. The walk returns almost surely, but not in finite expected time. This distinction matters in gambling systems, queueing and stopping rules.

                       Applications include diffusion approximations, option pricing under a risk-neutral measure, physics and Markov chain Monte Carlo. Every application must state the filtration, the probability measure and the scaling regime. A martingale is always relative to a filtration and a measure; changing the measure can change the drift. A process that looks trendless in one scale can be a submartingale in another, and a process with zero unconditional mean can still have a strong conditional drift. Simulation is evidence about a finite model, not a substitute for the theorem."""
                   ),
                   example=(
                       """**Example 1 — simulation of mean displacement.** Simulate independent simple symmetric walks with random seed 2026. For n = 100 and 20,000 paths, the sample mean displacement is 0.1328, the sample standard deviation is 10.0081, and the standard error is 10.0081/√20000 = 0.0708. The approximate 95% interval is (-0.0059, 0.2715), which contains 0. The sample standard deviation is close to √100 = 10. For n = 400 with 10,000 paths, the mean is 0.2390 and the standard deviation is 19.9530, so the scaled standard deviation is 19.9530/20 = 0.9976. For n = 1600 with 4,000 paths, the mean is 0.5690, the standard deviation is 40.2982, and the scaled standard deviation is 40.2982/40 = 1.0075. The means for the larger runs are within their standard errors of 0. The simulation supports the mean-zero and √n-variance predictions; it does not prove recurrence or a distributional limit.

                       **Example 2 — two martingales and a bad scale.** Let X_{n+1} be the next ±1 increment. Then E[S_{n+1} | F_n] = S_n + E[X_{n+1}] = S_n, so S_n is a martingale. For the square, E[S_{n+1}² - (n+1) | F_n] = S_n² + 2S_n(0) + 1 - n - 1 = S_n² - n, so the compensated square is a martingale. The square alone is a submartingale: its conditional expectation is S_n² + 1. The exponential e^{θS_n}/(cosh θ)^n is a martingale because E[e^{θX}] = cosh θ. By contrast, E[S_{n+1}/√(n+1) | F_n] = S_n/√(n+1), which differs from S_n/√n unless S_n = 0. The scaled sequence is therefore not a martingale in n. For fixed N, S_k/√N is a martingale in k, which is the normalization used in the Brownian limit.

                       **Example 3 — Brownian scaling.** Simulate N = 10,000 steps and scale the path by 1/√N = 1/100. A seeded path ends at 244, has maximum 247 and minimum -39; after scaling its endpoint is 2.44 and its range is from -0.39 to 2.47. An N(0,1) endpoint of 2.44 is large but plausible for one path. The limit process has covariance E[B_sB_t] = min(s,t) and quadratic variation 1 over [0,1]. The discrete path has jumps of size 1/100 after scaling, while the limit is continuous; Donsker's theorem supplies the convergence in distribution, not a claim that one simulated path is a Brownian path. Brownian paths are almost surely nowhere differentiable, so a smooth interpolation drawn through the points is a visualization device, not the mathematical object.

                       **Example 4 — recurrence without finite expected time.** Let τ be the first n with S_n = 1. The walk reaches 1 with probability 1, but E[τ] = ∞. If optional stopping applied, it would give E[S_τ] = E[S_0] = 0, while S_τ = 1. The contradiction identifies a missing hypothesis: τ is not bounded, and the stopped martingale is not uniformly integrable. The walk returns to every state almost surely, but the expected waiting time is infinite. A simulation that stops when it first reaches 1 will show many successes, but it cannot estimate the infinite mean by averaging finite runs. Recurrence is a statement about probability 1, not a promise about a short wait.

                       **Procedure.** Define the increments, the filtration and the starting value before computing any conditional expectation. Verify E[M_{n+1} | F_n] = M_n term by term, and distinguish a process in n from a process in time k for fixed N. For a random-walk simulation, use independent replications and report s/√R; for a path approximation, scale by √N and state that the limit is in distribution. Check variance scaling against n, and check Brownian covariance against min(s,t). Before invoking optional stopping, verify boundedness or uniform integrability, and separate almost-sure recurrence from finite expected return time."""
                   ),
                   terms=[
                       ("random walk", "a process whose value is the sum of independent random increments; the simple symmetric walk uses ±1 with equal probability"),
                       ("martingale", "an adapted integrable process M_n satisfying E[M_{n+1} | F_n] = M_n"),
                       ("filtration", "an increasing family of sigma-algebras representing the information available as time progresses"),
                       ("martingale difference", "the increment D_n = M_n - M_{n-1}, which satisfies E[D_n | F_{n-1}] = 0"),
                       ("quadratic variation", "the limit of the sum of squared increments over finer partitions; it is n for the walk and t for Brownian motion"),
                       ("Brownian motion", "a continuous-path Gaussian process with independent increments, B_0 = 0 and B_t - B_s ~ N(0,t-s)"),
                       ("Donsker's theorem", "the scaling limit in which S_{⌊Nt⌋}/√N converges in distribution to Brownian motion"),
                       ("optional stopping", "the identity E[M_τ] = E[M_0] for a stopping time τ under boundedness or uniform-integrability conditions"),
                       ("recurrence", "the property that a process returns to a state with probability 1; null recurrence adds that the expected return time is infinite"),
                       ("scaling limit", "a limit obtained by rescaling time and space so that a discrete process converges to a continuous one"),
                   ]),
            lesson("MATH-L5-09", 3, "Entropy, Coding and Information",
                   "Entropy is the average surprise of a source; a prefix code can approach that bound but never beat it on average for a fixed source.",
                   "Compute the entropy of a four-symbol source, build a Huffman code and compare its expected length with the entropy bound.",
                   "An entropy calculation, a code tree, an expected-length calculation and one reason the code is not unique.",
                   minutes=80, tags=["entropy", "coding", "information", "engine:e_prob", "workbook:Discrete mathematics", "workbook:Statistics"],
                   why=(
                       """For an outcome with probability p, the self-information is -log2 p bits: rare outcomes carry more information than likely ones. A source X with probabilities p_1,...,p_n has entropy H(X) = -Σ p_i log2 p_i, the expected self-information of one symbol. Entropy is nonnegative, is zero exactly for a deterministic source, and is at most log2 n, with equality for the uniform distribution. It measures uncertainty under a probability model, not the meaning of a message or its algorithmic complexity. Joint entropy H(X,Y) is the uncertainty of a pair, conditional entropy H(Y|X) = H(X,Y) - H(X) is the remaining uncertainty about Y after X is known, and the chain rule builds joint entropy from conditional pieces.

                       Source coding turns symbols into bit strings. A code is prefix-free when no codeword is a prefix of another, so a decoder can recognize each codeword as soon as it ends. Kraft's inequality says that binary codeword lengths ℓ_i are feasible for a prefix code exactly when Σ 2^{-ℓ_i} ≤ 1. The expected length is L = Σ p_i ℓ_i. The source coding theorem gives H(X) ≤ L for every uniquely decodable binary code, and Huffman coding constructs a prefix code with the smallest possible L. For a one-symbol-at-a-time binary Huffman code, H ≤ L < H + 1. The gap comes from integer codeword lengths and is at most one bit per symbol; coding blocks of symbols or using arithmetic coding reduces the overhead per symbol toward zero. Huffman codes need not be unique: ties between probabilities, left-right swaps and bit complements produce different trees with the same optimal expected length.

                       The lower bound has a proof sketch worth knowing. A codeword of length ℓ_i uses a fraction 2^{-ℓ_i} of the binary tree, and Kraft makes those fractions fit. Comparing p_i with 2^{-ℓ_i} and using the nonnegativity of relative entropy shows that any feasible lengths have expected cost at least H(X). Huffman achieves the best integer lengths, but it cannot beat the entropy bound. A uniform source with n symbols has H = log2 n and no lossless binary code can have expected length below log2 n; compression works because real sources are nonuniform or redundant, not because a clever bit pattern creates information.

                       A source with memory needs an entropy rate, not just the single-symbol entropy. For a stationary process, the entropy rate is the limit of H(X_1,...,X_n)/n. For independent symbols it is H(X_1). For a stationary Markov chain it is -Σ_i π_i Σ_j P_ij log2 P_ij, using the stationary distribution π. The conditional entropy H(X_n | X_{n-1},...,X_1) captures the new uncertainty at each step after the past is known. A source can have high single-symbol entropy and still be highly compressible if adjacent symbols predict one another; the entropy rate, or a carefully chosen block entropy, is the relevant quantity.

                       Information theory also measures what one variable reveals about another. Mutual information is I(X;Y) = H(X) - H(X|Y) = H(X) + H(Y) - H(X,Y); it is symmetric and is zero exactly when X and Y are independent. The binary symmetric channel flips a bit with probability q and leaves it unchanged with probability 1-q. Its capacity is C = 1 - H_2(q), where H_2(q) = -q log2 q - (1-q) log2(1-q), because a uniform input makes the output unbiased and leaves exactly H_2(q) bits of uncertainty about the noise. Relative entropy or KL divergence D(p||q) = Σ p_i log2(p_i/q_i) is nonnegative and asymmetric; cross-entropy H(p,q) = H(p) + D(p||q) is the average code length when the model q is used for data from p. The data-processing inequality says no processing of Y can increase I(X;Y).

                       Practical coding has assumptions that are easy to hide. The probabilities must be estimated from a source model, the source must be stationary enough for the estimate to apply, and the decoder must know the code or receive it as side information. Compression is not encryption: a compressed file can still leak length and access patterns. Error-correcting codes deliberately add redundancy, trading rate for reliability. Arithmetic coding can approach the entropy rate closely, but finite precision, block boundaries and model mismatch create overhead. No lossless compressor can beat the entropy bound for every possible source; a method that wins on one distribution can lose on another. Report the source model, the code construction, the expected length and the limitations before claiming a compression result."""
                   ),
                   example=(
                       """**Example 1 — a dyadic source that meets the bound exactly.** Let p = (1/2,1/4,1/8,1/8). The entropy is H = (1/2)(1) + (1/4)(2) + (1/8)(3) + (1/8)(3) = 1.75 bits. The prefix code A=0, B=10, C=110, D=111 has lengths 1,2,3,3. Its expected length is L = (1/2)(1) + (1/4)(2) + (1/8)(3) + (1/8)(3) = 1.75, exactly H. Kraft's sum is 1/2 + 1/4 + 1/8 + 1/8 = 1, so the code tree is full. The equality is special: the probabilities are negative powers of two, so every ideal length -log2 p_i is already an integer.

                       **Example 2 — a Huffman code with a positive gap.** Let p = (0.4,0.2,0.2,0.1,0.1) for A through E. One Huffman merge sequence is D+E = 0.2, B+C = 0.4, A+(D+E) = 0.6, then the two remaining nodes. This gives lengths 2,2,2,3,3; one assignment is A=10, B=00, C=01, D=110, E=111. The expected length is L = 0.4(2) + 0.2(2) + 0.2(2) + 0.1(3) + 0.1(3) = 2.2 bits. The entropy is H = 2.12193 bits, so H ≤ L < H+1 and the gap is about 0.078 bits. Swapping B and C, complementing every bit, or choosing another tie at a merge produces a different optimal tree with the same expected length.

                       **Example 3 — integer lengths and non-uniqueness.** For three equally likely symbols, H = log2 3 = 1.58496 bits. A Huffman tree combines two symbols, then combines that node with the third, producing lengths 1,2,2. The code A=0, B=10, C=11 has L = (1+2+2)/3 = 5/3 = 1.66667 bits, so the gap is about 0.0817 bits. Kraft's sum is 1/2 + 1/4 + 1/4 = 1. The code B=0, A=10, C=11 is another optimal assignment, and complementing all bits gives another. A non-prefix code such as A=0, B=01, C=1 is not valid because the decoder cannot tell whether a leading 0 is A or the start of B. The tree, not the particular labels, determines feasibility.

                       **Example 4 — information through a noisy channel.** Let X be a uniform input bit and let a binary symmetric channel flip it with probability q = 0.1. The output Y is uniform, so H(Y) = 1 bit. Given X, the only uncertainty is whether a flip occurred, so H(Y|X) = H_2(0.1) = 0.468996 bits. Therefore I(X;Y) = 1 - 0.468996 = 0.531004 bits per channel use. Maximizing over input distributions gives the same value, so the capacity is C = 1 - H_2(q) = 0.531 bits per use. At q = 0.5 the output is independent of the input and C = 0; at q = 0 the channel is noiseless and C = 1. Capacity is a rate limit, not a guarantee that a particular code achieves it without error.

                       **Procedure.** State the alphabet, probabilities and logarithm base before computing entropy. Compute H = -Σ p_i log2 p_i, then check H ≥ 0 and H ≤ log2 n. For a code, verify prefix-freeness and Kraft's inequality, compute L = Σ p_i ℓ_i, and compare with H and H+1. Build a Huffman tree by repeatedly merging the two least probable nodes, then assign 0 and 1 to the two branches. Check that ties really leave the expected length unchanged. For a channel, compute H(Y), H(Y|X) and I(X;Y), then maximize over inputs. Finally, state the source model and the assumptions behind the probability estimates; a code is optimal only relative to the model used to design it."""
                   ),
                   terms=[
                       ("entropy", "the average self-information H(X) = -Σ p_i log2 p_i of a source, measured in bits"),
                       ("self-information", "the quantity -log2 p of a single outcome, larger for less probable outcomes"),
                       ("joint entropy", "the uncertainty H(X,Y) of a pair of random variables"),
                       ("conditional entropy", "the remaining uncertainty H(Y|X) = H(X,Y) - H(X) about Y after X is known"),
                       ("mutual information", "the shared information I(X;Y) = H(X) - H(X|Y), zero exactly when X and Y are independent"),
                       ("prefix code", "a code in which no codeword is a prefix of another, allowing immediate decoding"),
                       ("Kraft inequality", "the condition Σ 2^{-ℓ_i} ≤ 1 for the existence of a binary prefix code with lengths ℓ_i"),
                       ("Huffman code", "an optimal binary prefix code built by repeatedly merging the two least probable nodes"),
                       ("entropy rate", "the asymptotic uncertainty per symbol of a process, H(X_1,...,X_n)/n in the limit"),
                       ("channel capacity", "the maximum mutual information I(X;Y) over input distributions for a channel"),
                   ]),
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
