package ua.studyplanner.classroom.integration;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import ua.studyplanner.classroom.config.ClassroomConfig;

@Component
public class ClassroomClient {

    public static final String SCOPES =
        "https://www.googleapis.com/auth/classroom.courses.readonly https://www.googleapis.com/auth/classroom.coursework.me.readonly";
    private static final String API = "https://classroom.googleapis.com/v1";
    private static final int MAX_PAGES = 50;
    private final ClassroomConfig config;
    private final RestClient http;

    @Autowired
    public ClassroomClient(ClassroomConfig config) {
        this.config = config;
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(10000);
        factory.setReadTimeout(20000);
        http = RestClient.builder().requestFactory(factory).build();
    }

    public ClassroomClient(ClassroomConfig config, RestClient http) {
        this.config = config;
        this.http = http;
    }

    public record Course(String id, String name, String section, String url) {}

    public record Work(String id, Map<String, Object> raw) {}

    static String encode(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }

    public String authorizationUrl(String state, String challenge) {
        return (
            "https://accounts.google.com/o/oauth2/v2/auth?response_type=code&access_type=offline&prompt=consent&scope=" +
            encode(SCOPES) +
            "&client_id=" +
            encode(config.clientId()) +
            "&redirect_uri=" +
            encode(config.redirectUri()) +
            "&state=" +
            encode(state) +
            "&code_challenge_method=S256&code_challenge=" +
            encode(challenge)
        );
    }

    public Map<String, Object> exchange(String code, String verifier) {
        return token(
            Map.of(
                "grant_type",
                "authorization_code",
                "code",
                code,
                "redirect_uri",
                config.redirectUri(),
                "code_verifier",
                verifier
            )
        );
    }

    public String accessToken(String refresh) {
        return Objects.requireNonNull(
            (String) token(Map.of("grant_type", "refresh_token", "refresh_token", refresh)).get("access_token")
        );
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> token(Map<String, String> values) {
        var form = new LinkedMultiValueMap<String, String>();
        values.forEach(form::add);
        form.add("client_id", config.clientId());
        form.add("client_secret", config.clientSecret());
        return http
            .post()
            .uri("https://oauth2.googleapis.com/token")
            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
            .body(form)
            .retrieve()
            .body(Map.class);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> get(String url, String access) {
        return http
            .get()
            .uri(java.net.URI.create(url))
            .headers(h -> h.setBearerAuth(access))
            .retrieve()
            .body(Map.class);
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> pages(String base, String key, String access) {
        var result = new ArrayList<Map<String, Object>>();
        String page = null;
        int count = 0;
        do {
            if (++count > MAX_PAGES) throw new IllegalStateException("Classroom page limit");
            var response = get(base + (page == null ? "" : "&pageToken=" + encode(page)), access);
            result.addAll((List<Map<String, Object>>) response.getOrDefault(key, List.of()));
            page = (String) response.get("nextPageToken");
        } while (page != null);
        return result;
    }

    public List<Course> courses(String access) {
        var result = new ArrayList<Course>();
        for (var c : pages(API + "/courses?courseStates=ACTIVE&studentId=me&pageSize=100", "courses", access))
            result.add(
                new Course(
                    (String) c.get("id"),
                    (String) c.getOrDefault("name", ""),
                    (String) c.getOrDefault("section", ""),
                    (String) c.get("alternateLink")
                )
            );
        return result;
    }

    public List<Map<String, Object>> courseWork(String access, String courseId) {
        return pages(
            API + "/courses/" + encode(courseId) + "/courseWork?courseWorkStates=PUBLISHED&pageSize=100",
            "courseWork",
            access
        );
    }

    public Map<String, String> submissions(String access, String courseId) {
        var result = new HashMap<String, String>();
        for (var s : pages(
            API + "/courses/" + encode(courseId) + "/courseWork/-/studentSubmissions?userId=me&pageSize=100",
            "studentSubmissions",
            access
        ))
            if (s.get("courseWorkId") != null) result.put(
                (String) s.get("courseWorkId"),
                String.valueOf(s.getOrDefault("state", "NEW"))
            );
        return result;
    }
}
