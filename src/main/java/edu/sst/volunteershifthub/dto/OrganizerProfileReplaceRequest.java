package edu.sst.volunteershifthub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record OrganizerProfileReplaceRequest(
        @NotBlank String organizationName,
        @NotBlank @Email String email,
        @NotBlank String mission,
        @NotEmpty List<@NotBlank String> causes
) {
}
