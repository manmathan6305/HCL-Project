package com.hcl.vms.visitor.service.strategy;

import com.hcl.vms.core.enums.VisitType;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Resolves the active {@link VisitApprovalStrategy} by {@link VisitType}.
 */
@Component
public class VisitApprovalStrategyResolver {

    private final Map<VisitType, VisitApprovalStrategy> strategies = new EnumMap<>(VisitType.class);

    public VisitApprovalStrategyResolver(List<VisitApprovalStrategy> registeredStrategies) {
        for (VisitApprovalStrategy strategy : registeredStrategies) {
            strategies.put(strategy.supportedType(), strategy);
        }
    }

    public VisitApprovalStrategy resolve(VisitType visitType) {
        VisitApprovalStrategy strategy = strategies.get(visitType);
        if (strategy == null) {
            throw new IllegalStateException("No VisitApprovalStrategy registered for visitType: " + visitType);
        }
        return strategy;
    }
}
