package edu.sst.volunteershifthub.dto;

import edu.sst.volunteershifthub.entity.VolunteerShift;

import java.util.List;

public record VolunteerShiftResponse(
        Long id,
        String title,
        String description,
        List<String> causeTags,
        Long ownerId
) {
    public static VolunteerShiftResponse from(VolunteerShift shift) {
        return new VolunteerShiftResponse(
                shift.getId(),
                shift.getTitle(),
                shift.getDescription(),
                shift.getCauseTags() != null ? List.copyOf(shift.getCauseTags()) : List.of(),
                shift.getOwner().getId()
        );
    }
}
