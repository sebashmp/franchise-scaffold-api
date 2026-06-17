package co.com.bancolombia;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.OutputStreamAppender;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import net.jqwik.api.*;
import net.logstash.logback.encoder.LogstashEncoder;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Property-based tests for JSON log structure validation.
 * Tests verify that JSON logs contain required fields, custom fields, and are parseable.
 */
class JsonLogStructurePropertyTest {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Helper method to create a test logger with JSON appender
     */
    private TestLoggerSetup createTestLogger() {
        LoggerContext loggerContext = (LoggerContext) LoggerFactory.getILoggerFactory();
        Logger logger = loggerContext.getLogger("test-logger-" + System.nanoTime());
        
        // Create a test appender with LogstashEncoder
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        OutputStreamAppender<ILoggingEvent> testAppender = new OutputStreamAppender<>();
        testAppender.setContext(loggerContext);
        testAppender.setOutputStream(outputStream);
        
        // Configure LogstashEncoder with custom fields
        LogstashEncoder encoder = new LogstashEncoder();
        encoder.setContext(loggerContext);
        encoder.setCustomFields("{\"application\":\"franchise-api\"}");
        encoder.start();
        
        testAppender.setEncoder(encoder);
        testAppender.start();
        
        logger.addAppender(testAppender);
        
        return new TestLoggerSetup(logger, outputStream, testAppender);
    }

    private static class TestLoggerSetup {
        final Logger logger;
        final ByteArrayOutputStream outputStream;
        final OutputStreamAppender<ILoggingEvent> appender;

        TestLoggerSetup(Logger logger, ByteArrayOutputStream outputStream, OutputStreamAppender<ILoggingEvent> appender) {
            this.logger = logger;
            this.outputStream = outputStream;
            this.appender = appender;
        }

        void cleanup() {
            if (appender != null) {
                appender.stop();
            }
        }
    }

    /**
     * Property 1: JSON Log Structure Completeness
     * Validates: Requirements 3.1, 3.2, 3.3, 3.4, 3.5, 3.6, 3.7
     * 
     * For any log entry written through the JSON appender, the output SHALL include 
     * all required standard fields: @timestamp, @version, message, logger_name, 
     * thread_name, level, and level_value.
     */
    @Property(tries = 100)
    @Tag("Feature:structured-json-logging")
    @Tag("Property-1")
    void jsonLogContainsAllRequiredFields(@ForAll("logMessages") String message) throws Exception {
        TestLoggerSetup setup = createTestLogger();
        try {
            // Log the message
            setup.logger.info(message);

            // Get the JSON output
            String jsonOutput = setup.outputStream.toString(StandardCharsets.UTF_8).trim();
            
            // Parse JSON
            JsonNode jsonNode = objectMapper.readTree(jsonOutput);

            // Verify all required fields are present
            assertThat(jsonNode.has("@timestamp")).as("@timestamp field should be present").isTrue();
            assertThat(jsonNode.has("@version")).as("@version field should be present").isTrue();
            assertThat(jsonNode.has("message")).as("message field should be present").isTrue();
            assertThat(jsonNode.has("logger_name")).as("logger_name field should be present").isTrue();
            assertThat(jsonNode.has("thread_name")).as("thread_name field should be present").isTrue();
            assertThat(jsonNode.has("level")).as("level field should be present").isTrue();
            assertThat(jsonNode.has("level_value")).as("level_value field should be present").isTrue();

            // Verify message content matches
            assertThat(jsonNode.get("message").asText()).isEqualTo(message);
        } finally {
            setup.cleanup();
        }
    }

    /**
     * Property 2: Custom Fields Inclusion
     * Validates: Requirements 4.2
     * 
     * For any log entry written through the JSON appender when custom fields are configured, 
     * the output SHALL include all configured custom fields.
     */
    @Property(tries = 100)
    @Tag("Feature:structured-json-logging")
    @Tag("Property-2")
    void jsonLogContainsCustomFields(@ForAll("logMessages") String message) throws Exception {
        TestLoggerSetup setup = createTestLogger();
        try {
            // Log the message
            setup.logger.info(message);

            // Get the JSON output
            String jsonOutput = setup.outputStream.toString(StandardCharsets.UTF_8).trim();
            
            // Parse JSON
            JsonNode jsonNode = objectMapper.readTree(jsonOutput);

            // Verify custom field "application" is present with value "ScaffoldApp"
            assertThat(jsonNode.has("application")).as("application field should be present").isTrue();
            assertThat(jsonNode.get("application").asText()).isEqualTo("franchise-api");
        } finally {
            setup.cleanup();
        }
    }

    /**
     * Property 11: JSON Parseability
     * Validates: Requirements 8.4
     * 
     * For any log entry written through the JSON appender, the output SHALL be 
     * valid JSON that can be successfully parsed.
     */
    @Property(tries = 100)
    @Tag("Feature:structured-json-logging")
    @Tag("Property-11")
    void jsonLogIsParseable(@ForAll("logMessagesWithSpecialChars") String message) throws Exception {
        TestLoggerSetup setup = createTestLogger();
        try {
            // Log the message with various special characters
            setup.logger.info(message);

            // Get the JSON output
            String jsonOutput = setup.outputStream.toString(StandardCharsets.UTF_8).trim();
            
            // Attempt to parse JSON - should not throw exception
            JsonNode jsonNode = objectMapper.readTree(jsonOutput);
            
            // Verify it's a valid JSON object
            assertThat(jsonNode.isObject()).as("Output should be a valid JSON object").isTrue();
            
            // Verify message field exists
            assertThat(jsonNode.has("message")).as("message field should be present").isTrue();
        } finally {
            setup.cleanup();
        }
    }

    /**
     * Provides random log messages for property testing.
     */
    @Provide
    Arbitrary<String> logMessages() {
        return Arbitraries.strings()
            .alpha()
            .numeric()
            .withChars(' ', '.', ',', '!', '?')
            .ofMinLength(1)
            .ofMaxLength(500);
    }

    /**
     * Provides random log messages with special characters for JSON parseability testing.
     */
    @Provide
    Arbitrary<String> logMessagesWithSpecialChars() {
        return Arbitraries.strings()
            .all()
            .ofMinLength(1)
            .ofMaxLength(200);
    }
}
