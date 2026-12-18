package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.dto.OrganizerProfileCreateRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfilePatchRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileReplaceRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileResponse;
import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class OrganizerProfileService {

    private final OrganizerProfileRepository profileRepo;

    public OrganizerProfileService(OrganizerProfileRepository profileRepo) {
        this.profileRepo = profileRepo;
    }

    @Transactional
    public OrganizerProfileResponse create(OrganizerProfileCreateRequest request) {
        String email = request.email().trim();
        if (profileRepo.findByEmailIgnoreCase(email).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already in use: " + email);
        }

        OrganizerProfile profile = new OrganizerProfile(
                request.organizationName().trim(),
                email,
                request.mission().trim(),
                cleanTags(request.causes())
        );
        return OrganizerProfileResponse.from(profileRepo.save(profile));
    }

    @Transactional(readOnly = true)
    public List<OrganizerProfileResponse> findAll() {
        return profileRepo.findAll().stream()
                .map(OrganizerProfileResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrganizerProfileResponse findById(Long id) {
        return OrganizerProfileResponse.from(getOrThrow(id));
    }

    @Transactional
    public OrganizerProfileResponse replace(Long id, OrganizerProfileReplaceRequest request) {
        OrganizerProfile profile = getOrThrow(id);
        String email = request.email().trim();
        ensureEmailAvailable(email, id);

        profile.setOrganizationName(request.organizationName().trim());
        profile.setEmail(email);
        profile.setMission(request.mission().trim());
        profile.setCauses(cleanTags(request.causes()));

        return OrganizerProfileResponse.from(profileRepo.save(profile));
    }

    @Transactional
    public OrganizerProfileResponse patch(Long id, OrganizerProfilePatchRequest request) {
        OrganizerProfile profile = getOrThrow(id);

        if (request.organizationName() != null) {
            profile.setOrganizationName(requireNonBlank(request.organizationName(), "organizationName"));
        }
        if (request.email() != null) {
            String email = requireNonBlank(request.email(), "email");
            ensureEmailAvailable(email, id);
            profile.setEmail(email);
        }
        if (request.mission() != null) {
            profile.setMission(requireNonBlank(request.mission(), "mission"));
        }
        if (request.causes() != null) {
            profile.setCauses(cleanTags(request.causes()));
        }

        return OrganizerProfileResponse.from(profileRepo.save(profile));
    }

    @Transactional(readOnly = true)
    public List<OrganizerProfileResponse> searchByTag(String tag) {
        String cleaned = requireNonBlank(tag, "tag");
        return profileRepo.findDistinctByTag(cleaned).stream()
                .map(OrganizerProfileResponse::from)
                .toList();
    }

    private OrganizerProfile getOrThrow(Long id) {
        return profileRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Profile not found: " + id));
    }

    private void ensureEmailAvailable(String email, Long currentId) {
        profileRepo.findByEmailIgnoreCase(email)
                .filter(other -> !other.getId().equals(currentId))
                .ifPresent(other -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already in use: " + email);
                });
    }

    private String requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " must not be blank");
        }
        return value.trim();
    }

    private Set<String> cleanTags(List<String> rawTags) {
        if (rawTags == null || rawTags.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "causes must not be empty");
        }
        Set<String> cleaned = new LinkedHashSet<>();
        for (String tag : rawTags) {
            cleaned.add(requireNonBlank(tag, "causes"));
        }
        return cleaned;
    }
}
