package com.salon.service;

import com.salon.dto.request.AppointmentRequest;
import com.salon.dto.response.AppointmentResponse;
import com.salon.dto.response.IdResponse;
import com.salon.enums.AppointmentStatus;
import com.salon.repository.AppointmentRepository;
import com.salon.repository.SalonRepository;
import java.time.ZoneId;
import java.util.List;

public interface AppointmentService {
    List<AppointmentResponse> searchAppointments(String search, int page, int size);

    IdResponse createAppointment(AppointmentRequest request);

    IdResponse updateAppointment(long appointmentId, AppointmentRequest request);
}
