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
        checkAccountLifecycleAndIsolation(target);
        checkCorruptedAccountRecords(target);
        checkSessionConsistencyAndRecreation(target);
    }

    static void checkAccountLifecycleAndIsolation(Context target) {
        withIsolatedContext(target, isolated -> {
            try {
                checkAccounts(isolated);
            } catch (InterruptedException | JSONException failure) {
                throw new AssertionError(failure);
            }
        });
    }

    static void checkCorruptedAccountRecords(Context target) {
        withIsolatedContext(target, isolated -> {
            try {
                Accounts accounts = new Accounts(isolated);
                require(waitFor(done -> accounts.create("An", EMAIL_ONE, PASSWORD, done)) == Accounts.Result.SUCCESS,
                        "Create valid baseline account");
                Accounts.Account valid = accounts.activeAccount();
                require(valid != null && valid.email.equals(EMAIL_ONE), "Baseline account active");
                writeSample(accounts.preferencesFor(valid), "an-data");
                accounts.signOut();
                writeSample(accounts.preferences(), "guest-data");

                SharedPreferences raw = isolated.getSharedPreferences("smartmeal_accounts", Context.MODE_PRIVATE);

                // Wrong preference type for active_email must not crash startup.
                require(raw.edit().putInt("active_email", 12345).commit(), "Seed wrong active_email type");
                Accounts.Session session = accounts.session();
                require(session.account == null && "guest".equals(session.id())
                        && "guest-data".equals(session.preferences.getString(SAMPLE_KEY, "")),
                        "Wrong-type active_email must fall back safely to guest");

                // Wrong preference type for account record must fall back to guest and fail sign-in cleanly.
                String badTypeEmail = "wrongtype@example.com";
                require(raw.edit().putString("active_email", badTypeEmail)
                        .putBoolean("account:" + badTypeEmail, true).commit(), "Seed wrong-type account record");
                require(accounts.activeAccount() == null && accounts.session().account == null,
                        "Wrong-type account record must fall back to guest");
                require(waitFor(done -> accounts.signIn(badTypeEmail, PASSWORD, done)) == Accounts.Result.STORAGE_ERROR,
                        "Sign-in to wrong-type account record must report STORAGE_ERROR");

                // Malformed JSON, null displayName, non-UUID id, and oversized displayName must fall back to guest.
                String[] badRecords = {
                        "not-json",
                        new JSONObject().put("id", "not-a-uuid").put("displayName", "Bad").toString(),
                        new JSONObject().put("id", "../smartmeal").put("displayName", "Bad").toString(),
                        new JSONObject().put("id", UUID.randomUUID().toString()).put("displayName", JSONObject.NULL).toString(),
                        new JSONObject().put("id", UUID.randomUUID().toString()).put("displayName", 999).toString(),
                        new JSONObject().put("id", UUID.randomUUID().toString()).put("displayName", "   ").toString(),
                        new JSONObject().put("id", UUID.randomUUID().toString())
                                .put("displayName", new String(new char[65]).replace('\0', 'a')).toString()
                };
                for (int i = 0; i < badRecords.length; i++) {
                    String badEmail = "bad" + i + "@example.com";
                    require(raw.edit().putString("active_email", badEmail)
                            .putString("account:" + badEmail, badRecords[i]).commit(), "Seed bad record " + i);
                    require(accounts.activeAccount() == null, "Bad account record #" + i + " must be ignored");
                    require(waitFor(done -> accounts.signIn(badEmail, PASSWORD, done)) == Accounts.Result.STORAGE_ERROR,
                            "Sign-in to corrupted record #" + i + " must report STORAGE_ERROR");
                }

                // Valid sibling account and its data must remain completely usable.
                require(waitFor(done -> accounts.signIn(EMAIL_ONE, PASSWORD, done)) == Accounts.Result.SUCCESS,
                        "Valid account must still sign in after corrupted sibling records");
                Accounts.Session restored = accounts.session();
                require(restored.account != null && restored.account.id.equals(valid.id)
                        && "an-data".equals(restored.preferences.getString(SAMPLE_KEY, "")),
                        "Valid account ID and preferences must survive corrupted records");
            } catch (InterruptedException | JSONException failure) {
                throw new AssertionError(failure);
            }
        });
    }

    static void checkSessionConsistencyAndRecreation(Context target) {
        withIsolatedContext(target, isolated -> {
            try {
                Accounts accounts = new Accounts(isolated);
                writeSample(accounts.session().preferences, "guest-session");
                require(waitFor(done -> accounts.create("An", EMAIL_ONE, PASSWORD, done)) == Accounts.Result.SUCCESS,
                        "Create account one");
                Accounts.Session userOne = accounts.session();
                require(userOne.account != null && userOne.account.email.equals(EMAIL_ONE), "User one active");
                writeSample(userOne.preferences, "user-one-session");
                accounts.signOut();
                require(accounts.session().account == null
                        && "guest-session".equals(accounts.session().preferences.getString(SAMPLE_KEY, "")),
                        "Guest session restored cleanly on sign-out");

                // Simulate Activity recreation during slow sign-in: detach old callback, attach new callback.
                AtomicBoolean oldCalled = new AtomicBoolean();
                AtomicReference<Accounts.Result> reattachedOutcome = new AtomicReference<>();
                CountDownLatch reattachedDone = new CountDownLatch(1);
                long requestId = accounts.startSignIn(EMAIL_ONE, PASSWORD, result -> oldCalled.set(true));
                require(requestId != 0L, "Async sign-in must allocate a request ID");
                accounts.detachAuth(requestId);
                Accounts recreated = new Accounts(isolated);
                boolean attached = recreated.attachAuth(requestId, result -> {
                    reattachedOutcome.set(result);
                    reattachedDone.countDown();
                });
                require(attached, "Recreated host must be able to attach to in-flight auth");
                require(reattachedDone.await(30, TimeUnit.SECONDS), "Reattached auth timed out");
                require(!oldCalled.get(), "Detached old host callback must not run");
                require(reattachedOutcome.get() == Accounts.Result.SUCCESS,
                        "Reattached host must receive SUCCESS");
                Accounts.Session synced = recreated.session();
                require(synced.account != null && synced.account.id.equals(userOne.account.id)
                        && "user-one-session".equals(synced.preferences.getString(SAMPLE_KEY, "")),
                        "Session snapshot must match newly activated account and its preferences");

                // Simulate error completion while detached (recreation finishes after worker fails).
                recreated.signOut();
                AtomicBoolean oldFailCalled = new AtomicBoolean();
                long failedRequest = recreated.startSignIn(EMAIL_ONE, "wrong-password",
                        result -> oldFailCalled.set(true));
                recreated.detachAuth(failedRequest);
                withIsolatedContext(target, barrierContext -> {
                    try {
                        Accounts probe = new Accounts(barrierContext);
                        require(waitFor(done -> probe.signIn("barrier@example.com", PASSWORD, done))
                                == Accounts.Result.WRONG_CREDENTIALS, "Worker barrier must complete");
                    } catch (InterruptedException failure) {
                        throw new AssertionError(failure);
                    }
                });
                AtomicReference<Accounts.Result> failedOutcome = new AtomicReference<>();
                CountDownLatch failedDone = new CountDownLatch(1);
                Accounts recreatedAfterError = new Accounts(isolated);
                require(recreatedAfterError.attachAuth(failedRequest, result -> {
                    failedOutcome.set(result);
                    failedDone.countDown();
                }), "Recreated host must receive completed failure result after detach");
                require(failedDone.await(30, TimeUnit.SECONDS), "Reattached failed auth timed out");
                require(!oldFailCalled.get() && failedOutcome.get() == Accounts.Result.WRONG_CREDENTIALS,
                        "Reattached host must receive WRONG_CREDENTIALS");
                require(recreatedAfterError.session().account == null,
                        "Failed sign-in must keep guest session");

                // Sign-out / guest entry during in-flight auth must cancel activation and prevent cross-account writes.
                AtomicReference<Accounts.Result> canceledOutcome = new AtomicReference<>();
                CountDownLatch canceledDone = new CountDownLatch(1);
                recreatedAfterError.startSignIn(EMAIL_ONE, PASSWORD, result -> {
                    canceledOutcome.set(result);
                    canceledDone.countDown();
                });
                recreatedAfterError.signOut();
                require(canceledDone.await(30, TimeUnit.SECONDS), "Canceled auth callback timed out");
                require(canceledOutcome.get() == Accounts.Result.CANCELED,
                        "Sign-out during in-flight auth must cancel activation");
                Accounts.Session guestAfterCancel = recreatedAfterError.session();
                require(guestAfterCancel.account == null
                        && "guest-session".equals(guestAfterCancel.preferences.getString(SAMPLE_KEY, "")),
                        "Guest session must stay active and isolated after canceled sign-in");
            } catch (InterruptedException failure) {
                throw new AssertionError(failure);
            }
        });
    }

    private static void withIsolatedContext(Context target, Consumer<Context> test) {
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
            test.accept(isolated);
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
