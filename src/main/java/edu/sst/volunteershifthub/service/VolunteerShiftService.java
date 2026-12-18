package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.dto.VolunteerShiftCreateRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftPatchRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftReplaceRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftResponse;
import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.entity.VolunteerShift;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import edu.sst.volunteershifthub.repository.VolunteerShiftRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class VolunteerShiftService {

    private final VolunteerShiftRepository shiftRepo;
    private final OrganizerProfileRepository profileRepo;

    public VolunteerShiftService(VolunteerShiftRepository shiftRepo, OrganizerProfileRepository profileRepo) {
        this.shiftRepo = shiftRepo;
        this.profileRepo = profileRepo;
    }

    @Transactional
    public VolunteerShiftResponse create(VolunteerShiftCreateRequest request) {
        OrganizerProfile owner = getOwnerOrThrow(request.ownerId());
        VolunteerShift shift = new VolunteerShift(
                request.title().trim(),
                request.description().trim(),
                cleanTags(request.causeTags()),
                owner
        );
        return VolunteerShiftResponse.from(shiftRepo.save(shift));
    }

    @Transactional(readOnly = true)
    public List<VolunteerShiftResponse> findAll() {
        return shiftRepo.findAll().stream()
                .map(VolunteerShiftResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public VolunteerShiftResponse findById(Long id) {
        return VolunteerShiftResponse.from(getShiftOrThrow(id));
    }

    @Transactional
    public VolunteerShiftResponse replace(Long id, VolunteerShiftReplaceRequest request) {
        VolunteerShift shift = getShiftOrThrow(id);
        OrganizerProfile owner = getOwnerOrThrow(request.ownerId());

        shift.setTitle(request.title().trim());
        shift.setDescription(request.description().trim());
        shift.setCauseTags(cleanTags(request.causeTags()));
        shift.setOwner(owner);

        return VolunteerShiftResponse.from(shiftRepo.save(shift));
    }

    @Transactional
    public VolunteerShiftResponse patch(Long id, VolunteerShiftPatchRequest request) {
        VolunteerShift shift = getShiftOrThrow(id);

        if (request.title() != null) {
            shift.setTitle(requireNonBlank(request.title(), "title"));
        }
        if (request.description() != null) {
            shift.setDescription(requireNonBlank(request.description(), "description"));
        }
        if (request.causeTags() != null) {
            shift.setCauseTags(cleanTags(request.causeTags()));
        }
        if (request.ownerId() != null) {
            shift.setOwner(getOwnerOrThrow(request.ownerId()));
        }

        return VolunteerShiftResponse.from(shiftRepo.save(shift));
    }

    @Transactional(readOnly = true)
    public List<VolunteerShiftResponse> searchByTag(String tag) {
        String cleaned = requireNonBlank(tag, "tag");
        return shiftRepo.findDistinctByTag(cleaned).stream()
                .map(VolunteerShiftResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<VolunteerShiftResponse> findByOwnerId(Long ownerId) {
        if (!profileRepo.existsById(ownerId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner not found: " + ownerId);
        }
        return shiftRepo.findByOwner_Id(ownerId).stream()
                .map(VolunteerShiftResponse::from)
                .toList();
    }

    private VolunteerShift getShiftOrThrow(Long id) {
        return shiftRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Shift not found: " + id));
    }

    private OrganizerProfile getOwnerOrThrow(Long ownerId) {
        return profileRepo.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner not found: " + ownerId));
    }

    private String requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " must not be blank");
        }
        return value.trim();
    }

    private Set<String> cleanTags(List<String> rawTags) {
        if (rawTags == null || rawTags.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "causeTags must not be empty");
        }
        Set<String> cleaned = new LinkedHashSet<>();
        for (String tag : rawTags) {
            cleaned.add(requireNonBlank(tag, "causeTags"));
        }
        return cleaned;
    }
}
