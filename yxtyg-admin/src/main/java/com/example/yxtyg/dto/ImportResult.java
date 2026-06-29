package com.example.yxtyg.dto;

import java.util.ArrayList;
import java.util.List;
import lombok.Data;

/** Excel import result with row-level validation messages. */
@Data
public class ImportResult {
    private int importedCount;
    private List<String> errors = new ArrayList<>();

    /**
     * Adds one validation message.
     *
     * @param message row-level validation message
     */
    public void addError(String message) {
        errors.add(message);
    }
}
