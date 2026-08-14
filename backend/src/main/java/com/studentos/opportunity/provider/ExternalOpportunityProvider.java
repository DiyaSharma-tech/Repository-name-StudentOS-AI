package com.studentos.opportunity.provider;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * External partner/API provider (US-OPP-18). Configured via
 * `studentos.opportunity.import.external-url`; when no URL is configured
 * the provider returns an empty feed (integration requires an actual
 * partner endpoint + credentials, see the technical report).
 */
@Component
public class ExternalOpportunityProvider implements OpportunityProvider {

    private static final Logger log = LoggerFactory.getLogger(ExternalOpportunityProvider.class);

    private final String externalUrl;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public ExternalOpportunityProvider(@Value("${studentos.opportunity.import.external-url:}") String externalUrl,
                                       ObjectMapper objectMapper) {
        this.externalUrl = externalUrl;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    @Override
    public List<ExternalOpportunityRecord> fetchOpportunities() {
        if (externalUrl == null || externalUrl.isBlank()) {
            return List.of();
        }
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(externalUrl))
                    .timeout(Duration.ofSeconds(15))
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request,
                    HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                log.warn("External opportunity feed returned HTTP {}", response.statusCode());
                return List.of();
            }
            JsonNode root = objectMapper.readTree(response.body());
            if (!root.isArray()) {
                log.warn("External opportunity feed is not a JSON array");
                return List.of();
            }
            List<ExternalOpportunityRecord> records = new ArrayList<>();
            for (JsonNode node : root) {
                try {
                    records.add(parse(node));
                } catch (Exception ex) {
                    log.warn("Skipping malformed external opportunity: {}", ex.getMessage());
                }
            }
            return records;
        } catch (Exception ex) {
            log.warn("External opportunity feed unavailable: {}", ex.getMessage());
            return List.of();
        }
    }

    private ExternalOpportunityRecord parse(JsonNode node) {
        JsonNode req = node.path("requirements");
        return new ExternalOpportunityRecord(
                text(node, "title"),
                text(node, "description"),
                text(node, "type"),
                text(node, "companyName"),
                text(node, "role"),
                text(node, "location"),
                node.hasNonNull("remote") ? node.get("remote").asBoolean() : null,
                text(node, "employmentType"),
                text(node, "experienceLevel"),
                node.hasNonNull("salaryMin") ? node.get("salaryMin").decimalValue() : null,
                node.hasNonNull("salaryMax") ? node.get("salaryMax").decimalValue() : null,
                text(node, "currency"),
                text(node, "applicationUrl"),
                com.studentos.opportunity.entity.Opportunity.Source.EXTERNAL_API,
                text(node, "sourceOpportunityId"),
                node.hasNonNull("publishedAt") ? java.time.LocalDateTime.parse(node.get("publishedAt").asText()) : null,
                node.hasNonNull("applicationDeadline") ? java.time.LocalDateTime.parse(node.get("applicationDeadline").asText()) : null,
                text(node, "status"),
                new ExternalOpportunityRecord.Requirements(
                        req.hasNonNull("minimumCgpa") ? req.get("minimumCgpa").decimalValue() : null,
                        req.hasNonNull("maximumBacklogs") ? req.get("maximumBacklogs").asInt() : null,
                        text(req, "requiredDegree"),
                        text(req, "requiredBranch"),
                        req.hasNonNull("graduationYear") ? req.get("graduationYear").asInt() : null,
                        req.hasNonNull("minimumExperience") ? req.get("minimumExperience").decimalValue() : null,
                        listOfStrings(req, "requiredSkills"),
                        listOfStrings(req, "preferredSkills")));
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asText();
    }

    private static List<String> listOfStrings(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || !value.isArray()) return List.of();
        List<String> result = new ArrayList<>();
        value.forEach(v -> result.add(v.asText()));
        return result;
    }
}
