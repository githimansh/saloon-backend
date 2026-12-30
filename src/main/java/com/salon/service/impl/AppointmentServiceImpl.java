package com.salon.service.impl;

import static com.salon.exception.BusinessException.check;
import static com.salon.exception.BusinessException.found;

import com.salon.dto.request.AppointmentRequest;
import com.salon.dto.response.AppointmentResponse;
import com.salon.dto.response.IdResponse;
import com.salon.enums.AppointmentStatus;
import com.salon.repository.AppointmentRepository;
import com.salon.repository.SalonRepository;
import com.salon.service.AppointmentService;
import java.time.ZoneId;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AppointmentServiceImpl implements AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final SalonRepository salonRepository;

    @Transactional(readOnly = true)
    public List<AppointmentResponse> searchAppointments(String search, int page, int size) {
        return appointmentRepository.searchAppointments(search, page, size);
    }

    @Transactional
    public IdResponse createAppointment(AppointmentRequest request) {
        check(
            appointmentRepository.hasAvailableParticipants(request),
            "Choose available customer, service and active staff"
        );
        var starts = request.starts().atZone(ZoneId.of(salonRepository.getTimeZone())).toOffsetDateTime();
        long appointmentId = appointmentRepository.createAppointment(request, starts);
        return new IdResponse(appointmentId);
    }

    @Transactional
    public IdResponse updateAppointment(long appointmentId, AppointmentRequest request) {
        if (
            request.status() == AppointmentStatus.BOOKED ||
            !appointmentRepository.hasSameParticipants(appointmentId, request)
        ) {
            check(
                appointmentRepository.hasAvailableParticipants(request),
                "Choose available customer, service and active staff"
            );
        }
        var starts = request.starts().atZone(ZoneId.of(salonRepository.getTimeZone())).toOffsetDateTime();
        found(appointmentRepository.updateAppointment(appointmentId, request, starts));
        return new IdResponse(appointmentId);
    }
}
