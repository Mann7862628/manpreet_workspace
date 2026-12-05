package com.example.fraud.cases.api;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.fraud.cases.domain.CaseStatus;
import com.example.fraud.cases.service.CaseService;

import jakarta.validation.Valid;

/** Analyst API. TODO: authentication/authorisation for analysts is not decided yet (see CLAUDE.md). */
@RestController
@RequestMapping("/api/v1")
public class CaseController {

    private final CaseService caseService;

    public CaseController(CaseService caseService) {
        this.caseService = caseService;
    }

    @GetMapping("/cases")
    public Page<CaseResponse> list(@RequestParam(required = false) CaseStatus status,
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {
        return caseService.list(status, pageable).map(CaseResponse::from);
    }

    @GetMapping("/cases/{id}")
    public CaseResponse get(@PathVariable UUID id) {
        return CaseResponse.from(caseService.get(id));
    }

    @PostMapping("/cases/{id}/assign")
    public CaseResponse assign(@PathVariable UUID id, @Valid @RequestBody AssignRequest request) {
        return CaseResponse.from(caseService.assign(id, request.assignee()));
    }

    @PostMapping("/cases/{id}/resolve")
    public CaseResponse resolve(@PathVariable UUID id, @Valid @RequestBody ResolveRequest request) {
        return CaseResponse.from(caseService.resolve(id, request.resolution(), request.notes()));
    }

    @PostMapping("/labels")
    @ResponseStatus(HttpStatus.CREATED)
    public LabelResponse label(@Valid @RequestBody LabelRequest request) {
        return LabelResponse.from(caseService.recordLabel(request.transactionId(), null, request.label(),
                request.source()));
    }
}
