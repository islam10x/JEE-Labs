package com.example.lab2jee;

import org.junit.jupiter.api.BeforeAll;

import java.io.FileInputStream;
import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Small helper for the integration tests: they call the real server,
 * so WildFly (and the postgres container) must be running.
 * Change the URL with -DbaseUrl=... if your context root is different.
 */
public abstract class ApiTest {
    static final String BASE = System.getProperty("baseUrl",
            "http://localhost:8080/Lab2JEE-1.0-SNAPSHOT/api");
    static final HttpClient http = HttpClient.newHttpClient();
    static final Properties passwords = new Properties();

    @BeforeAll
    static void serverMustBeUp() throws Exception {
        try (FileInputStream in = new FileInputStream("src/main/resources/users.properties")) {
            passwords.load(in);
        } catch (IOException e) {
            // no local passwords file: the authenticated calls will just get 401
        }
        boolean up;
        try {
            up = get("/books").statusCode() == 200;
        } catch (ConnectException e) {
            up = false;
        }
        assumeTrue(up, "server not running at " + BASE + ", skipping");
    }

    static HttpResponse<String> get(String path) throws Exception {
        return send("GET", path, null, null);
    }

    static HttpResponse<String> post(String path, String json, String user) throws Exception {
        return send("POST", path, json, user);
    }

    static HttpResponse<String> send(String method, String path, String json, String user) throws Exception {
        HttpRequest.Builder req = HttpRequest.newBuilder(URI.create(BASE + path))
                .header("Content-Type", "application/json")
                .method(method, json == null
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(json));
        if (user != null) {
            String pass = passwords.getProperty(user, "");
            String token = Base64.getEncoder()
                    .encodeToString((user + ":" + pass).getBytes(StandardCharsets.UTF_8));
            req.header("Authorization", "Basic " + token);
        }
        return http.send(req.build(), HttpResponse.BodyHandlers.ofString());
    }

    static long idOf(String json) {
        Matcher m = Pattern.compile("\"id\"\\s*:\\s*(\\d+)").matcher(json);
        if (!m.find()) throw new IllegalStateException("no id in " + json);
        return Long.parseLong(m.group(1));
    }

    static long createBook() throws Exception {
        var res = post("/books",
                "{\"title\":\"Dune\",\"author\":\"Frank Herbert\",\"isbn\":\"9780441172719\"}", "librarian");
        assertEquals(201, res.statusCode(), res.body());
        return idOf(res.body());
    }

    static long createMember(String name) throws Exception {
        String email = name + System.nanoTime() + "@campus.test";
        var res = post("/members", "{\"name\":\"" + name + "\",\"email\":\"" + email + "\"}", "librarian");
        assertEquals(201, res.statusCode(), res.body());
        return idOf(res.body());
    }

    static String loanJson(long bookId, long memberId) {
        return "{\"bookId\":" + bookId + ",\"memberId\":" + memberId + "}";
    }
}
