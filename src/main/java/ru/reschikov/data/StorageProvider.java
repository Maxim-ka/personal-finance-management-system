package ru.reschikov.data;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.module.SimpleModule;
import java.io.*;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import ru.reschikov.autorisation.model.Account;
import ru.reschikov.domain.Wallet;

public class StorageProvider implements Storage {
    private static final Path PATH_DATABASE = Path.of("database");
    private final ObjectMapper mapper = new ObjectMapper();

    {
        mapper.setVisibility(PropertyAccessor.ALL, JsonAutoDetect.Visibility.NONE);
        mapper.setVisibility(PropertyAccessor.FIELD, JsonAutoDetect.Visibility.ANY);
        mapper.enable(SerializationFeature.INDENT_OUTPUT);

        SimpleModule module = new SimpleModule();
        module.addKeyDeserializer(UUID.class, new UuidKeyDeserializer());
        module.addSerializer(LocalDateTime.class, new LocalDateTimeSerializer());
        module.addDeserializer(LocalDateTime.class, new LocalDateTimeDeserializer());
        module.addSerializer(BigDecimal.class, new BigDecimalSerializer());
        module.addDeserializer(BigDecimal.class, new BigDecimalTimeDeserializer());
        mapper.registerModule(module);
    }

    @Override
    public void save(String path, Map<?, ?> map) throws IOException {
        synchronized (this) {
            if (Files.notExists(PATH_DATABASE)) {
                Files.createDirectories(PATH_DATABASE);
            }
            Path file = getPathFile(path);
            mapper.writeValue(file.toFile(), map);
        }
    }

    @SuppressWarnings("unchecked")
    @Override
    public <K, V> Map<K, V> upload(String path) {
        synchronized (this) {
            Path file = getPathFile(path);
            if (Files.notExists(file)) {
                return new HashMap<>();
            }
            try {
                if (path.equalsIgnoreCase(USERS_FILE)) {
                    return (Map<K, V>)
                            mapper.readValue(
                                    file.toFile(), new TypeReference<Map<String, Account>>() {});
                }
                if (path.equalsIgnoreCase(WALLETS_FILE)) {
                    return (Map<K, V>)
                            mapper.readValue(
                                    file.toFile(), new TypeReference<Map<UUID, Wallet>>() {});
                }
                return new HashMap<>();
            } catch (IOException e) {
                e.printStackTrace();
                return new HashMap<>();
            }
        }
    }

    private static Path getPathFile(String path) {
        return PATH_DATABASE.resolve(path);
    }

    private static class UuidKeyDeserializer extends KeyDeserializer {

        @Override
        public Object deserializeKey(String s, DeserializationContext deserializationContext) {
            return UUID.fromString(s);
        }
    }

    private static class LocalDateTimeSerializer extends JsonSerializer<LocalDateTime> {

        @Override
        public void serialize(
                LocalDateTime localDateTime,
                JsonGenerator jsonGenerator,
                SerializerProvider serializerProvider)
                throws IOException {
            jsonGenerator.writeString(localDateTime.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        }
    }

    private static class LocalDateTimeDeserializer extends JsonDeserializer<LocalDateTime> {

        @Override
        public LocalDateTime deserialize(
                JsonParser jsonParser, DeserializationContext deserializationContext)
                throws IOException {
            return LocalDateTime.parse(jsonParser.getText(), DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        }
    }

    private static class BigDecimalSerializer extends JsonSerializer<BigDecimal> {

        @Override
        public void serialize(
                BigDecimal bigDecimal,
                JsonGenerator jsonGenerator,
                SerializerProvider serializerProvider)
                throws IOException {
            jsonGenerator.writeString(bigDecimal.toString());
        }
    }

    private static class BigDecimalTimeDeserializer extends JsonDeserializer<BigDecimal> {

        @Override
        public BigDecimal deserialize(
                JsonParser jsonParser, DeserializationContext deserializationContext)
                throws IOException {

            if (jsonParser.getCurrentToken() == JsonToken.VALUE_NULL) {
                return null;
            }
            var string = jsonParser.getText();
            if (string == null || string.equalsIgnoreCase("null")) {
                return null;
            }
            return string.isEmpty() ? null : new BigDecimal(string);
        }

        @Override
        public BigDecimal getNullValue(DeserializationContext ctxt) {
            return null;
        }
    }
}
