package com.reliaquest.api.model;

import java.util.List;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class ServerResponse<T> {
    private List<T> data;
}
