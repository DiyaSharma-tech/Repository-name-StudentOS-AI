package com.studentos.resume;

import com.studentos.common.ApiException;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.metadata.TikaCoreProperties;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.sax.BodyContentHandler;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Server-side resume text extraction (Apache Tika: PDF, DOCX and more).
 * The parser never executes the uploaded content; it only extracts text.
 * When extraction fails the caller shows a "could not be parsed" state and
 * the student can correct the data manually.
 */
@Service
public class ResumeParserService {

    private static final Pattern EMAIL = Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");
    private static final Pattern PHONE = Pattern.compile("(\\+?\\d{1,3}[-.\\s]?)?\\(?\\d{3}\\)?[-.\\s]?\\d{3}[-.\\s]?\\d{4}");
    private static final Pattern GITHUB = Pattern.compile("https?://(www\\.)?github\\.com/[\\w.-]+", Pattern.CASE_INSENSITIVE);
    private static final Pattern LINKEDIN = Pattern.compile("https?://(www\\.)?linkedin\\.com/in/[\\w.-]+", Pattern.CASE_INSENSITIVE);

    public String extractText(byte[] content, String filename) {
        try (InputStream in = new ByteArrayInputStream(content)) {
            AutoDetectParser parser = new AutoDetectParser();
            BodyContentHandler handler = new BodyContentHandler(-1);
            Metadata metadata = new Metadata();
            metadata.set(TikaCoreProperties.RESOURCE_NAME_KEY, filename);
            ParseContext context = new ParseContext();
            parser.parse(in, handler, metadata, context);
            String text = handler.toString();
            if (text == null || text.isBlank()) {
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                        "No text could be extracted from the uploaded file. "
                                + "Some sections could not be detected automatically - add them manually.");
            }
            return text;
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "The resume file could not be parsed. "
                            + "Some sections could not be detected automatically - add them manually.");
        }
    }

    public String detectEmail(String text) {
        return first(EMAIL, text);
    }

    public String detectPhone(String text) {
        return first(PHONE, text);
    }

    public String detectGithub(String text) {
        return first(GITHUB, text);
    }

    public String detectLinkedin(String text) {
        return first(LINKEDIN, text);
    }

    private static String first(Pattern pattern, String text) {
        if (text == null) {
            return null;
        }
        Matcher matcher = pattern.matcher(text);
        return matcher.find() ? matcher.group() : null;
    }
}
