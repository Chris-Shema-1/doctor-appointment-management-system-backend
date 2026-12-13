package com.auca.doctorappointment.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.UUID;

// the JSON body of every save, update, delete and error answer: {"message": "..."};
// a successful save also sends the id of the new row: {"message": "...", "id": "..."}
@JsonInclude(JsonInclude.Include.NON_NULL)
public record MessageResponse(String message, UUID id) {

    // every answer except a successful save: no id, so "id" is left out of the JSON
    public MessageResponse(String message) {
        this(message, null);
    }
}
