# Asset inventory

| Files | Purpose | Source and decision |
|---|---|---|
| app/src/main/res/drawable/app_icon.xml, Ui.Icon | Branding and controls | Existing vector and Canvas drawings retained. |
| drawable-nodpi/dish_*.jpg, market_basket.jpg | 33 dishes and one shopping banner | Existing ImageGen assets, [generation notes](../anh-mon-an.md). No new art needed. |
| drawable-nodpi/ingredient_01.jpg … ingredient_65.jpg | Ingredient and shop cards | [Gallery](../nguyen-lieu.html), [credits 1–32](../nguon-anh-1.md), [credits 33–65](../nguon-anh-2.md). Keep matching catalog IDs. |
| drawable-nodpi/vietnamese_lunch.webp | Fallback | Existing generated banner described in README. |
| docs/demo/*.png | 18 historical screenshots | Documentation only. |
| docs/ai-workflow/evidence/*.png | Android QA | 15 audit and repair captures plus 6 final regression captures from isolated SmartMealQA, synthetic data. Excluded from APK. |

All drawable-nodpi files occupy about 3.5 MiB on disk. No new runtime assets. Before public distribution resolve provenance of ingredient IDs 01, 02, 04, 06, 08, 11, 13, 14, 27, 28, 30, 31, 33, 47, 51, 52, 56 and 57.
