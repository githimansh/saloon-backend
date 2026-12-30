package com.salon.service;

import com.salon.dto.request.UpdateSettingsRequest;
import com.salon.dto.response.SettingsResponse;
import com.salon.repository.SalonRepository;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.time.ZoneId;
import java.util.Base64;
import javax.imageio.ImageIO;

public interface SalonService {
    SettingsResponse getSettings();

    SettingsResponse updateSettings(UpdateSettingsRequest request);
}
