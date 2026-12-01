
package pt.studymatch.backend.dto;

import java.time.Instant;
import java.util.List;

public record MyGroupResponse(

        Long id,
        Long contextId,
        String contextName,
        Long generationId,
        Instant generatedAt,
        Integer groupNumber,
        Double balanceScore,
        String explanation,
        List<GroupMemberResponse> members

) {
}
