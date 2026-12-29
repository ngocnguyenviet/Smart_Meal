"""Train and evaluate an internal SmartMeal model bundle with Python 3.11."""

import argparse
import csv
import hashlib
import json
import random
from collections import Counter
from pathlib import Path
from tempfile import TemporaryDirectory

import numpy as np
import tensorflow as tf
from PIL import Image, ImageOps
from tensorflow_lite_support.metadata.python.metadata_writers import image_classifier


LABELS = (
    "beef-pho", "chicken-pho", "grilled-pork-noodles", "crab-noodle-soup",
    "broken-rice-pork", "grilled-pork-sandwich", "chicken-sticky-rice",
    "shrimp-pork-rolls", "nam-vang-noodles", "turmeric-noodles", "other",
)
OTHER = len(LABELS) - 1
SIZE = (224, 224)
FIELDS = {"path", "meal_id", "split", "source_group", "source", "license"}
MINIMUMS = {"train": (10, 10), "validation": (5, 40), "test": (15, 40)}


def read_splits(manifest):
    splits = {split: [] for split in MINIMUMS}
    groups = {}
    hashes = set()
    project_assets = Path(__file__).resolve().parents[2] / "app" / "src"
    with manifest.open(encoding="utf-8-sig", newline="") as source:
        rows = csv.DictReader(source)
        if not FIELDS <= set(rows.fieldnames or ()):
            raise ValueError(f"Missing CSV fields: {', '.join(sorted(FIELDS))}")
        for line, row in enumerate(rows, start=2):
            if any(not (row[key] or "").strip() for key in FIELDS):
                raise ValueError(f"CSV line {line}: empty required field")
            split = row["split"].strip()
            label = row["meal_id"].strip()
            group = row["source_group"].strip()
            if split not in splits or label not in LABELS:
                raise ValueError(f"CSV line {line}: invalid split or meal ID")
            if groups.setdefault(group, split) != split:
                raise ValueError(f"CSV line {line}: source group crosses splits")
            path = (manifest.parent / row["path"].strip()).resolve(strict=True)
            if path.is_relative_to(project_assets):
                raise ValueError(f"CSV line {line}: Android illustrations cannot be used")
            digest = hashlib.sha256(path.read_bytes()).digest()
            if digest in hashes:
                raise ValueError(f"CSV line {line}: duplicate image")
            hashes.add(digest)
            splits[split].append((path, LABELS.index(label)))
    for split, examples in splits.items():
        counts = Counter(label for _, label in examples)
        known, other = MINIMUMS[split]
        for index, label in enumerate(LABELS):
            if counts[index] < (other if index == OTHER else known):
                raise ValueError(f"{split}/{label}: only {counts[index]} images")
    return splits


def pixels(path):
    with Image.open(path) as image:
        if image.format not in {"JPEG", "PNG"}:
            raise ValueError(f"Expected JPEG or PNG: {path}")
        rgb = ImageOps.exif_transpose(image).convert("RGB")
        return np.asarray(rgb.resize(SIZE, Image.Resampling.BILINEAR), dtype=np.float32)


def dataset(examples):
    rng = random.Random(42)

    def batches():
        for path, label in rng.sample(examples, len(examples)):
            yield pixels(path), label

    return tf.data.Dataset.from_generator(batches, output_signature=(
        tf.TensorSpec((*SIZE, 3), tf.float32), tf.TensorSpec((), tf.int32)
    )).batch(16).repeat().prefetch(1)


def fit(examples):
    tf.keras.utils.set_random_seed(42)
    base = tf.keras.applications.MobileNetV3Small(
        input_shape=(*SIZE, 3), include_top=False, pooling="avg"
    )
    base.trainable = False
    model = tf.keras.Sequential([base, tf.keras.layers.Dense(len(LABELS), activation="softmax")])
    model.compile(optimizer="adam", loss="sparse_categorical_crossentropy")
    model.fit(dataset(examples), steps_per_epoch=(len(examples) + 15) // 16, epochs=8)
    return export(model)


def export(model):
    converted = tf.lite.TFLiteConverter.from_keras_model(model).convert()
    with TemporaryDirectory() as temp:
        labels = Path(temp) / "labels.txt"
        labels.write_text("\n".join(LABELS) + "\n", encoding="utf-8")
        return image_classifier.MetadataWriter.create_for_inference(
            converted, [0.0], [1.0], [str(labels)]
        ).populate()


def predictions(model, examples):
    interpreter = tf.lite.Interpreter(model_content=model, num_threads=2)
    interpreter.allocate_tensors()
    input_index = interpreter.get_input_details()[0]["index"]
    output_index = interpreter.get_output_details()[0]["index"]
    result = []
    for path, truth in examples:
        interpreter.set_tensor(input_index, pixels(path)[None, ...])
        interpreter.invoke()
        scores = interpreter.get_tensor(output_index)[0]
        if len(scores) != len(LABELS) or not np.all((scores >= 0) & (scores <= 1)):
            raise ValueError("Invalid classifier output")
        ranked = sorted(range(len(LABELS)), key=lambda i: (-scores[i], i != OTHER, LABELS[i]))
        result.append((truth, float(scores[ranked[0]]), ranked))
    return result


def suggestions(score, ranked, threshold):
    if ranked[0] == OTHER or score < threshold:
        return []
    return [label for label in ranked if label != OTHER][:3]


def metrics(records, threshold):
    counts = {"known": 0, "known_top3_hits": 0, "known_abstentions": 0,
              "other": 0, "other_false_accepts": 0}
    for truth, score, ranked in records:
        proposed = suggestions(score, ranked, threshold)
        if truth == OTHER:
            counts["other"] += 1
            counts["other_false_accepts"] += bool(proposed)
        else:
            counts["known"] += 1
            counts["known_top3_hits"] += truth in proposed
            counts["known_abstentions"] += not proposed
    counts["top3"] = counts["known_top3_hits"] / counts["known"]
    counts["false_accept_rate"] = counts["other_false_accepts"] / counts["other"]
    return counts


def calibrate(records):
    # The Android threshold is a float32. Move one representable value past each rejected score.
    negatives = [score for truth, score, ranked in records if truth == OTHER and ranked[0] != OTHER]
    candidates = [np.float32(0.001)] + [np.nextafter(np.float32(score), np.float32(2)) for score in negatives]
    for threshold in sorted(set(candidates)):
        if threshold <= 1 and metrics(records, float(threshold))["false_accept_rate"] <= 0.10:
            return float(threshold)
    raise ValueError("Validation cannot reach the outside-class false accept limit")


def write_bundle(output, model, threshold, report):
    assets = output / "vision"
    assets.mkdir(parents=True, exist_ok=False)
    (assets / "meals.tflite").write_bytes(model)
    (assets / "threshold.txt").write_text(f"{threshold}\n", encoding="ascii")
    (output / "evaluation.json").write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")


def control_model(output):
    # Fixed scores verify model loading and the Android UI without claiming image accuracy.
    bias = [4.0, 3.0] + [0.0] * 7 + [2.0, 0.0]
    model = tf.keras.Sequential([
        tf.keras.Input((*SIZE, 3)),
        tf.keras.layers.GlobalAveragePooling2D(),
        tf.keras.layers.Dense(len(LABELS), kernel_initializer="zeros",
                              bias_initializer=tf.keras.initializers.Constant(bias),
                              activation="softmax"),
    ])
    write_bundle(output, export(model), 0.35, {"purpose": "synthetic-control-only"})


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("manifest", type=Path, nargs="?")
    parser.add_argument("output", type=Path)
    parser.add_argument("--control", action="store_true")
    args = parser.parse_args()
    if args.control:
        if args.manifest is not None:
            parser.error("--control takes only the output directory")
        control_model(args.output)
        return 0
    if args.manifest is None:
        parser.error("provide the dataset manifest")
    splits = read_splits(args.manifest)
    model = fit(splits["train"])
    validation = predictions(model, splits["validation"])
    threshold = calibrate(validation)
    test = metrics(predictions(model, splits["test"]), threshold)
    passed = test["top3"] >= 0.80 and test["false_accept_rate"] <= 0.10
    report = {
        "manifest_sha256": hashlib.sha256(args.manifest.read_bytes()).hexdigest(),
        "threshold": threshold,
        "validation": metrics(validation, threshold),
        "test": test,
        "photo_test_passed": passed,
    }
    write_bundle(args.output, model, threshold, report)
    print(json.dumps(report, indent=2))
    return 0 if passed else 1


if __name__ == "__main__":
    raise SystemExit(main())
