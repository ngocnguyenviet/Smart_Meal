package vn.smartmeal.app;

import android.content.SharedPreferences;

import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDate;
import java.time.Period;
import java.util.Locale;

/** A profile is local to the current account. Measurements use cm and tenths of a kg. */
final class UserProfile {
    static final String[] SEX = {"Nữ", "Nam", "Không cung cấp"};
    static final String[] ACTIVITY = {"Ít vận động", "Vận động nhẹ", "Năng động", "Rất năng động"};
    static final String[] FREQUENCY = {"Không tập", "1–3 buổi", "4–6 buổi", "7 buổi trở lên"};
    static final String[] SPORT = {"Thư giãn, đi bộ", "Tập sức mạnh", "Cardio", "Sức mạnh và cardio"};
    static final String[] EXPERIENCE = {"Chưa tập", "Mới bắt đầu", "Trung cấp", "Lâu năm"};
    static final String[] GOALS = {"Giảm cân", "Giữ cân", "Tăng cân"};
    static final String[] DIETS = {"Cân bằng", "Ít chất béo hơn", "Ít tinh bột hơn"};
    static final String[] PROTEIN = {"Vừa phải", "Ưu tiên đạm", "Nhiều đạm hơn"};
    static final String[] HISTORY = {"Có", "Không", "Không rõ"};
    static final String[] FAT = {"Chưa biết", "Dưới 10%", "10–14%", "15–19%", "20–24%", "25–29%", "30–34%", "35–39%", "Từ 40%"};
    static final Locale VI = Locale.forLanguageTag("vi-VN");

    int sex = -1;
    LocalDate birth = LocalDate.now().minusYears(22);
    int height = 165;
    int weight = 600;
    int waist;
    int fat;
    int history = 2;
    int frequency = -1;
    int activity = -1;
    int sport;
    int lifting;
    int cardio;
    int goal = -1;
    int target = 600;
    int diet;
    int protein;
    int activeDays;
    boolean estimate = true;

    int age() {
        return Period.between(birth, LocalDate.now()).getYears();
    }

    static String kg(int tenths) {
        return String.format(VI, "%.1f kg", tenths / 10.0);
    }

    boolean targetValid() {
        return switch (goal) {
            case 0 -> target < weight;
            case 1 -> target == weight;
            case 2 -> target > weight;
            default -> false;
        };
    }

    boolean valid() {
        LocalDate today = LocalDate.now();
        return sex >= 0 && sex < SEX.length && birth != null
                && !birth.isAfter(today) && !birth.isBefore(today.minusYears(121))
                && age() >= 0 && age() <= 120
                && height >= 90 && height <= 240 && weight >= 250 && weight <= 3000
                && target >= 250 && target <= 3000 && targetValid()
                && (waist == 0 || waist >= 30 && waist <= 250)
                && fat >= 0 && fat < FAT.length && history >= 0 && history < HISTORY.length
                && frequency >= 0 && frequency < FREQUENCY.length && activity >= 0 && activity < ACTIVITY.length
                && sport >= 0 && sport < SPORT.length && lifting >= 0 && lifting < EXPERIENCE.length
                && cardio >= 0 && cardio < EXPERIENCE.length && diet >= 0 && diet < DIETS.length
                && protein >= 0 && protein < PROTEIN.length && activeDays >= 0 && activeDays < 128;
    }

    // Adult DRI equations published by Health Canada. This is a maintenance estimate,
    // not a weight-loss prescription. An unset result is never shown as zero calories.
    int maintenance() {
        if (!estimate || age() < 19 || sex < 0 || sex > 1 || activity < 0) return 0;
        double y = age(), h = height, w = weight / 10.0;
        double kcal = sex == 1 ? switch (activity) {
            case 0 -> 753.07 - 10.83*y + 6.50*h + 14.10*w;
            case 1 -> 581.47 - 10.83*y + 8.30*h + 14.94*w;
            case 2 -> 1004.82 - 10.83*y + 6.52*h + 15.91*w;
            default -> -517.88 - 10.83*y + 15.61*h + 19.11*w;
        } : switch (activity) {
            case 0 -> 584.90 - 7.01*y + 5.72*h + 11.71*w;
            case 1 -> 575.77 - 7.01*y + 6.60*h + 12.14*w;
            case 2 -> 710.25 - 7.01*y + 6.54*h + 12.34*w;
            default -> 511.83 - 7.01*y + 9.07*h + 12.56*w;
        };
        return (int) Math.max(0, Math.round(kcal / 10) * 10);
    }

    boolean trainingDay(LocalDate date) {
        return (activeDays & (1 << (date.getDayOfWeek().getValue() - 1))) != 0;
    }

    // A tie-breaker after hard budget and time constraints. No automatic calorie deficit.
    int preference(MealPlanner.Meal a, MealPlanner.Meal b, LocalDate date, int energy) {
        int kcal = a.kcal + b.kcal;
        int score = energy == 0 ? 0 : Math.abs(kcal - energy / 2) / 14;
        if (energy > 0 && goal != 1) score += (goal == 0 ? 1 : -1) * (kcal - 1000) / 11;
        if (diet == 1) score += a.fat + b.fat;
        if (diet == 2) score += (a.carbs + b.carbs) / 2;
        int proteinPriority = protein + (trainingDay(date) && (sport == 1 || sport == 3) ? 1 : 0);
        score -= proteinPriority * (a.protein + b.protein) / 2;
        if (trainingDay(date) && (sport == 2 || sport == 3)) score -= kcal / 22;
        return score;
    }

    String encode() {
        try {
            return new JSONObject().put("sex", sex).put("birth", birth.toString())
                    .put("height", height).put("weight", weight).put("waist", waist)
                    .put("fat", fat).put("history", history).put("frequency", frequency)
                    .put("activity", activity).put("sport", sport).put("lifting", lifting)
                    .put("cardio", cardio).put("goal", goal).put("target", target).put("diet", diet)
                    .put("protein", protein).put("activeDays", activeDays).put("estimate", estimate).toString();
        } catch (JSONException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    static UserProfile decode(String data) {
        if (data == null) return null;
        try {
            JSONObject o = new JSONObject(data);
            Object rawBirth = o.opt("birth");
            if (!(rawBirth instanceof String)) return null;
            UserProfile p = new UserProfile();
            p.sex = o.getInt("sex");
            p.birth = LocalDate.parse((String) rawBirth);
            p.height = o.getInt("height");
            p.weight = o.getInt("weight");
            p.waist = o.getInt("waist");
            p.fat = o.getInt("fat");
            p.history = o.getInt("history");
            p.frequency = o.getInt("frequency");
            p.activity = o.getInt("activity");
            p.sport = o.getInt("sport");
            p.lifting = o.getInt("lifting");
            p.cardio = o.getInt("cardio");
            p.goal = o.getInt("goal");
            p.target = o.getInt("target");
            p.diet = o.getInt("diet");
            p.protein = o.getInt("protein");
            p.activeDays = o.getInt("activeDays");
            p.estimate = o.getBoolean("estimate");
            return p;
        } catch (JSONException | java.time.DateTimeException | IllegalArgumentException
                | ArithmeticException invalid) {
            return null;
        }
    }

    static UserProfile read(SharedPreferences prefs) {
        if (prefs == null) return null;
        String stored;
        try {
            stored = prefs.getString("profile_v1", null);
        } catch (ClassCastException invalid) {
            return null;
        }
        UserProfile p = decode(stored);
        return p != null && p.valid() ? p : null;
    }
}
