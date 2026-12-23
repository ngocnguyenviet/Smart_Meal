# Interaction and visual direction

Inspected 18 existing demo screenshots and the running API 34 build at 360 × 760 dp. Retain the original dark onboarding, food photography, serif headings, leaf mark and light working screens. The first viewport shows the calendar, pantry shortcut, clear budget progress and first recipe. Keep the prominent logging tab and five Vietnamese tab labels.

- Reuse Ui palette. Ivory #FAF9F5 and white surfaces, ink #192D24, green #126748, muted #53675C. Gold only for warnings, lime #D3F793 on charcoal #171C1A. Combine status color with text or icons.
- Preserve medium sans labels 14–16 sp, 12–13 sp secondary text and serif page titles. Follow existing 18 dp gutters, 6–12 dp internal gaps and 15–19 dp card corners. Allow wrapping in tight rows. Give actions focus, descriptive names and 48 dp targets where space permits. Keep native fields, error focus and IME access.
- Keep real catalog pictures, per-portion costs, recipe time and clear stock shortfalls. Show time and price limits near pantry results with an explicit adjustment path. Never imply that a single suggestion covers both meals. Separate package estimates, shipping and the demo checkout.
- Keep chart units in grams, labels in kcal, two planned meals distinct from full-day energy. Show missing values in words and a subtotal only for known entries. Keep explicit photo selection and manual confirmation.
- Use existing progress labels for authentication and short confirmation messages for success. Keep actionable errors in context. Preserve selected day, recipe steps and draft values across recreation. Honor disabled animations.
- Recheck narrow and large displays, keyboard, rotation, selection state and empty/error paths using synthetic data. Baseline [before](evidence/glassfish-rotate0.png) and [after rotation](evidence/glassfish-rotate1.png).
