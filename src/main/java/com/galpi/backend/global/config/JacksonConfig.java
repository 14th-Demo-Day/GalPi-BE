package com.galpi.backend.global.config;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.cfg.DateTimeFeature;
import tools.jackson.databind.ext.javatime.deser.LocalDateDeserializer;
import tools.jackson.databind.ext.javatime.ser.LocalDateSerializer;
import tools.jackson.databind.ext.javatime.ser.LocalDateTimeSerializer;
import tools.jackson.databind.module.SimpleModule;

/**
 * 날짜 형식 통일 (Spring Boot 4 = Jackson 3, 패키지 tools.jackson).
 * <ul>
 *   <li>날짜: "2026-11-11"</li>
 *   <li>날짜+시간: "2026-11-11T14:30:00" (초 단위까지, 나노초 제외)</li>
 * </ul>
 * 응답 JSON 필드는 DTO에 선언한 순서대로 내려가도록 알파벳 정렬을 끈다.
 */
@Configuration
public class JacksonConfig {

    public static final String DATE_PATTERN = "yyyy-MM-dd";
    public static final String DATE_TIME_PATTERN = "yyyy-MM-dd'T'HH:mm:ss";

    @Bean
    public JsonMapperBuilderCustomizer galpiJsonMapperCustomizer() {
        DateTimeFormatter date = DateTimeFormatter.ofPattern(DATE_PATTERN);
        DateTimeFormatter dateTime = DateTimeFormatter.ofPattern(DATE_TIME_PATTERN);

        SimpleModule module = new SimpleModule("galpi-date-format");
        module.addSerializer(LocalDate.class, new LocalDateSerializer(date));
        module.addDeserializer(LocalDate.class, new LocalDateDeserializer(date));
        module.addSerializer(LocalDateTime.class, new LocalDateTimeSerializer(dateTime));

        return builder -> builder
                .addModule(module)
                .disable(DateTimeFeature.WRITE_DATES_AS_TIMESTAMPS)
                .disable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY);
    }
}
