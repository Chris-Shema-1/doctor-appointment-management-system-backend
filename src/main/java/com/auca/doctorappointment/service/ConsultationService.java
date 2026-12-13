package com.auca.doctorappointment.service;

import com.auca.doctorappointment.entity.Consultation;
import com.auca.doctorappointment.entity.ConsultationStatus;
import com.auca.doctorappointment.entity.Outpatient;
import com.auca.doctorappointment.entity.Physician;
import com.auca.doctorappointment.repository.ConsultationRepository;
import com.auca.doctorappointment.repository.LabTestRepository;
import com.auca.doctorappointment.repository.OutpatientRepository;
import com.auca.doctorappointment.repository.PhysicianRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class ConsultationService {

    @Autowired
    private ConsultationRepository consultationRepository;

    @Autowired
    private OutpatientRepository outpatientRepository;

    @Autowired
    private PhysicianRepository physicianRepository;

    @Autowired
    private LabTestRepository labTestRepository;

    // body: {"consultDate":"2026-11-05", "complaint":..., "outpatient":{"id":"..."}, "physician":{"id":"..."}}
    public String save(Consultation consultation) {
        String problem = loadOutpatientAndPhysician(consultation, consultation);
        if (problem != null) {
            return problem;
        }

        if (consultation.getConsultDate() == null) {
            return "Consultation date is required";
        }
        // D1: no consultations in the past
        if (consultation.getConsultDate().isBefore(LocalDate.now())) {
            return "Consultation date cannot be in the past";
        }
        // D1: the physician must not already have a non-cancelled consultation that day
        if (consultationRepository.existsByPhysicianAndConsultDateAndStatusNot(
                consultation.getPhysician(), consultation.getConsultDate(), ConsultationStatus.CANCELLED)) {
            return "Physician is already booked on that date";
        }

        // D1: a new consultation always starts as BOOKED, whatever status the JSON body contains
        consultation.setStatus(ConsultationStatus.BOOKED);
        consultation.setId(null);
        consultationRepository.save(consultation);
        return "Consultation saved successfully";
    }

    public List<Consultation> getAll() {
        return consultationRepository.findAll();
    }

    // Optional.empty() means the consultation does not exist
    public Optional<Consultation> getById(UUID id) {
        return consultationRepository.findById(id);
    }

    // B2
    public List<Consultation> getByStatus(ConsultationStatus status) {
        return consultationRepository.findByStatusOrderByConsultDateAsc(status);
    }

    // B3: the controller has already turned the Strings into LocalDate
    public List<Consultation> getBetween(LocalDate start, LocalDate end) {
        return consultationRepository.findByConsultDateBetweenOrderByConsultDateAsc(start, end);
    }

    // Bonus: one page of consultations; the controller builds the Pageable
    public Page<Consultation> getPage(Pageable pageable) {
        return consultationRepository.findAll(pageable);
    }

    // F1
    public List<Object[]> getStatsByStatus() {
        return consultationRepository.countPerStatus();
    }

    // F2: physician is absent; UPDATE queries need @Transactional on the service method
    @Transactional
    public String cancelDay(UUID physicianId, LocalDate date) {
        int count = consultationRepository.cancelDay(physicianId, date);
        return count + " consultations cancelled";
    }

    // D2: BOOKED -> CHECKED_IN or CANCELLED, CHECKED_IN -> ATTENDED or CANCELLED; ATTENDED and CANCELLED are final
    public String changeStatus(UUID id, ConsultationStatus newStatus) {
        Optional<Consultation> consultation = consultationRepository.findById(id);
        if (consultation.isEmpty()) {
            return "The consultation with that id does not exist";
        }

        ConsultationStatus current = consultation.get().getStatus();
        boolean allowed =
                (current == ConsultationStatus.BOOKED
                        && (newStatus == ConsultationStatus.CHECKED_IN || newStatus == ConsultationStatus.CANCELLED))
                || (current == ConsultationStatus.CHECKED_IN
                        && (newStatus == ConsultationStatus.ATTENDED || newStatus == ConsultationStatus.CANCELLED));
        if (!allowed) {
            return "Cannot change status from " + current + " to " + newStatus;
        }

        consultation.get().setStatus(newStatus);
        consultationRepository.save(consultation.get());
        return "Consultation status updated successfully";
    }

    public String update(UUID id, Consultation newData) {
        Optional<Consultation> consultation = consultationRepository.findById(id);
        if (consultation.isEmpty()) {
            return "The consultation with that id does not exist";
        }
        // load the real outpatient and physician onto newData first, so nothing on the stored
        // consultation changes until every check below has passed
        String problem = loadOutpatientAndPhysician(newData, newData);
        if (problem != null) {
            return problem;
        }
        if (newData.getConsultDate() == null) {
            return "Consultation date is required";
        }

        Consultation current = consultation.get();
        boolean dateChanged = !newData.getConsultDate().equals(current.getConsultDate());
        boolean physicianChanged = !newData.getPhysician().getId().equals(current.getPhysician().getId());

        // D1 again: a consultation may keep its old (past) date, e.g. to fix the complaint of an ATTENDED one,
        // but it cannot be moved to a past date
        if (dateChanged && newData.getConsultDate().isBefore(LocalDate.now())) {
            return "Consultation date cannot be in the past";
        }
        // D1 again: moving it to another day or physician must not double-book the physician
        if ((dateChanged || physicianChanged)
                && current.getStatus() != ConsultationStatus.CANCELLED
                && consultationRepository.existsByPhysicianAndConsultDateAndStatusNotAndIdNot(
                        newData.getPhysician(), newData.getConsultDate(), ConsultationStatus.CANCELLED, id)) {
            return "Physician is already booked on that date";
        }

        current.setOutpatient(newData.getOutpatient());
        current.setPhysician(newData.getPhysician());
        current.setConsultDate(newData.getConsultDate());
        current.setComplaint(newData.getComplaint());
        // D2: the status is not copied here; it only changes through PATCH /{id}/status
        consultationRepository.save(current);
        return "Consultation updated successfully";
    }

    public String delete(UUID id) {
        Optional<Consultation> consultation = consultationRepository.findById(id);
        if (consultation.isEmpty()) {
            return "The consultation with that id does not exist";
        }
        // E3: a consultation that has lab tests can no longer be deleted
        if (labTestRepository.existsByConsultation(consultation.get())) {
            return "That consultation has lab tests, delete them first";
        }
        consultationRepository.delete(consultation.get());
        return "Consultation deleted successfully";
    }

    // looks up the outpatient and physician sent by id in `from` and puts the real ones on `target`;
    // returns a not-found message, or null when both exist
    private String loadOutpatientAndPhysician(Consultation from, Consultation target) {

        if (from.getOutpatient() == null || from.getOutpatient().getId() == null) {
            return "The outpatient with that id does not exist";
        }
        Optional<Outpatient> outpatient = outpatientRepository.findById(from.getOutpatient().getId());
        if (outpatient.isEmpty()) {
            return "The outpatient with that id does not exist";
        }

        if (from.getPhysician() == null || from.getPhysician().getId() == null) {
            return "The physician with that id does not exist";
        }
        Optional<Physician> physician = physicianRepository.findById(from.getPhysician().getId());
        if (physician.isEmpty()) {
            return "The physician with that id does not exist";
        }

        target.setOutpatient(outpatient.get());
        target.setPhysician(physician.get());
        return null;
    }
}
