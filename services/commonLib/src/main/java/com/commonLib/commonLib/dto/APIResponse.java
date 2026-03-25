package com.commonLib.commonLib.dto;

import java.time.LocalDateTime;
import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor

public class APIResponse<T> {
    private LocalDateTime timestamp;
    private T data;
    private int code;

    public APIResponse(T data, int code) {
        this.data = data;
        this.code = code;
        this.timestamp=LocalDateTime.now();
    }
    
}
