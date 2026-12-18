package edu.sst.volunteershifthub.dto;

import jakarta.validation.constraints.Email;

import java.util.List;

public record OrganizerProfilePatchRequest(
        String organizationName,
        @Email String email,
        String mission,
        List<String> causes
) {
}
