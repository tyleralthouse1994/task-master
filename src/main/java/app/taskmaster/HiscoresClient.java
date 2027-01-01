package app.taskmaster;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.util.concurrent.TimeUnit;
import java.util.function.IntConsumer;
import okhttp3.Authenticator;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.CookieJar;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/** Opt-in membership and earned tier progress. Official scores come from OSRS. */
final class HiscoresClient
{
    private static final String ENDPOINT = "https://task-master-hiscores.tyleralthouse1994.chatgpt.site/api/board";
    private static final MediaType JSON = MediaType.get("application/json");
    private final TrackerConfig config;
    private final OkHttpClient http;
    private final Gson gson;

    HiscoresClient(TrackerConfig config, OkHttpClient http, Gson gson)
    {
        this.config = config;
        this.gson = gson;
        this.http = http.newBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .retryOnConnectionFailure(false)
            .authenticator(Authenticator.NONE)
            .cookieJar(CookieJar.NO_COOKIES)
            .cache(null)
            .callTimeout(15, TimeUnit.SECONDS)
            .build();
    }

    // False means nothing was queued. The callback receives only the HTTP
    // status on OkHttp's worker thread, or zero if no response arrived.
    boolean send(String action, String name, String removalCode, IntConsumer callback)
    {
        return send(action, name, removalCode, 0, -1, callback);
    }

    boolean send(String action, String name, String removalCode, int tier, int percent, IntConsumer callback)
    {
        if (!config.publishCharacters()) return false;
        boolean join = "join".equals(action);
        boolean progress = "progress".equals(action);
        if (!join && !progress && !"remove".equals(action)) return false;
        boolean synced = HiscoresEnrollment.synced(tier, percent);
        if (!synced && (progress || join && (tier != 0 || percent != -1))) return false;
        if (name == null || removalCode == null || callback == null) return false;
        String display = name.replace('\u00a0', ' ').replace('_', ' ');
        if (!display.matches("[A-Za-z0-9 -]{1,12}") || !display.matches(".*[A-Za-z0-9].*")) return false;
        if (!removalCode.matches("(?i)[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}"))
            return false;

        JsonObject payload = new JsonObject();
        payload.addProperty("action", action);
        payload.addProperty("name", display.trim());
        payload.addProperty("removalCode", removalCode);
        payload.addProperty("consent", true);
        if (synced && (join || progress))
        {
            payload.addProperty("tier", tier);
            payload.addProperty("percent", percent);
        }
        Request request = new Request.Builder()
            .url(ENDPOINT)
            .header("X-Task-Master-Client", "runelite-v1")
            .post(RequestBody.create(JSON, gson.toJson(payload)))
            .build();
        return enqueue(request, new Callback()
        {
            @Override public void onFailure(Call call, IOException error)
            {
                callback.accept(0);
            }

            @Override public void onResponse(Call call, Response response)
            {
                int status;
                try (Response ignored = response)
                {
                    status = result(response, display.trim(), action);
                }
                catch (IOException | JsonParseException | IllegalStateException | UnsupportedOperationException ex)
                {
                    status = 0;
                }
                callback.accept(status);
            }
        });
    }

    // A hosting error page must never mark a join complete or erase a removal key.
    private int result(Response response, String name, String action) throws IOException
    {
        int status = response.code();
        if (status != 200 && status != 404 && status != 409) return status;
        JsonObject answer = gson.fromJson(response.peekBody(1024).string(), JsonObject.class);
        if (answer == null) return 0;
        if (status == 200)
            return answer.has("ok") && answer.get("ok").isJsonPrimitive() && answer.getAsJsonPrimitive("ok").isBoolean()
                && answer.get("ok").getAsBoolean() && answer.has("name") && answer.get("name").isJsonPrimitive()
                && answer.getAsJsonPrimitive("name").isString() && name.equalsIgnoreCase(answer.get("name").getAsString()) ? 200 : 0;
        if (!answer.has("error") || !answer.get("error").isJsonPrimitive() || !answer.getAsJsonPrimitive("error").isString()) return 0;
        String error = answer.get("error").getAsString();
        if (status == 404 && (action.equals("join") ? error.startsWith("No regular OSRS Hiscores entry")
            : error.startsWith("No matching entry."))) return 404;
        if (status == 409 && action.equals("join") && error.startsWith("This character is already listed.")) return 409;
        return 0;
    }

    private boolean enqueue(Request request, Callback callback)
    {
        if (!config.publishCharacters()) return false;
        http.newCall(request).enqueue(callback);
        return true;
    }
}
