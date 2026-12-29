package vn.smartmeal.app;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.Bitmap;

import com.google.android.gms.tasks.Task;
import com.google.mlkit.common.model.LocalModel;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.label.ImageLabel;
import com.google.mlkit.vision.label.ImageLabeler;
import com.google.mlkit.vision.label.ImageLabeling;
import com.google.mlkit.vision.label.custom.CustomImageLabelerOptions;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class MealPhotoModel implements AutoCloseable {
    private static final Set<String> MEALS = new HashSet<>(Arrays.asList(
            "beef-pho", "chicken-pho", "grilled-pork-noodles", "crab-noodle-soup",
            "broken-rice-pork", "grilled-pork-sandwich", "chicken-sticky-rice",
            "shrimp-pork-rolls", "nam-vang-noodles", "turmeric-noodles"));
    private static final String OTHER = "other";
    private final ImageLabeler labeler;
    private final float threshold;

    static MealPhotoModel open(Context context) throws IOException {
        String model = "vision/meals.tflite";
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                context.getAssets().open("vision/threshold.txt"), StandardCharsets.UTF_8));
                AssetFileDescriptor asset = context.getAssets().openFd(model)) {
            String value = reader.readLine();
            float threshold = value == null ? Float.NaN : Float.parseFloat(value.trim());
            if (!(threshold > 0 && threshold <= 1) || asset.getLength() <= 0) {
                throw new IOException("Invalid offline model bundle");
            }
            LocalModel source = new LocalModel.Builder().setAssetFilePath(model).build();
            return new MealPhotoModel(source, threshold);
        } catch (IllegalArgumentException invalid) {
            throw new IOException("Invalid offline model bundle", invalid);
        }
    }

    private MealPhotoModel(LocalModel model, float threshold) {
        this.threshold = threshold;
        labeler = ImageLabeling.getClient(new CustomImageLabelerOptions.Builder(model)
                .setConfidenceThreshold(0)
                .setMaxResultCount(MEALS.size() + 1)
                .build());
    }

    Task<List<ImageLabel>> process(Bitmap bitmap) {
        return labeler.process(InputImage.fromBitmap(bitmap, 0));
    }

    List<MealPlanner.Meal> meals(List<ImageLabel> labels) {
        return rank(labels, threshold);
    }

    static List<MealPlanner.Meal> rank(List<ImageLabel> labels, float threshold) {
        if (labels.isEmpty()) {
            return Collections.emptyList();
        }
        for (ImageLabel label : labels) {
            if (!(MEALS.contains(label.getText()) || OTHER.equals(label.getText()))
                    || !(label.getConfidence() >= 0 && label.getConfidence() <= 1)) {
                return Collections.emptyList();
            }
        }
        List<ImageLabel> ranked = new ArrayList<>(labels);
        ranked.sort(Comparator.comparingDouble(ImageLabel::getConfidence).reversed()
                .thenComparing(label -> !OTHER.equals(label.getText()))
                .thenComparing(ImageLabel::getText));
        ImageLabel first = ranked.get(0);
        if (OTHER.equals(first.getText()) || first.getConfidence() < threshold) {
            return Collections.emptyList();
        }

        List<MealPlanner.Meal> meals = new ArrayList<>(3);
        Set<String> seen = new HashSet<>();
        for (ImageLabel label : ranked) {
            String id = label.getText();
            if (MEALS.contains(id) && seen.add(id)) {
                MealPlanner.Meal meal = MealPlanner.findById(id);
                if (meal != null) {
                    meals.add(meal);
                }
            }
            if (meals.size() == 3) {
                break;
            }
        }
        return meals;
    }

    @Override
    public void close() {
        labeler.close();
    }
}
