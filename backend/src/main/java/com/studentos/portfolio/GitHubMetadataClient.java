package com.studentos.portfolio;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.studentos.common.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@Component
public class GitHubMetadataClient {

    private static final String API = "https://api.github.com";

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final String accessToken;

    public GitHubMetadataClient(ObjectMapper objectMapper,
                                @Value("${studentos.github.token:${GITHUB_TOKEN:}}") String accessToken) {
        this.objectMapper = objectMapper;
        this.accessToken = accessToken == null ? "" : accessToken.trim();
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    public boolean isAuthenticatedApiEnabled() {
        return !accessToken.isBlank();
    }

    public Optional<RepositoryMetadata> fetchPublicRepository(String owner, String repo) {
        validateSegment(owner);
        validateSegment(repo);
        try {
            JsonNode root = getJson(API + "/repos/" + encode(owner) + "/" + encode(repo));
            if (root == null || root.has("message") && root.path("message").asText("").equalsIgnoreCase("Not Found")) {
                return Optional.empty();
            }
            RepositoryMetadata metadata = new RepositoryMetadata(
                    root.path("owner").path("login").asText(owner),
                    root.path("name").asText(repo),
                    root.path("full_name").asText(owner + "/" + repo),
                    text(root, "description"),
                    root.path("html_url").asText("https://github.com/" + owner + "/" + repo),
                    text(root, "language"),
                    topics(root.path("topics")),
                    root.path("stargazers_count").isNumber() ? root.path("stargazers_count").asInt() : null,
                    root.path("forks_count").isNumber() ? root.path("forks_count").asInt() : null,
                    parseDate(text(root, "created_at")),
                    parseDate(text(root, "updated_at")),
                    readmeExists(owner, repo),
                    languages(owner, repo)
            );
            return Optional.of(metadata);
        } catch (IOException | InterruptedException ex) {
            if (ex instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new ApiException(HttpStatus.BAD_GATEWAY, "GitHub data could not be refreshed.");
        }
    }

    public List<RepositoryMetadata> fetchPublicRepositories(String username, int limit) {
        validateSegment(username);
        int safeLimit = Math.max(1, Math.min(50, limit));
        try {
            JsonNode root = getJson(API + "/users/" + encode(username) + "/repos?per_page=" + safeLimit + "&sort=updated");
            if (root == null || !root.isArray()) {
                return List.of();
            }
            List<RepositoryMetadata> repositories = new ArrayList<>();
            for (JsonNode node : root) {
                String name = node.path("name").asText();
                if (name == null || name.isBlank()) {
                    continue;
                }
                repositories.add(new RepositoryMetadata(
                        node.path("owner").path("login").asText(username),
                        name,
                        node.path("full_name").asText(username + "/" + name),
                        text(node, "description"),
                        node.path("html_url").asText("https://github.com/" + username + "/" + name),
                        text(node, "language"),
                        topics(node.path("topics")),
                        node.path("stargazers_count").isNumber() ? node.path("stargazers_count").asInt() : null,
                        node.path("forks_count").isNumber() ? node.path("forks_count").asInt() : null,
                        parseDate(text(node, "created_at")),
                        parseDate(text(node, "updated_at")),
                        false,
                        Map.of()
                ));
            }
            return repositories;
        } catch (IOException | InterruptedException ex) {
            if (ex instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new ApiException(HttpStatus.BAD_GATEWAY, "GitHub repositories are unavailable right now.");
        }
    }

    private JsonNode getJson(String url) throws IOException, InterruptedException {
        URI uri = URI.create(url);
        if (!"https".equals(uri.getScheme()) || !"api.github.com".equalsIgnoreCase(uri.getHost())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only GitHub API requests are allowed.");
        }
        HttpRequest.Builder builder = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(8))
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "StudentOS-AI")
                .GET();
        if (!accessToken.isBlank()) {
            builder.header("Authorization", "Bearer " + accessToken);
        }
        HttpRequest request = builder.build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 404) {
            return null;
        }
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "GitHub data could not be refreshed.");
        }
        return objectMapper.readTree(response.body());
    }

    private boolean readmeExists(String owner, String repo) throws IOException, InterruptedException {
        try {
            return getJson(API + "/repos/" + encode(owner) + "/" + encode(repo) + "/readme") != null;
        } catch (ApiException ex) {
            return false;
        }
    }

    private Map<String, Long> languages(String owner, String repo) throws IOException, InterruptedException {
        JsonNode root = getJson(API + "/repos/" + encode(owner) + "/" + encode(repo) + "/languages");
        if (root == null || !root.isObject()) {
            return Map.of();
        }
        java.util.LinkedHashMap<String, Long> values = new java.util.LinkedHashMap<>();
        Iterator<Map.Entry<String, JsonNode>> fields = root.fields();
        while (fields.hasNext()) {
            Map.Entry<String, JsonNode> field = fields.next();
            if (field.getValue().isNumber()) {
                values.put(field.getKey(), field.getValue().asLong());
            }
        }
        return values;
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.path(field);
        return value.isMissingNode() || value.isNull() ? null : value.asText();
    }

    private static List<String> topics(JsonNode node) {
        if (node == null || !node.isArray()) {
            return List.of();
        }
        List<String> topics = new ArrayList<>();
        for (JsonNode item : node) {
            if (!item.asText("").isBlank()) {
                topics.add(item.asText());
            }
        }
        return topics;
    }

    private static java.time.LocalDateTime parseDate(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return OffsetDateTime.parse(value).toLocalDateTime();
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private static void validateSegment(String value) {
        if (value == null || !value.matches("[A-Za-z0-9_.-]{1,160}") || value.contains("..")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid GitHub repository identifier.");
        }
    }

    public record RepositoryMetadata(String owner, String name, String fullName, String description, String htmlUrl,
                                     String primaryLanguage, List<String> topics, Integer stars, Integer forks,
                                     java.time.LocalDateTime createdAt, java.time.LocalDateTime updatedAt,
                                     boolean readmeAvailable, Map<String, Long> languages) {
        public List<String> technologyHints() {
            java.util.LinkedHashSet<String> values = new java.util.LinkedHashSet<>();
            if (primaryLanguage != null && !primaryLanguage.isBlank()) values.add(primaryLanguage);
            values.addAll(topics == null ? List.of() : topics);
            values.addAll(languages == null ? List.of() : languages.keySet());
            return values.stream().filter(v -> !v.isBlank()).map(v -> v.trim()).toList();
        }
    }

    public static Optional<RepoRef> parseGitHubRepoUrl(String value) {
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        try {
            URI uri = URI.create(value.trim());
            String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
            if (!"https".equalsIgnoreCase(uri.getScheme()) || !("github.com".equals(host) || "www.github.com".equals(host))) {
                return Optional.empty();
            }
            String[] parts = uri.getPath().replaceFirst("^/", "").split("/");
            if (parts.length < 2) {
                return Optional.empty();
            }
            String repo = parts[1].replaceFirst("\\.git$", "");
            validateSegment(parts[0]);
            validateSegment(repo);
            return Optional.of(new RepoRef(parts[0], repo));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    public record RepoRef(String owner, String repo) {}
}
