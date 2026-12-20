package com.hetanshi.splitwise.settlement;

import com.hetanshi.splitwise.security.CurrentUser;
import com.hetanshi.splitwise.settlement.dto.CreateSettlementRequest;
import com.hetanshi.splitwise.settlement.dto.SettlementResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/groups/{groupId}/settlements")
public class SettlementController {

    private final SettlementService settlementService;

    public SettlementController(SettlementService settlementService) {
        this.settlementService = settlementService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SettlementResponse record(@PathVariable Long groupId,
                                     @Valid @RequestBody CreateSettlementRequest request,
                                     @AuthenticationPrincipal CurrentUser me) {
        return settlementService.record(groupId, request, me.id());
    }

    @GetMapping
    public List<SettlementResponse> history(@PathVariable Long groupId, @AuthenticationPrincipal CurrentUser me) {
        return settlementService.history(groupId, me.id());
    }
}
