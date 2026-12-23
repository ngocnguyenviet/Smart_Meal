package vn.smartmeal.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.util.Patterns;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

import org.json.JSONException;
import org.json.JSONObject;

/** Local credentials and session selection for the offline demo. */
final class Accounts {
    static final int MIN_PASSWORD_LENGTH = 8;
    static final int MAX_PASSWORD_LENGTH = 128;

    private static final String ACCOUNTS_FILE = "smartmeal_accounts";
    private static final String GUEST_FILE = "smartmeal";
    private static final String USER_FILE_PREFIX = "smartmeal_user_";
    private static final String ACCOUNT_PREFIX = "account:";
    private static final String ACTIVE_EMAIL = "active_email";
    private static final int SALT_BYTES = 16;
    private static final int KEY_BITS = 256;
    private static final int ITERATIONS = 600_000;
    private static final int MAX_ITERATIONS = 2_000_000;
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor();
    private static final Object SESSION_LOCK = new Object();
    private static final Map<SharedPreferences, PendingAuth> PENDING_AUTH = new WeakHashMap<>();
    private static long signOutVersion;
    private static long nextRequestId = 1;

    private final Context context;
    private final SharedPreferences credentials;
    private final Handler main = new Handler(Looper.getMainLooper());

    Accounts(Context context) {
        this.context = context.getApplicationContext();
        credentials = this.context.getSharedPreferences(ACCOUNTS_FILE, Context.MODE_PRIVATE);
    }

    Account activeAccount() {
        synchronized (SESSION_LOCK) {
            return readAccount(readString(credentials, ACTIVE_EMAIL));
        }
    }

    Session session() {
        synchronized (SESSION_LOCK) {
            Account active = readAccount(readString(credentials, ACTIVE_EMAIL));
            return new Session(active, preferencesFor(active));
        }
    }

    SharedPreferences preferences() {
        return session().preferences;
    }

    SharedPreferences preferencesFor(Account active) {
        String file = active == null ? GUEST_FILE : USER_FILE_PREFIX + active.id;
        return context.getSharedPreferences(file, Context.MODE_PRIVATE);
    }

    /** Creates a local account and signs in when its record has been saved. */
    void create(String displayName, String email, CharSequence password, Consumer<Result> callback) {
        startCreate(displayName, email, password, callback);
    }

    long startCreate(String displayName, String email, CharSequence password, Consumer<Result> callback) {
        String name = displayName == null ? "" : displayName.trim();
        String address = normalizeEmail(email);
        if (name.isEmpty() || name.length() > 64) {
            report(callback, Result.INVALID_NAME);
            return 0L;
        }
        if (!isEmail(address)) {
            report(callback, Result.INVALID_EMAIL);
            return 0L;
        }
        if (!isValidPassword(password)) {
            report(callback, Result.WEAK_PASSWORD);
            return 0L;
        }

        char[] secret = copyPassword(password);
        PendingAuth auth = registerPendingAuth(callback);
        WORKER.execute(() -> {
            Result result;
            try {
                result = createOnWorker(name, address, secret, auth.version);
            } catch (GeneralSecurityException | JSONException failure) {
                result = Result.STORAGE_ERROR;
            } finally {
                Arrays.fill(secret, '\0');
            }
            completeAuth(auth, result);
        });
        return auth.id;
    }

    void signIn(String email, CharSequence password, Consumer<Result> callback) {
        startSignIn(email, password, callback);
    }

    long startSignIn(String email, CharSequence password, Consumer<Result> callback) {
        String address = normalizeEmail(email);
        if (!isEmail(address) || !isValidPassword(password)) {
            report(callback, Result.WRONG_CREDENTIALS);
            return 0L;
        }

        char[] secret = copyPassword(password);
        PendingAuth auth = registerPendingAuth(callback);
        WORKER.execute(() -> {
            Result result;
            try {
                result = authenticate(address, secret, auth.version);
            } catch (GeneralSecurityException | JSONException | IllegalArgumentException failure) {
                result = Result.STORAGE_ERROR;
            } finally {
                Arrays.fill(secret, '\0');
            }
            completeAuth(auth, result);
        });
        return auth.id;
    }

    boolean attachAuth(long requestId, Consumer<Result> callback) {
        if (requestId == 0L || callback == null) {
            return false;
        }
        PendingAuth auth;
        boolean finished;
        synchronized (SESSION_LOCK) {
            auth = PENDING_AUTH.get(credentials);
            if (auth == null || auth.id != requestId || auth.consumed) {
                return false;
            }
            auth.callback = callback;
            finished = auth.finished;
        }
        if (finished) {
            deliverAuth(auth);
        }
        return true;
    }

    void detachAuth(long requestId) {
        if (requestId == 0L) {
            return;
        }
        synchronized (SESSION_LOCK) {
            PendingAuth auth = PENDING_AUTH.get(credentials);
            if (auth != null && auth.id == requestId) {
                auth.callback = null;
            }
        }
    }

    void signOut() {
        synchronized (SESSION_LOCK) {
            signOutVersion++;
            PENDING_AUTH.remove(credentials);
            credentials.edit().remove(ACTIVE_EMAIL).apply();
        }
    }

    private PendingAuth registerPendingAuth(Consumer<Result> callback) {
        synchronized (SESSION_LOCK) {
            PendingAuth auth = new PendingAuth(nextRequestId++, signOutVersion, callback);
            PENDING_AUTH.put(credentials, auth);
            return auth;
        }
    }

    private void completeAuth(PendingAuth auth, Result result) {
        synchronized (SESSION_LOCK) {
            auth.finished = true;
            auth.result = result;
        }
        deliverAuth(auth);
    }

    private void deliverAuth(PendingAuth auth) {
        main.post(() -> {
            Consumer<Result> target;
            Result outcome;
            synchronized (SESSION_LOCK) {
                if (auth.consumed || !auth.finished || auth.callback == null) {
                    return;
                }
                target = auth.callback;
                outcome = (auth.result == Result.SUCCESS && auth.version != signOutVersion)
                        ? Result.CANCELED : auth.result;
                auth.consumed = true;
                auth.callback = null;
                if (PENDING_AUTH.get(credentials) == auth) {
                    PENDING_AUTH.remove(credentials);
                }
            }
            target.accept(outcome);
        });
    }

    private Result createOnWorker(String name, String email, char[] password, long version)
            throws GeneralSecurityException, JSONException {
        if (credentials.contains(ACCOUNT_PREFIX + email)) {
            return Result.ALREADY_EXISTS;
        }

        byte[] salt = new byte[SALT_BYTES];
        new SecureRandom().nextBytes(salt);
        byte[] hash = derive(password, salt, ITERATIONS);
        try {
            String record = new JSONObject()
                    .put("id", UUID.randomUUID().toString())
                    .put("displayName", name)
                    .put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
                    .put("hash", Base64.encodeToString(hash, Base64.NO_WRAP))
                    .put("iterations", ITERATIONS)
                    .toString();
            return activate(email, record, version);
        } finally {
            Arrays.fill(hash, (byte) 0);
        }
    }

    private Result authenticate(String email, char[] password, long version)
            throws GeneralSecurityException, JSONException {
        String key = ACCOUNT_PREFIX + email;
        if (!credentials.contains(key)) {
            return Result.WRONG_CREDENTIALS;
        }
        String stored = readString(credentials, key);
        if (stored == null) {
            return Result.STORAGE_ERROR;
        }

        JSONObject record = new JSONObject(stored);
        Object rawSalt = record.opt("salt");
        Object rawHash = record.opt("hash");
        Object rawIterations = record.opt("iterations");
        if (!(rawSalt instanceof String) || !(rawHash instanceof String)
                || !(rawIterations instanceof Integer)) {
            return Result.STORAGE_ERROR;
        }
        byte[] salt = Base64.decode((String) rawSalt, Base64.NO_WRAP);
        byte[] expected = Base64.decode((String) rawHash, Base64.NO_WRAP);
        int iterations = (Integer) rawIterations;
        if (salt.length != SALT_BYTES || expected.length != KEY_BITS / Byte.SIZE
                || iterations < ITERATIONS || iterations > MAX_ITERATIONS || readAccount(email) == null) {
            return Result.STORAGE_ERROR;
        }

        byte[] actual = derive(password, salt, iterations);
        boolean matches;
        try {
            matches = MessageDigest.isEqual(expected, actual);
        } finally {
            Arrays.fill(actual, (byte) 0);
            Arrays.fill(expected, (byte) 0);
        }
        return matches ? activate(email, null, version) : Result.WRONG_CREDENTIALS;
    }

    private Result activate(String email, String newRecord, long version) {
        synchronized (SESSION_LOCK) {
            if (version != signOutVersion) {
                return Result.CANCELED;
            }
            String previous = readString(credentials, ACTIVE_EMAIL);
            SharedPreferences.Editor change = credentials.edit().putString(ACTIVE_EMAIL, email);
            if (newRecord != null) {
                change.putString(ACCOUNT_PREFIX + email, newRecord);
            }
            if (change.commit()) {
                return Result.SUCCESS;
            }

            SharedPreferences.Editor rollback = credentials.edit();
            if (previous == null) {
                rollback.remove(ACTIVE_EMAIL);
            } else {
                rollback.putString(ACTIVE_EMAIL, previous);
            }
            if (newRecord != null) {
                rollback.remove(ACCOUNT_PREFIX + email);
            }
            rollback.apply();
            return Result.STORAGE_ERROR;
        }
    }

    private Account readAccount(String email) {
        if (email == null) {
            return null;
        }
        String normalized = normalizeEmail(email);
        if (normalized.isEmpty() || !normalized.equals(email)) {
            return null;
        }
        String stored = readString(credentials, ACCOUNT_PREFIX + email);
        if (stored == null) {
            return null;
        }
        try {
            JSONObject record = new JSONObject(stored);
            Object rawId = record.opt("id");
            Object rawName = record.opt("displayName");
            if (!(rawId instanceof String) || !(rawName instanceof String)) {
                return null;
            }
            String id = UUID.fromString((String) rawId).toString();
            String name = ((String) rawName).trim();
            return name.isEmpty() || name.length() > 64 ? null : new Account(id, name, email);
        } catch (JSONException | IllegalArgumentException invalid) {
            return null;
        }
    }

    private static String readString(SharedPreferences prefs, String key) {
        try {
            return prefs.getString(key, null);
        } catch (ClassCastException invalid) {
            return null;
        }
    }

    private void report(Consumer<Result> callback, Result result) {
        main.post(() -> callback.accept(result));
    }

    private static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private static boolean isEmail(String email) {
        return email.length() <= 254 && Patterns.EMAIL_ADDRESS.matcher(email).matches();
    }

    private static boolean isValidPassword(CharSequence password) {
        if (password == null || password.length() < MIN_PASSWORD_LENGTH
                || password.length() > MAX_PASSWORD_LENGTH) {
            return false;
        }
        for (int index = 0; index < password.length(); index++) {
            if (!Character.isWhitespace(password.charAt(index))) {
                return true;
            }
        }
        return false;
    }

    private static char[] copyPassword(CharSequence password) {
        char[] copy = new char[password.length()];
        for (int index = 0; index < copy.length; index++) {
            copy[index] = password.charAt(index);
        }
        return copy;
    }

    private static byte[] derive(char[] password, byte[] salt, int iterations)
            throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, KEY_BITS);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } finally {
            spec.clearPassword();
        }
    }

    enum Result {
        SUCCESS, INVALID_NAME, INVALID_EMAIL, WEAK_PASSWORD, ALREADY_EXISTS,
        WRONG_CREDENTIALS, STORAGE_ERROR, CANCELED
    }

    static final class Session {
        final Account account;
        final SharedPreferences preferences;

        private Session(Account account, SharedPreferences preferences) {
            this.account = account;
            this.preferences = preferences;
        }

        String id() {
            return account == null ? "guest" : account.id;
        }
    }

    private static final class PendingAuth {
        final long id;
        final long version;
        boolean finished;
        Result result;
        boolean consumed;
        Consumer<Result> callback;

        private PendingAuth(long id, long version, Consumer<Result> callback) {
            this.id = id;
            this.version = version;
            this.callback = callback;
        }
    }

    static final class Account {
        final String id;
        final String displayName;
        final String email;

        private Account(String id, String displayName, String email) {
            this.id = id;
            this.displayName = displayName;
            this.email = email;
        }
    }
}
