package com.reliaquest.api.model;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class ServerSingleResponse<T> {
    private T data;
}
