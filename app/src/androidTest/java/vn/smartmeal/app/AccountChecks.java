package vn.smartmeal.app;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import android.os.Looper;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import org.json.JSONException;
import org.json.JSONObject;

/** Invoked on the instrumentation thread by MarketChecks. */
final class AccountChecks {
    private static final String EMAIL_ONE = "an@example.com";
    private static final String EMAIL_TWO = "binh@example.com";
    private static final String PASSWORD = "SmartMeal-test-41";
    private static final String SAMPLE_KEY = "profile_and_meals";

    static void run(Context target) {
        String prefix = "account-check-" + UUID.randomUUID() + "-";
        Set<String> files = ConcurrentHashMap.newKeySet();
        Context isolated = new ContextWrapper(target) {
            @Override
            public Context getApplicationContext() {
                return this;
            }

            @Override
            public SharedPreferences getSharedPreferences(String name, int mode) {
                String file = prefix + name;
                files.add(file);
                return super.getSharedPreferences(file, mode);
            }
        };
        try {
            checkAccounts(isolated);
        } catch (InterruptedException | JSONException failure) {
            throw new AssertionError(failure);
        } finally {
            for (String file : files) {
                target.deleteSharedPreferences(file);
            }
        }
    }

    private static void checkAccounts(Context isolated) throws InterruptedException, JSONException {
        Accounts accounts = new Accounts(isolated);
        require(accounts.activeAccount() == null, "Expected a guest session before registration");
        writeSample(accounts.preferences(), "guest");

        require(waitFor(done -> accounts.create("An", " AN@example.com ", PASSWORD, done)) == Accounts.Result.SUCCESS,
                "Create the first normalized account");
        Accounts.Account first = accounts.activeAccount();
        require(first != null && first.displayName.equals("An") && first.email.equals(EMAIL_ONE),
                "The first account should be active");
        require(accounts.preferences().getString(SAMPLE_KEY, null) == null, "Guest data leaked into first account");
        writeSample(accounts.preferences(), "first");
        require(waitFor(done -> accounts.create("Duplicate", EMAIL_ONE, PASSWORD, done)) == Accounts.Result.ALREADY_EXISTS,
                "Duplicate email must be rejected");
        accounts.signOut();
        require(accounts.activeAccount() == null && sample(accounts).equals("guest"), "Sign-out must recover guest data");

        require(waitFor(done -> accounts.create("Bình", EMAIL_TWO, PASSWORD, done)) == Accounts.Result.SUCCESS,
                "Create the second account");
        Accounts.Account second = accounts.activeAccount();
        require(second != null && !second.id.equals(first.id), "Each local account needs its own ID");
        require(accounts.preferences().getString(SAMPLE_KEY, null) == null, "First or guest data leaked into second account");
        writeSample(accounts.preferences(), "second");

        Accounts restored = new Accounts(isolated);
        require(restored.activeAccount() != null && restored.activeAccount().id.equals(second.id)
                && sample(restored).equals("second"), "Session and user preferences must survive reinstantiation");
        require(waitFor(done -> restored.signIn(EMAIL_ONE, "wrong-password", done)) == Accounts.Result.WRONG_CREDENTIALS,
                "Wrong password must be rejected");
        require(sample(restored).equals("second"), "Failed sign-in switched the current account");
        restored.signOut();

        require(waitFor(done -> restored.signIn(" AN@EXAMPLE.COM ", PASSWORD, done)) == Accounts.Result.SUCCESS
                && sample(restored).equals("first"), "Correct password must restore first account data");
        restored.signOut();
        require(waitFor(done -> restored.signIn(EMAIL_TWO, PASSWORD, done)) == Accounts.Result.SUCCESS
                && sample(restored).equals("second"), "Correct password must restore second account data");
        restored.signOut();
        require(sample(restored).equals("guest"), "Guest data must remain usable after both sign-ins");

        SharedPreferences raw = isolated.getSharedPreferences("smartmeal_accounts", Context.MODE_PRIVATE);
        String firstStored = raw.getString("account:" + EMAIL_ONE, "");
        String secondStored = raw.getString("account:" + EMAIL_TWO, "");
        require(!firstStored.contains(PASSWORD) && !secondStored.contains(PASSWORD), "Password is visible in storage");
        JSONObject firstRecord = new JSONObject(firstStored);
        JSONObject secondRecord = new JSONObject(secondStored);
        require(!firstRecord.getString("salt").equals(secondRecord.getString("salt"))
                && !firstRecord.getString("hash").equals(secondRecord.getString("hash")),
                "Identical passwords must have distinct salts and verifiers");
    }

    private static Accounts.Result waitFor(Consumer<Consumer<Accounts.Result>> operation) throws InterruptedException {
        AtomicReference<Accounts.Result> outcome = new AtomicReference<>();
        AtomicBoolean onMain = new AtomicBoolean();
        CountDownLatch complete = new CountDownLatch(1);
        operation.accept(result -> {
            outcome.set(result);
            onMain.set(Looper.myLooper() == Looper.getMainLooper());
            complete.countDown();
        });
        require(complete.await(30, TimeUnit.SECONDS), "Authentication timed out");
        require(onMain.get(), "Authentication callback must run on the main thread");
        return outcome.get();
    }

    private static void writeSample(SharedPreferences prefs, String value) {
        require(prefs.edit().putString(SAMPLE_KEY, value).commit(), "Could not write test preference");
    }

    private static String sample(Accounts accounts) {
        return accounts.preferences().getString(SAMPLE_KEY, "");
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
