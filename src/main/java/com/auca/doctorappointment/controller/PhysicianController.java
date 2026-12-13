package com.auca.doctorappointment.controller;

import com.auca.doctorappointment.entity.Physician;
import com.auca.doctorappointment.service.PhysicianService;
import com.auca.doctorappointment.response.MessageResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/api/physicians")
public class PhysicianController {

    @Autowired
    private PhysicianService physicianService;

    @PostMapping("/save")
    public ResponseEntity<?> save(@RequestBody Physician physician) {
        String message = physicianService.save(physician);
        if (message.equals("The consulting room with that id does not exist")
                || message.equals("That medical field does not exist")) {
            return new ResponseEntity<>(new MessageResponse(message), HttpStatus.NOT_FOUND);
        } else if (message.equals("That consulting room is taken by another physician")) {
            return new ResponseEntity<>(new MessageResponse(message), HttpStatus.CONFLICT);
        } else {
            return new ResponseEntity<>(new MessageResponse(message, physician.getId()), HttpStatus.CREATED);
        }
    }

    @GetMapping("/all")
    public ResponseEntity<List<Physician>> getAll() {
        return new ResponseEntity<>(physicianService.getAll(), HttpStatus.OK);
    }

    // C1: GET /api/physicians/by-medical-field?name=cardiology
    @GetMapping("/by-medical-field")
    public ResponseEntity<List<Physician>> getByMedicalField(@RequestParam String name) {
        return new ResponseEntity<>(physicianService.getByMedicalField(name), HttpStatus.OK);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable UUID id) {
        Optional<Physician> physician = physicianService.getById(id);
        if (physician.isEmpty()) {
            return new ResponseEntity<>(new MessageResponse("The physician with that id does not exist"), HttpStatus.NOT_FOUND);
        } else {
            return new ResponseEntity<>(physician.get(), HttpStatus.OK);
        }
    }

    // firstName, lastName and licenceNumber only; consultingRoom and medicalFields in the body are ignored
    @PutMapping("/update/{id}")
    public ResponseEntity<?> update(@PathVariable UUID id, @RequestBody Physician physician) {
        String message = physicianService.update(id, physician);
        if (message.equals("The physician with that id does not exist")) {
            return new ResponseEntity<>(new MessageResponse(message), HttpStatus.NOT_FOUND);
        } else {
            return new ResponseEntity<>(new MessageResponse(message), HttpStatus.OK);
        }
    }

    // D3: PUT /api/physicians/{physicianId}/medical-fields/{medicalFieldId}
    @PutMapping("/{physicianId}/medical-fields/{medicalFieldId}")
    public ResponseEntity<?> addMedicalField(@PathVariable UUID physicianId, @PathVariable UUID medicalFieldId) {
        String message = physicianService.addMedicalField(physicianId, medicalFieldId);
        if (message.equals("The physician with that id does not exist")
                || message.equals("That medical field does not exist")) {
            return new ResponseEntity<>(new MessageResponse(message), HttpStatus.NOT_FOUND);
        } else if (message.equals("The physician already has that medical field")) {
            return new ResponseEntity<>(new MessageResponse(message), HttpStatus.CONFLICT);
        } else {
            return new ResponseEntity<>(new MessageResponse(message), HttpStatus.OK);
        }
    }

    // DELETE /api/physicians/{physicianId}/medical-fields/{medicalFieldId}
    @DeleteMapping("/{physicianId}/medical-fields/{medicalFieldId}")
    public ResponseEntity<?> removeMedicalField(@PathVariable UUID physicianId, @PathVariable UUID medicalFieldId) {
        String message = physicianService.removeMedicalField(physicianId, medicalFieldId);
        if (message.equals("The physician with that id does not exist")
                || message.equals("The physician does not have that medical field")) {
            return new ResponseEntity<>(new MessageResponse(message), HttpStatus.NOT_FOUND);
        } else {
            return new ResponseEntity<>(new MessageResponse(message), HttpStatus.OK);
        }
    }

    // DELETE /api/physicians/{physicianId}/consulting-room
    @DeleteMapping("/{physicianId}/consulting-room")
    public ResponseEntity<?> leaveConsultingRoom(@PathVariable UUID physicianId) {
        String message = physicianService.leaveConsultingRoom(physicianId);
        if (message.equals("The physician with that id does not exist")) {
            return new ResponseEntity<>(new MessageResponse(message), HttpStatus.NOT_FOUND);
        } else if (message.equals("The physician has no consulting room")) {
            return new ResponseEntity<>(new MessageResponse(message), HttpStatus.CONFLICT);
        } else {
            return new ResponseEntity<>(new MessageResponse(message), HttpStatus.OK);
        }
    }

    // D4: PATCH /api/physicians/{physicianId}/consulting-room?roomNumber=204
    @PatchMapping("/{physicianId}/consulting-room")
    public ResponseEntity<?> changeConsultingRoom(@PathVariable UUID physicianId, @RequestParam int roomNumber) {
        String message = physicianService.changeConsultingRoom(physicianId, roomNumber);
        if (message.equals("The physician with that id does not exist")
                || message.equals("The consulting room with that roomNumber does not exist")) {
            return new ResponseEntity<>(new MessageResponse(message), HttpStatus.NOT_FOUND);
        } else if (message.equals("That consulting room is taken by another physician")) {
            return new ResponseEntity<>(new MessageResponse(message), HttpStatus.CONFLICT);
        } else {
            return new ResponseEntity<>(new MessageResponse(message), HttpStatus.OK);
        }
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<?> delete(@PathVariable UUID id) {
        String message = physicianService.delete(id);
        if (message.equals("The physician with that id does not exist")) {
            return new ResponseEntity<>(new MessageResponse(message), HttpStatus.NOT_FOUND);
        } else if (message.equals("That physician has consultations, delete them first")) {
            return new ResponseEntity<>(new MessageResponse(message), HttpStatus.CONFLICT);
        } else {
            return new ResponseEntity<>(new MessageResponse(message), HttpStatus.OK);
        }
    }
}
