package com.hcl.vms.visitor.service;

import com.hcl.vms.core.exception.ResourceNotFoundException;
import com.hcl.vms.visitor.dto.RegisterVisitorRequest;
import com.hcl.vms.visitor.dto.VisitorSummaryResponse;
import com.hcl.vms.visitor.entity.VisitorEntity;
import com.hcl.vms.visitor.repository.HostRepository;
import com.hcl.vms.visitor.repository.VisitorRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VisitorDirectoryServiceMockitoTest {

    @Mock
    private VisitorRepository visitorRepository;
    @Mock
    private HostRepository hostRepository;

    @InjectMocks
    private VisitorDirectoryServiceImpl service;

    @Test
    void shouldNormalizeDefaultsAndMaskShortGovIdsSafely() {
        RegisterVisitorRequest req = new RegisterVisitorRequest(
                "  Asha Nair  ",
                "ASHA@VENDOR.COM",
                "9876543210",
                "   ",
                "123",
                "uploads/ids/asha.png");

        when(visitorRepository.existsByEmailIgnoreCase("asha@vendor.com")).thenReturn(false);
        when(visitorRepository.save(any(VisitorEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        VisitorSummaryResponse resp = service.registerVisitor(req);

        ArgumentCaptor<VisitorEntity> captor = ArgumentCaptor.forClass(VisitorEntity.class);
        verify(visitorRepository).save(captor.capture());
        VisitorEntity saved = captor.getValue();

        assertEquals("Asha Nair", saved.getFullName());
        assertEquals("asha@vendor.com", saved.getEmail());
        assertEquals("Independent", saved.getCompany());
        assertNotNull(saved.getIdImageCapturedAt());
        assertEquals("****", resp.maskedGovernmentId());
    }

    @Test
    void shouldRejectDuplicateEmailAndMissingVisitorLookup() {
        when(visitorRepository.existsByEmailIgnoreCase("dup@mail.com")).thenReturn(true);
        assertThrows(IllegalArgumentException.class, () -> service.registerVisitor(
                new RegisterVisitorRequest("Dup", "dup@mail.com", "9876543210", "Co", "ID1234", null)));

        when(visitorRepository.findById(404L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.getVisitorById(404L));
    }

    @Test
    void shouldRouteBlankSearchToFindAllAndNonBlankToQuery() {
        when(visitorRepository.findAll()).thenReturn(List.of());
        when(visitorRepository.findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCaseOrderByFullNameAsc("meera", "meera"))
                .thenReturn(List.of());

        service.searchVisitors("   ");
        service.searchVisitors(" meera ");

        verify(visitorRepository).findAll();
        verify(visitorRepository).findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCaseOrderByFullNameAsc("meera", "meera");
    }
}
