package app.taskmaster;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.net.UnknownHostException;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import okhttp3.EventListener;
import okhttp3.OkHttpClient;
import okhttp3.Protocol;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import okio.Buffer;

/** A terminal application interceptor answers every request before DNS or sockets. */
public final class HiscoresClientTest
{
    private static int checks;

    private static void check(boolean ok, String message)
    {
        if (!ok) throw new AssertionError(message);
        checks++;
    }

    public static void main(String[] args) throws Exception
    {
        AtomicInteger created = new AtomicInteger();
        AtomicInteger status = new AtomicInteger();
        AtomicReference<Request> captured = new AtomicReference<>();
        AtomicReference<String> replyOverride = new AtomicReference<>();
        OkHttpClient mock = new OkHttpClient.Builder()
            .dns(host -> { throw new UnknownHostException("Offline test"); })
            .eventListenerFactory(call ->
            {
                created.incrementAndGet();
                return EventListener.NONE;
            })
            .addInterceptor(chain ->
            {
                captured.set(chain.request());
                if (status.get() == 0) throw new IOException("Offline");
                String reply = status.get() == 200 ? "{\"ok\":true,\"name\":\"Oak Leaf\"}"
                    : status.get() == 409 ? "{\"error\":\"This character is already listed.\"}" : "{}";
                if (replyOverride.get() != null) reply = replyOverride.get();
                return new Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                    .code(status.get()).message("Fixture").body(ResponseBody.create(null, reply)).build();
            }).build();
        try
        {
            String token = UUID.randomUUID().toString();
            Gson gson = new Gson();
            HiscoresClient disabled = new HiscoresClient(new TrackerConfig() {}, mock, gson);
            AtomicInteger callbacks = new AtomicInteger();
            for (String action : Set.of("join", "remove"))
                check(!disabled.send(action, "Oakleaf", token, value -> callbacks.incrementAndGet()), "default off");
            check(!disabled.send("progress", "Oak Leaf", token, 3, 12, callbacks::set), "no progress by default");
            TrackerConfig revoked = new TrackerConfig()
            {
                private boolean enabled = true;
                @Override public boolean publishCharacters()
                {
                    boolean prior = enabled;
                    enabled = false;
                    return prior;
                }
            };
            check(!new HiscoresClient(revoked, mock, gson).send("join", "Oakleaf", token,
                value -> callbacks.incrementAndGet()), "recheck immediately before network activity");
            TrackerConfig enabled = new TrackerConfig()
            {
                @Override public boolean publishCharacters() { return true; }
            };
            HiscoresClient client = new HiscoresClient(enabled, mock, gson);
            check(!client.send("update", "Oakleaf", token, callbacks::set), "unknown operation");
            check(!client.send("join", "Oakleaf", "bad", callbacks::set), "invalid code");
            check(!client.send("remove", "Oakleaf", "00000000-0000-1000-8000-000000000000", callbacks::set),
                "only version 4 UUIDs");
            for (String name : new String[]{null, "", "- -", "bad/name", "name\n", "TooLongForOSRS"})
                check(!client.send("join", name, token, callbacks::set), "invalid name");
            for (String action : Set.of("join", "progress"))
            {
                for (int[] invalid : new int[][]{{0, 10}, {3, -1}, {8, 0}, {3, 101}, {-1, 0}})
                    check(!client.send(action, "Oak Leaf", token, invalid[0], invalid[1], callbacks::set), "bad pair");
            }
            check(!client.send("progress", "Oak Leaf", token, 0, -1, callbacks::set), "unsynced update");
            check(created.get() == 0 && callbacks.get() == 0 && captured.get() == null, "no call created");

            int count = 0;
            for (int code : new int[]{201, 200, 403, 409, 429, 503, 0})
            {
                status.set(code);
                String action = code == 200 ? "remove" : "join";
                CompletableFuture<Integer> response = new CompletableFuture<>();
                check(client.send(action, "Oak\u00a0Leaf", token, response::complete), "queued");
                check(response.get(5, TimeUnit.SECONDS) == code, "HTTP status or zero");
                check(created.get() == ++count, "one call");
                Request request = captured.getAndSet(null);
                check(request.method().equals("POST") && request.url().toString().equals(
                    "https://task-master-hiscores.tyleralthouse1994.chatgpt.site/api/board"), "fixed endpoint");
                check(request.headers().size() == 1 && "runelite-v1".equals(request.header("X-Task-Master-Client")),
                    "only client header, no cookies, name, code or Origin");
                check(request.body().contentType().toString().startsWith("application/json"), "JSON");
                Buffer body = new Buffer();
                request.body().writeTo(body);
                JsonObject data = gson.fromJson(body.readUtf8(), JsonObject.class);
                check(data.keySet().equals(Set.of("action", "name", "removalCode", "consent")), "no gameplay data");
                check(action.equals(data.get("action").getAsString()) && "Oak Leaf".equals(data.get("name").getAsString())
                    && token.equals(data.get("removalCode").getAsString()) && data.get("consent").getAsBoolean(),
                    "consented membership only");
            }
            status.set(404);
            CompletableFuture<Integer> missing = new CompletableFuture<>();
            check(client.send("remove", "Oak Leaf", token, missing::complete), "unrecognized error queued");
            check(missing.get(5, TimeUnit.SECONDS) == 0, "unrecognized 404 retains the removal code");
            status.set(200);
            CompletableFuture<Integer> wrong = new CompletableFuture<>();
            check(client.send("join", "Birch", token, wrong::complete), "mismatched response queued");
            check(wrong.get(5, TimeUnit.SECONDS) == 0, "no membership from a mismatched display name");
            for (String action : Set.of("join", "progress", "remove"))
            {
                CompletableFuture<Integer> response = new CompletableFuture<>();
                check(client.send(action, "Oak Leaf", token, 7, 100, response::complete), "membership action");
                check(response.get(5, TimeUnit.SECONDS) == 200, "confirmed");
                Buffer body = new Buffer();
                captured.getAndSet(null).body().writeTo(body);
                JsonObject data = gson.fromJson(body.readUtf8(), JsonObject.class);
                check(action.equals(data.get("action").getAsString()) && data.get("consent").getAsBoolean()
                    && token.equals(data.get("removalCode").getAsString()), "same consent and code on every action");
                if (action.equals("remove"))
                    check(data.keySet().equals(Set.of("action", "name", "removalCode", "consent")), "no progress on removal");
                else
                {
                    check(data.keySet().equals(Set.of("action", "name", "removalCode", "consent", "tier", "percent")),
                        "only the two progress fields");
                    check(data.get("tier").toString().equals("7") && data.get("percent").toString().equals("100"),
                        "integer tier and percentage");
                }
            }
            for (String answer : new String[]{"{\"ok\":\"true\",\"name\":\"Oak Leaf\"}", "<html>Error</html>",
                "{\"name\":\"Oak Leaf\"}", "{\"ok\":true,\"name\":\"Pine\"}"})
            {
                replyOverride.set(answer);
                CompletableFuture<Integer> malformed = new CompletableFuture<>();
                check(client.send("progress", "Oak Leaf", token, 1, 0, malformed::complete), "valid lower bounds");
                check(malformed.get(5, TimeUnit.SECONDS) == 0, "no false verification");
            }
            status.set(404);
            for (String detail : new String[]{"No matching entry. Check your code.", "No regular OSRS Hiscores entry"})
            {
                replyOverride.set("{\"error\":\"" + detail + "\"}");
                CompletableFuture<Integer> gone = new CompletableFuture<>();
                check(client.send("progress", "Oak Leaf", token, 3, 50, gone::complete), "progress queued");
                check(gone.get(5, TimeUnit.SECONDS) == (detail.startsWith("No matching entry.") ? 404 : 0),
                    "only an explicit missing membership can pause updates");
            }
        }
        finally
        {
            mock.dispatcher().executorService().shutdownNow();
        }
        System.out.println("Offline hiscores transport passed (" + checks + " checks).");
    }
}
