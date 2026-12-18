package edu.sst.volunteershifthub.dto;

import edu.sst.volunteershifthub.entity.OrganizerProfile;

import java.util.List;

public record OrganizerProfileResponse(
        Long id,
        String organizationName,
        String email,
        String mission,
        List<String> causes
) {
    public static OrganizerProfileResponse from(OrganizerProfile profile) {
        return new OrganizerProfileResponse(
                profile.getId(),
                profile.getOrganizationName(),
                profile.getEmail(),
                profile.getMission(),
                profile.getCauses() != null ? List.copyOf(profile.getCauses()) : List.of()
        );
    }
}
