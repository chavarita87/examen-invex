package com.invex.examen.validation;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.invex.examen.dto.ErrorResponse.FieldErrorDetail;
import com.invex.examen.exception.InvalidFieldTypesException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.lang.NonNull;
import org.springframework.util.StreamUtils;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.RequestBodyAdviceAdapter;

/**
 * Checks every field of a JSON request body before it is converted, so that all the fields with a
 * value of the wrong type are reported together. Without it, conversion stops at the first one.
 * Applies to bodies that are a record or a list of records; anything else is left to the converter.
 */
@ControllerAdvice
@RequiredArgsConstructor
public class RequestBodyTypeChecker extends RequestBodyAdviceAdapter {

    private final ObjectMapper objectMapper;

    @Override
    public boolean supports(@NonNull MethodParameter parameter, @NonNull Type targetType,
                            @NonNull Class<? extends HttpMessageConverter<?>> converterType) {
        return recordType(targetType) != null;
    }

    @Override
    @NonNull
    public HttpInputMessage beforeBodyRead(@NonNull HttpInputMessage inputMessage, @NonNull MethodParameter parameter,
                                           @NonNull Type targetType,
                                           @NonNull Class<? extends HttpMessageConverter<?>> converterType)
            throws IOException {
        byte[] body = StreamUtils.copyToByteArray(inputMessage.getBody());
        JsonNode root;
        try {
            root = objectMapper.readTree(body);
        } catch (JsonProcessingException ex) {
            // Not valid JSON: the converter reports it as a malformed body.
            return replay(inputMessage.getHeaders(), body);
        }
        Class<?> recordType = recordType(targetType);
        List<FieldErrorDetail> errors = new ArrayList<>();
        if (root != null && root.isArray()) {
            for (int i = 0; i < root.size(); i++) {
                check(root.get(i), recordType, "[" + i + "].", errors);
            }
        } else {
            check(root, recordType, "", errors);
        }
        if (!errors.isEmpty()) {
            throw new InvalidFieldTypesException(errors);
        }
        return replay(inputMessage.getHeaders(), body);
    }

    private void check(JsonNode node, Class<?> recordType, String prefix, List<FieldErrorDetail> errors) {
        if (node == null || !node.isObject()) {
            return;
        }
        for (RecordComponent component : recordType.getRecordComponents()) {
            JsonNode value = node.get(component.getName());
            if (value == null || value.isNull()) {
                continue;
            }
            // Read the field alone inside the record, so its annotations (such as the date format) apply.
            ObjectNode single = objectMapper.createObjectNode().set(component.getName(), value);
            try {
                objectMapper.treeToValue(single, recordType);
            } catch (JsonProcessingException | IllegalArgumentException ex) {
                errors.add(new FieldErrorDetail(prefix + component.getName(),
                        ExpectedValues.describe(component.getType())));
            }
        }
    }

    private static Class<?> recordType(Type type) {
        if (type instanceof Class<?> clazz && clazz.isRecord()) {
            return clazz;
        }
        if (type instanceof ParameterizedType parameterized
                && parameterized.getRawType() instanceof Class<?> raw && Iterable.class.isAssignableFrom(raw)
                && parameterized.getActualTypeArguments()[0] instanceof Class<?> element && element.isRecord()) {
            return element;
        }
        return null;
    }

    private static HttpInputMessage replay(HttpHeaders headers, byte[] body) {
        return new HttpInputMessage() {
            @Override
            @NonNull
            public InputStream getBody() {
                return new ByteArrayInputStream(body);
            }

            @Override
            @NonNull
            public HttpHeaders getHeaders() {
                return headers;
            }
        };
    }
}
