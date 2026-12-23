package vn.smartmeal.app;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.BadParcelableException;
import android.os.Bundle;
import android.os.Parcel;
import android.os.Parcelable;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.UUID;

/** Focused regression checks for SM05 settings draft state and SM08/SM11 photo validation/decoding. */
final class InteractionChecks {
    private InteractionChecks() {
    }

    static void checkSettingsDraftRestoreAndIsolation() {
        boolean[] initialLunch = {false, true, false, false, true, false, false};
        boolean[] initialDinner = {false, false, true, false, false, false, true};
        MealPlanner.Plan plan = MealPlanner.generate(90_000, 25, initialLunch, initialDinner);

        MainActivity.SettingsDraft draft = MainActivity.SettingsDraft.fromPlan(plan);
        require("90000".equals(draft.budgetText) && "25".equals(draft.minutesText),
                "Initial draft must mirror saved plan limits");
        require(Arrays.equals(initialLunch, draft.lunchBought)
                && Arrays.equals(initialDinner, draft.dinnerBought),
                "Initial draft must mirror both weekly masks");

        // Mutate raw invalid/empty strings and toggle both masks without altering original plan.
        draft.budgetText = "abc";
        draft.minutesText = "";
        draft.lunchBought[0] = true;
        draft.lunchBought[1] = false;
        draft.dinnerBought[3] = true;
        require(!plan.days.get(0).lunchBought && plan.days.get(1).lunchBought
                && !plan.days.get(3).dinnerBought,
                "Editing settings draft must never mutate the saved plan");

        // Simulate two rotations for the same session.
        Bundle firstSave = new Bundle();
        draft.save(firstSave, "guest");
        MainActivity.SettingsDraft firstRestore = MainActivity.SettingsDraft.restore(firstSave, "guest");
        require(firstRestore != null, "Matching session must restore draft after first rotation");
        require("abc".equals(firstRestore.budgetText) && "".equals(firstRestore.minutesText),
                "Invalid and empty raw strings must survive first rotation");

        Bundle secondSave = new Bundle();
        firstRestore.save(secondSave, "guest");
        MainActivity.SettingsDraft secondRestore = MainActivity.SettingsDraft.restore(secondSave, "guest");
        require(secondRestore != null, "Matching session must restore draft after second rotation");
        require("abc".equals(secondRestore.budgetText) && "".equals(secondRestore.minutesText),
                "Invalid and empty raw strings must survive second rotation");
        require(Arrays.equals(draft.lunchBought, secondRestore.lunchBought)
                && Arrays.equals(draft.dinnerBought, secondRestore.dinnerBought),
                "Both weekly masks must survive repeated save/restore");

        // Session isolation and missing-key safety.
        require(MainActivity.SettingsDraft.restore(secondSave, "user-2") == null,
                "Draft saved for guest must not restore into another session");
        require(MainActivity.SettingsDraft.restore(secondSave, null) == null,
                "Null session must not restore a saved draft");
        require(MainActivity.SettingsDraft.restore(new Bundle(), "guest") == null,
                "Bundle without draft keys must return null");

        // Defensive mask copies keep draft state isolated when applied.
        boolean[] lunchCopy = secondRestore.lunchCopy();
        boolean[] dinnerCopy = secondRestore.dinnerCopy();
        lunchCopy[6] = !lunchCopy[6];
        dinnerCopy[0] = !dinnerCopy[0];
        require(secondRestore.lunchBought[6] != lunchCopy[6]
                && secondRestore.dinnerBought[0] != dinnerCopy[0],
                "Mask copies must not alias draft arrays");

        // Empty budget and whitespace minutes survive intact too.
        secondRestore.budgetText = "";
        secondRestore.minutesText = " 999 ";
        Bundle thirdSave = new Bundle();
        secondRestore.save(thirdSave, "user-1");
        MainActivity.SettingsDraft thirdRestore = MainActivity.SettingsDraft.restore(thirdSave, "user-1");
        require(thirdRestore != null && "".equals(thirdRestore.budgetText)
                && " 999 ".equals(thirdRestore.minutesText),
                "Empty and whitespace raw strings must round trip cleanly");
        require(MainActivity.SettingsDraft.restore(thirdSave, "guest") == null,
                "Account draft must not leak back to guest");
    }

    static void checkPhotoValidationAndBoundedDecode(Context context) {
        // Gallery URI validation accepts content:// with a nonblank authority only.
        require(MainActivity.isContentScheme("content") && MainActivity.isContentScheme("CONTENT"),
                "Content scheme must match case-insensitively");
        require(!MainActivity.isContentScheme("file") && !MainActivity.isContentScheme("http")
                && !MainActivity.isContentScheme("https") && !MainActivity.isContentScheme(null),
                "Non-content schemes must be rejected");
        require(MainActivity.isAllowedGalleryUri(Uri.parse("content://media/external/images/media/42")),
                "Local content URI with authority must be accepted");
        require(MainActivity.isAllowedGalleryUri(
                Uri.parse("CONTENT://com.android.providers.media.documents/document/image%3A1")),
                "Document content URI with authority must be accepted");
        require(!MainActivity.isAllowedGalleryUri(null), "Null URI must be rejected");
        require(!MainActivity.isAllowedGalleryUri(Uri.parse("content:")),
                "Bare content: URI without authority must be rejected");
        require(!MainActivity.isAllowedGalleryUri(Uri.parse("content://")),
                "Empty content:// URI without authority must be rejected");
        require(!MainActivity.isAllowedGalleryUri(Uri.parse("content:///sdcard/meal.jpg")),
                "content:/// URI without authority must be rejected");
        require(!MainActivity.isAllowedGalleryUri(Uri.parse("content:///images/1")),
                "content:/// path URI without authority must be rejected");
        require(!MainActivity.isAllowedGalleryUri(Uri.parse("content://   /images/1")),
                "content:// URI with blank authority must be rejected");
        require(!MainActivity.isAllowedGalleryUri(Uri.parse("file:///sdcard/meal.jpg")),
                "file:// URI must be rejected");
        require(!MainActivity.isAllowedGalleryUri(Uri.parse("https://example.com/meal.jpg")),
                "https:// URI must be rejected");
        require(!MainActivity.isAllowedGalleryUri(Uri.parse("http://example.com/meal.jpg")),
                "http:// URI must be rejected");
        require(!MainActivity.isAllowedGalleryUri(Uri.parse("android.resource://vn.smartmeal.app/1")),
                "android.resource:// URI must be rejected");

        // Camera result extras guard both getExtras() and lazy extras.get("data") unmarshalling.
        require(MainActivity.readCameraThumbnail(null) == null, "Null camera intent must return null");
        require(MainActivity.readCameraThumbnail(new Intent()) == null,
                "Empty camera intent must return null");
        Intent throwingGetExtras = new Intent() {
            @Override public Bundle getExtras() {
                throw new BadParcelableException("bad getExtras");
            }
        };
        require(MainActivity.readCameraThumbnail(throwingGetExtras) == null,
                "BadParcelableException in getExtras() must return null");

        Bundle lazyBadBundle = unmarshalledBadBundle();
        Intent lazyBadIntent = new Intent() {
            @Override public Bundle getExtras() {
                return lazyBadBundle;
            }
        };
        require(MainActivity.readCameraThumbnail(lazyBadIntent) == null,
                "Lazy BadParcelableException in extras.get(data) must return null");

        Bundle directCheck = unmarshalledBadBundle();
        boolean sawBadParcel = false;
        try {
            directCheck.get("data");
        } catch (BadParcelableException expected) {
            sawBadParcel = true;
        }
        require(sawBadParcel, "Test bundle must reproduce lazy BadParcelableException on extras.get(data)");

        Intent wrongType = new Intent().putExtra("data", "not-a-bitmap");
        require(MainActivity.readCameraThumbnail(wrongType) == null,
                "Non-bitmap camera extra must return null");

        Bitmap recycled = Bitmap.createBitmap(10, 10, Bitmap.Config.ARGB_8888);
        recycled.recycle();
        Intent recycledIntent = new Intent().putExtra("data", recycled);
        require(MainActivity.readCameraThumbnail(recycledIntent) == null,
                "Recycled camera bitmap must return null");

        Bitmap validThumb = Bitmap.createBitmap(16, 12, Bitmap.Config.ARGB_8888);
        try {
            Intent validIntent = new Intent().putExtra("data", validThumb);
            Bitmap read = MainActivity.readCameraThumbnail(validIntent);
            require(read != null && read.getWidth() == 16 && read.getHeight() == 12,
                    "Valid camera bitmap must be returned");
        } finally {
            validThumb.recycle();
        }

        // Sampling and scaling helpers.
        require(MainActivity.computeSampleSize(0, 0, 1024) == 1
                && MainActivity.computeSampleSize(-10, 500, 1024) == 1,
                "Invalid dimensions must fall back to sample size 1");
        require(MainActivity.computeSampleSize(1024, 768, 1024) == 1,
                "Image at exact max dimension needs no subsampling");
        require(MainActivity.computeSampleSize(2048, 1024, 1024) == 2,
                "2x oversized image must subsample by 2");
        require(MainActivity.computeSampleSize(3000, 1500, 1024) == 4,
                "~3x oversized image must subsample by 4");
        require(MainActivity.computeScale(800, 600, 1024) == 1f,
                "Image below cap must not upscale");
        require(MainActivity.computeScale(2048, 1024, 1024) == 0.5f,
                "Image above cap must scale down uniformly");

        // EXIF matrices for normal and rotated/flipped orientations.
        require(MainActivity.exifMatrix(ExifInterface.ORIENTATION_NORMAL) == null
                && MainActivity.exifMatrix(ExifInterface.ORIENTATION_UNDEFINED) == null,
                "Normal and undefined EXIF orientations need no transform matrix");
        int[] orientations = {
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL,
                ExifInterface.ORIENTATION_ROTATE_180,
                ExifInterface.ORIENTATION_FLIP_VERTICAL,
                ExifInterface.ORIENTATION_TRANSPOSE,
                ExifInterface.ORIENTATION_ROTATE_90,
                ExifInterface.ORIENTATION_TRANSVERSE,
                ExifInterface.ORIENTATION_ROTATE_270
        };
        for (int orientation : orientations) {
            require(MainActivity.exifMatrix(orientation) != null,
                    "Expected matrix for EXIF orientation " + orientation);
        }

        // Verify rotation swaps dimensions and moves corner marker pixel accurately.
        Bitmap asymmetrical = Bitmap.createBitmap(120, 60, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(asymmetrical);
        canvas.drawColor(Color.WHITE);
        Paint marker = new Paint();
        marker.setColor(Color.RED);
        canvas.drawRect(0, 0, 20, 20, marker); // top-left corner

        Bitmap rotated90 = MainActivity.transformPhoto(
                asymmetrical, ExifInterface.ORIENTATION_ROTATE_90, 1024, false);
        require(rotated90.getWidth() == 60 && rotated90.getHeight() == 120,
                "ROTATE_90 must swap width and height");
        int rotatedTopRight = rotated90.getPixel(55, 5);
        require(Color.red(rotatedTopRight) > 200 && Color.green(rotatedTopRight) < 60,
                "ROTATE_90 must move top-left marker to top-right");
        rotated90.recycle();

        Bitmap rotated180 = MainActivity.transformPhoto(
                asymmetrical, ExifInterface.ORIENTATION_ROTATE_180, 1024, false);
        require(rotated180.getWidth() == 120 && rotated180.getHeight() == 60,
                "ROTATE_180 must preserve width and height");
        int rotatedBottomRight = rotated180.getPixel(115, 55);
        require(Color.red(rotatedBottomRight) > 200 && Color.green(rotatedBottomRight) < 60,
                "ROTATE_180 must move top-left marker to bottom-right");
        rotated180.recycle();

        Bitmap flippedH = MainActivity.transformPhoto(
                asymmetrical, ExifInterface.ORIENTATION_FLIP_HORIZONTAL, 1024, false);
        int flippedTopRight = flippedH.getPixel(115, 5);
        require(Color.red(flippedTopRight) > 200 && Color.green(flippedTopRight) < 60,
                "FLIP_HORIZONTAL must mirror top-left marker to top-right");
        flippedH.recycle();
        asymmetrical.recycle();

        // Oversized bitmap is strictly bounded.
        Bitmap oversized = Bitmap.createBitmap(2200, 1100, Bitmap.Config.ARGB_8888);
        Bitmap bounded = MainActivity.transformPhoto(
                oversized, ExifInterface.ORIENTATION_NORMAL, MainActivity.MAX_PHOTO_DIMENSION, true);
        require(bounded != null && Math.max(bounded.getWidth(), bounded.getHeight())
                <= MainActivity.MAX_PHOTO_DIMENSION,
                "Transformed photo must not exceed MAX_PHOTO_DIMENSION");
        require(bounded.getWidth() > bounded.getHeight(), "Scaling must preserve aspect ratio");
        bounded.recycle();

        // Temp file checks for decodeFileBounded and platform ExifInterface reading.
        File dir = context.getCacheDir();
        File missing = new File(dir, "missing-" + UUID.randomUUID() + ".jpg");
        File corrupt = new File(dir, "corrupt-" + UUID.randomUUID() + ".jpg");
        File large = new File(dir, "large-" + UUID.randomUUID() + ".jpg");
        File exifFile = new File(dir, "exif-" + UUID.randomUUID() + ".jpg");
        try {
            require(MainActivity.decodeFileBounded(null, 256) == null
                    && MainActivity.decodeFileBounded(missing, 256) == null,
                    "Missing or null file must return null");

            try (FileOutputStream out = new FileOutputStream(corrupt)) {
                out.write(new byte[]{1, 2, 3, 4, 5, 6});
            }
            require(MainActivity.decodeFileBounded(corrupt, 256) == null,
                    "Corrupt non-image file must return null");

            Bitmap big = Bitmap.createBitmap(1600, 800, Bitmap.Config.ARGB_8888);
            try (FileOutputStream out = new FileOutputStream(large)) {
                require(big.compress(Bitmap.CompressFormat.JPEG, 80, out), "Write large temp JPEG");
            } finally {
                big.recycle();
            }
            Bitmap thumb = MainActivity.decodeFileBounded(large, MainActivity.MAX_THUMBNAIL_DIMENSION);
            require(thumb != null && Math.max(thumb.getWidth(), thumb.getHeight())
                    <= MainActivity.MAX_THUMBNAIL_DIMENSION,
                    "Thumbnail decode must stay within MAX_THUMBNAIL_DIMENSION");
            require(thumb.getWidth() > thumb.getHeight(), "Thumbnail decode must preserve aspect ratio");
            thumb.recycle();

            Bitmap landscape = Bitmap.createBitmap(400, 200, Bitmap.Config.ARGB_8888);
            try (FileOutputStream out = new FileOutputStream(exifFile)) {
                require(landscape.compress(Bitmap.CompressFormat.JPEG, 80, out), "Write EXIF temp JPEG");
            } finally {
                landscape.recycle();
            }
            ExifInterface writer = new ExifInterface(exifFile.getPath());
            writer.setAttribute(ExifInterface.TAG_ORIENTATION,
                    String.valueOf(ExifInterface.ORIENTATION_ROTATE_90));
            writer.saveAttributes();

            try (FileInputStream in = new FileInputStream(exifFile)) {
                require(MainActivity.readExifOrientation(in) == ExifInterface.ORIENTATION_ROTATE_90,
                        "Platform ExifInterface must read ROTATE_90 from InputStream");
            }
            Bitmap oriented = MainActivity.decodeFileBounded(exifFile, MainActivity.MAX_THUMBNAIL_DIMENSION);
            require(oriented != null && oriented.getWidth() < oriented.getHeight()
                    && Math.max(oriented.getWidth(), oriented.getHeight())
                    <= MainActivity.MAX_THUMBNAIL_DIMENSION,
                    "decodeFileBounded must apply EXIF orientation and stay bounded");
            oriented.recycle();
        } catch (IOException failure) {
            throw new AssertionError("Temp photo check failed", failure);
        } finally {
            corrupt.delete();
            large.delete();
            exifFile.delete();
        }
    }

    private static Bundle unmarshalledBadBundle() {
        Parcel parcel = Parcel.obtain();
        byte[] bytes;
        try {
            Bundle source = new Bundle();
            source.putParcelable("data", new FailingParcelable());
            parcel.writeBundle(source);
            bytes = parcel.marshall();
        } finally {
            parcel.recycle();
        }
        Parcel reader = Parcel.obtain();
        try {
            reader.unmarshall(bytes, 0, bytes.length);
            reader.setDataPosition(0);
            return reader.readBundle(InteractionChecks.class.getClassLoader());
        } finally {
            reader.recycle();
        }
    }

    public static final class FailingParcelable implements Parcelable {
        public static final Creator<FailingParcelable> CREATOR = new Creator<>() {
            @Override public FailingParcelable createFromParcel(Parcel in) {
                throw new BadParcelableException("malformed camera payload");
            }

            @Override public FailingParcelable[] newArray(int size) {
                return new FailingParcelable[size];
            }
        };

        @Override public int describeContents() {
            return 0;
        }

        @Override public void writeToParcel(Parcel dest, int flags) {
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
