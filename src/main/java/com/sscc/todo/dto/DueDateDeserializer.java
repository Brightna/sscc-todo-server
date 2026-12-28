package com.sscc.todo.dto;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.regex.Pattern;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;

public final class DueDateDeserializer extends JsonDeserializer<LocalDate> {
    private static final Pattern DATE = Pattern.compile("[0-9]{4}-[0-9]{2}-[0-9]{2}");

    @Override
    public LocalDate deserialize(JsonParser parser, DeserializationContext context) throws IOException {
        if (!parser.hasToken(JsonToken.VALUE_STRING)) {
            return context.reportInputMismatch(LocalDate.class, "due_date must use YYYY-MM-DD");
        }

        String value = parser.getText();
        if (DATE.matcher(value).matches()) {
            try {
                LocalDate date = LocalDate.parse(value);
                if (date.getYear() > 0) {
                    return date;
                }
            } catch (DateTimeParseException ignored) {
                // Report the same field validation error for invalid calendar dates.
            }
        }
        return context.reportInputMismatch(LocalDate.class, "due_date must use YYYY-MM-DD");
    }
}
