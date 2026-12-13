package com.auca.doctorappointment.controller;

import com.auca.doctorappointment.entity.Consultation;
import com.auca.doctorappointment.entity.ConsultationStatus;
import com.auca.doctorappointment.service.ConsultationService;
import com.auca.doctorappointment.response.MessageResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/api/consultations")
public class ConsultationController {

    @Autowired
    private ConsultationService consultationService;

    @PostMapping("/save")
    public ResponseEntity<?> save(@RequestBody Consultation consultation) {
        String message = consultationService.save(consultation);
        if (message.equals("The outpatient with that id does not exist")
                || message.equals("The physician with that id does not exist")) {
            return new ResponseEntity<>(new MessageResponse(message), HttpStatus.NOT_FOUND);
        } else if (message.equals("Consultation date cannot be in the past")
                || message.equals("Consultation date is required")) {
            return new ResponseEntity<>(new MessageResponse(message), HttpStatus.BAD_REQUEST);
        } else if (message.equals("Physician is already booked on that date")) {
            return new ResponseEntity<>(new MessageResponse(message), HttpStatus.CONFLICT);
        } else {
            return new ResponseEntity<>(new MessageResponse(message, consultation.getId()), HttpStatus.CREATED);
        }
    }

    @GetMapping("/all")
    public ResponseEntity<List<Consultation>> getAll() {
        return new ResponseEntity<>(consultationService.getAll(), HttpStatus.OK);
    }

    
    @GetMapping("/by-status")
    public ResponseEntity<List<Consultation>> getByStatus(@RequestParam ConsultationStatus status) {
        return new ResponseEntity<>(consultationService.getByStatus(status), HttpStatus.OK);
    }

    
    @GetMapping("/between")
    public ResponseEntity<List<Consultation>> getBetween(@RequestParam String start, @RequestParam String end) {
        return new ResponseEntity<>(consultationService.getBetween(LocalDate.parse(start), LocalDate.parse(end)),
                HttpStatus.OK);
    }

    
    @GetMapping("/page")
    public ResponseEntity<?> getPage(@RequestParam int page, @RequestParam int size,
            @RequestParam String sort) {
        // PageRequest.of throws (500) for these, so answer 400 first
        if (page < 0 || size < 1) {
            return new ResponseEntity<>(new MessageResponse("page must be 0 or more and size must be 1 or more"),
                    HttpStatus.BAD_REQUEST);
        }
        String[] parts = sort.split(",");
        Sort.Direction direction = Sort.Direction.ASC;
        if (parts.length > 1 && parts[1].equalsIgnoreCase("desc")) {
            direction = Sort.Direction.DESC;
        }
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, parts[0]));
        return new ResponseEntity<>(consultationService.getPage(pageable), HttpStatus.OK);
    }

    //  GET /api/
    @GetMapping("/stats/by-status")
    public ResponseEntity<List<Object[]>> getStatsByStatus() {
        return new ResponseEntity<>(consultationService.getStatsByStatus(), HttpStatus.OK);
    }

   
    @PatchMapping("/cancel-day")
    public ResponseEntity<?> cancelDay(@RequestParam UUID physicianId, @RequestParam String date) {
        return new ResponseEntity<>(new MessageResponse(consultationService.cancelDay(physicianId, LocalDate.parse(date))), HttpStatus.OK);
    }

    
    @PatchMapping("/{id}/status")
    public ResponseEntity<?> changeStatus(@PathVariable UUID id, @RequestParam ConsultationStatus status) {
        String message = consultationService.changeStatus(id, status);
        if (message.equals("The consultation with that id does not exist")) {
            return new ResponseEntity<>(new MessageResponse(message), HttpStatus.NOT_FOUND);
        } else if (message.startsWith("Cannot change status from")) {
            return new ResponseEntity<>(new MessageResponse(message), HttpStatus.BAD_REQUEST);
        } else {
            return new ResponseEntity<>(new MessageResponse(message), HttpStatus.OK);
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable UUID id) {
        Optional<Consultation> consultation = consultationService.getById(id);
        if (consultation.isEmpty()) {
            return new ResponseEntity<>(new MessageResponse("The consultation with that id does not exist"), HttpStatus.NOT_FOUND);
        } else {
            return new ResponseEntity<>(consultation.get(), HttpStatus.OK);
        }
    }

    @PutMapping("/update/{id}")
    public ResponseEntity<?> update(@PathVariable UUID id, @RequestBody Consultation consultation) {
        String message = consultationService.update(id, consultation);
        if (message.equals("The consultation with that id does not exist")
                || message.equals("The outpatient with that id does not exist")
                || message.equals("The physician with that id does not exist")) {
            return new ResponseEntity<>(new MessageResponse(message), HttpStatus.NOT_FOUND);
        } else if (message.equals("Consultation date cannot be in the past")
                || message.equals("Consultation date is required")) {
            return new ResponseEntity<>(new MessageResponse(message), HttpStatus.BAD_REQUEST);
        } else if (message.equals("Physician is already booked on that date")) {
            return new ResponseEntity<>(new MessageResponse(message), HttpStatus.CONFLICT);
        } else {
            return new ResponseEntity<>(new MessageResponse(message), HttpStatus.OK);
        }
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<?> delete(@PathVariable UUID id) {
        String message = consultationService.delete(id);
        if (message.equals("The consultation with that id does not exist")) {
            return new ResponseEntity<>(new MessageResponse(message), HttpStatus.NOT_FOUND);
        } else if (message.equals("That consultation has lab tests, delete them first")) {
            return new ResponseEntity<>(new MessageResponse(message), HttpStatus.CONFLICT);
        } else {
            return new ResponseEntity<>(new MessageResponse(message), HttpStatus.OK);
        }
    }
}
