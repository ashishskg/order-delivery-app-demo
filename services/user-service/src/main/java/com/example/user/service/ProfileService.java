package com.example.user.service;

import java.util.Map;
import com.example.user.entity.ProfileEntity;
import com.example.user.exception.ProfileNotFoundException;
import com.example.user.event.UserEventProducer;
import com.example.user.repository.ProfileRepository;
import com.example.user.web.dto.ProfileRequest;
import com.example.user.web.dto.ProfileResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfileService {

    private final ProfileRepository profileRepository;
    private final UserEventProducer userEventProducer;

    public ProfileService(ProfileRepository profileRepository, UserEventProducer userEventProducer) {
        this.profileRepository = profileRepository;
        this.userEventProducer = userEventProducer;
    }

    @Transactional
    public ProfileResponse createProfileOnRegistration(String userId, String email) {
        if (profileRepository.existsById(userId)) return getProfile(userId);
        ProfileEntity e = new ProfileEntity();
        e.setUserId(userId);
        e.setName(email);
        profileRepository.save(e);
        return toResponse(e);
    }

    public ProfileResponse getProfile(String userId) {
        ProfileEntity e = profileRepository.findById(userId)
                .orElseThrow(() -> new ProfileNotFoundException("Profile not found for user: " + userId));
        return toResponse(e);
    }

    @Transactional
    public ProfileResponse updateProfile(String userId, ProfileRequest request) {
        ProfileEntity e = profileRepository.findById(userId)
                .orElseThrow(() -> new ProfileNotFoundException("Profile not found for user: " + userId));
        if (request.name() != null) e.setName(request.name());
        if (request.address() != null) e.setAddress(request.address());
        if (request.preferences() != null) e.setPreferences(request.preferences());
        profileRepository.save(e);
        userEventProducer.publishUserUpdated(userId, Map.of(
            "name", e.getName(),
            "address", e.getAddress(),
            "preferences", e.getPreferences()
        ));
        return toResponse(e);
    }

    private static ProfileResponse toResponse(ProfileEntity e) {
        return new ProfileResponse(e.getUserId(), e.getName(), e.getAddress(), e.getPreferences());
    }
}
