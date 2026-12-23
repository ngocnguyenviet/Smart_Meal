package vn.smartmeal.app;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public final class MealJournal {
    private final List<Entry> entries = new ArrayList<>();

    private MealJournal() {
    }

    public static MealJournal load(String json) {
        MealJournal journal = new MealJournal();
        if (json == null || json.trim().isEmpty()) {
            return journal;
        }

        JSONArray savedEntries;
        try {
            savedEntries = new JSONArray(json);
        } catch (JSONException ignored) {
            return journal;
        }

        Set<String> seenIds = new HashSet<>();
        for (int index = 0; index < savedEntries.length(); index++) {
            try {
                JSONObject saved = savedEntries.getJSONObject(index);
                Object rawId = saved.opt("id");
                Object rawMealId = saved.opt("mealId");
                Object rawDate = saved.opt("date");
                Object rawType = saved.opt("type");
                if (!(rawId instanceof String) || !(rawMealId instanceof String)
                        || !(rawDate instanceof String) || !(rawType instanceof String)
                        || saved.isNull("servings")) {
                    continue;
                }
                String photoFileName = null;
                if (!saved.isNull("photoFileName")) {
                    Object rawPhoto = saved.opt("photoFileName");
                    if (!(rawPhoto instanceof String)) {
                        continue;
                    }
                    photoFileName = (String) rawPhoto;
                }
                String id = UUID.fromString((String) rawId).toString();
                LocalDate date = LocalDate.parse((String) rawDate);
                Entry entry = new Entry(
                        id,
                        (String) rawMealId,
                        saved.getDouble("servings"),
                        date,
                        (String) rawType,
                        photoFileName);
                if (seenIds.add(id)) {
                    journal.entries.add(entry);
                }
            } catch (JSONException | DateTimeParseException | IllegalArgumentException ignored) {
                // Keep the other meals readable if one saved entry is damaged.
            }
        }
        return journal;
    }

    public String serialize() {
        JSONArray savedEntries = new JSONArray();
        try {
            for (Entry entry : entries) {
                savedEntries.put(new JSONObject()
                        .put("id", entry.id)
                        .put("mealId", entry.mealId)
                        .put("servings", entry.servings)
                        .put("date", entry.date.toString())
                        .put("type", entry.type)
                        .put("photoFileName", entry.photoFileName));
            }
        } catch (JSONException exception) {
            throw new IllegalStateException("Could not serialize meal journal", exception);
        }
        return savedEntries.toString();
    }

    public Entry add(String mealId, double servings, LocalDate date, String type,
            String photoFileName) {
        Entry entry = new Entry(UUID.randomUUID().toString(), mealId, servings, date, type,
                photoFileName);
        entries.add(0, entry);
        return entry;
    }

    public boolean remove(String id) {
        return entries.removeIf(entry -> entry.id.equals(id));
    }

    public List<Entry> entries() {
        return Collections.unmodifiableList(new ArrayList<>(entries));
    }

    public List<Entry> entriesFor(LocalDate date) {
        List<Entry> matching = new ArrayList<>();
        for (Entry entry : entries) {
            if (entry.date.equals(date)) {
                matching.add(entry);
            }
        }
        return Collections.unmodifiableList(matching);
    }

    public Summary summarize(LocalDate date) {
        List<Entry> matching = entriesFor(date);
        double kcal = 0;
        double protein = 0;
        double carbs = 0;
        double fat = 0;
        int known = 0;
        int unknown = 0;
        for (Entry entry : matching) {
            MealPlanner.Meal meal = MealPlanner.findById(entry.mealId);
            if (meal != null) {
                kcal += meal.kcal * entry.servings;
                protein += meal.protein * entry.servings;
                carbs += meal.carbs * entry.servings;
                fat += meal.fat * entry.servings;
                known++;
            } else {
                unknown++;
            }
        }
        return new Summary(matching, known, unknown, kcal, protein, carbs, fat);
    }

    public static final class Summary {
        public final List<Entry> entries;
        public final int knownCount;
        public final int unknownCount;
        public final double kcal;
        public final double protein;
        public final double carbs;
        public final double fat;

        private Summary(List<Entry> entries, int knownCount, int unknownCount,
                        double kcal, double protein, double carbs, double fat) {
            this.entries = entries;
            this.knownCount = knownCount;
            this.unknownCount = unknownCount;
            this.kcal = kcal;
            this.protein = protein;
            this.carbs = carbs;
            this.fat = fat;
        }

        public boolean isEmpty() {
            return entries.isEmpty();
        }

        public boolean isPartial() {
            return knownCount > 0 && unknownCount > 0;
        }

        public boolean isUnknownOnly() {
            return knownCount == 0 && unknownCount > 0;
        }

        public long roundedKcal() {
            return Math.round(kcal);
        }
    }

    public static final class Entry {
        public final String id;
        public final String mealId;
        public final double servings;
        public final LocalDate date;
        public final String type;
        public final String photoFileName;

        private Entry(String id, String mealId, double servings, LocalDate date, String type,
                String photoFileName) {
            if (mealId == null || mealId.trim().isEmpty()) {
                throw new IllegalArgumentException("Meal ID is required");
            }
            if (!Double.isFinite(servings) || servings <= 0) {
                throw new IllegalArgumentException("Servings must be positive and finite");
            }
            if (type == null || type.trim().isEmpty()) {
                throw new IllegalArgumentException("Meal type is required");
            }
            if (photoFileName != null && (photoFileName.trim().isEmpty()
                    || photoFileName.equals(".") || photoFileName.equals("..")
                    || photoFileName.indexOf('/') >= 0 || photoFileName.indexOf('\\') >= 0
                    || photoFileName.indexOf('\0') >= 0)) {
                throw new IllegalArgumentException("Photo must use a file name without a path");
            }

            this.id = id;
            this.mealId = mealId;
            this.servings = servings;
            this.date = Objects.requireNonNull(date, "Date is required");
            this.type = type;
            this.photoFileName = photoFileName;
        }
    }
}
