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
        }
        finally
        {
            mock.dispatcher().executorService().shutdownNow();
        }
        System.out.println("Offline hiscores transport passed (" + checks + " checks).");
    }
}
