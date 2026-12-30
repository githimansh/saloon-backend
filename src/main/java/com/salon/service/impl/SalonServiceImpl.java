package com.salon.service.impl;

import static com.salon.exception.BusinessException.check;
import static com.salon.exception.BusinessException.found;

import com.salon.dto.request.UpdateSettingsRequest;
import com.salon.dto.response.SettingsResponse;
import com.salon.repository.SalonRepository;
import com.salon.service.SalonService;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.time.ZoneId;
import java.util.Base64;
import javax.imageio.ImageIO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SalonServiceImpl implements SalonService {

    private final SalonRepository salonRepository;

    @Transactional(readOnly = true)
    public SettingsResponse getSettings() {
        return salonRepository.getSettings();
    }

    @Transactional
    public SettingsResponse updateSettings(UpdateSettingsRequest request) {
        check(
            ZoneId.getAvailableZoneIds().contains(request.zone()),
            "Use an IANA time zone such as Asia/Kolkata"
        );
        for (String value : new String[] {
            request.website(),
            request.instagram(),
            request.facebook(),
            request.social(),
        }) {
            if (value == null || value.isEmpty()) continue;
            try {
                var uri = new java.net.URI(value);
                check(
                    uri.getHost() != null &&
                        uri.getUserInfo() == null &&
                        ("https".equalsIgnoreCase(uri.getScheme()) ||
                            "http".equalsIgnoreCase(uri.getScheme())),
                    "Enter a full http or https URL"
                );
            } catch (java.net.URISyntaxException ex) {
                check(false, "Invalid website or social URL");
            }
        }
        for (String image : new String[] { request.logo(), request.signature() }) {
            if (image == null || image.isEmpty()) continue;
            check(image.startsWith("data:image/png;base64,"), "Choose PNG");
            var bytes = Base64.getDecoder().decode(image.substring(22));
            var header = ByteBuffer.wrap(bytes);
            check(
                bytes.length > 32 &&
                    header.getLong() == 0x89504e470d0a1a0aL &&
                    header.getInt(16) > 0 &&
                    header.getInt(16) <= 1024 &&
                    header.getInt(20) > 0 &&
                    header.getInt(20) <= 1024,
                "PNG up to 1024 × 1024"
            );
            try {
                check(ImageIO.read(new ByteArrayInputStream(bytes)) != null, "Invalid image");
            } catch (IOException invalidImage) {
                check(false, "Invalid PNG");
            }
        }

        found(salonRepository.updateSettings(request));
        return getSettings();
    }
}
