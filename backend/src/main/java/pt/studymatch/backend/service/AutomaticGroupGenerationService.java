
package pt.studymatch.backend.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import pt.studymatch.backend.dto.ContextParticipantResponse;
import pt.studymatch.backend.dto.GenerateGroupsRequest;
import pt.studymatch.backend.dto.GroupGenerationResponse;

@Service
public class AutomaticGroupGenerationService {

    private static final String ALGORITHM_VERSION = "1.0";

    private static final String SUPPORTED_STRATEGY =
            "BALANCED_COMPETENCIES";

    private final ContextParticipantService participantService;

    private final MatchingService matchingService;

    private final GroupGenerationService generationService;

    public AutomaticGroupGenerationService(
            ContextParticipantService participantService,
            MatchingService matchingService,
            GroupGenerationService generationService) {

        this.participantService = participantService;
        this.matchingService = matchingService;
        this.generationService = generationService;
    }

    @Transactional
    public GroupGenerationResponse generate(
            Long contextId,
            GenerateGroupsRequest request) {

        List<String> studentNumbers =
                participantService.list(contextId)
                        .stream()
                        .map(ContextParticipantResponse::studentNumber)
                        .toList();

        if (!SUPPORTED_STRATEGY.equals(request.strategy())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Estrategia de matching nao suportada."
            );
        }

        validateGroupSizes(studentNumbers.size());

        List<PlannedGroup> plannedGroups =
                matchingService.planGroups(studentNumbers);

        return generationService.saveFromMatching(
                contextId,
                plannedGroups,
                ALGORITHM_VERSION,
                SUPPORTED_STRATEGY,
                null
        );
    }

    private void validateGroupSizes(int studentCount) {

        try {

            GroupSizeCalculator.calculate(studentCount);

        } catch (IllegalArgumentException exception) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    exception.getMessage()
            );
        }
    }
}
