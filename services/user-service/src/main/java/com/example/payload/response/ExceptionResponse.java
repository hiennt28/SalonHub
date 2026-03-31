package com.example.payload.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Getter;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

@Getter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ExceptionResponse {

    private final int status;


    private final String errorCode;


    private final String message;


    private final String path;


    private final String timestamp;



    public static ExceptionResponse of(int status,
                                       String errorCode,
                                       String message,
                                       String path) {
        return ExceptionResponse.builder()
            .status(status)
            .errorCode(errorCode)
            .message(message)
            .path(path)
            .timestamp(ZonedDateTime.now(ZoneOffset.UTC)
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX")))
            .build();
    }
}
