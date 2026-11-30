
package pt.studymatch.backend.controller;

import java.net.URI;
import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import pt.studymatch.backend.dto.GenerateGroupsRequest;
import pt.studymatch.backend.dto.GroupGenerationResponse;
import pt.studymatch.backend.dto.GroupGenerationSummaryResponse;
import pt.studymatch.backend.service.AutomaticGroupGenerationService;
import pt.studymatch.backend.service.GroupGenerationService;

@RestController
@RequestMapping("/api/grouping-contexts/{contextId}/generations")
public class GroupGenerationController {

    private final GroupGenerationService service;

    private final AutomaticGroupGenerationService automaticService;

    public GroupGenerationController(
            GroupGenerationService service,
            AutomaticGroupGenerationService automaticService) {

        this.service = service;
        this.automaticService = automaticService;
    }

    @PostMapping
    public ResponseEntity<GroupGenerationResponse> generate(
            @PathVariable Long contextId,
            @Valid @RequestBody GenerateGroupsRequest request) {

        GroupGenerationResponse generation =
                automaticService.generate(contextId, request);

        URI location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{generationId}")
                .buildAndExpand(generation.id())
                .toUri();

        return ResponseEntity.created(location)
                .body(generation);
    }

    @GetMapping
    public List<GroupGenerationSummaryResponse> list(
            @PathVariable Long contextId) {

        return service.list(contextId);
    }

    @GetMapping("/{generationId}")
    public GroupGenerationResponse find(
            @PathVariable Long contextId,
            @PathVariable Long generationId) {

        return service.find(contextId, generationId);
    }
}
