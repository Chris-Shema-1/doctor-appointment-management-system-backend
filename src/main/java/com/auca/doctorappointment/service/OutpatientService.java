package com.auca.doctorappointment.service;

import com.auca.doctorappointment.entity.Outpatient;
import com.auca.doctorappointment.repository.ConsultationRepository;
import com.auca.doctorappointment.repository.OutpatientRepository;
import com.auca.doctorappointment.repository.PhysicianRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class OutpatientService {

    @Autowired
    private OutpatientRepository outpatientRepository;

    @Autowired
    private PhysicianRepository physicianRepository;

    @Autowired
    private ConsultationRepository consultationRepository;

    public String save(Outpatient outpatient) {
        // the database refuses a second row with the same national_id (500); say why instead
        if (outpatient.getNationalId() != null && outpatientRepository.existsByNationalId(outpatient.getNationalId())) {
            return "An outpatient with that national ID already exists";
        }
        outpatient.setId(null);
        outpatientRepository.save(outpatient);
        return "Outpatient saved successfully";
    }

    public List<Outpatient> getAll() {
        return outpatientRepository.findAll();
    }

    // Optional.empty() means the outpatient does not exist
    public Optional<Outpatient> getById(UUID id) {
        return outpatientRepository.findById(id);
    }

    // B1: empty list when nobody matches
    public List<Outpatient> getByLastName(String lastName) {
        return outpatientRepository.findByLastNameIgnoreCaseOrderByFirstNameAsc(lastName);
    }

    // C4: Optional.empty() means the physician does not exist
    public Optional<List<Outpatient>> getOfPhysician(UUID physicianId) {
        if (!physicianRepository.existsById(physicianId)) {
            return Optional.empty();
        }
        return Optional.of(outpatientRepository.findByPhysicianId(physicianId));
    }

    public String update(UUID id, Outpatient newData) {
        Optional<Outpatient> outpatient = outpatientRepository.findById(id);
        if (outpatient.isEmpty()) {
            return "The outpatient with that id does not exist";
        }
        // keeping their own national ID is fine; taking another outpatient's is not
        if (newData.getNationalId() != null
                && outpatientRepository.existsByNationalIdAndIdNot(newData.getNationalId(), id)) {
            return "An outpatient with that national ID already exists";
        }
        outpatient.get().setFirstName(newData.getFirstName());
        outpatient.get().setLastName(newData.getLastName());
        outpatient.get().setNationalId(newData.getNationalId());
        outpatient.get().setPhone(newData.getPhone());
        outpatient.get().setEmail(newData.getEmail());
        outpatientRepository.save(outpatient.get());
        return "Outpatient updated successfully";
    }

    public String delete(UUID id) {
        Optional<Outpatient> outpatient = outpatientRepository.findById(id);
        if (outpatient.isEmpty()) {
            return "The outpatient with that id does not exist";
        }
        // consultation.outpatient_id still points at this outpatient; deleting would fail
        if (consultationRepository.existsByOutpatient(outpatient.get())) {
            return "That outpatient has consultations, delete them first";
        }
        outpatientRepository.delete(outpatient.get());
        return "Outpatient deleted successfully";
    }
}
