# Uncertified mathematics worked examples

Extracted from `qaz_academy/data/teaching/MATH-*.json`: **155 examples** with no numeric comparison.

Status key: `PASS` = claims checked and correct; `NOTE` = correct but imprecise or incomplete wording; `FAIL` = mathematical error.

## 1. MATH-L0-01-01 #1 — number/arithmetic

**Prompt.** Read 4,706 with a place-value chart. Name each digit's face value and place value, then write the number in expanded form.

**Steps.**

1. Draw five columns labelled thousands, hundreds, tens and ones. Align the digits: 4 in thousands, 7 in hundreds, 0 in tens and 6 in ones.
2. The face values are simply the digits 4, 7, 0 and 6. The place values multiply each face value by its column: 4,000, 700, 0 and 6.
3. Write the expanded form with one term for every place: 4,000 + 700 + 0 + 6. The zero term may be omitted in speech, but writing it makes the empty tens place visible.
4. Add the parts: 4,000 + 700 + 6 = 4,706, which matches the original numeral. The zero is holding the tens place so the 7 stays in hundreds.
5. If the zero were removed, the remaining digits would form 476, which is four hundred seventy-six rather than four thousand seven hundred six. The placeholder changes the value of every digit to its left.

**Answer.** The place values are 4,000, 700, 0 and 6, so 4,706 = 4,000 + 700 + 0 + 6. The 7 is in the hundreds place and is worth 700; the zero keeps that place empty.

**Status.** PENDING

## 2. MATH-L0-01-01 #2 — geometry/other

**Prompt.** Build 30,508 from place-value cards, write it in expanded form, and explain why both zeros are necessary.

**Steps.**

1. Use 3 ten-thousand cards, 0 thousand cards, 5 hundred cards, 0 ten cards and 8 one cards. The cards give the digits 3, 0, 5, 0 and 8 in that order.
2. Read the standard form as 30,508. The 3 is in the ten-thousands place, the 5 is in the hundreds place, and the 8 is in the ones place.
3. Expand the number: 30,000 + 500 + 8. There is no thousands contribution and no tens contribution, so both are zero.
4. Check the zeros by changing one. Without the thousands zero, 3,058 means three thousand fifty-eight; without the tens zero, 35,008 means thirty-five thousand eight. Both are different from 30,508.
5. Recompose the cards and add 30,000 + 500 + 8 = 30,508. The value matches, and the places of the 3, 5 and 8 are preserved.

**Answer.** 30,508 = 30,000 + 500 + 8. The zero in the thousands place and the zero in the tens place are placeholders; removing either one changes the value.

**Status.** PENDING

## 3. MATH-L0-01-01 #3 — geometry/other

**Prompt.** Write 60,000 + 4,000 + 0 + 0 + 2 in standard form and check the result.

**Steps.**

1. List the columns from left to right: ten-thousands, thousands, hundreds, tens and ones.
2. Match each addend to its column: 60,000 gives 6 ten-thousands, 4,000 gives 4 thousands, the first 0 gives 0 hundreds, the second 0 gives 0 tens, and 2 gives 2 ones.
3. Write the digits in column order: 6, 4, 0, 0, 2. With the comma after the thousands group, the standard form is 64,002.
4. The two zeros are not interchangeable decoration: the first holds the hundreds place and the second holds the tens place. Removing them would collapse the numeral to 642.
5. Check by adding the nonzero parts: 60,000 + 4,000 = 64,000, and 64,000 + 2 = 64,002. The expanded sum and the standard form agree.

**Answer.** 60,000 + 4,000 + 0 + 0 + 2 = 64,002. The digits 6, 4, 0, 0 and 2 occupy the ten-thousands, thousands, hundreds, tens and ones places respectively.

**Status.** PENDING

## 4. MATH-L0-01-02 #1 — geometry/other

**Prompt.** Compare 5,307 with 5,370 using a place-value chart. Then compare 4,982 with 5,003 and explain which place decides each answer.

**Steps.**

1. Align 5,307 and 5,370 in columns for thousands, hundreds, tens and ones. Both have 5 thousands and 3 hundreds, so move right to the tens.
2. The tens digits are 0 and 7. Since 0 < 7, the number with 0 tens is smaller: 5,307 < 5,370. The ones digits do not get a vote once the tens place already differs.
3. Now align 4,982 and 5,003. The thousands digits are 4 and 5, and 4 < 5, so 4,982 < 5,003 without checking the lower places.
4. This second comparison is a warning against comparing the visible digits from left to right without their columns. The 982 in 4,982 is larger than the 003 in 5,003, but the 4 thousands is smaller than the 5 thousands.
5. Read each symbol in words as a check: 5,307 is less than 5,370, and 4,982 is less than 5,003. The open end of each symbol faces the larger value.

**Answer.** 5,307 < 5,370 because the tens digits are 0 and 7. Also 4,982 < 5,003 because 4 thousands is less than 5 thousands; lower-place digits cannot overturn a difference in a higher place.

**Status.** PENDING

## 5. MATH-L0-01-02 #2 — geometry/other

**Prompt.** Put 3,098, 3,809, 3,890 and 3,908 in ascending order. Check the result with neighbouring pairs and state the descending order.

**Steps.**

1. All four numbers have 3 thousands, so compare the hundreds digits: 0, 8, 8 and 9. The smallest hundreds digit belongs to 3,098, so it comes first.
2. The next two numbers, 3,809 and 3,890, both have 8 hundreds. Compare their tens digits: 0 and 9, so 3,809 < 3,890.
3. The remaining number, 3,908, has 9 hundreds. Since 9 is greater than 8, it comes after both numbers with 8 hundreds.
4. The ascending order is 3,098 < 3,809 < 3,890 < 3,908. Check the neighbouring pairs from left to right; each comparison is strict.
5. Reverse the list to get the descending order: 3,908 > 3,890 > 3,809 > 3,098. The number line runs in the opposite direction for the two orders.

**Answer.** Ascending: 3,098 < 3,809 < 3,890 < 3,908. Descending: 3,908 > 3,890 > 3,809 > 3,098.

**Status.** PENDING

## 6. MATH-L0-01-02 #3 — algebra/functions

**Prompt.** Round 4,672 to the nearest ten, nearest hundred and nearest thousand. Show the rounding place, the test digit and a distance check for each.

**Steps.**

1. For the nearest ten, underline the 7 in the tens place and test the 2 in the ones place. Since 2 is less than 5, keep the 7 and replace the ones digit with 0: 4,672 is about 4,670. The distance is 2.
2. For the nearest hundred, underline the 6 in the hundreds place and test the 7 in the tens place. Since 7 is at least 5, increase the 6 to 7 and zero the tens and ones: 4,672 is about 4,700. The distance is 28.
3. For the nearest thousand, underline the 4 in the thousands place and test the 6 in the hundreds place. Since 6 is at least 5, increase the 4 to 5 and zero the hundreds, tens and ones: 4,672 is about 5,000. The distance is 328.
4. Check each answer against the two neighbouring multiples. For the nearest hundred, 4,672 is 28 from 4,700 and 72 from 4,600, so 4,700 is closer. For the nearest thousand, it is 328 from 5,000 and 672 from 4,000, so 5,000 is closer.
5. The three rounded values are all different because the chosen precision is different. State the place explicitly; rounding to the nearest hundred and rounding to the nearest thousand are not the same instruction.

**Answer.** 4,672 ≈ 4,670 to the nearest ten, ≈ 4,700 to the nearest hundred, and ≈ 5,000 to the nearest thousand. The test digits are 2, 7 and 6 respectively, and each result is the closest multiple of the stated place.

**Status.** PENDING

## 7. MATH-L0-01-02 #4 — proof/logic/foundations

**Prompt.** Round 1,295 and 1,304 to the nearest ten. Explain why the rounded values tie even though the exact values do not, and state what that means for comparing them.

**Steps.**

1. For 1,295, the rounding place is the 9 in the tens column and the test digit is the 5 in the ones column. A test digit of 5 is halfway, so the convention rounds up. Increasing 9 tens gives 10 tens, which is 1 hundred; the tens digit becomes 0 and the hundreds digit increases from 2 to 3. The result is 1,300.
2. For 1,304, the tens digit is 0 and the test digit is 4. Since 4 is less than 5, keep the 0 and write 0 in the ones place, giving 1,300.
3. Compare the exact values first: 1,295 < 1,304. Their rounded values are both 1,300, so rounding has erased the difference and created a tie.
4. A tie in rounded values does not prove the exact values are equal, and it does not reverse their order. If an exact comparison is required, use the original numbers; use the rounded values only when the question asks for that precision.

**Answer.** Both 1,295 and 1,304 round to 1,300 at the nearest ten. The exact order is 1,295 < 1,304, but the rounded values tie. Rounding can hide a difference; it cannot reverse the exact order.

**Status.** PENDING

## 8. MATH-L0-01-03 #1 — algebra/functions

**Prompt.** Estimate 4,873 + 3,149 by rounding each addend to the nearest hundred. Compute the exact sum, the error and a nearest-hundred range that should contain the exact sum.

**Steps.**

1. Round 4,873 to 4,900 because the tens digit is 7. Round 3,149 to 3,100 because the tens digit is 4. The estimate is 4,900 + 3,100 = 8,000.
2. Compute the exact sum: 4,873 + 3,149 = 8,022. The estimate is 22 below the exact value, so it is an underestimate.
3. Explain the miss from the rounded changes. The first addend rose by 27 and the second fell by 49, a net change of 27 - 49 = -22. The estimate is therefore 22 low.
4. Build a range with the same precision. The first addend lies between 4,800 and 4,900; the second lies between 3,100 and 3,200. The lower sum is 4,800 + 3,100 = 7,900, and the upper sum is 4,900 + 3,200 = 8,100.
5. The exact sum 8,022 lies inside 7,900 to 8,100. The estimate 8,000 is close, but the range is the stronger check because any claim outside it is impossible at this precision.

**Answer.** 4,873 + 3,149 ≈ 8,000 to the nearest hundred. The exact sum is 8,022, so the estimate is 22 low. A nearest-hundred range is 7,900 to 8,100, and 8,022 lies inside it.

**Status.** PENDING

## 9. MATH-L0-01-03 #3 — calculus/analysis

**Prompt.** Use the nearest ten to build a lower and upper bound for 398 + 207. Compute the exact sum and explain what a claim outside the range would mean.

**Steps.**

1. 398 lies between 390 and 400. 207 lies between 200 and 210.
2. For a sum, add the lower bounds to get the smallest possible value: 390 + 200 = 590. Add the upper bounds to get the largest possible value: 400 + 210 = 610.
3. The exact sum must lie between 590 and 610. The exact calculation is 398 + 207 = 605, which is inside the range.
4. The single estimate 600 is close, but the range gives a stronger test: a claim below 590 or above 610 cannot be correct at this precision.
5. A claim inside the range is consistent with the bounds, but it still might not equal the exact value. The range limits where the answer can be; it does not identify the answer.

**Answer.** 398 + 207 lies between 590 and 610 by nearest-ten bounds. The exact sum is 605. A claim outside 590 to 610 is impossible at this precision; a claim inside is only consistent, not proved.

**Status.** PENDING

## 10. MATH-L0-01-03 #4 — algebra/functions

**Prompt.** A learner claims 4,873 + 3,149 = 8,032. The estimate is 8,000 and the nearest-hundred range is 7,900 to 8,100. Does the claim pass the reasonableness check? Is it correct? What does the result show about estimation?

**Steps.**

1. Compare the claim with the estimate: 8,032 is 32 above 8,000, which is close for a nearest-hundred estimate.
2. Compare the claim with the range: 8,032 lies between 7,900 and 8,100, so it passes this range check as well.
3. Compute the exact sum: 4,873 + 3,149 = 8,022. The claim is 10 too high, so it is not correct.
4. Check the contrast with other claims. 1,022 is below 7,900 and 8,222 is above 8,100, so those claims are rejected immediately by the range.
5. The example shows that estimation catches large place-value or magnitude errors, but an answer inside the estimate or range can still be wrong by a small amount. The exact calculation is still required.

**Answer.** 8,032 passes the estimate and the range, but the exact sum is 8,022, so the claim is wrong by 10. Estimation is a reasonableness filter, not a proof of the exact answer.

**Status.** PENDING

## 11. MATH-L0-03-01 #4 — number/arithmetic

**Prompt.** A tray has 3 rows containing 4, 5 and 4 muffins. Can it be described by a single multiplication fact? Explain and find the total.

**Steps.**

1. Check the equal-groups condition. The rows contain 4, 5 and 4 muffins, so the row sizes are not equal.
2. The total is 4 + 5 + 4 = 13 muffins, but there is no single row size to use as a factor.
3. 3 × 4 = 12 would ignore the middle row, and 3 × 5 = 15 would invent two muffins. Neither describes the tray.
4. The tray is not a rectangular array because one row has a different length. It can still be counted, but not with one multiplication fact.
5. If one muffin is removed from the middle row, the tray becomes 3 rows of 4 and 3 × 4 = 12 describes it. Equal groups are required for multiplication.

**Answer.** No single multiplication fact describes the tray because the rows are unequal. The total is 13 muffins; 3 × 4 = 12 and 3 × 5 = 15 both misrepresent the shape. After removing one muffin, 3 × 4 = 12 applies.

**Status.** PENDING

## 12. MATH-L0-03-02 #1 — number/arithmetic

**Prompt.** Divide 12 by 3 using an array. Name the dividend, divisor and quotient, and check with multiplication.

**Steps.**

1. Make 3 equal groups from 12 counters. Each group receives 4 counters, so 12 ÷ 3 = 4.
2. The dividend is 12, the divisor is 3 and the quotient is 4. In the array, 3 rows of 4 cells contain 12 cells.
3. Because every counter is used, the remainder is 0. The division is exact, and 12 is divisible by 3.
4. Check with the inverse multiplication: 3 × 4 = 12.
5. Read the result in a sentence: 12 shared among 3 groups gives 4 in each group, with none left.

**Answer.** 12 ÷ 3 = 4 remainder 0. The dividend is 12, divisor 3 and quotient 4; the array is 3 rows of 4, and 3 × 4 = 12.

**Status.** PENDING

## 13. MATH-L0-03-02 #2 — number/arithmetic

**Prompt.** Divide 14 by 3. Find the quotient and remainder, write the division relationship, and express the result as a fraction.

**Steps.**

1. Make as many groups of 3 as possible from 14 counters. Four groups use 12 counters, leaving 2.
2. The quotient is 4 and the remainder is 2, so 14 ÷ 3 = 4 remainder 2.
3. Write the relationship: 14 = 3 × 4 + 2. The remainder 2 is less than the divisor 3.
4. The remainder is two parts of the next group of 3, so the fractional form is 14 ÷ 3 = 4 2/3.
5. Check: 3 × 4 + 2 = 14. The remainder has the same unit as the dividend, and the fraction describes part of another group.

**Answer.** 14 ÷ 3 = 4 remainder 2 = 4 2/3. Check: 3 × 4 + 2 = 14; the remainder 2 is less than the divisor 3.

**Status.** PENDING

## 14. MATH-L0-03-02 #3 — number/arithmetic

**Prompt.** Seventeen cookies are packed 4 to a bag. Find the quotient and remainder, then answer both questions: how many full bags are there, and how many bags are needed to pack every cookie?

**Steps.**

1. Divide 17 by 4. Four groups of 4 use 16 cookies, leaving 1, so 17 ÷ 4 = 4 remainder 1.
2. Check the division: 4 × 4 + 1 = 17, and the remainder 1 is less than 4.
3. The quotient 4 counts the full bags. There are 4 full bags and 1 cookie left.
4. The leftover cookie still needs a bag, so packing all cookies requires 4 + 1 = 5 bags.
5. The two answers are both correct for different questions. “Full bags” uses the quotient; “bags needed for all” adds one when the remainder is nonzero.

**Answer.** 17 ÷ 4 = 4 remainder 1. There are 4 full bags and 1 cookie left; 5 bags are needed to pack every cookie.

**Status.** PENDING

## 15. MATH-L0-03-02 #4 — number/arithmetic

**Prompt.** Solve the six division problems 12 ÷ 3, 14 ÷ 3, 17 ÷ 4, 23 ÷ 5, 35 ÷ 6 and 50 ÷ 7. Record quotient, remainder, fraction form and a multiplication check.

**Steps.**

1. 12 ÷ 3: quotient 4, remainder 0. Fraction 4. Check 3 × 4 + 0 = 12.
2. 14 ÷ 3: quotient 4, remainder 2. Fraction 4 2/3. Check 3 × 4 + 2 = 14.
3. 17 ÷ 4: quotient 4, remainder 1. Fraction 4 1/4. Check 4 × 4 + 1 = 17.
4. 23 ÷ 5: quotient 4, remainder 3. Fraction 4 3/5. Check 5 × 4 + 3 = 23.
5. 35 ÷ 6: quotient 5, remainder 5. Fraction 5 5/6. Check 6 × 5 + 5 = 35.
6. 50 ÷ 7: quotient 7, remainder 1. Fraction 7 1/7. Check 7 × 7 + 1 = 50. In every case the remainder is less than the divisor.

**Answer.** The results are 4 R0, 4 R2, 4 R1, 4 R3, 5 R5 and 7 R1. The fractions are 4, 4 2/3, 4 1/4, 4 3/5, 5 5/6 and 7 1/7; each is checked by divisor × quotient + remainder.

**Status.** PENDING

## 16. MATH-L0-03-03 #4 — number/arithmetic

**Prompt.** Build a ten-number factor audit for 12, 17, 24, 29, 36, 47, 49, 51, 60 and 97. List factor pairs, classify each number, and count the primes and composites.

**Steps.**

1. 12: 1×12, 2×6, 3×4; composite. 17: 1×17; prime. 24: 1×24, 2×12, 3×8, 4×6; composite.
2. 29: 1×29; prime. 36: 1×36, 2×18, 3×12, 4×9, 6×6; composite. 47: 1×47; prime.
3. 49: 1×49, 7×7; composite. 51: 1×51, 3×17; composite. 60: 1×60, 2×30, 3×20, 4×15, 5×12, 6×10; composite.
4. 97: 1×97; prime, because no prime up to 9 divides it.
5. The primes are 17, 29, 47 and 97. The composites are 12, 24, 36, 49, 51 and 60. Each prime has exactly two factors; each composite has more.

**Answer.** The primes are 17, 29, 47 and 97; the composites are 12, 24, 36, 49, 51 and 60. The factor pairs are listed in the audit, and every prime claim is supported by a complete factor search.

**Status.** PENDING

## 17. MATH-L0-04-01 #4 — number/arithmetic

**Prompt.** A learner claims 1/2 = 4/5 because 1 + 3 = 4 and 2 + 3 = 5. Diagnose the error and give a correct equivalent fraction for 1/2.

**Steps.**

1. The claim would require 1 x 5 = 2 x 4, but 5 is not equal to 8, so the fractions are not equivalent.
2. Adding the same number to numerator and denominator adds different proportions: 1/2 = 0.5, while 4/5 = 0.8.
3. Equivalence requires multiplying or dividing both parts by the same non-zero factor, not adding.
4. A correct example is 1/2 = (1 x 3)/(2 x 3) = 3/6. Check: 1 x 6 = 2 x 3 = 6.

**Answer.** Adding 3 to both parts is not a valid scaling move; 1/2 = 3/6 (or 2/4, 4/8, and so on)

**Status.** PENDING

## 18. MATH-L0-04-03 #1 — number/arithmetic

**Prompt.** Convert 3/8 to a decimal and a percent.

**Steps.**

1. Divide the numerator by the denominator: 3 / 8 = 0.375.
2. The division reaches remainder zero, so 0.375 is a terminating decimal.
3. Multiply by 100 to reach percent: 0.375 x 100 = 37.5, so 3/8 = 37.5%.
4. Check: 37.5 / 100 = 0.375, and 8 x 0.375 = 3. The magnitude is plausible because 3/8 is a little less than one half.

**Answer.** 0.375 = 37.5%

**Status.** PENDING

## 19. MATH-L0-04-03 #4 — number/arithmetic

**Prompt.** Write 5/6 as a decimal and a percent. Use bar notation for any repeating block.

**Steps.**

1. Divide 5 by 6: 5.000 / 6 = 0.8333..., because 6 x 0.8 = 4.8 leaves 0.2 and the remainder cycle repeats.
2. The digit 3 repeats forever, so write 0.8 with a bar over the 3.
3. Multiply by 100: 0.8333... x 100 = 83.333...%, or 83 1/3%.
4. Check in fraction form: (5/6) x 6 = 5. The decimal does not terminate, so the bar is required.

**Answer.** 0.8333... = 83 1/3%; the 3 repeats forever

**Status.** PENDING

## 20. MATH-L1-03-02 #4 — geometry/other

**Prompt.** Solve 3x + 2 = 3x + 7. Then classify 2(x + 3) = 2x + 6.

**Steps.**

1. Subtract 3x from both sides of the first equation: 2 = 7.
2. The statement 2 = 7 is false for every x, so the first equation has no solution.
3. Expand the second equation: 2x + 6 = 2x + 6.
4. Subtract 2x from both sides: 6 = 6. This is true for every real number, so the equation is an identity.

**Answer.** no solution; the second equation is an identity

**Status.** PENDING

## 21. MATH-L1-04-01 #1 — geometry/other

**Prompt.** Plot and classify (3, 2), (-3, 2), (-3, -2) and (3, -2).

**Steps.**

1. Start at the origin (0, 0).
2. (3, 2): move right 3 and up 2. Both coordinates are positive, so it is in quadrant I.
3. (-3, 2): move left 3 and up 2. The x-coordinate is negative and y is positive, so it is in quadrant II.
4. (-3, -2): move left 3 and down 2. Both are negative, so it is in quadrant III.
5. (3, -2): move right 3 and down 2. x is positive and y is negative, so it is in quadrant IV.

**Answer.** I, II, III, IV respectively

**Status.** PENDING

## 22. MATH-L1-04-01 #2 — algebra/functions

**Prompt.** Reflect (3, -2) across the x-axis, across the y-axis, and through the origin.

**Steps.**

1. Across the x-axis, flip the y-coordinate: (3, -2) becomes (3, 2).
2. Across the y-axis, flip the x-coordinate: (3, -2) becomes (-3, -2).
3. Through the origin, flip both signs: (3, -2) becomes (-3, 2).
4. Each image is the same distance from the relevant axis, on the opposite side.

**Answer.** (3, 2), (-3, -2), (-3, 2)

**Status.** PENDING

## 23. MATH-L1-04-02 #3 — algebra/functions

**Prompt.** A van has value V = 24,000 - 3,000t after t years. Interpret the slope and intercept, then find the value after 4 years.

**Steps.**

1. The slope is -3,000 dollars per year: the van loses $3,000 of value each year.
2. The intercept is 24,000 dollars: the value when t = 0, or when the van is new.
3. After 4 years, V = 24,000 - 3,000(4) = 24,000 - 12,000.
4. The value after 4 years is $12,000.

**Answer.** slope -$3,000/year, intercept $24,000, value $12,000

**Status.** PENDING

## 24. MATH-L1-04-02 #4 — algebra/functions

**Prompt.** Describe the slope and intercept of y = 3 and x = 2.

**Steps.**

1. In y = 3, y does not change as x changes, so the slope is 0.
2. The line y = 3 crosses the y-axis at (0, 3), so the intercept is 3.
3. The line x = 2 is vertical. Its run is 0, so its slope is undefined.
4. It never crosses the y-axis and cannot be written as y = mx + b. Undefined slope is not the same as slope 0.

**Answer.** y = 3: slope 0, intercept 3; x = 2: undefined slope, no y-intercept

**Status.** PENDING

## 25. MATH-L1-04-03 #3 — applied/numerical/probability

**Prompt.** Compute the residuals for h = 2w + 3 against the four observed heights.

**Steps.**

1. Residual = actual - predicted.
2. Week 0: 3.0 - 3 = 0 cm.
3. Week 1: 5.1 - 5 = +0.1 cm.
4. Week 2: 7.0 - 7 = 0 cm.
5. Week 3: 8.8 - 9 = -0.2 cm.
6. The largest absolute residual is 0.2 cm; the misses are small and show no clear curve.

**Answer.** 0, +0.1, 0, -0.2 cm

**Status.** PENDING

## 26. MATH-L1-04-03 #4 — calculus/analysis

**Prompt.** Predict the height at week 10 and state why the prediction may fail.

**Steps.**

1. Substitute w = 10 into h = 2w + 3: h = 23 cm.
2. Week 10 is outside the observed range 0 to 3, so this is extrapolation.
3. The prediction assumes the same 2 cm/week growth continues.
4. Growth may slow as the plant matures, the pot may limit its roots, or the season may change.
5. The model's scope is 0 <= w <= 3; 23 cm is a hypothesis, not a measurement.

**Answer.** 23 cm; extrapolation, because constant growth may not continue

**Status.** PENDING

## 27. MATH-L2-02-02 #2 — algebra/functions

**Prompt.** Simplify and estimate to one decimal place: sqrt(32), sqrt(50), sqrt(18), sqrt(48), sqrt(75), sqrt(80).

**Steps.**

1. sqrt(32) = sqrt(16 x 2) = 4 sqrt(2), about 5.7.
2. sqrt(50) = sqrt(25 x 2) = 5 sqrt(2), about 7.1.
3. sqrt(18) = sqrt(9 x 2) = 3 sqrt(2), about 4.2.
4. sqrt(48) = sqrt(16 x 3) = 4 sqrt(3), about 6.9.
5. sqrt(75) = sqrt(25 x 3) = 5 sqrt(3), about 8.7.
6. sqrt(80) = sqrt(16 x 5) = 4 sqrt(5), about 8.9.

**Answer.** 4 sqrt(2) ≈ 5.7, 5 sqrt(2) ≈ 7.1, 3 sqrt(2) ≈ 4.2, 4 sqrt(3) ≈ 6.9, 5 sqrt(3) ≈ 8.7, 4 sqrt(5) ≈ 8.9

**Status.** PENDING

## 28. MATH-L2-02-02 #4 — algebra/functions

**Prompt.** Simplify sqrt(18) + sqrt(8).

**Steps.**

1. Simplify each radical: sqrt(18) = 3 sqrt(2) and sqrt(8) = 2 sqrt(2).
2. The radicals are alike, so add the coefficients.
3. 3 sqrt(2) + 2 sqrt(2) = 5 sqrt(2), about 7.1.
4. Adding the radicands would give sqrt(26), about 5.1, which is not equal.

**Answer.** 5 sqrt(2)

**Status.** PENDING

## 29. MATH-L2-02-03 #1 — algebra/functions

**Prompt.** Derive the distance formula from the Pythagorean theorem.

**Steps.**

1. Let the points be P(x1, y1) and Q(x2, y2).
2. The horizontal leg is |x2 - x1| and the vertical leg is |y2 - y1|.
3. By the Pythagorean theorem, PQ^2 = (x2 - x1)^2 + (y2 - y1)^2.
4. Take the positive root: PQ = sqrt((x2 - x1)^2 + (y2 - y1)^2).

**Answer.** d = sqrt((x2 - x1)^2 + (y2 - y1)^2)

**Status.** PENDING

## 30. MATH-L2-02-03 #3 — algebra/functions

**Prompt.** Find the exact distance between (0, 0) and (2, 3), then approximate it.

**Steps.**

1. Differences: 2 and 3.
2. d = sqrt(2^2 + 3^2) = sqrt(4 + 9) = sqrt(13).
3. The exact distance is sqrt(13) units.
4. sqrt(13) is about 3.6 units; the decimal is an approximation.

**Answer.** sqrt(13) units, about 3.6

**Status.** PENDING

## 31. MATH-L2-03-01 #3 — algebra/functions

**Prompt.** For h(x) = |x - 3|, evaluate h(-2) and h(2). Explain why h(-2) is not h times -2.

**Steps.**

1. Substitute -2 for x: h(-2) = |-2 - 3| = |-5| = 5.
2. Substitute 2 for x: h(2) = |2 - 3| = |-1| = 1.
3. The parentheses show that -2 is the input to the rule h.
4. Function notation names the rule and its input; it does not mean multiplication.

**Answer.** h(-2) = 5, h(2) = 1

**Status.** PENDING

## 32. MATH-L2-03-02 #1 — algebra/functions

**Prompt.** Find the domain and range of f(x) = 2x + 1.

**Steps.**

1. There is no denominator, even root or context restriction, so every real x is allowed.
2. The graph is a non-vertical line continuing in both directions.
3. Every real y is produced by some x.
4. Domain: all real numbers; range: all real numbers.

**Answer.** domain all real numbers, range all real numbers

**Status.** PENDING

## 33. MATH-L2-03-02 #2 — algebra/functions

**Prompt.** Find the domain and range of g(x) = x^2.

**Steps.**

1. Every real x can be squared, so the domain is all real numbers.
2. A square is never negative and reaches 0 at x = 0.
3. The smallest output is 0; outputs increase without bound.
4. Domain: all real numbers; range: y >= 0.

**Answer.** domain all real numbers, range y >= 0

**Status.** PENDING

## 34. MATH-L2-03-02 #3 — algebra/functions

**Prompt.** Find the domain and range of h(x) = sqrt(x - 3).

**Steps.**

1. The radicand must be non-negative: x - 3 >= 0.
2. Thus x >= 3 is the domain.
3. The principal square root is non-negative and starts at 0 when x = 3.
4. Range: y >= 0. The graph starts at (3, 0) and extends right and up.

**Answer.** domain x >= 3, range y >= 0

**Status.** PENDING

## 35. MATH-L2-03-02 #4 — algebra/functions

**Prompt.** A ticket cost is C(n) = 8n + 15 dollars for n tickets. Find the domain and range.

**Steps.**

1. The number of tickets must be a whole non-negative number: n = 0, 1, 2, ...
2. The domain is discrete, not a continuous interval.
3. C(0) = 15, C(1) = 23, C(2) = 31, and each additional ticket adds 8 dollars.
4. Range: 15, 23, 31, ... dollars.

**Answer.** domain whole n >= 0; range 15, 23, 31, ... dollars

**Status.** PENDING

## 36. MATH-L2-03-03 #1 — algebra/functions

**Prompt.** Graph the parent function f(x) = x^2 and list its vertex and four symmetric points.

**Steps.**

1. Make a table for x = -2, -1, 0, 1, 2.
2. The outputs are 4, 1, 0, 1, 4.
3. The vertex is (0, 0).
4. The points (-2, 4) and (2, 4), and (-1, 1) and (1, 1), are symmetric about the y-axis.

**Answer.** vertex (0, 0); points (-2, 4), (-1, 1), (0, 0), (1, 1), (2, 4)

**Status.** PENDING

## 37. MATH-L2-03-03 #2 — algebra/functions

**Prompt.** Describe and sketch y = x^2 + 3 from the parent graph.

**Steps.**

1. The +3 is outside the function, so it adds 3 to every output.
2. The vertex moves from (0, 0) to (0, 3).
3. The points (-2, 4) and (2, 4) move to (-2, 7) and (2, 7).
4. The graph shifts up 3; its shape and horizontal position do not change.

**Answer.** shift up 3; vertex (0, 3)

**Status.** PENDING

## 38. MATH-L2-03-03 #3 — algebra/functions

**Prompt.** Describe and sketch y = (x - 2)^2 from the parent graph.

**Steps.**

1. The change is inside the function, so it affects the input.
2. Replace x by x - 2, which moves the vertex from (0, 0) to (2, 0).
3. Check x = 0: (0 - 2)^2 = 4, the parent height at x = -2.
4. The graph shifts right 2, not left. For f(x + 3), the shift would be left 3.

**Answer.** shift right 2; vertex (2, 0)

**Status.** PENDING

## 39. MATH-L2-03-03 #4 — algebra/functions

**Prompt.** Describe y = 2(x - 1)^2 + 3 and compare it with y = 2((x - 1)^2 + 3).

**Steps.**

1. Start with y = x^2. Shift right 1: vertex (1, 0).
2. Stretch vertically by 2: points one unit from the vertex rise from 1 to 2.
3. Shift up 3: vertex (1, 3), and x = 0 and x = 2 give y = 5.
4. The expression 2((x - 1)^2 + 3) adds 3 before doubling, so its vertex is (1, 6). The parentheses change the order.

**Answer.** right 1, vertical stretch 2, up 3; the second has vertex (1, 6)

**Status.** PENDING

## 40. MATH-L2-04-01 #3 — calculus/analysis

**Prompt.** Solve y = 2x + 1 and y = 2x - 3. Classify the system.

**Steps.**

1. Both equations have slope 2 but different intercepts, so the lines are parallel.
2. Substitution gives 2x + 1 = 2x - 3.
3. Subtract 2x: 1 = -3, which is false.
4. No ordered pair satisfies both equations, so there is no solution.

**Answer.** no solution; the lines are parallel

**Status.** PENDING

## 41. MATH-L2-04-02 #1 — geometry/other

**Prompt.** Solve 2x + 3y = 12 and 4x - 3y = 6 by elimination.

**Steps.**

1. The y-coefficients are +3 and -3, so they are already opposites.
2. Add the equations: 6x = 18.
3. Solve: x = 3.
4. Substitute into the first: 2(3) + 3y = 12, so 3y = 6 and y = 2.
5. Check the second: 4(3) - 3(2) = 6. The solution is (3, 2).

**Answer.** (3, 2)

**Status.** PENDING

## 42. MATH-L2-04-02 #3 — algebra/functions

**Prompt.** Solve 2x + y = 5 and 4x + 2y = 12. Classify the system.

**Steps.**

1. Multiply the first equation by 2: 4x + 2y = 10.
2. Subtract the second equation: 0 = -2.
3. The statement is false, so the equations are inconsistent.
4. The lines are parallel and there is no solution.

**Answer.** no solution

**Status.** PENDING

## 43. MATH-L2-04-03 #1 — algebra/functions

**Prompt.** Graph y <= 2x + 1 and test (0, 0), (2, 0) and (0, 3).

**Steps.**

1. The boundary y = 2x + 1 is solid because equality is included.
2. Test (0, 0): 0 <= 2(0) + 1, so 0 <= 1 is true; shade the side containing the origin.
3. Test (2, 0): 0 <= 5 is true, so (2, 0) is feasible.
4. Test (0, 3): 3 <= 1 is false, so (0, 3) is outside the half-plane.

**Answer.** shade below/right of the solid line; (2, 0) feasible, (0, 3) not feasible

**Status.** PENDING

## 44. MATH-L2-04-03 #2 — algebra/functions

**Prompt.** Graph x + y <= 5 with x >= 0 and y >= 0. Find the feasible region and test (1, 1), (4, 3) and (5, 0).

**Steps.**

1. The boundary x + y = 5 meets the axes at (5, 0) and (0, 5).
2. The non-negativity constraints restrict the region to the first quadrant.
3. The feasible region is the triangle with vertices (0, 0), (5, 0) and (0, 5).
4. (1, 1): 2 <= 5, feasible. (4, 3): 7 <= 5, not feasible. (5, 0): 5 <= 5, feasible on the boundary.

**Answer.** triangle (0,0), (5,0), (0,5); feasible, not feasible, boundary feasible

**Status.** PENDING

## 45. MATH-L2-04-03 #3 — geometry/other

**Prompt.** A budget is 3x + 5y <= 30 with x >= 0 and y >= 0. Test (4, 3), (6, 3) and (0, 6).

**Steps.**

1. The boundary meets the axes at (10, 0) and (0, 6).
2. (4, 3): 3(4) + 5(3) = 12 + 15 = 27 <= 30, feasible.
3. (6, 3): 18 + 15 = 33 > 30, not feasible.
4. (0, 6): 0 + 30 = 30 <= 30, feasible on the boundary.

**Answer.** (4, 3) interior, (6, 3) outside, (0, 6) on the boundary

**Status.** PENDING

## 46. MATH-L2-04-03 #4 — algebra/functions

**Prompt.** Graph y > x - 2 and test (0, 0), (0, -3) and (0, -2).

**Steps.**

1. The boundary y = x - 2 is dashed because equality is excluded.
2. Test (0, 0): 0 > -2 is true, so shade the side containing the origin.
3. (0, -3): -3 > -2 is false, so it is outside.
4. (0, -2) lies on the dashed boundary and is excluded.

**Answer.** dashed boundary; shade above the line; (0, 0) feasible, (0, -3) outside, (0, -2) excluded

**Status.** PENDING

## 47. MATH-L3-01-02 #4 — algebra/functions

**Prompt.** Derive the quadratic formula by completing the square, then solve x^2 + 3x - 1 = 0 exactly.

**Steps.**

1. Start with ax^2 + bx + c = 0 and divide by a (a is nonzero): x^2 + (b/a)x + c/a = 0.
2. Move the constant: x^2 + (b/a)x = -c/a.
3. Half of b/a is b/(2a), and its square is b^2/(4a^2). Add it to both sides.
4. The left side becomes (x + b/(2a))^2; the right side becomes (b^2 - 4ac)/(4a^2).
5. Take both square roots: x + b/(2a) = ±sqrt(b^2 - 4ac)/(2a).
6. So x = (-b ± sqrt(b^2 - 4ac))/(2a).
7. For x^2 + 3x - 1 = 0, a = 1, b = 3 and c = -1, so x = (-3 ± sqrt(13))/2.
8. The roots are approximately 0.303 and -3.303; substituting either into the original equation gives 0.

**Answer.** x = (-b ± sqrt(b^2 - 4ac))/(2a); for x^2 + 3x - 1 = 0, x = (-3 ± sqrt(13))/2

**Status.** PENDING

## 48. MATH-L3-01-03 #1 — algebra/functions

**Prompt.** Classify the roots of x^2 - 6x + 9 = 0 using the discriminant, then solve.

**Steps.**

1. Identify a = 1, b = -6 and c = 9.
2. Compute b^2 - 4ac = (-6)^2 - 4(1)(9) = 36 - 36 = 0.
3. A zero discriminant means one repeated real root.
4. Factor: x^2 - 6x + 9 = (x - 3)^2, so x = 3.
5. The graph touches the x-axis at (3, 0) and turns around; it does not cross.

**Answer.** discriminant 0; one repeated real root x = 3

**Status.** PENDING

## 49. MATH-L3-01-03 #2 — algebra/functions

**Prompt.** Classify the roots of 2x^2 + 3x + 5 = 0 using the discriminant.

**Steps.**

1. Identify a = 2, b = 3 and c = 5.
2. Compute b^2 - 4ac = 3^2 - 4(2)(5) = 9 - 40 = -31.
3. A negative discriminant means there are no real roots.
4. Complete the square to see why: 2x^2 + 3x + 5 = 2(x + 3/4)^2 + 31/8.
5. The square is never negative and 31/8 is positive, so the graph never reaches the x-axis.

**Answer.** discriminant -31; no real roots

**Status.** PENDING

## 50. MATH-L3-01-03 #3 — algebra/functions

**Prompt.** Classify the roots of x^2 - 4x - 5 = 0, then solve and relate the result to the graph.

**Steps.**

1. Identify a = 1, b = -4 and c = -5.
2. Compute b^2 - 4ac = (-4)^2 - 4(1)(-5) = 16 + 20 = 36.
3. A positive discriminant means two distinct real roots.
4. Factor: x^2 - 4x - 5 = (x - 5)(x + 1), so x = 5 or x = -1.
5. The graph crosses the x-axis twice, at (-1, 0) and (5, 0).

**Answer.** discriminant 36; two distinct real roots x = 5 or x = -1

**Status.** PENDING

## 51. MATH-L3-02-02 #4 — algebra/functions

**Prompt.** Explain why log_2(-8) and log_1 7 are undefined.

**Steps.**

1. Rewrite log_2(-8) = y as 2^y = -8. For every real y, 2^y is positive, so it can never equal -8.
2. The base 1 is also invalid: 1^y = 1 for every y, so log_1 7 would require 1^y = 7, which has no solution.
3. A valid logarithm needs b > 0, b != 1 and x > 0. Neither expression satisfies all three conditions.
4. The negative base in (-2)^3 = -8 is not the same as log_2(-8); the logarithm's base is 2.

**Answer.** Both are undefined: log_2(-8) has a negative argument, and log_1 7 has base 1. A real logarithm requires b > 0, b != 1 and x > 0.

**Status.** PENDING

## 52. MATH-L3-02-03 #3 — algebra/functions

**Prompt.** Use logarithms to find the doubling time at 5% annual growth and the half-life at 15% annual decay.

**Steps.**

1. Doubling means solving 1.05^t = 2. Take natural logs: t = ln 2 / ln 1.05.
2. t is approximately 14.2 years, so the population doubles about every 14.2 years.
3. Halving means solving 0.85^t = 0.5. Take natural logs: t = ln 0.5 / ln 0.85.
4. t is approximately 4.27 years, so the machine's value halves about every 4.27 years. Check: 1.05^14.2 is approximately 2, and 0.85^4.27 is approximately 0.5.

**Answer.** Doubling time is about 14.2 years; half-life is about 4.27 years.

**Status.** PENDING

## 53. MATH-L3-02-03 #4 — algebra/functions

**Prompt.** Put G(t) = 100 * 2^t and D(t) = 100 * (1/2)^t on a base-10 log scale. What are the slopes, and what do they mean?

**Steps.**

1. Take base-10 logs: log10 G(t) = log10 100 + t log10 2 = 2 + 0.301t.
2. Likewise, log10 D(t) = 2 - 0.301t.
3. At t = 0 both logs are 2; at t = 1 they are 2.301 and 1.699; at t = 2 they are 2.602 and 1.398. Equal time steps add or subtract the same vertical amount.
4. Both graphs are straight lines. The positive slope means doubling per step; the negative slope means halving per step. Equal ratios occupy equal distances.

**Answer.** Slopes are +0.301 and -0.301 per step; the first doubles each step, the second halves each step.

**Status.** PENDING

## 54. MATH-L3-03-01 #3 — algebra/functions

**Prompt.** A straight ramp rises at 12° to the horizontal over a horizontal run of 6 m. Find the height gained, the ramp length and the other acute angle, then check the result.

**Steps.**

1. The height is opposite the 12° angle and the horizontal run is adjacent, so tan 12° = height/6.
2. height = 6 tan 12°, approximately 1.28 m.
3. The ramp length is the hypotenuse. cos 12° = 6/length, so length = 6/cos 12°, approximately 6.13 m.
4. The other acute angle is 90° - 12° = 78°.
5. Check before rounding: sqrt(6² + (6 tan 12°)²) = 6/cos 12°, because 1 + tan²θ = 1/cos²θ. The rounded values agree within the rounding error.

**Answer.** height ≈ 1.28 m, ramp length ≈ 6.13 m, other angle 78°; the unrounded values satisfy 6² + height² = length²

**Status.** PENDING

## 55. MATH-L3-03-02 #1 — algebra/functions

**Prompt.** Convert 0°, 30°, 45°, 60°, 90° and 180° to radians, then convert π/6, π/4 and π/3 back to degrees.

**Steps.**

1. A full turn is 360° and also 2π radians, so multiply degrees by π/180.
2. 0° = 0; 30° = π/6; 45° = π/4; 60° = π/3; 90° = π/2; 180° = π.
3. Reverse the conversion by multiplying radians by 180/π: π/6 = 30°, π/4 = 45° and π/3 = 60°.
4. Check the relationships: 30° + 60° = 90°, and π/6 + π/3 = π/2; 180° = π.

**Answer.** 0, π/6, π/4, π/3, π/2, π radians; π/6 = 30°, π/4 = 45°, π/3 = 60°

**Status.** PENDING

## 56. MATH-L3-04-01 #3 — algebra/functions

**Prompt.** Classify each sequence as arithmetic, geometric or neither, and give its closed form when possible: (a) 5, 9, 13, 17, ...; (b) 5, 15, 45, 135, ...; (c) 1, 4, 9, 16, ... .

**Steps.**

1. For (a), the differences are 4, 4 and 4, so it is arithmetic with d = 4 and a_n = 5 + 4(n - 1) = 4n + 1.
2. For (b), the ratios are 3, 3 and 3, so it is geometric with r = 3 and a_n = 5 · 3^(n - 1).
3. For (c), the differences are 3, 5 and 7, while the ratios are 4, 2.25 and about 1.78. Neither is constant.
4. The squares fit a_n = n², but a finite list can be fitted by more than one rule; the classification is based on constant difference or ratio, not on one guessed pattern.

**Answer.** (a) arithmetic, d = 4, a_n = 4n + 1; (b) geometric, r = 3, a_n = 5 · 3^(n - 1); (c) neither, though a_n = n² fits the listed terms

**Status.** PENDING

## 57. MATH-L3-04-01 #4 — algebra/functions

**Prompt.** Two salary offers both start at $40,000. Offer A rises by $2,000 each year; Offer B rises by 4% each year. Compare the salaries in years 10 and 20.

**Steps.**

1. Offer A is arithmetic: A_n = 40000 + 2000(n - 1), where n is the year number.
2. Offer B is geometric: B_n = 40000(1.04)^(n - 1), because a 4% raise multiplies the previous salary by 1.04.
3. Year 10: A_10 = 40000 + 2000(9) = 58,000; B_10 = 40000(1.04)^9 ≈ 56,932. Offer A is higher.
4. Year 20: A_20 = 40000 + 2000(19) = 78,000; B_20 = 40000(1.04)^19 ≈ 84,274. Offer B has overtaken it.
5. The arithmetic offer adds a fixed amount; the geometric offer multiplies, so its growth eventually dominates even though it starts equal.

**Answer.** year 10: A = $58,000 vs B ≈ $56,932; year 20: A = $78,000 vs B ≈ $84,274; the geometric offer overtakes the arithmetic one

**Status.** PENDING

## 58. MATH-L3-04-02 #4 — algebra/functions

**Prompt.** Two 20-year salary offers both start at $40,000. Offer A rises by $2,000 each year; Offer B rises by 4% each year. Find the total salary under each offer over 20 years.

**Steps.**

1. Offer A is arithmetic with a_1 = 40,000 and a_20 = 40,000 + 2,000(19) = 78,000.
2. Its total is S_A = 20/2(40,000 + 78,000) = 10 × 118,000 = 1,180,000 dollars.
3. Offer B is geometric with a_1 = 40,000, r = 1.04 and n = 20.
4. Its total is S_B = 40,000(1.04^20 - 1)/(1.04 - 1). Since 1.04^20 ≈ 2.1911, S_B ≈ 40,000(1.1911/0.04) ≈ 1,191,123 dollars.
5. The geometric offer pays about $11,123 more over 20 years, even though the arithmetic offer is higher in the early years. The geometric total is the sum of the terms, not the 20th term alone.

**Answer.** Offer A: $1,180,000; Offer B: approximately $1,191,123

**Status.** PENDING

## 59. MATH-L3-04-03 #3 — proof/logic/foundations

**Prompt.** Prove by induction that 2^n > n² for every n ≥ 5.

**Steps.**

1. Let P(n) be the statement 2^n > n², with domain n ≥ 5.
2. Base: n = 5 gives 2^5 = 32 > 25 = 5², so P(5) is true.
3. Inductive hypothesis: assume 2^k > k² for some k ≥ 5.
4. Step: 2^(k + 1) = 2 · 2^k > 2k².
5. For k ≥ 5, 2k² - (k + 1)² = k² - 2k - 1 = (k - 1)² - 2 > 0, so 2k² > (k + 1)².
6. Therefore 2^(k + 1) > (k + 1)². By induction, P(n) holds for every n ≥ 5. The claim is false at n = 2, 3 and 4, which is why the base cannot be 1.

**Answer.** 2^n > n² for every n ≥ 5.

**Status.** PENDING

## 60. MATH-L3-04-03 #4 — geometry/other

**Prompt.** Diagnose the claim that every horse in a group of n horses has the same colour, for every n ≥ 1, using the standard base case and removal argument.

**Steps.**

1. The base case P(1) is true: a group with one horse is trivially monochromatic.
2. The proposed step assumes any group of k horses is monochromatic and considers k + 1 horses.
3. Removing one horse leaves k horses, which are monochromatic by the hypothesis. Removing a different horse leaves another monochromatic group of k.
4. For k ≥ 2, the two groups overlap, so all k + 1 horses share a colour.
5. For k = 1, however, the two remaining groups are singletons with no common horse. They need not have the same colour.
6. Thus P(1) does not imply P(2), and the chain never starts. The universal claim is false because two horses can differ.

**Answer.** The step fails at k = 1 because the two singleton groups do not overlap; the proof never establishes P(2).

**Status.** PENDING

## 61. MATH-L4-01-01 #2 — calculus/analysis

**Prompt.** Evaluate lim_{x→0} (√(x + 4) - 2)/x.

**Steps.**

1. Substitution gives (2 - 2)/0 = 0/0, so simplify before substituting.
2. Multiply numerator and denominator by the conjugate √(x + 4) + 2.
3. The numerator becomes (x + 4) - 4 = x; the denominator becomes x(√(x + 4) + 2).
4. For x ≠ 0, cancel x, leaving 1/(√(x + 4) + 2).
5. Substitute x = 0: 1/(√4 + 2) = 1/4.

**Answer.** 1/4

**Status.** PENDING

## 62. MATH-L4-01-02 #1 — calculus/analysis

**Prompt.** Differentiate f(x) = 3x⁴ - 2x³ + 5x - 7.

**Steps.**

1. Apply the power rule term by term: d/dx(3x⁴) = 12x³.
2. d/dx(-2x³) = -6x² and d/dx(5x) = 5.
3. The constant -7 has derivative 0.
4. Therefore f'(x) = 12x³ - 6x² + 5.

**Answer.** f'(x) = 12x³ - 6x² + 5.

**Status.** PENDING

## 63. MATH-L4-01-02 #2 — calculus/analysis

**Prompt.** Differentiate f(x) = (x² + 1)(3x - 4) using the product rule, then check by expanding.

**Steps.**

1. Let u = x² + 1 and v = 3x - 4, so u' = 2x and v' = 3.
2. The product rule gives f' = u'v + uv' = 2x(3x - 4) + (x² + 1)(3).
3. Expand: 6x² - 8x + 3x² + 3 = 9x² - 8x + 3.
4. Check by expanding first: f = 3x³ - 4x² + 3x - 4, whose derivative is 9x² - 8x + 3.

**Answer.** f'(x) = 9x² - 8x + 3.

**Status.** PENDING

## 64. MATH-L4-01-02 #3 — calculus/analysis

**Prompt.** Differentiate f(x) = (2x + 1)/(x² + 3).

**Steps.**

1. Let u = 2x + 1 and v = x² + 3, so u' = 2 and v' = 2x.
2. Apply the quotient rule: f' = (u'v - uv')/v² = [2(x² + 3) - (2x + 1)(2x)]/(x² + 3)².
3. Expand the numerator: 2x² + 6 - 4x² - 2x = -2x² - 2x + 6.
4. Factor -2: f'(x) = -2(x² + x - 3)/(x² + 3)².
5. Check at x = 0: the quotient is 1/3 and the derivative formula gives 6/9 = 2/3.

**Answer.** f'(x) = (-2x² - 2x + 6)/(x² + 3)² = -2(x² + x - 3)/(x² + 3)².

**Status.** PENDING

## 65. MATH-L4-01-02 #4 — calculus/analysis

**Prompt.** Differentiate f(x) = (3x² + 1)⁵ and g(x) = √(x² + 3x + 1).

**Steps.**

1. For f, the outer function is u⁵ and the inner function is u = 3x² + 1.
2. The chain rule gives f' = 5(3x² + 1)⁴ · 6x = 30x(3x² + 1)⁴.
3. For g, rewrite the radical as (x² + 3x + 1)^(1/2).
4. The chain rule gives g' = (1/2)(x² + 3x + 1)^(-1/2) · (2x + 3).
5. Rewrite the result as g'(x) = (2x + 3)/(2√(x² + 3x + 1)). Both answers include the inner derivative.

**Answer.** f'(x) = 30x(3x² + 1)⁴; g'(x) = (2x + 3)/(2√(x² + 3x + 1)).

**Status.** PENDING

## 66. MATH-L4-01-03 #3 — calculus/analysis

**Prompt.** A 5 m ladder leans against a wall. The bottom slides away at 0.6 m/s. How fast is the top falling when the bottom is 3 m from the wall?

**Steps.**

1. Let x be the distance from the wall to the bottom and y the height of the top. Then x² + y² = 25.
2. When x = 3, y = 4. Differentiate with respect to time: 2x dx/dt + 2y dy/dt = 0.
3. Solve for the vertical rate: dy/dt = -(x/y) dx/dt.
4. Substitute x = 3, y = 4 and dx/dt = 0.6: dy/dt = -(3/4)(0.6) = -0.45 m/s.
5. The negative sign means the top is moving downward; its speed is 0.45 m/s.

**Answer.** The top is falling at 0.45 m/s.

**Status.** PENDING

## 67. MATH-L4-01-03 #4 — calculus/analysis

**Prompt.** A spherical balloon inflates at 100 cm³/s. How fast is its radius increasing when the radius is 5 cm?

**Steps.**

1. The volume is V = (4/3)πr³. Differentiate with respect to time before substituting: dV/dt = 4πr² dr/dt.
2. At r = 5, dV/dt = 100 = 4π(25) dr/dt = 100π dr/dt.
3. Therefore dr/dt = 100/(100π) = 1/π ≈ 0.318 cm/s.
4. The rate is positive, so the radius is increasing at about 0.318 cm/s.

**Answer.** dr/dt = 1/π cm/s ≈ 0.318 cm/s.

**Status.** PENDING

## 68. MATH-L4-02-01 #1 — calculus/analysis

**Prompt.** Find the general antiderivative of f(x) = 6x² - 4x + 5 and verify it by differentiating.

**Steps.**

1. Raise each exponent by one and divide by the new exponent: ∫6x² dx = 2x³.
2. ∫-4x dx = -2x² and ∫5 dx = 5x.
3. Add one constant: F(x) = 2x³ - 2x² + 5x + C.
4. Differentiate: F'(x) = 6x² - 4x + 5, which is the original integrand. The constant differentiates to zero, so it cannot be recovered from the derivative.

**Answer.** F(x) = 2x³ - 2x² + 5x + C.

**Status.** PENDING

## 69. MATH-L4-02-01 #2 — calculus/analysis

**Prompt.** Find ∫(3/x² + 2√x) dx.

**Steps.**

1. Rewrite the integrand as 3x^(-2) + 2x^(1/2).
2. ∫3x^(-2) dx = 3x^(-1)/(-1) = -3/x.
3. ∫2x^(1/2) dx = 2x^(3/2)/(3/2) = (4/3)x^(3/2).
4. Add the constant: F(x) = -3/x + (4/3)x^(3/2) + C.
5. Check: the derivative of -3/x is 3/x², and the derivative of (4/3)x^(3/2) is 2√x.

**Answer.** F(x) = -3/x + (4/3)x^(3/2) + C.

**Status.** PENDING

## 70. MATH-L4-02-01 #4 — calculus/analysis

**Prompt.** Solve f''(x) = 12x with f'(0) = 2 and f(1) = 5.

**Steps.**

1. Integrate once: f'(x) = 6x² + C. The condition f'(0) = 2 gives C = 2, so f'(x) = 6x² + 2.
2. Integrate again: f(x) = 2x³ + 2x + D.
3. Use f(1) = 5: 2 + 2 + D = 5, so D = 1.
4. Therefore f(x) = 2x³ + 2x + 1.
5. Check: f'(x) = 6x² + 2, f'(0) = 2, f''(x) = 12x, and f(1) = 5.

**Answer.** f(x) = 2x³ + 2x + 1.

**Status.** PENDING

## 71. MATH-L4-02-03 #1 — calculus/analysis

**Prompt.** Evaluate ∫2x(x² + 1)^5 dx by substitution.

**Steps.**

1. Let u = x² + 1. Then du = 2x dx, so the entire integrand becomes u^5 du.
2. Integrate: ∫u^5 du = u^6/6 + C.
3. Back-substitute u = x² + 1: (x² + 1)^6/6 + C.
4. Differentiate to verify: 6(x² + 1)^5(2x)/6 = 2x(x² + 1)^5.

**Answer.** (x² + 1)^6/6 + C

**Status.** PENDING

## 72. MATH-L4-02-03 #2 — calculus/analysis

**Prompt.** Evaluate ∫_0^2 x√(x² + 1) dx.

**Steps.**

1. Let u = x² + 1, so du = 2x dx and x dx = du/2.
2. Change the limits: when x = 0, u = 1; when x = 2, u = 5.
3. The integral becomes (1/2)∫_1^5 u^(1/2) du.
4. Integrate: (1/2)(2/3)[u^(3/2)]_1^5 = (1/3)(5^(3/2) - 1) = (1/3)(5√5 - 1).
5. The value is positive because the integrand is positive over the interval.

**Answer.** (5√5 - 1)/3

**Status.** PENDING

## 73. MATH-L4-02-03 #3 — calculus/analysis

**Prompt.** Evaluate ∫x e^x dx by integration by parts.

**Steps.**

1. Choose u = x and dv = e^x dx, so du = dx and v = e^x.
2. Apply ∫u dv = uv - ∫v du: x e^x - ∫e^x dx.
3. Integrate the remaining term: x e^x - e^x + C.
4. Factor: e^x(x - 1) + C.
5. Differentiate: e^x(x - 1) + e^x = x e^x.

**Answer.** e^x(x - 1) + C

**Status.** PENDING

## 74. MATH-L4-02-03 #4 — calculus/analysis

**Prompt.** Evaluate ∫ln x dx for x > 0 by integration by parts.

**Steps.**

1. Although there is no visible product, choose u = ln x and dv = dx.
2. Then du = dx/x and v = x.
3. Apply parts: x ln x - ∫x · (1/x) dx = x ln x - ∫1 dx.
4. Integrate: x ln x - x + C.
5. Differentiate: ln x + 1 - 1 = ln x.

**Answer.** x ln x - x + C

**Status.** PENDING

## 75. MATH-L4-03-01 #1 — geometry/other

**Prompt.** Two fair six-sided dice are rolled. Find P(sum = 7) and P(sum ≠ 7).

**Steps.**

1. The sample space has 36 ordered outcomes, because each die has six faces.
2. The sum is 7 in the six pairs (1, 6), (2, 5), (3, 4), (4, 3), (5, 2) and (6, 1).
3. Therefore P(sum = 7) = 6/36 = 1/6.
4. By the complement rule, P(sum ≠ 7) = 1 - 1/6 = 5/6.

**Answer.** P(sum = 7) = 1/6; P(sum ≠ 7) = 5/6.

**Status.** PENDING

## 76. MATH-L4-03-03 #3 — applied/numerical/probability

**Prompt.** An ice-cream shop finds that drowning deaths are higher on days with higher ice-cream sales. Can it conclude that ice cream causes drowning?

**Steps.**

1. The data show an association between ice-cream sales and drowning deaths.
2. Hot weather increases both ice-cream sales and swimming, so temperature is a plausible confounder.
3. The association could also be explained by season, tourism or reporting patterns; the study is observational, not randomized.
4. A causal claim requires a design that separates ice cream from those alternatives. A randomized experiment is neither practical nor ethical here, so the honest conclusion is an association, not a cause.

**Answer.** No. Temperature and season confound the association; the evidence supports correlation, not causation.

**Status.** PENDING

## 77. MATH-L4-03-03 #4 — applied/numerical/probability

**Prompt.** A tutoring programme randomly assigns 120 volunteers to tutoring or a control group. The tutored group gains 4.0 points more on average, with a 95% confidence interval of [1.2, 6.8]. Write a conclusion that is causal but appropriately scoped.

**Steps.**

1. Random assignment balances confounders in expectation, so a causal interpretation is defensible for this trial.
2. The estimated average effect is 4.0 points, with a 95% confidence interval from 1.2 to 6.8 points.
3. The interval describes uncertainty in the average effect for the population represented by the volunteers.
4. The conclusion should name the design and the population, and should not generalise to every school without evidence.
5. A suitable conclusion: “In this randomized trial, tutoring caused an average gain of 4.0 points (95% CI 1.2 to 6.8) for students like those enrolled.”

**Answer.** In this randomized trial, tutoring caused an average gain of 4.0 points (95% CI 1.2 to 6.8) for students like those enrolled. The result is causal for this trial but not automatically for every school.

**Status.** PENDING

## 78. MATH-L4-04-01 #4 — algebra/functions

**Prompt.** Using R and S above, apply SR and RS to (1, 1) and describe the two paths in a diagram.

**Steps.**

1. For SR, apply R first: R(1, 1) = (-1, 1). Then apply S: S(-1, 1) = (-2, 1).
2. For RS, apply S first: S(1, 1) = (2, 1). Then apply R: R(2, 1) = (-1, 2).
3. The diagram is SR: (1, 1) --R--> (-1, 1) --S--> (-2, 1), and RS: (1, 1) --S--> (2, 1) --R--> (-1, 2).
4. The endpoints differ, so the diagram confirms that composition order matters even though both maps are linear.

**Answer.** SR sends (1, 1) to (-2, 1), while RS sends it to (-1, 2); the two-step diagrams take different intermediate points.

**Status.** PENDING

## 79. MATH-L4-04-02 #1 — matrix/complex/discrete

**Prompt.** For A = [[3, 1], [2, 4]], compute the determinant, interpret it as an area scale, and find the inverse.

**Steps.**

1. For a 2 × 2 matrix, det(A) = ad - bc = 3(4) - 1(2) = 10.
2. The columns are (3, 2) and (1, 4); the parallelogram they span has area 10, so the map scales area by 10.
3. Because det(A) ≠ 0, the inverse is (1/10)[[4, -1], [-2, 3]].
4. Check: multiplying A by this inverse gives the identity, so the inverse is correct.
5. The positive determinant also means orientation is preserved.

**Answer.** det(A) = 10, area scale 10, and A⁻¹ = (1/10)[[4, -1], [-2, 3]].

**Status.** PENDING

## 80. MATH-L4-04-02 #4 — matrix/complex/discrete

**Prompt.** Both systems have coefficient matrix [[1, 2], [2, 4]]. Classify x + 2y = 3, 2x + 4y = 6 and x + 2y = 3, 2x + 4y = 8.

**Steps.**

1. The determinant is 1(4) - 2(2) = 0, so neither system has a unique solution.
2. In the first system, the second equation is exactly twice the first. Let y = t; then x = 3 - 2t. There are infinitely many solutions.
3. In the second system, twice the first equation gives 2x + 4y = 6, but the second equation says 2x + 4y = 8. The row 0 = 2 is inconsistent.
4. The second system has no solution; the zero determinant alone did not distinguish the cases.

**Answer.** The first system has infinitely many solutions; the second is inconsistent and has none.

**Status.** PENDING

## 81. MATH-L4-04-03 #2 — matrix/complex/discrete

**Prompt.** Find the eigenpairs of A = [[3, 0], [0, -1]] and explain the geometry of the negative eigenvalue.

**Steps.**

1. The matrix is diagonal, so the eigenvalues are the diagonal entries: 3 and -1.
2. For λ = 3, A - 3I = [[0, 0], [0, -4]], so y = 0 and v = (1, 0).
3. For λ = -1, A + I = [[4, 0], [0, 0]], so x = 0 and v = (0, 1).
4. A(1, 0) = (3, 0) = 3(1, 0); A(0, 1) = (0, -1) = -1(0, 1).
5. The x-axis is stretched by 3. The y-axis is invariant but reversed by the negative eigenvalue; the arrow stays on the same line and points the opposite way.

**Answer.** λ = 3 with v = (1, 0), and λ = -1 with v = (0, 1); the negative eigenvalue reflects the y-direction.

**Status.** PENDING

## 82. MATH-L4-04-03 #3 — matrix/complex/discrete

**Prompt.** Find the eigenvalues and eigenvectors of A = [[2, 1], [0, 2]]. Why is it defective?

**Steps.**

1. The characteristic polynomial is (2 - λ)², so λ = 2 is a repeated eigenvalue with algebraic multiplicity 2.
2. A - 2I = [[0, 1], [0, 0]], so the eigenvector equation is y = 0.
3. The eigenspace is spanned by (1, 0), so its dimension—the geometric multiplicity—is 1.
4. Because the geometric multiplicity is less than the algebraic multiplicity, there are not two independent eigenvectors. The matrix is defective.
5. Geometrically the map is a shear: most vectors gain a vertical component and leave their original line.

**Answer.** λ = 2 has algebraic multiplicity 2 but geometric multiplicity 1; the only independent eigenvector is (1, 0), so the matrix is defective.

**Status.** PENDING

## 83. MATH-L5-01-01 #2 — calculus/analysis

**Prompt.** For g(x, y) = e^(xy), compute the gradient at (0, 1) and describe the level curve through that point.

**Steps.**

1. Differentiate with respect to x: g_x = y e^(xy).
2. Differentiate with respect to y: g_y = x e^(xy).
3. At (0, 1), g_x = 1(e⁰) = 1 and g_y = 0(e⁰) = 0, so ∇g(0, 1) = (1, 0).
4. The function value is e⁰ = 1, so the level curve is e^(xy) = 1, or xy = 0.
5. Near (0, 1), the relevant branch is the vertical line x = 0. The horizontal gradient is perpendicular to that vertical level curve and points toward increasing x.

**Answer.** ∇g(0, 1) = (1, 0); the level curve is xy = 0, locally the vertical line x = 0.

**Status.** PENDING

## 84. MATH-L5-01-02 #1 — matrix/complex/discrete

**Prompt.** Maximise f(x, y) = xy subject to x + y = 10 with x, y ≥ 0. Find the Lagrange point and check the boundary.

**Steps.**

1. The gradients are ∇f = (y, x) and ∇g = (1, 1), so the multiplier equations are y = λ and x = λ.
2. Thus x = y. Substituting into x + y = 10 gives x = y = 5.
3. The objective value is f(5, 5) = 25, and λ = 5.
4. The boundary endpoints are (0, 10) and (10, 0), both with f = 0.
5. The interior value 25 is larger, so (5, 5) is the global maximum. The contour xy = 25 is tangent to the constraint line there.

**Answer.** x = y = 5, maximum 25, λ = 5; the boundary endpoints give 0.

**Status.** PENDING

## 85. MATH-L5-01-02 #4 — matrix/complex/discrete

**Prompt.** Maximise f(x, y) = √(xy) subject to 2x + 3y = 12 with x, y ≥ 0. Find the Lagrange point and check the boundary.

**Steps.**

1. The gradients are ∇f = (√y/(2√x), √x/(2√y)) and ∇g = (2, 3).
2. Equating the ratios gives (√y/(2√x))/2 = (√x/(2√y))/3, which simplifies to 3y = 2x.
3. Substitute into the budget: 2x + 3(2x/3) = 12, so 2x + 2x = 12 and x = 3. Then y = 2.
4. The maximum value is √6, and λ = (√y/(2√x))/2 = √6/12.
5. The boundary axes give f = 0, so the interior tangency is the maximum. The contour xy = 6 is tangent to the budget line at (3, 2).

**Answer.** x = 3, y = 2, maximum √6, λ = √6/12; boundary axes give 0.

**Status.** PENDING

## 86. MATH-L5-01-03 #2 — calculus/analysis

**Prompt.** Evaluate ∬_T x dA over the triangle 0 ≤ y ≤ x ≤ 1, then reverse the order of integration.

**Steps.**

1. With y first, y runs from 0 to x for each fixed x, and x runs from 0 to 1.
2. The inner integral is ∫₀ˣ x dy = x².
3. The outer integral is ∫₀¹ x² dx = 1/3.
4. For the reversed order, x runs from y to 1 for fixed y, and y runs from 0 to 1.
5. Then ∫₀¹ ∫_y¹ x dx dy = (1/2)∫₀¹ (1 - y²) dy = (1/2)(1 - 1/3) = 1/3.

**Answer.** ∬_T x dA = 1/3, confirmed by reversing the order.

**Status.** PENDING

## 87. MATH-L5-01-03 #3 — calculus/analysis

**Prompt.** Evaluate ∬_D (x² + y²) dA over the unit disk using polar coordinates.

**Steps.**

1. In polar coordinates x² + y² = r² and dA = r dr dθ.
2. The integrand becomes r² and the area element contributes another factor r, so the integrand is r³.
3. For the unit disk, r runs from 0 to 1 and θ runs from 0 to 2π.
4. The integral is ∫₀^{2π} ∫₀¹ r³ dr dθ = 2π(1/4).
5. Thus the value is π/2. Omitting the factor r would incorrectly give 2π/3.

**Answer.** ∬_D (x² + y²) dA = π/2.

**Status.** PENDING

## 88. MATH-L5-02-01 #1 — calculus/analysis

**Prompt.** Solve dy/dx = 2xy with y(0) = 3.

**Steps.**

1. Separate the variables: dy/y = 2x dx, valid for y ≠ 0.
2. Integrate: ln|y| = x² + C, so y = Ce^{x²}.
3. The equilibrium y = 0 was removed by dividing by y; it is a valid constant solution.
4. Apply y(0) = 3: 3 = Ce⁰, so C = 3.
5. Thus y = 3e^{x²}, defined for all real x. Differentiating gives y' = 6x e^{x²} = 2x(3e^{x²}).

**Answer.** y = 3e^{x²}, valid for all real x; y = 0 is an equilibrium solution.

**Status.** PENDING

## 89. MATH-L5-02-01 #2 — calculus/analysis

**Prompt.** Solve dy/dx = x/y with y(0) = 2.

**Steps.**

1. Separate: y dy = x dx.
2. Integrate: y²/2 = x²/2 + C, or y² - x² = K.
3. Apply y(0) = 2: 4 - 0 = K, so y² - x² = 4.
4. The initial value is positive, so choose the positive branch y = √(x² + 4).
5. This branch is defined for all real x and satisfies y' = x/y.

**Answer.** y² - x² = 4 implicitly, and y = √(x² + 4) explicitly, for all real x.

**Status.** PENDING

## 90. MATH-L5-02-01 #3 — calculus/analysis

**Prompt.** Solve dy/dx = y² with y(0) = 1 and state the interval of validity.

**Steps.**

1. Separate: dy/y² = dx, valid for y ≠ 0.
2. Integrate: -1/y = x + C, so y = -1/(x + C).
3. The equilibrium y = 0 is a separate constant solution lost by division.
4. Apply y(0) = 1: 1 = -1/C, so C = -1.
5. Thus y = 1/(1 - x). The solution is defined on (-∞, 1), the largest interval containing 0 before the denominator vanishes.

**Answer.** y = 1/(1 - x) on (-∞, 1); y = 0 is an equilibrium solution.

**Status.** PENDING

## 91. MATH-L5-02-01 #4 — geometry/other

**Prompt.** A body at 90°C cools in a room at 20°C according to dT/dt = -k(T - 20), with k > 0 and T(0) = 90. Find T(t).

**Steps.**

1. Separate: dT/(T - 20) = -k dt, for T ≠ 20.
2. Integrate: ln|T - 20| = -kt + C, so T = 20 + Ce^{-kt}.
3. The constant solution T = 20 is the equilibrium temperature.
4. Apply T(0) = 90: 90 = 20 + C, so C = 70.
5. Thus T(t) = 20 + 70e^{-kt} for t ≥ 0. It decreases toward 20°C without crossing below it.

**Answer.** T(t) = 20 + 70e^{-kt} for t ≥ 0, approaching the room temperature 20°C.

**Status.** PENDING

## 92. MATH-L5-02-02 #1 — calculus/analysis

**Prompt.** Solve y'' - 5y' + 6y = 0 with y(0) = 1 and y'(0) = 0. State the basis.

**Steps.**

1. Substitute y = e^{rx} to get the characteristic equation r² - 5r + 6 = 0.
2. Factor: (r - 2)(r - 3) = 0, so the roots are r = 2 and r = 3.
3. The basis is e^{2x}, e^{3x}, and the general solution is y = C₁e^{2x} + C₂e^{3x}.
4. Apply y(0) = 1: C₁ + C₂ = 1.
5. Differentiate: y' = 2C₁e^{2x} + 3C₂e^{3x}. Apply y'(0) = 0: 2C₁ + 3C₂ = 0.
6. Solving gives C₁ = 3 and C₂ = -2. Thus y = 3e^{2x} - 2e^{3x}.

**Answer.** Basis e^{2x}, e^{3x}; y = 3e^{2x} - 2e^{3x}.

**Status.** PENDING

## 93. MATH-L5-02-02 #2 — calculus/analysis

**Prompt.** Solve y'' - 4y' + 4y = 0 with y(0) = 2 and y'(0) = 1. State the basis and explain the repeated root.

**Steps.**

1. The characteristic equation is r² - 4r + 4 = (r - 2)² = 0, so r = 2 is a repeated root.
2. One solution is e^{2x}; reduction of order gives the independent partner xe^{2x}.
3. Thus the basis is e^{2x}, xe^{2x}, and y = (C₁ + C₂x)e^{2x}.
4. Apply y(0) = 2: C₁ = 2.
5. Differentiate: y' = (2C₁ + C₂ + 2C₂x)e^{2x}. At x = 0, y'(0) = 2C₁ + C₂ = 1.
6. Substitute C₁ = 2: 4 + C₂ = 1, so C₂ = -3 and y = (2 - 3x)e^{2x}.

**Answer.** Basis e^{2x}, xe^{2x}; y = (2 - 3x)e^{2x}.

**Status.** PENDING

## 94. MATH-L5-02-02 #3 — matrix/complex/discrete

**Prompt.** Solve y'' + 4y = 0 with y(0) = 1 and y'(0) = 2.

**Steps.**

1. The characteristic equation is r² + 4 = 0, so r = ±2i.
2. Complex roots with zero real part give the real basis cos 2x, sin 2x.
3. The general solution is y = C₁cos 2x + C₂sin 2x.
4. Apply y(0) = 1: C₁ = 1.
5. Differentiate: y' = -2C₁sin 2x + 2C₂cos 2x. At 0, 2C₂ = 2, so C₂ = 1.
6. Thus y = cos 2x + sin 2x.

**Answer.** y = cos 2x + sin 2x, a pure oscillation with period π.

**Status.** PENDING

## 95. MATH-L5-02-02 #4 — calculus/analysis

**Prompt.** Solve y'' + 4y' + 5y = 0 with y(0) = 1 and y'(0) = 0. Describe the long-term behaviour.

**Steps.**

1. The characteristic equation is r² + 4r + 5 = 0. The quadratic formula gives r = (-4 ± √(16 - 20))/2 = -2 ± i.
2. The real basis is e^{-2x}cos x, e^{-2x}sin x, so y = e^{-2x}(C₁cos x + C₂sin x).
3. Apply y(0) = 1: C₁ = 1.
4. Differentiate: y' = e^{-2x}[-2(C₁cos x + C₂sin x) - C₁sin x + C₂cos x].
5. At x = 0, y'(0) = -2C₁ + C₂ = 0, so C₂ = 2.
6. Thus y = e^{-2x}(cos x + 2sin x). The exponential factor sends the oscillation to 0 as x → ∞.

**Answer.** y = e^{-2x}(cos x + 2sin x), a damped oscillation tending to 0.

**Status.** PENDING

## 96. MATH-L5-02-03 #1 — algebra/functions

**Prompt.** Construct and read a direction field for y' = x + y. Describe the isoclines, the nullcline, and the slopes at (0, 0), (1, 1) and (-1, 0).

**Steps.**

1. At each grid point (x, y), draw a short segment with slope f(x, y) = x + y.
2. At (0, 0), the slope is 0; at (1, 1), it is 2; at (-1, 0), it is -1.
3. The isoclines are x + y = c, since every point on that line has slope c.
4. The nullcline is x + y = 0, or y = -x, where the segments are horizontal.
5. The general solution is y = Ce^x - x - 1. The field shows curves bending upward above the nullcline and downward below it; only the particular solution with C = 0 follows the line y = -x - 1 exactly.

**Answer.** Isoclines x + y = c; nullcline y = -x; slopes 0, 2 and -1 at the three points.

**Status.** PENDING

## 97. MATH-L5-02-03 #4 — algebra/functions

**Prompt.** Sketch the direction field for y' = y(1 - y) and describe its equilibria and solution behaviour without solving the equation.

**Steps.**

1. The equilibria are the zeros of y(1 - y), namely y = 0 and y = 1.
2. For 0 < y < 1, the product y(1 - y) is positive, so segments point upward and solutions rise.
3. For y > 1, the product is negative, so solutions fall toward 1.
4. For y < 0, both y and 1 - y have opposite signs, so the product is negative and solutions move away from 0.
5. The isoclines are y(1 - y) = c; the horizontal segments occur at y = 0 and y = 1, and the slope is largest at y = 1/2.
6. Thus y = 1 attracts solutions on both sides, while y = 0 repels nearby solutions.

**Answer.** Equilibria y = 0 and y = 1; solutions between 0 and 1 rise toward 1, above 1 fall toward 1, and below 0 move away from 0.

**Status.** PENDING

## 98. MATH-L5-03-01 #1 — proof/logic/foundations

**Prompt.** Let P be “it is raining” and Q be “the ground is wet.” Build the truth table for P → Q, then compare the converse Q → P and the contrapositive ¬Q → ¬P.

**Steps.**

1. List the four truth-value combinations for P and Q.
2. An implication is false only when its hypothesis is true and its conclusion is false.
3. P → Q is false in the row P = true, Q = false and true in the other three rows.
4. The converse Q → P is false in the row Q = true, P = false, so it has a different truth pattern.
5. The contrapositive ¬Q → ¬P is false exactly when ¬Q is true and ¬P is false, which is the same row as P = true, Q = false.
6. Thus P → Q and ¬Q → ¬P are logically equivalent, while Q → P is not.

**Answer.** P → Q is false only for T/F; its contrapositive has the same column, but the converse differs for F/T.

**Status.** PENDING

## 99. MATH-L5-03-01 #2 — proof/logic/foundations

**Prompt.** Let S(s, a) mean “student s submitted assignment a.” Translate and negate: (a) every student submitted at least one assignment; (b) some student submitted every assignment; (c) no student submitted every assignment.

**Steps.**

1. Statement (a): ∀s ∃a S(s, a). Negation: ∃s ∀a ¬S(s, a), meaning some student submitted no assignment.
2. Statement (b): ∃s ∀a S(s, a). Negation: ∀s ∃a ¬S(s, a), meaning every student missed at least one assignment.
3. Statement (c): ∀s ∃a ¬S(s, a), equivalently ¬∃s ∀a S(s, a). Its negation is ∃s ∀a S(s, a), the claim that some student submitted every assignment.
4. In each case the outer quantifier flips, the inner quantifier flips, and the predicate is negated.

**Answer.** (a) ∀s∃a S, negated by ∃s∀a¬S; (b) ∃s∀a S, negated by ∀s∃a¬S; (c) ∀s∃a¬S, negated by ∃s∀a S.

**Status.** PENDING

## 100. MATH-L5-03-01 #3 — proof/logic/foundations

**Prompt.** Over the real numbers, explain why ∀x ∃y (y > x) is true but ∃y ∀x (y > x) is false.

**Steps.**

1. For the first claim, let x be any real number. Choose y = x + 1, which is real and satisfies y > x.
2. The witness y depends on x; different x-values may use different y-values.
3. For the second claim, suppose some fixed real y worked for every real x.
4. Choose x = y. Then y > x would say y > y, which is impossible.
5. Therefore no single y is greater than every real x, so the reversed claim is false.
6. The order of quantifiers changes whether the witness may depend on the earlier variable.

**Answer.** ∀x∃y(y > x) is true with y = x + 1; ∃y∀x(y > x) is false because no real y exceeds itself.

**Status.** PENDING

## 101. MATH-L5-03-01 #4 — proof/logic/foundations

**Prompt.** Explain why ∀x ∈ R (x² < 0 → x = 7) is true, and why ∀n ∈ Z (n² > n) is false. Then negate both.

**Steps.**

1. For every real x, the hypothesis x² < 0 is false.
2. An implication with a false hypothesis is true, so the universal statement is true vacuously.
3. Its negation is ∃x ∈ R (x² < 0 ∧ x ≠ 7), which is false because no real x satisfies x² < 0.
4. For the integer claim, try n = 0: 0² > 0 is false, so n = 0 is a counterexample.
5. The negation is ∃n ∈ Z (n² ≤ n), which is true; n = 0 witnesses it.
6. A counterexample refutes a universal claim, while vacuous truth comes from an implication whose hypothesis never holds.

**Answer.** The first universal is vacuously true; its negation is false. The second is false at n = 0; its negation is true.

**Status.** PENDING

## 102. MATH-L5-03-02 #1 — geometry/other

**Prompt.** A four-character code may use 26 uppercase letters or 10 digits. Count the codes with repetition allowed, without repetition, and with at least one digit.

**Steps.**

1. With repetition, each of the four positions has 36 choices, so the count is 36^4 = 1,679,616.
2. Without repetition, the first position has 36 choices, then 35, then 34, then 33: 36 · 35 · 34 · 33 = 1,413,720.
3. Count codes with at least one digit by subtracting the all-letter codes from all codes.
4. There are 26^4 = 456,976 all-letter codes, so the complement count is 1,679,616 - 456,976 = 1,222,640.
5. This is smaller than the total and larger than the count with a digit fixed in one position, as it must be.

**Answer.** 1,679,616 codes with repetition; 1,413,720 without repetition; 1,222,640 with at least one digit.

**Status.** PENDING

## 103. MATH-L5-03-02 #4 — applied/numerical/probability

**Prompt.** A connected graph has vertices A, B, C, D and E and edges AB, AC, AD, AE, BC, CD and DE. Find the degrees, decide whether an Euler trail or circuit exists, and give a trail if one does.

**Steps.**

1. Count incident edges: deg(A) = 4, deg(B) = 2, deg(C) = 3, deg(D) = 3 and deg(E) = 2.
2. The degree sum is 4 + 2 + 3 + 3 + 2 = 14, so the graph has 14/2 = 7 edges, matching the list.
3. The odd-degree vertices are exactly C and D. A connected graph has an Euler trail exactly when it has zero or two odd vertices.
4. Because there are two odd vertices, an Euler trail must begin at C and end at D, or the reverse. There is no Euler circuit, which would require every degree to be even.
5. One valid trail is C-A-B-C-D-A-E-D. Check that it uses AB, AC, AD, AE, BC, CD and DE exactly once.

**Answer.** Degrees 4, 2, 3, 3, 2; seven edges; an Euler trail exists from C to D, for example C-A-B-C-D-A-E-D, but no Euler circuit exists.

**Status.** PENDING

## 104. MATH-L5-03-03 #1 — proof/logic/foundations

**Prompt.** Prove directly that the product of two odd integers is odd. State the definitions you use and identify the conclusion.

**Steps.**

1. Let a and b be odd integers. By definition, a = 2m + 1 and b = 2n + 1 for some integers m and n.
2. Multiply: ab = (2m + 1)(2n + 1) = 4mn + 2m + 2n + 1.
3. Factor the even part: 4mn + 2m + 2n = 2(2mn + m + n), and 2mn + m + n is an integer.
4. Therefore ab = 2(2mn + m + n) + 1, which has the defining form of an odd integer.
5. The argument used only the definitions of odd and integer multiplication, so it proves the claim for arbitrary odd a and b.

**Answer.** If a = 2m + 1 and b = 2n + 1, then ab = 2(2mn + m + n) + 1, so ab is odd.

**Status.** PENDING

## 105. MATH-L5-03-03 #2 — proof/logic/foundations

**Prompt.** Prove that for every integer n, if n^3 is even then n is even. Use the contrapositive and explain why that method is valid.

**Steps.**

1. The contrapositive of P → Q is ¬Q → ¬P. Here it is: if n is odd, then n^3 is odd.
2. Write n = 2k + 1 for an integer k.
3. Expand: n^3 = 8k^3 + 12k^2 + 6k + 1 = 2(4k^3 + 6k^2 + 3k) + 1.
4. The last expression is odd, so the contrapositive is true.
5. An implication and its contrapositive have the same truth value, so the original implication is true as well.
6. This does not prove the converse, which would claim that every even integer is a cube.

**Answer.** The contrapositive says n odd implies n^3 odd. For n = 2k + 1, n^3 = 2(4k^3 + 6k^2 + 3k) + 1, so n^3 is odd; hence n^3 even implies n even.

**Status.** PENDING

## 106. MATH-L5-03-03 #3 — proof/logic/foundations

**Prompt.** Prove by contradiction that √3 is irrational.

**Steps.**

1. Assume for contradiction that √3 is rational. Write √3 = a/b with a and b positive integers and gcd(a, b) = 1.
2. Squaring gives 3b^2 = a^2, so 3 divides a^2.
3. Because 3 is prime, 3 divides a. Write a = 3k.
4. Substitute: 3b^2 = 9k^2, so b^2 = 3k^2. Thus 3 divides b^2, and since 3 is prime, 3 divides b.
5. Now 3 divides both a and b, contradicting gcd(a, b) = 1.
6. The assumption that √3 is rational is impossible, so √3 is irrational.

**Answer.** A reduced representation √3 = a/b forces 3 to divide both a and b, contradicting gcd(a, b) = 1; therefore √3 is irrational.

**Status.** PENDING

## 107. MATH-L5-03-03 #4 — proof/logic/foundations

**Prompt.** Prove combinatorially that for every integer n ≥ 1, C(n + 1, 2) = C(n, 2) + n.

**Steps.**

1. Let S = {1, 2, ..., n + 1}. The left side counts all two-element subsets of S.
2. Partition the two-element subsets according to whether they contain n + 1.
3. A pair not containing n + 1 is a two-element subset of {1, ..., n}, giving C(n, 2) pairs.
4. A pair containing n + 1 is determined by choosing its other element from the n elements in {1, ..., n}, giving n pairs.
5. Every pair falls into exactly one of these cases, so the two counts add to C(n + 1, 2).

**Answer.** Counting two-element subsets of {1, ..., n + 1} by whether they contain n + 1 gives C(n, 2) + n, which therefore equals C(n + 1, 2).

**Status.** PENDING

## 108. MATH-L5-04-01 #1 — applied/numerical/probability

**Prompt.** Run four bisection iterations for f(x) = x^2 - 2 on [1, 2]. Report each bracket, the final width and the actual error of the last midpoint.

**Steps.**

1. Check the bracket: f(1) = -1 and f(2) = 2, so the signs differ and a root is guaranteed by continuity.
2. First midpoint 1.5 gives f(1.5) = 0.25, so replace 2 and keep [1, 1.5].
3. Second midpoint 1.25 gives f(1.25) = -0.4375, so keep [1.25, 1.5].
4. Third midpoint 1.375 gives f(1.375) = -0.109375, so keep [1.375, 1.5].
5. Fourth midpoint 1.4375 gives f(1.4375) = 0.06640625, so keep [1.375, 1.4375].
6. The final width is 0.0625. Since sqrt(2) ≈ 1.41421356, the last midpoint 1.4375 has error about 0.02329, within the bracket-width guarantee.

**Answer.** The brackets are [1, 1.5], [1.25, 1.5], [1.375, 1.5] and [1.375, 1.4375]; the final width is 0.0625 and the last midpoint has error about 0.02329.

**Status.** PENDING

## 109. MATH-L5-04-01 #4 — calculus/analysis

**Prompt.** Explain why bisection cannot find the root of f(x) = (x - 1)^2, then run three Newton iterations from x_0 = 2 and identify the convergence order.

**Steps.**

1. The root is 1, but f(x) = (x - 1)^2 is nonnegative everywhere, so no interval has endpoints with opposite signs.
2. Without a sign change, the intermediate value theorem gives no bracket and bisection cannot start.
3. For Newton, f'(x) = 2(x - 1), so x_{n+1} = x_n - (x_n - 1)^2/(2(x_n - 1)) = (x_n + 1)/2.
4. Starting at 2 gives 1.5, 1.25 and 1.125.
5. The distance to 1 is halved at every step: 1, 0.5, 0.25 and 0.125. This is linear convergence, not quadratic, because the root has multiplicity two.
6. If the multiplicity is known, the modified step x - 2f(x)/f'(x) removes the factor and restores quadratic convergence.

**Answer.** Bisection cannot bracket a double root because the function does not change sign. Newton gives 1.5, 1.25 and 1.125, halving the error each time, so convergence is linear.

**Status.** PENDING

## 110. MATH-L5-04-02 #3 — applied/numerical/probability

**Prompt.** Compare trapezoid and Simpson with n = 4 for f(x) = e^x on [0, 1]. Use the exact value e - 1.

**Steps.**

1. Here h = 0.25 and the five nodes are 0, 0.25, 0.5, 0.75 and 1.
2. The trapezoid value is 1.727221905; the exact value is e - 1 ≈ 1.718281828, so its error is about 0.00894008.
3. Simpson's value is 1.718318842, with error about 0.0000370135.
4. Both rules use the same five function values, but Simpson's error is about 242 times smaller on this smooth function.
5. The comparison is fair in evaluations and interval, and it shows the benefit of the higher-order weights when the integrand is resolved.

**Answer.** T_4 ≈ 1.727221905 with error 8.94 × 10^-3; S_4 ≈ 1.718318842 with error 3.70 × 10^-5; both use five evaluations.

**Status.** PENDING

## 111. MATH-L5-04-02 #4 — calculus/analysis

**Prompt.** For f(x) = 1/(1 + 25(x - 1/2)^2) on [0, 1], compute trapezoid and Simpson at n = 4. Explain why Simpson is worse than trapezoid and what happens at n = 16.

**Steps.**

1. The exact integral is (2/5) arctan(2.5) ≈ 0.476115980.
2. At n = 4, trapezoid gives 0.479604710, error 0.00348873, while Simpson gives 0.449817774, error -0.02629821.
3. The peak is narrow relative to h = 0.25. Simpson's parabolic panels undershoot the peak even though its asymptotic error is fourth order.
4. At n = 8, trapezoid error is -0.00117502 and Simpson error is -0.00272961; Simpson is still worse.
5. At n = 16, Simpson error is -2.04 × 10^-5, now better than trapezoid's -3.09 × 10^-4.
6. The high-order convergence is asymptotic: it applies once the grid resolves the function's variation. Adaptive refinement targets the peak instead of refining the whole interval uniformly.

**Answer.** T_4 ≈ 0.479604710 (error +0.00348873) and S_4 ≈ 0.449817774 (error -0.02629821); Simpson loses at this coarse grid but becomes better by n = 16.

**Status.** PENDING

## 112. MATH-L5-04-03 #1 — applied/numerical/probability

**Prompt.** Maximise P = 3x + 2y subject to x + y ≤ 4, x ≤ 2, y ≤ 3 and x, y ≥ 0. Find the feasible vertices and the optimum.

**Steps.**

1. Plot the boundary lines x + y = 4, x = 2, y = 3, x = 0 and y = 0, and shade the side satisfying every inequality.
2. The feasible vertices are (0, 0), (2, 0), (2, 2), (1, 3) and (0, 3).
3. Evaluate P at each: 0, 6, 10, 9 and 6.
4. The largest value is 10 at (2, 2), where x + y = 4 and x = 2 are both binding.
5. A bounded polygon with a linear objective attains its optimum at a vertex, so checking the vertices is sufficient.

**Answer.** The feasible vertices are (0,0), (2,0), (2,2), (1,3) and (0,3); the maximum is P = 10 at (2,2).

**Status.** PENDING

## 113. MATH-L5-04-03 #2 — proof/logic/foundations

**Prompt.** Minimise C = 2x + 3y subject to x + y ≥ 4, x + 2y ≥ 6 and x, y ≥ 0. Explain why the unbounded feasible region still has a minimum.

**Steps.**

1. The boundary lines intersect at (2, 2). The other feasible vertices on the axes are (0, 4) and (6, 0).
2. Evaluate C at the vertices: C(0,4) = 12, C(2,2) = 10 and C(6,0) = 12.
3. The feasible region continues without bound toward the upper right, but the objective is positive and increases in that direction.
4. The smallest vertex value is 10 at (2,2).
5. An unbounded feasible region does not automatically make the objective unbounded; that requires a feasible direction that improves the objective without limit.

**Answer.** The minimum is C = 10 at (2,2); the region is unbounded, but the positive objective still has a finite minimum.

**Status.** PENDING

## 114. MATH-L5-04-03 #3 — calculus/analysis

**Prompt.** For f(x) = x^2, compare gradient descent from x_0 = 1 with learning rates α = 0.1 and α = 1.1. Derive the stability condition.

**Steps.**

1. The gradient is f'(x) = 2x, so x_{k+1} = x_k - 2αx_k = (1 - 2α)x_k.
2. With α = 0.1 the multiplier is 0.8, giving 1, 0.8, 0.64 and 0.512.
3. With α = 1.1 the multiplier is -1.2, giving 1, -1.2, 1.44 and -1.728: the signs alternate and the magnitude grows.
4. Convergence requires |1 - 2α| < 1, which is 0 < α < 1.
5. At α = 1 the multiplier is -1, so the iterates cycle between 1 and -1 without approaching 0.

**Answer.** α = 0.1 gives 1, 0.8, 0.64, 0.512; α = 1.1 gives 1, -1.2, 1.44, -1.728 and diverges. Stability requires 0 < α < 1.

**Status.** PENDING

## 115. MATH-L5-05-01 #1 — proof/logic/foundations

**Prompt.** Show that a_n = (2n + 3)/(n + 1) converges to 2, and find N for ε = 0.01.

**Steps.**

1. Rewrite the fraction: (2n + 3)/(n + 1) = 2 + 1/(n + 1).
2. The distance to the proposed limit is |a_n - 2| = 1/(n + 1).
3. For a general ε > 0, require 1/(n + 1) < ε, which is n > 1/ε - 1. For ε = 0.01, this is n > 99, so N = 100 works.
4. For every n ≥ 100, |a_n - 2| = 1/(n + 1) ≤ 1/101 ≈ 0.009901 < 0.01.
5. The sequence decreases to 2 from above. The candidate limit was known, so this direct ε–N proof does not invoke completeness; completeness would be needed to prove existence if only monotonicity and a bound were known.

**Answer.** a_n = 2 + 1/(n + 1), so the limit is 2. For ε = 0.01, N = 100 suffices because 1/(n + 1) ≤ 1/101 < 0.01 for all n ≥ 100.

**Status.** PENDING

## 116. MATH-L5-05-01 #2 — algebra/functions

**Prompt.** Show that A = {q ∈ Q : q > 0 and q² < 2} is nonempty and bounded above in Q, but has no least upper bound in Q.

**Steps.**

1. The set is nonempty because 1 ∈ A, and it is bounded above in Q because 2 is an upper bound. Any rational upper bound u satisfies u ≥ 1 > 0.
2. If u² < 2, choose a rational δ > 0 with δ < min(1, (2 - u²)/(2u + 1)). Then (u + δ)² = u² + 2uδ + δ² < u² + (2u + 1)δ < 2, so u + δ ∈ A and u was not an upper bound.
3. If u² = 2, write u = a/b in lowest terms. Then a² = 2b², so a is even; writing a = 2c gives 2c² = b², so b is even too, contradicting lowest terms. Thus no rational u has u² = 2.
4. Therefore every rational upper bound has u² > 2. Choose a rational δ with 0 < δ < min(u, (u² - 2)/(2u)) and set v = u - δ. Then v is a positive rational and v² = u² - 2uδ + δ² > u² - 2uδ > 2, so v is still an upper bound for A, but v < u.
5. Every rational upper bound can therefore be lowered to another rational upper bound. No rational least upper bound exists. The increasing decimal truncations 1.4, 1.41, 1.414, ... show the same gap in sequence form.

**Answer.** A is nonempty and bounded above by 2 in Q, but every rational upper bound can be improved; the missing boundary is √2, which is not rational. Hence A has no least upper bound in Q.

**Status.** PENDING

## 117. MATH-L5-05-01 #3 — proof/logic/foundations

**Prompt.** Prove that every Cauchy sequence of real numbers converges, using boundedness and the Bolzano–Weierstrass theorem.

**Steps.**

1. Let (a_n) be Cauchy. Apply the Cauchy condition with ε = 1 to obtain N such that |a_m - a_n| < 1 for all m, n ≥ N. All terms from index N onward lie in [a_N - 1, a_N + 1], and the finitely many earlier terms can be enclosed too, so the whole sequence is bounded.
2. By the Bolzano–Weierstrass theorem, a bounded sequence has a convergent subsequence. Write a_{n_k} → L for some subsequence.
3. Let ε > 0. The Cauchy condition gives N such that |a_m - a_n| < ε for all m, n ≥ N. Choose k large enough that n_k ≥ N and |a_{n_k} - L| < ε.
4. For any n ≥ N, the triangle inequality gives |a_n - L| ≤ |a_n - a_{n_k}| + |a_{n_k} - L| < 2ε.
5. Since ε was arbitrary, a_n → L. Completeness enters through Bolzano–Weierstrass, which supplies the convergent subsequence; without completeness a Cauchy sequence can fail to have a limit.

**Answer.** A Cauchy sequence is bounded, so Bolzano–Weierstrass gives a subsequence converging to some L. The Cauchy condition then forces the whole sequence to converge to L, since terms far out are close to one another and to the subsequential limit.

**Status.** PENDING

## 118. MATH-L5-05-01 #4 — proof/logic/foundations

**Prompt.** Let a_n = (-1)^n(1 + 1/n). Show that it is bounded, find its subsequential limits, and prove that it is not Cauchy.

**Steps.**

1. Since |(-1)^n| = 1 and 1 + 1/n ≤ 2, the sequence is bounded: |a_n| ≤ 2 for every n.
2. For even n = 2k, a_{2k} = 1 + 1/(2k), which tends to 1. For odd n = 2k - 1, a_{2k-1} = -(1 + 1/(2k - 1)), which tends to -1.
3. The even and odd subsequences have different limits, so the full sequence cannot converge: a convergent sequence has every subsequence converging to the same limit.
4. Consecutive terms alternate in sign and have magnitude near 1. For n = 2k, |a_{n+1} - a_n| = 2 + 1/(2k) + 1/(2k + 1) > 2; the odd case is symmetric.
5. With ε = 1, no index N can make all later pairs within 1 of one another, so the sequence is not Cauchy. It is bounded, but boundedness alone does not imply convergence.

**Answer.** The sequence is bounded by 2, with even subsequence tending to 1 and odd subsequence tending to -1. It does not converge, and it is not Cauchy because consecutive terms differ by more than 2.

**Status.** PENDING

## 119. MATH-L5-05-02 #1 — proof/logic/foundations

**Prompt.** Show that (Z/6Z, +) is an abelian group. Give its identity and the inverse of every element.

**Steps.**

1. The elements are the residue classes 0, 1, 2, 3, 4, 5, with addition performed modulo 6. The sum of two classes is again one of these six classes, so the operation is closed.
2. Addition modulo 6 is associative because it is inherited from integer addition: (a + b) + c and a + (b + c) differ by a multiple of 6. It is also commutative.
3. The class 0 is an identity because a + 0 ≡ a (mod 6) for every a.
4. Each class has an inverse: 0 is its own inverse, and 1 ↔ 5, 2 ↔ 4, 3 ↔ 3, because each pair sums to 6 ≡ 0.
5. Closure, associativity, identity, inverses and commutativity all hold, so (Z/6Z, +) is an abelian group.

**Answer.** (Z/6Z, +) is an abelian group with identity 0. The inverses of 0,1,2,3,4,5 are 0,5,4,3,2,1 respectively.

**Status.** PENDING

## 120. MATH-L5-05-02 #3 — proof/logic/foundations

**Prompt.** Verify that Q is a field by checking the field axioms and the inverse of a nonzero rational.

**Steps.**

1. Under addition, Q is an abelian group: 0 is the identity, and the inverse of a/b is -a/b. Addition is associative and commutative.
2. Multiplication of rationals is associative and commutative, with identity 1. It distributes over addition, so Q is a commutative ring with identity.
3. If a/b is nonzero, then a ≠ 0 and b ≠ 0. Its reciprocal b/a is rational, and (a/b)(b/a) = 1, so every nonzero element has a multiplicative inverse.
4. The identities 0 and 1 are distinct. Also, if (a/b)(c/d) = 0, then ac = 0; since a and c are nonzero, this is impossible, so Q has no zero divisors.
5. All field axioms hold, so Q is a field.

**Answer.** Q is a commutative ring with 1 ≠ 0 in which every nonzero a/b has inverse b/a. Therefore Q is a field.

**Status.** PENDING

## 121. MATH-L5-05-03 #1 — number/arithmetic

**Prompt.** Use the Euclidean algorithm to find gcd(252, 105), then express it as an integer combination of 252 and 105.

**Steps.**

1. Divide 252 by 105: 252 = 2·105 + 42.
2. Divide 105 by 42: 105 = 2·42 + 21.
3. Divide 42 by 21: 42 = 2·21 + 0. The last nonzero remainder is 21, so gcd(252, 105) = 21.
4. Back-substitute: 21 = 105 - 2·42, and 42 = 252 - 2·105.
5. Therefore 21 = 105 - 2(252 - 2·105) = 5·105 - 2·252. This is a Bézout identity.

**Answer.** gcd(252, 105) = 21 = 5·105 - 2·252.

**Status.** PENDING

## 122. MATH-L5-05-03 #2 — matrix/complex/discrete

**Prompt.** Find the inverse of 17 modulo 101, and verify it by direct multiplication.

**Steps.**

1. Run the Euclidean algorithm: 101 = 5·17 + 16, then 17 = 1·16 + 1.
2. Back-substitute: 1 = 17 - 16 = 17 - (101 - 5·17) = 6·17 - 101.
3. The coefficient of 17 is 6, so 6·17 ≡ 1 (mod 101). Check directly: 6·17 = 102 = 101 + 1.
4. The inverse is unique modulo 101, so 17^{-1} ≡ 6 (mod 101).
5. An inverse exists because gcd(17, 101) = 1; if the gcd were larger than 1, the equation 17x ≡ 1 would have no solution.

**Answer.** 17^{-1} ≡ 6 (mod 101), verified by 17·6 = 102 ≡ 1 (mod 101).

**Status.** PENDING

## 123. MATH-L5-06-01 #1 — proof/logic/foundations

**Prompt.** Test f(z) = z² and g(z) = z̄ for analyticity using the Cauchy–Riemann equations.

**Steps.**

1. For f(x + iy) = z², expand: (x + iy)² = (x² - y²) + i(2xy). Thus u = x² - y² and v = 2xy.
2. Compute the partials: u_x = 2x, u_y = -2y, v_x = 2y and v_y = 2x. Then u_x = v_y and u_y = -v_x for every point, so f is entire.
3. The derivative is f'(z) = 2z, consistent with the complex power rule.
4. For g(x + iy) = z̄ = x - iy, u = x and v = -y, so u_x = 1, u_y = 0, v_x = 0 and v_y = -1.
5. The equation u_x = v_y would require 1 = -1, so the Cauchy–Riemann equations fail everywhere. Thus g is real differentiable but not complex differentiable anywhere, hence not analytic.

**Answer.** z² is entire with derivative 2z. z̄ fails the Cauchy–Riemann equations everywhere, so it is not analytic.

**Status.** PENDING

## 124. MATH-L5-06-01 #2 — matrix/complex/discrete

**Prompt.** Evaluate ∮_{|z|=1} (z + 2)/z dz with positive orientation.

**Steps.**

1. Split the integrand: (z + 2)/z = 1 + 2/z. The constant 1 has zero integral around any closed contour.
2. The remaining term has a simple pole at z = 0. Its residue is the coefficient of 1/z, namely 2, or lim_{z→0} z·(2/z) = 2.
3. By the residue theorem, the integral is 2πi times the enclosed residue: 2πi·2 = 4πi.
4. A direct parameterization z = e^{iθ} gives the same result: the constant term integrates to zero and the 2/z term contributes 4πi.
5. The contour is the unit circle, z = 0 lies inside it, and the orientation is positive, so no sign adjustment is needed.

**Answer.** The integral is 4πi; the only enclosed residue is 2 at z = 0.

**Status.** PENDING

## 125. MATH-L5-06-01 #3 — matrix/complex/discrete

**Prompt.** Evaluate ∮_{|z|=2} e^z/(z - 1)² dz with positive orientation.

**Steps.**

1. The integrand is analytic except at z = 1, which is a pole of order 2 and lies inside |z| = 2.
2. For a pole of order m = 2, the residue is the derivative of (z - 1)² f(z) at z = 1: Res(f,1) = lim_{z→1} d/dz [e^z].
3. The derivative of e^z is e^z, so the residue is e.
4. The residue theorem gives ∮ f(z) dz = 2πi·e.
5. The factor (z - 1)² is fully removed before differentiating; differentiating e^z/(z - 1)² directly would be incorrect.

**Answer.** The pole has order 2 and residue e, so the integral is 2πie.

**Status.** PENDING

## 126. MATH-L5-06-01 #4 — matrix/complex/discrete

**Prompt.** Evaluate I = ∫_0^{2π} dθ/(2 + cos θ) using a contour integral.

**Steps.**

1. Set z = e^{iθ}. Then cos θ = (z + z^{-1})/2, dθ = dz/(iz), and the unit circle is traversed counterclockwise.
2. Substitute: 2 + cos θ = (z² + 4z + 1)/(2z), so the integrand becomes 2/[i(z² + 4z + 1)] dz.
3. Factor z² + 4z + 1 = (z + 2 - √3)(z + 2 + √3). Only z = -2 + √3 lies inside the unit circle; the other root is about -3.732.
4. For the simple pole at z0 = -2 + √3, the residue is 1/(2z0 + 4) = 1/(2√3).
5. Therefore I = (2/i)·2πi·(1/(2√3)) = 2π/√3. The factor 2/i came from the substitution, not from the residue theorem.

**Answer.** I = 2π/√3. Only the pole -2 + √3 lies inside the unit circle.

**Status.** PENDING

## 127. MATH-L5-06-02 #4 — proof/logic/foundations

**Prompt.** For a binary Hamming(7,4) code on a BSC with p = 0.1, compute the rate, state its distance guarantees, and estimate its block error probability under nearest-codeword decoding.

**Steps.**

1. The code carries 4 data bits in a block of 7, so its rate is 4/7 ≈ 0.571 bits per channel use.
2. Its minimum Hamming distance is 3. It can correct floor((3 - 1)/2) = 1 error, or detect up to 2 errors if used only as a detector. The standard single-error decoder can mis-correct a double error.
3. The decoder returns the original codeword only when 0 or 1 of the 7 bits flip. That probability is (0.9)^7 + 7(0.1)(0.9)^6 = 0.4782969 + 0.3720087 = 0.8503056.
4. The block error probability is therefore about 1 - 0.8503056 = 0.1496944, or 14.97%.
5. The rate 4/7 ≈ 0.571 exceeds the channel capacity 0.531 at p = 0.1. The noisy-channel coding theorem therefore says this rate cannot support arbitrarily reliable communication at this crossover, so the large observed error is not a contradiction.

**Answer.** Rate 4/7, minimum distance 3, and block error probability about 0.1497 under single-error decoding. The rate is above capacity 0.531 for p = 0.1, so this code cannot be asymptotically reliable there.

**Status.** PENDING

## 128. MATH-L5-06-03 #3 — calculus/analysis

**Prompt.** At the baseline a = 10, b = 2 and x = 8, suppose independent uncertainties are σ_a = 0.5 and σ_b = 0.2. Estimate the standard uncertainty in y by first-order propagation.

**Steps.**

1. Use the local derivatives from the baseline: ∂y/∂a = 0.8 and ∂y/∂b = -0.8.
2. For independent inputs, the first-order variance is σ_y^2 ≈ (∂y/∂a)^2 σ_a^2 + (∂y/∂b)^2 σ_b^2.
3. Substitute: (0.8)^2(0.5)^2 + (-0.8)^2(0.2)^2 = 0.64(0.25) + 0.64(0.04) = 0.16 + 0.0256 = 0.1856.
4. Therefore σ_y ≈ sqrt(0.1856) = 0.4308 output units. Relative to y = 8, this is about 5.39%.
5. The a uncertainty is 5% of a and the b uncertainty is 10% of b, but a still dominates the output uncertainty because its elasticity is five times larger in magnitude. Correlated errors would require covariance terms and could increase or decrease this estimate.

**Answer.** σ_y ≈ 0.431 output units, or about 5.39%. The result is local: it assumes small independent errors and a linear response near the baseline.

**Status.** PENDING

## 129. MATH-L5-07-01 #1 — calculus/analysis

**Prompt.** Compare the angle sums of a Euclidean triangle, a spherical octant and a hyperbolic equilateral triangle with angles π/4.

**Steps.**

1. In Euclidean geometry, a triangle has angle sum π. For example, the 3-4-5 right triangle has one right angle and two acute angles summing to π/2. Its Gaussian curvature is zero.
2. On the unit sphere, take the triangle with vertices e1, e2 and e3. Its sides are quarter great circles of length π/2, and every interior angle is π/2, so the sum is 3π/2.
3. The positive difference from π is the angular excess: 3π/2 - π = π/2. The triangle is one eighth of the sphere, so its area is 4π/8 = π/2, matching K·area = 1·π/2.
4. A hyperbolic equilateral triangle with each angle π/4 has sum 3π/4, which is less than π. Its defect is π - 3π/4 = π/4.
5. For unit negative curvature, the area is the defect divided by the curvature magnitude: π/4. The sign of the curvature decides whether the angle sum rises above or falls below the Euclidean value.

**Answer.** Euclidean sum π, spherical octant sum 3π/2 with excess and area π/2, hyperbolic sum 3π/4 with defect and area π/4.

**Status.** PENDING

## 130. MATH-L5-07-01 #2 — calculus/analysis

**Prompt.** Verify Gauss–Bonnet for the octant triangle on a unit sphere and then for the same angular triangle on a sphere of radius 2.

**Steps.**

1. On the unit sphere, K = 1. The octant has three right angles, so the excess is π/2 and its area is one eighth of 4π, namely π/2.
2. Gauss–Bonnet for a geodesic triangle gives A + B + C - π = ∫ K dA. Here both sides equal π/2, so the identity holds.
3. On a sphere of radius R, Gaussian curvature is 1/R². For R = 2, K = 1/4, while the angles and excess remain π/2 because scaling does not change angles.
4. The area must therefore be excess divided by K: (π/2)/(1/4) = 2π. The octant of a radius-2 sphere has area (1/8)(16π) = 2π.
5. Check the product: K·area = (1/4)(2π) = π/2, equal to the excess. The same angles on a larger sphere enclose more area because curvature is weaker.

**Answer.** Unit sphere: K = 1, area = π/2. Radius-2 sphere: K = 1/4, area = 2π. In both cases K·area equals the angular excess π/2.

**Status.** PENDING

## 131. MATH-L5-07-01 #3 — calculus/analysis

**Prompt.** On the unit sphere, a triangle has sides a = π/3 and b = π/4 with included angle C = π/2. Find the third side c using the spherical law of cosines and compare it with the Euclidean result for the same side lengths.

**Steps.**

1. The spherical law of cosines is cos c = cos a cos b + sin a sin b cos C.
2. Since C = π/2, cos C = 0, so the sine product term vanishes. Thus cos c = cos(π/3)cos(π/4).
3. Substitute the exact values: cos c = (1/2)(√2/2) = √2/4 ≈ 0.353553.
4. Therefore c = arccos(√2/4) ≈ 1.20943 radians. The sides are measured as arc lengths on the unit sphere.
5. The Euclidean hypotenuse with the same numeric side lengths would be sqrt((π/3)^2 + (π/4)^2) ≈ 1.30900. Positive curvature makes this spherical geodesic shorter, and the triangle's angle sum is greater than π.

**Answer.** c = arccos(√2/4) ≈ 1.2094, compared with the Euclidean value ≈ 1.3090. The shorter geodesic is a curvature effect, not a change in the angle labels.

**Status.** PENDING

## 132. MATH-L5-07-01 #4 — calculus/analysis

**Prompt.** In hyperbolic geometry with curvature -1, an equilateral triangle has angles π/4. Find its defect and area, and contrast its parallel behaviour with the Euclidean and spherical cases.

**Steps.**

1. The angle sum is 3(π/4) = 3π/4. Since this is less than π, the triangle has a positive angular defect π - 3π/4 = π/4.
2. For constant curvature K = -1, Gauss–Bonnet gives angle sum - π = K·area, so -π/4 = -area. Hence the area is π/4.
3. The side length can be recovered from the hyperbolic law of cosines. For an equilateral triangle of side s, cosh s = cosh²s - sinh²s cos(π/4), whose nondegenerate solution is cosh s = 1 + √2, so s = arcosh(1 + √2) ≈ 1.529.
4. Through a point not on a hyperbolic geodesic there are infinitely many geodesics that do not meet the original geodesic. In the Euclidean plane there is exactly one parallel; on the sphere no two great circles are parallel, because every pair meets.
5. A flat drawing cannot preserve all hyperbolic distances. The Poincaré disk is a model: it preserves angles but distorts lengths, so a correct diagram must be read through the model's metric, not with an ordinary ruler.

**Answer.** Defect π/4, area π/4, side length arcosh(1 + √2) ≈ 1.529. Euclidean geometry has one parallel, spherical geometry none, and hyperbolic geometry infinitely many.

**Status.** PENDING

## 133. MATH-L5-07-02 #1 — proof/logic/foundations

**Prompt.** Use a cell decomposition to compute the Euler characteristic of a sphere and a torus, then prove they are not homeomorphic.

**Steps.**

1. Model the sphere as the surface of a cube. It has V = 8 vertices, E = 12 edges and F = 6 faces, so χ = V - E + F = 8 - 12 + 6 = 2.
2. Model the torus as a 3 by 3 grid with opposite sides identified. It has V = 9 vertices, E = 18 edges and F = 9 faces, so χ = 9 - 18 + 9 = 0.
3. Euler characteristic is a topological invariant: any two finite cell decompositions of the same surface give the same value, and a homeomorphism preserves it.
4. Suppose a homeomorphism from the sphere to the torus existed. It would have to preserve χ, but 2 ≠ 0, a contradiction.
5. Therefore no homeomorphism exists. The differing number is a proof, not a picture: it survives every allowed continuous deformation.

**Answer.** The sphere has χ = 2 and the torus has χ = 0. Since Euler characteristic is a homeomorphism invariant, the surfaces are not homeomorphic.

**Status.** PENDING

## 134. MATH-L5-07-02 #4 — proof/logic/foundations

**Prompt.** Show that f: [0,1) → S¹, f(t) = e^{2πit}, is a continuous bijection but not a homeomorphism.

**Steps.**

1. The map is continuous because sine and cosine are continuous. It is onto the unit circle, and on the half-open interval of length 1 it is injective: distinct parameters give distinct angles modulo 2π.
2. The interval [0,1) is not compact. The sequence t_n = 1 - 1/n lies in it, but its only possible limit is 1, which is not in the domain.
3. The circle S¹ is compact: it is closed and bounded in R².
4. A homeomorphism preserves compactness. If f were a homeomorphism, [0,1) would be compact because S¹ is compact, which is false.
5. Equivalently, the inverse fails to be continuous at (1,0). Small open arcs around that point have preimages that are not open in [0,1). A continuous bijection alone does not guarantee a continuous inverse.

**Answer.** f is a continuous bijection, but [0,1) is not compact while S¹ is. A homeomorphism would preserve compactness, so f is not a homeomorphism.

**Status.** PENDING

## 135. MATH-L5-07-03 #3 — calculus/analysis

**Prompt.** For a torus with major radius R = 3 and minor radius r = 1, compute K at the outer equator, inner equator and top circle. Explain the signs and the Gauss–Bonnet integral.

**Steps.**

1. Parametrize the torus by x = (R + r cos v)cos u, y = (R + r cos v)sin u and z = r sin v. Its Gaussian curvature is K = cos v/[r(R + r cos v)].
2. At the outer equator v = 0, K = 1/[1(3 + 1)] = 1/4. Both principal curvatures have the same sign there, so the surface is locally bowl-like.
3. At the inner equator v = π, K = -1/[1(3 - 1)] = -1/2. The principal curvatures have opposite signs, so the surface is saddle-like.
4. At the top circle v = π/2, cos v = 0, so K = 0. One principal curvature vanishes and the surface is locally flat in that direction.
5. A torus has χ = 0. Gauss–Bonnet requires ∫K dA = 2πχ = 0. The positive curvature on the outside cancels the negative curvature on the inside, which is consistent with the pointwise signs.

**Answer.** K = 1/4 outside, -1/2 inside and 0 on the top circle. The total curvature integral is 0 because χ = 0.

**Status.** PENDING

## 136. MATH-L5-07-03 #4 — algebra/functions

**Prompt.** Use the Theorema Egregium to explain why no flat map of a sphere of radius 6371 km can preserve all distances, even locally.

**Steps.**

1. A local isometry preserves the metric and therefore preserves Gaussian curvature at every point.
2. A sphere of radius R = 6371 km has K = 1/R² ≈ 2.46 × 10^-8 km^-2 everywhere. The plane has K = 0 everywhere.
3. If a flat map preserved all distances on a patch, that patch would be locally isometric to the plane, forcing its Gaussian curvature to be 0. It is not.
4. Therefore every flat map must distort distance somewhere. A projection may preserve angles (conformal), preserve area, or keep selected curves straight, but it cannot preserve all three metric properties at once.
5. The theorem is local: it rules out an isometry on any open patch, not merely a global map. A globe avoids the obstruction only by remaining a sphere; flattening it necessarily stretches or tears the metric.

**Answer.** K is intrinsic and would have to be preserved by a local isometry. The sphere has K ≈ 2.46 × 10^-8 km^-2 while the plane has K = 0, so a distance-preserving flat map is impossible.

**Status.** PENDING

## 137. MATH-L5-08-01 #1 — proof/logic/foundations

**Prompt.** Define a relation on the integers by a ~ b exactly when 3 divides a - b. Show that it is an equivalence relation and describe its classes.

**Steps.**

1. Reflexivity: 3 divides a - a = 0 for every integer a, so a ~ a.
2. Symmetry: if 3 divides a - b, then 3 divides -(a - b) = b - a, so b ~ a.
3. Transitivity: if 3 divides a - b and 3 divides b - c, then 3 divides their sum (a - b) + (b - c) = a - c, so a ~ c.
4. The class of 0 is all multiples of 3. The class of 1 is all integers congruent to 1 modulo 3, and the class of 2 is all integers congruent to 2 modulo 3.
5. Every integer belongs to exactly one of these three classes. The equivalence relation therefore partitions Z into [0], [1] and [2].

**Answer.** Congruence modulo 3 is reflexive, symmetric and transitive. Its three equivalence classes are the residue classes 0, 1 and 2 modulo 3, and they form a partition of Z.

**Status.** PENDING

## 138. MATH-L5-08-01 #2 — proof/logic/foundations

**Prompt.** Compare f: N → N, f(n) = n + 1; g: Z → Z, g(n) = n + 3; and h: R → [0, ∞), h(x) = x². Classify each as injective, surjective or bijective.

**Steps.**

1. f(n) = n + 1 is injective: f(m) = f(n) implies m + 1 = n + 1, so m = n. It is not surjective because 0 has no preimage in N.
2. g(n) = n + 3 is injective by the same argument. For any m in Z, g(m - 3) = m, so it is surjective. Therefore g is bijective, with inverse g⁻¹(m) = m - 3.
3. h(x) = x² is not injective on R because h(2) = h(-2) = 4. It is surjective onto [0, ∞): every y ≥ 0 equals (√y)².
4. The three examples separate the properties: f is injective only, h is surjective only, and g is both. A bijection is exactly a function with a two-sided inverse.
5. Composition preserves injectivity and surjectivity separately: a composition of injections is injective, and a composition of surjections is surjective. A composition of bijections is bijective.

**Answer.** f is injective not surjective; g is bijective with inverse n ↦ n - 3; h is surjective not injective. A bijection has both properties and an inverse function.

**Status.** PENDING

## 139. MATH-L5-08-01 #3 — proof/logic/foundations

**Prompt.** Prove that the integers are countably infinite by constructing an explicit bijection from N to Z. Then explain why the even integers have the same cardinality as N.

**Steps.**

1. Define f(0) = 0. For n > 0, map even n to n/2 and odd n to -(n + 1)/2.
2. List the values: f(0)=0, f(1)=-1, f(2)=1, f(3)=-2, f(4)=2, f(5)=-3, and so on. Every integer appears exactly once.
3. Surjectivity: a nonnegative integer m is f(2m), and a negative integer -m is f(2m - 1) for m ≥ 1. Injectivity follows because the even and odd inputs produce nonnegative and negative outputs respectively, with strictly increasing magnitudes.
4. The map e: N → E, e(n) = 2n, is a bijection onto the even integers E. Thus a proper subset of N has the same cardinality as N.
5. This is not a contradiction for infinite sets. It is the defining feature of an infinite set in cardinal arithmetic: it can be put in bijection with a proper subset of itself, as the Hilbert hotel shift n ↦ n + 1 also shows.

**Answer.** f: N → Z with f(0)=0, f(2m)=m and f(2m-1)=-m is a bijection, so Z is countably infinite. The map n ↦ 2n is a bijection N → even integers, so the evens have the same cardinality as N.

**Status.** PENDING

## 140. MATH-L5-08-01 #4 — proof/logic/foundations

**Prompt.** Use Cantor's diagonal argument to prove that the open interval (0,1) is uncountable.

**Steps.**

1. Suppose, for contradiction, that every real in (0,1) can be listed as x₁, x₂, x₃, ... . Write xₙ as a decimal 0.dₙ₁dₙ₂dₙ₃... .
2. Construct y = 0.e₁e₂e₃... by choosing eₙ = 1 when dₙₙ ≠ 1 and eₙ = 2 when dₙₙ = 1.
3. For every n, the nth digit of y differs from the nth digit of xₙ, so y cannot equal xₙ. The digits 1 and 2 avoid the ambiguity between terminating decimals and expansions ending in 9s.
4. Thus y is a real number in (0,1) missing from the proposed list. No enumeration can contain every real in the interval, so (0,1) is uncountable.
5. The same cardinality argument extends to R: the map x ↦ tan(π(x - 1/2)) is a bijection from (0,1) onto R. A power set is also strictly larger than its base set, by the diagonal set {a ∈ A : a ∉ f(a)}.

**Answer.** (0,1) is uncountable: any list of decimals can be diagonalized to produce a number outside the list. The interval is in bijection with R, so R is uncountable as well.

**Status.** PENDING

## 141. MATH-L5-08-02 #1 — proof/logic/foundations

**Prompt.** Use a truth table to show that (P → Q) ↔ (¬P ∨ Q) is a tautology.

**Steps.**

1. List the four truth assignments for P and Q. Evaluate the conditional P → Q in each row.
2. The conditional is false only when P is true and Q is false: T→T = T, T→F = F, F→T = T, F→F = T.
3. Evaluate ¬P ∨ Q. When P is true, ¬P is false, so the disjunction has the value of Q; when P is false, ¬P is true, so the disjunction is true.
4. In every row, ¬P ∨ Q has the same value as P → Q. Therefore the biconditional (P → Q) ↔ (¬P ∨ Q) is true in all four rows.
5. A formula true under every truth assignment is a tautology. The equivalence also explains why the contrapositive ¬Q → ¬P is equivalent to P → Q, while the converse Q → P is not.

**Answer.** Both P → Q and ¬P ∨ Q have the values T, F, T, T across the four assignments. Their biconditional is true everywhere, so it is a tautology and the two formulas are logically equivalent.

**Status.** PENDING

## 142. MATH-L5-08-02 #2 — proof/logic/foundations

**Prompt.** Test the argument P → Q, Q, therefore P. If it is invalid, give a countermodel. Compare it with P → Q, ¬Q, therefore ¬P.

**Steps.**

1. Validity asks whether there is any interpretation in which all premises are true and the conclusion is false.
2. For the first argument, choose P false and Q true. Then P → Q is true because a false antecedent makes the conditional true; Q is true; but P is false.
3. This assignment makes both premises true and the conclusion false, so the argument is invalid. It commits the fallacy of affirming the consequent.
4. For the second argument, suppose the premises P → Q and ¬Q are true. If P were true, modus ponens would force Q to be true, contradicting ¬Q. Therefore P must be false, and ¬P follows.
5. The second form is modus tollens and is valid. The first form is not made valid by replacing the conditional with its converse; a single countermodel is enough to refute a universal validity claim.

**Answer.** P → Q, Q ⊢ P is invalid: P false, Q true makes the premises true and the conclusion false. P → Q, ¬Q ⊢ ¬P is valid by modus tollens.

**Status.** PENDING

## 143. MATH-L5-08-02 #3 — proof/logic/foundations

**Prompt.** Let the domain be people {a,b}, and let L(x,y) mean x loves y. Suppose L(a,b) and L(b,a) are true and all other pairs are false. Compare ∀x∃y L(x,y) with ∃y∀x L(x,y).

**Steps.**

1. For x = a, choose y = b; for x = b, choose y = a. Thus every person loves someone, so ∀x∃y L(x,y) is true.
2. For the second formula, check whether some fixed person is loved by everyone. If y = a, then b loves a, but a does not love a. If y = b, then a loves b, but b does not love b.
3. Therefore no single person is loved by everyone, and ∃y∀x L(x,y) is false in this model.
4. The first formula allows the witness y to depend on x; the second requires one witness y to work for every x. This is why quantifier order changes meaning.
5. Negating the first formula gives ¬∀x∃y L(x,y), which is equivalent to ∃x∀y ¬L(x,y): there is some person who loves nobody. Negation moves across a quantifier and flips it, while the inner negation applies to the predicate.

**Answer.** ∀x∃y L(x,y) is true; ∃y∀x L(x,y) is false. The first lets the loved person depend on the lover, while the second demands one person loved by everyone.

**Status.** PENDING

## 144. MATH-L5-08-02 #4 — proof/logic/foundations

**Prompt.** Formalise the two readings of “All that glitters is not gold” and explain why they are not equivalent.

**Steps.**

1. Let G(x) mean x glitters and A(x) mean x is gold. One reading is ∀x(G(x) → ¬A(x)): everything that glitters is not gold.
2. The other reading is ¬∀x(G(x) → A(x)): it is not the case that everything that glitters is gold.
3. The second is equivalent to ∃x(G(x) ∧ ¬A(x)): at least one glittering thing is not gold. It allows some glittering things to be gold.
4. The first is stronger: it says no glittering thing is gold. If the domain contains no glittering objects, the first is vacuously true, while the second is false because the universal claim it negates is vacuously true.
5. Natural language leaves the scope of “not” ambiguous. Formalisation forces a choice, and the two formulas have different truth conditions. The ambiguity is in the sentence, not in classical logic.

**Answer.** The readings are ∀x(G(x) → ¬A(x)) and ¬∀x(G(x) → A(x)), equivalent to ∃x(G(x) ∧ ¬A(x)). The first excludes all glittering gold; the second only denies that all glittering things are gold.

**Status.** PENDING

## 145. MATH-L5-08-03 #1 — proof/logic/foundations

**Prompt.** Trace the binary-successor machine from the lesson on inputs 101 and 111. Record the state, tape and head position at each step, and explain why the trace is a check on the transition table.

**Steps.**

1. Fix the alphabet as {0,1,␣}, the states as q0, q1 and qH, and cell 0 as the leftmost cell. In q0, reading 0 or 1 leaves the symbol unchanged and moves right; reading blank enters q1 and moves left. In q1, reading 1 writes 0 and moves left; reading 0 writes 1, moves right and enters qH; reading blank writes 1, moves right and enters qH. qH has no transitions.
2. For input 101, start with tape ␣101␣ and the head at cell 1. The q0 transitions visit cells 1, 2 and 3 and then read the blank at cell 4. The blank transition moves left to cell 3 and enters q1.
3. At cell 3, q1 reads 1, writes 0 and moves left to cell 2. At cell 2 it reads 0, writes 1, moves right to cell 3 and enters qH. The final tape is ␣110␣; the head is at cell 3. Since qH has no outgoing transition, the machine halts and the output is 110, which is 6 in binary.
4. For input 111, q0 scans to the blank at cell 4 and enters q1 at cell 3. q1 reads the three 1s in cells 3, 2 and 1, writing 0 each time and moving left. The tape becomes ␣000␣ with the head at the blank in cell 0. The blank transition writes 1 and moves right, entering qH, so the tape is 1000␣ and the output is 1000, which is 8 in binary.
5. Each row of the trace follows exactly one transition, so a reader can check the run without trusting a summary. The two inputs also test both the no-carry case and the full carry case. The trace does not prove that the machine adds one for every binary input; that requires an invariant or induction over the carry.

**Answer.** 101 ends in state qH with tape ␣110␣, and 111 ends with tape 1000␣. The first adds one without a carry; the second carries through every 1 and prepends a new leading 1. The step-by-step configurations are the evidence for those claims.

**Status.** PENDING

## 146. MATH-L5-08-03 #2 — proof/logic/foundations

**Prompt.** Prove that HALT = {⟨M,w⟩ : M halts on w} is undecidable by assuming a total decider and constructing a machine that contradicts it.

**Steps.**

1. Suppose H is a Turing machine that decides HALT. On every encoded pair ⟨M,w⟩ it halts and prints yes if M halts on w, and no if M does not halt on w. It is a total decider, not a simulator that might loop.
2. Construct a new machine D. On input ⟨M⟩, D runs H on ⟨M⟩ and ⟨M⟩. If H answers yes, D deliberately enters an infinite loop. If H answers no, D halts immediately. Every branch of D is determined by a halting H, so D is itself a well-defined machine.
3. Now run D on its own description ⟨D⟩. If D halts on ⟨D⟩, then H answered yes for that pair, so the construction of D says it loops. If D loops on ⟨D⟩, then H answered no, so the construction says it halts.
4. Both cases contradict the assumption that H gives the correct answer. There is no possible consistent value for H(⟨D⟩,⟨D⟩). Therefore no total decider for HALT exists.
5. The proof is diagonal. List machines as rows and inputs as columns; the diagonal entry is the behaviour of M on ⟨M⟩. D is designed to disagree with H at every diagonal entry, so H cannot represent the table completely. The argument does not rely on a shortage of time or memory.

**Answer.** Assume H decides HALT. Build D that loops when H says D halts and halts when H says D loops. Then D's behaviour on its own code contradicts H's answer in both cases, so HALT is undecidable.

**Status.** PENDING

## 147. MATH-L5-08-03 #3 — proof/logic/foundations

**Prompt.** Reduce HALT to HALTε = {⟨M⟩ : M halts on the empty input ε}. Write the reduction as a computable function and prove that it preserves both yes and no answers.

**Steps.**

1. Given an encoded pair ⟨M,w⟩, construct the description of a new machine M_w. On any input, M_w first erases its tape, writes the fixed string w, and then simulates M on w. The construction edits the finite description of M and hard-codes w; it does not run M while building M_w.
2. Define f(⟨M,w⟩) = ⟨M_w⟩. This is a computable function of the input string: a Turing machine can inspect the encoding, copy w into the new machine's table and produce the new description.
3. If M halts on w, M_w reaches the simulation and halts on ε, so f(⟨M,w⟩) belongs to HALTε. If M loops on w, M_w loops in the simulation on ε, so f(⟨M,w⟩) does not belong to HALTε.
4. Thus ⟨M,w⟩ ∈ HALT exactly when f(⟨M,w⟩) ∈ HALTε. Suppose a decider D existed for HALTε. Then D(f(⟨M,w⟩)) would decide HALT, contradicting the undecidability of HALT. Therefore HALTε is undecidable.
5. The wrapper M_w ignores its own input, which is why the empty input is enough. The reduction preserves both directions; showing only that halting M produces halting M_w would not rule out a decider that also accepts some non-halting cases.

**Answer.** Map ⟨M,w⟩ to the machine M_w that erases its input, writes w and simulates M. Then M_w halts on ε iff M halts on w, so HALT ≤_m HALTε. A decider for HALTε would decide HALT, hence HALTε is undecidable.

**Status.** PENDING

## 148. MATH-L5-08-03 #4 — proof/logic/foundations

**Prompt.** Explain how Gödel's first incompleteness theorem is proved with a diagonal sentence, and how the halting problem gives a complementary route to the same boundary. State the hypotheses carefully.

**Steps.**

1. Encode symbols, formulas and finite proofs as natural numbers. For an effectively axiomatized theory F with enough arithmetic, the predicate Prf_F(p, ⌜φ⌝), meaning that p codes a proof of φ, is primitive recursive and therefore mechanically checkable. Define Prov_F(x) as ∃p Prf_F(p,x).
2. The diagonal lemma produces a sentence G such that F proves G ↔ ¬Prov_F(⌜G⌝). Informally, G says that G is not provable in F. This is self-reference through an arithmetical code, not a paradox in English.
3. Assume F is consistent and proves G. Then some p codes a proof of G, so F proves Prf_F(p, ⌜G⌝) and hence proves Prov_F(⌜G⌝). The equivalence then makes F prove ¬G, contradicting consistency. Therefore F does not prove G.
4. Because G asserts precisely that it is not provable, and we have shown that no proof exists, G is true in the standard model. If F is Σ1-sound, it cannot prove ¬G either, so G is independent. The second incompleteness theorem says a consistent F of this kind cannot prove its own consistency.
5. For the halting route, suppose F is also complete and sound. To decide whether M halts on w, enumerate proofs until one proves the halting statement or its negation. Completeness guarantees that one appears; effectiveness makes the search mechanical; soundness makes the result correct. That would decide HALT, so no such F exists. The diagonal lemma is sharper because it produces a specific true unprovable sentence, while the halting argument rules out a complete sound effective theory.

**Answer.** A consistent effectively axiomatized theory F containing enough arithmetic has a Gödel sentence G that says it is unprovable and is itself unprovable; it is true in the standard model, and independent if F is Σ1-sound. A complete sound effective F would decide HALT by proof search, which is impossible. Consistency alone gives unprovability of G; Σ1-soundness is needed for independence in this formulation.

**Status.** PENDING

## 149. MATH-L5-09-01 #2 — calculus/analysis

**Prompt.** Solve πP = π for the weather chain, normalize the result, and verify it by substitution. Then check whether the chain satisfies detailed balance.

**Steps.**

1. Write π = (s,c,r). The three fixed-point equations are 0.4s - 0.2c - 0.1r = 0, -0.3s + 0.5c - 0.4r = 0 and -0.1s - 0.3c + 0.5r = 0. They are dependent because P is stochastic, so two equations plus normalization are enough.
2. From the first equation, r = 4s - 2c. From the third, r = 0.2s + 0.6c. Equating gives 3.8s = 2.6c, so c = 19s/13. Substituting back gives r = 14s/13. Thus the ratio is s:c:r = 13:19:14.
3. Normalize: 13 + 19 + 14 = 46, so π = (13/46,19/46,14/46). In decimals this is approximately (0.28261,0.41304,0.30435), and the entries sum to 1.
4. Substitute into each column. For sunny: 0.6(13/46) + 0.2(19/46) + 0.1(14/46) = (7.8 + 3.8 + 1.4)/46 = 13/46. Cloudy: (3.9 + 9.5 + 5.6)/46 = 19/46. Rainy: (1.3 + 5.7 + 7.0)/46 = 14/46.
5. Detailed balance would require π_S P_SC = π_C P_CS. But (13/46)(0.3) = 3.9/46, while (19/46)(0.2) = 3.8/46. The inequality shows the chain is not reversible, even though π is stationary. Detailed balance is sufficient, not necessary.

**Answer.** π = (13/46,19/46,14/46) ≈ (0.28261,0.41304,0.30435). Substitution into each column returns the same vector. Detailed balance fails because 3.9/46 ≠ 3.8/46, so stationarity does not imply reversibility.

**Status.** PENDING

## 150. MATH-L5-09-01 #3 — calculus/analysis

**Prompt.** Show why a stationary distribution need not be a limiting distribution. Use a periodic chain and a reducible chain, and state which theorem hypotheses each one violates.

**Steps.**

1. For the deterministic three-cycle Q with rows (0,1,0), (0,0,1) and (1,0,0), the uniform vector u = (1/3,1/3,1/3) satisfies uQ = u because multiplication rotates the coordinates. Thus u is stationary.
2. Start at (1,0,0). After one step the law is (0,1,0), after two it is (0,0,1), and after three it is (1,0,0). The sequence of laws repeats with period 3 and has no limit, even though the stationary vector exists. The chain is irreducible but not aperiodic.
3. For the reducible chain R = [[1/2,1/2,0],[1/2,1/2,0],[0,0,1]], a chain starting in state 0 moves to the mixture (1/2,1/2,0) and stays there; a chain starting in state 2 stays at (0,0,1). Both are stationary, and every convex combination (1-t)(1/2,1/2,0) + t(0,0,1) is stationary as well.
4. The two examples violate different hypotheses. Q has a unique stationary distribution and is irreducible, but period 3 prevents convergence. R is aperiodic but reducible, so it has multiple stationary distributions and the long-run law depends on the starting class.
5. The finite ergodic theorem requires both irreducibility and aperiodicity. Under those assumptions the stationary distribution is unique and is the limit from every initial law. Neither conclusion follows from πP = π alone.

**Answer.** The three-cycle has uniform stationary law but its distributions cycle forever, so it has no limit; it is irreducible but periodic. The reducible chain has a continuum of stationary laws and different starting classes settle on different ones. Irreducibility gives uniqueness of the stationary law; aperiodicity is needed for convergence.

**Status.** PENDING

## 151. MATH-L5-09-01 #4 — proof/logic/foundations

**Prompt.** Explain how to use a seeded simulation to check the weather chain, report an uncertainty interval, and state what the simulation does and does not establish.

**Steps.**

1. Simulate the chain from a chosen starting state by drawing the next state from the row of P corresponding to the current state. Discard a burn-in, then record the occupation counts. Repeat the run in independent batches so that the batch means can supply a standard error.
2. A concrete run with seed 2026 used 40 batches of 2,000 steps after a 500-step burn-in, starting at S. The average batch means were (0.28284,0.41599,0.30118). The standard errors across batches were (0.00267,0.00154,0.00226), giving approximate 95% intervals (0.2776,0.2881), (0.4130,0.4190) and (0.2967,0.3056).
3. The exact stationary distribution is (0.28261,0.41304,0.30435). All three intervals contain their exact values, so the simulation agrees with the algebra at the reported precision.
4. Do not treat a naive binomial interval from one long run as valid: successive states are dependent, so the effective sample size is smaller than the number of steps. Batch means reduce the problem, but the batches are not perfectly independent and the interval remains approximate.
5. The simulation checks the implementation and gives an empirical order-of-magnitude confirmation. It does not prove irreducibility, aperiodicity or convergence, and it does not validate the Markov assumption against real weather data. Those require structural arguments and model diagnostics.

**Answer.** Simulate independent batches, discard a burn-in, and report the mean and standard error across batches. The seeded run supports the exact stationary vector within approximate 95% intervals, but it is evidence about the implementation, not a proof of the convergence theorem or the model assumptions.

**Status.** PENDING

## 152. MATH-L5-09-02 #2 — applied/numerical/probability

**Prompt.** Show that S_n is a martingale and that S_n² − n is a martingale. Then explain why S_n/√n is not a martingale when n changes, while S_k/√N is a martingale in k for fixed N.

**Steps.**

1. Let F_n record the first n increments, and let X_{n+1} be the next independent ±1 increment. Then E[X_{n+1} | F_n] = 0 and E[X_{n+1}² | F_n] = 1. Also E[S_{n+1} | F_n] = S_n + E[X_{n+1} | F_n] = S_n, so S_n is a martingale.
2. For the square, expand: E[S_{n+1}² | F_n] = S_n² + 2S_nE[X_{n+1} | F_n] + E[X_{n+1}² | F_n] = S_n² + 1. Therefore E[S_{n+1}² − (n+1) | F_n] = S_n² + 1 − n − 1 = S_n² − n, so the compensated square is a martingale.
3. The exponential is also a martingale: E[e^{θS_{n+1}} | F_n] = e^{θS_n}E[e^{θX}] = e^{θS_n}cosh θ, so dividing by (cosh θ)^{n+1} leaves the current value e^{θS_n}/(cosh θ)^n.
4. Now consider S_n/√n. Its conditional expectation is E[S_{n+1}/√(n+1) | F_n] = S_n/√(n+1), which is not S_n/√n unless S_n = 0. Changing the denominator with n destroys the martingale identity, even though the normalization makes the variance stable.
5. For a fixed horizon N, set k = 0,...,N and look at S_k/√N. The denominator is constant in k, so E[S_{k+1}/√N | F_k] = S_k/√N. This is the martingale used in the path scaling S_{⌊Nt⌋}/√N that converges to Brownian motion.

**Answer.** S_n and S_n² − n are martingales, as is e^{θS_n}/(cosh θ)^n. S_n/√n is not a martingale in n because its conditional mean is S_n/√(n+1). For fixed N, S_k/√N is a martingale in k, which is the normalization used in the Brownian scaling limit.

**Status.** PENDING

## 153. MATH-L5-09-02 #4 — applied/numerical/probability

**Prompt.** Use the symmetric walk to show why optional stopping can fail. Explain the role of recurrence and the missing uniform-integrability condition.

**Steps.**

1. Let τ be the first n at which S_n = 1. For the one-dimensional symmetric walk, P(τ < ∞) = 1: the walk reaches 1 with probability 1. Nevertheless E[τ] = ∞, so the expected wait is infinite.
2. The walk S_n is a martingale with S_0 = 0, and S_τ = 1 on the event that τ is finite, which has probability 1. If optional stopping were valid, it would imply E[S_τ] = E[S_0] = 0, contradicting E[S_τ] = 1.
3. The optional stopping theorem requires conditions such as a bounded stopping time or uniform integrability of the stopped martingale. Here τ is unbounded, and the stopped process is not uniformly integrable; it can go arbitrarily negative before eventually reaching 1.
4. Recurrence says the walk returns to a state with probability 1, not that it returns in finite expected time. The distinction is why “it must come back” is compatible with “the expected wait is infinite.” A simulation that stops at the first hit shows the event happens often, but averaging finite stopping times cannot reveal an infinite expectation.
5. The same caution applies to Brownian hitting times and to stopping rules in finance or gambling. Before replacing a conditional expectation by a fixed value at a random time, state and verify the boundedness or integrability hypothesis.

**Answer.** The first hitting time of 1 is finite almost surely but has infinite expectation. Since S_τ = 1 while E[S_0] = 0, optional stopping would give a contradiction. The theorem fails because τ is unbounded and the stopped martingale is not uniformly integrable. Recurrence almost surely does not imply finite expected return time.

**Status.** PENDING

## 154. MATH-L5-09-03 #1 — applied/numerical/probability

**Prompt.** Compute the entropy of the source with probabilities (1/2,1/4,1/8,1/8), build a binary prefix code and compare its expected length with the entropy.

**Steps.**

1. Compute each self-information: -log2(1/2) = 1, -log2(1/4) = 2, and -log2(1/8) = 3 bits. Weight by the probabilities: H = (1/2)(1) + (1/4)(2) + (1/8)(3) + (1/8)(3) = 0.5 + 0.5 + 0.375 + 0.375 = 1.75 bits.
2. Build the tree by merging the two least probable symbols C and D at 1/8 each, then merging their node at 1/4 with B, then merging that node at 1/2 with A. This gives A=0, B=10, C=110 and D=111.
3. The code is prefix-free: A is the only word starting with 0, B is the only word starting with 10, and C and D diverge after 11. Kraft's sum is 1/2 + 1/4 + 1/8 + 1/8 = 1, so the tree uses every available branch.
4. The expected length is L = (1/2)(1) + (1/4)(2) + (1/8)(3) + (1/8)(3) = 1.75 bits, exactly equal to H. This equality happens because each probability is a negative power of two, so every ideal length -log2 p_i is an integer.
5. If the probabilities were not dyadic, the same tree construction would generally give L strictly above H. The source coding theorem guarantees H ≤ L < H+1 for an optimal binary prefix code, not equality in every case.

**Answer.** H = 1.75 bits. The code A=0, B=10, C=110, D=111 has lengths 1,2,3,3 and expected length L = 1.75, meeting the entropy bound. Kraft's sum is 1, so the prefix tree is complete.

**Status.** PENDING

## 155. MATH-L5-09-03 #4 — calculus/analysis

**Prompt.** For a binary symmetric channel with crossover probability q = 0.1, compute the mutual information for a uniform input and the channel capacity. Explain the limiting cases q = 0 and q = 0.5.

**Steps.**

1. Let X be a uniform input bit and Y the output. Since the channel flips X with probability 0.1, Y is also uniform, so H(Y) = 1 bit.
2. Given X, the remaining uncertainty is whether a flip occurred. That is a Bernoulli variable with probability 0.1, so H(Y|X) = H_2(0.1) = -0.1 log2 0.1 - 0.9 log2 0.9 = 0.468996 bits.
3. Mutual information is I(X;Y) = H(Y) - H(Y|X) = 1 - 0.468996 = 0.531004 bits per channel use. The uniform input maximizes this expression, so the capacity is C = 1 - H_2(0.1) = 0.531 bits per use.
4. At q = 0, the channel is noiseless: H_2(0) = 0, C = 1 bit per use, and the input passes through. At q = 0.5, the output is independent of the input: H_2(0.5) = 1, C = 0, and no information can be transmitted reliably.
5. Capacity is an asymptotic rate limit. It says that reliable codes exist with rates below C, not that every block code achieves C or that a single transmission is error-free. The calculation assumes the channel is memoryless and the noise probability is known.

**Answer.** For q = 0.1, H_2(0.1) = 0.468996 and C = 1 - H_2(0.1) = 0.531004 bits per channel use with a uniform input. At q = 0 the capacity is 1; at q = 0.5 it is 0, because the output is independent of the input.

**Status.** PENDING
