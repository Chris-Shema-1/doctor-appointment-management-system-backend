package com.auca.doctorappointment.controller;

import com.auca.doctorappointment.response.MessageResponse;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.format.DateTimeParseException;
import java.util.Arrays;

// requests that are wrong before any business rule runs (bad id, bad date, missing parameter, broken JSON);
// without this class Spring answers them with a JSON body that has no "message", or with a 500
@RestControllerAdvice
public class ApiExceptionHandler {

    // LocalDate.parse in /consultations/between and /consultations/cancel-day, e.g. date=2026-1-5
    @ExceptionHandler(DateTimeParseException.class)
    public ResponseEntity<MessageResponse> badDate(DateTimeParseException e) {
        return new ResponseEntity<>(new MessageResponse(
                "Dates must be in the format YYYY-MM-DD, e.g. 2026-12-15 (got '" + e.getParsedString() + "')"),
                HttpStatus.BAD_REQUEST);
    }

    // a path or query value of the wrong type: an id that is not a UUID, a status that is not in the enum, page=abc
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<MessageResponse> wrongType(MethodArgumentTypeMismatchException e) {
        String message;
        Class<?> type = e.getRequiredType();
        if (type != null && type.isEnum()) {
            message = "'" + e.getValue() + "' is not a valid " + e.getName() + "; use one of "
                    + Arrays.toString(type.getEnumConstants());
        } else if (type != null && type.getSimpleName().equals("UUID")) {
            message = "'" + e.getValue() + "' is not a valid id (" + e.getName() + " must be a UUID)";
        } else {
            message = "'" + e.getValue() + "' is not a valid value for " + e.getName();
        }
        return new ResponseEntity<>(new MessageResponse(message), HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<MessageResponse> missingParameter(MissingServletRequestParameterException e) {
        return new ResponseEntity<>(new MessageResponse("The parameter '" + e.getParameterName() + "' is required"),
                HttpStatus.BAD_REQUEST);
    }

    // no body, invalid JSON, or a value of the wrong type inside it (e.g. "consultDate": "15/12/2026")
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<MessageResponse> unreadableBody(HttpMessageNotReadableException e) {
        return new ResponseEntity<>(new MessageResponse(
                "The request body is missing or is not valid JSON; check the field types and that dates are YYYY-MM-DD"),
                HttpStatus.BAD_REQUEST);
    }

    // /consultations/page?sort=xyz where xyz is not a field of Consultation
    @ExceptionHandler(PropertyReferenceException.class)
    public ResponseEntity<MessageResponse> unknownSortField(PropertyReferenceException e) {
        return new ResponseEntity<>(new MessageResponse("Cannot sort by '" + e.getPropertyName() + "'"),
                HttpStatus.BAD_REQUEST);
    }
}
