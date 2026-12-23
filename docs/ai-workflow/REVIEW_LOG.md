# Codex review log

## M0 · APPROVED

Reviewed e9e7d68 in glassfish. Scope is baseline evidence only. Verified Gradle build, custom checks, API 34 screenshots and reproducible malformed preference crash. Identified missing connected reporting. No source changes at this gate. M1 may start.

## M1 initial · CHANGES_REQUIRED

Antigravity gemini-4-neon high, ctx_240bf26dd284 on 2cf4d63, uncommitted. SM01 launch and SM02 display reproduced fixed. Connected reporting now counts 17 passes. Review uncovered three regressions.

1. MealJournal.load silently drops dates outside 1900–9999. add accepts them and earlier releases retain them. Editing another entry then erases the old row. Preserve prior valid dates, guard exceptional dates where arithmetic is used and test round trips.
2. Accounts.signOut now calls synchronous commit from the UI even for guest entry. Use immediate in-memory removal via apply, retain cancellation and isolation. Avoid production-only test wait hooks.
3. androidTest/MarketChecks filtered invocation for profiles alone claims all suites passed. Restrict legacy pass banners to full runs. Test filtered output and retain real failure events.

Return M1 to the same worker for scoped correction before M2.

## M1-R1 · APPROVED

Reviewed ctx_786354c7cebc against 2cf4d63. Date records now round trip through edits, extreme-date handling is at navigation boundaries. Sign-out removes the active identity immediately with apply and cancels pending requests. No production test wait helper. Filtered reporting reproduced correctly. Accepted SM01, SM02, SM06 and SM09. Activity-level auth rotation remains a final verification scenario. M2 may start.

## M2 · APPROVED

Reviewed ctx_acb02dc58abc from e079fb4. Pantry filters before ranking using actual recipe time, including meals normally bought. One serving's price must fit the per-person daily ceiling. It is a standalone estimate and does not reserve the other meal. Weekly plans still cap combined daily cost. Market validates all rows and capacity before putAll. Distinct selection sets survive nested navigation and Bundle restore. Confirmed SM03, SM04 and SM07 with the actual offline UI and 21 automated cases. The introductory limit text takes too much space at 360 dp. M3 will shorten it without losing scope.

## M3 initial · CHANGES_REQUIRED

Reviewed ctx_a8392ad541af (Helium High) from dd00533. SM05, SM10 layout and bounded preview behaved correctly in offline screenshots and 23 tests. SM08 MainActivity checks getExtras but subsequently reads the parcelled data outside the BadParcelableException guard. [Android exception hierarchy](https://developer.android.com/reference/android/os/BadParcelableException) confirms the other catch clauses do not cover it. Content URI without authority passes validation. Clipboard fallback can still raise SecurityException. No malformed provider crash reproduced, findings are by code inspection. Extend guards and tests, clarify PantryScreen wording before M4.

## M3-R1 · APPROVED

Reviewed ctx_78dccffec821 against dd00533 and initial M3 changes. Both extras retrieval and lazy read are inside the same guard. Malformed parcel input, invalid URI and recycled/non-bitmap checks passed. Clipboard failures return false. Inspected updated limits and empty state. SM05, SM08, SM10 and SM11 accepted for local debug. Remaining risks include synchronous initial picker decode and untested OS versions.
