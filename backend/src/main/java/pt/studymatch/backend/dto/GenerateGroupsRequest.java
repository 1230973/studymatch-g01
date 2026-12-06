
package pt.studymatch.backend.dto;

import jakarta.validation.constraints.NotBlank;

public record GenerateGroupsRequest(

        @NotBlank
        String strategy

) {
}
