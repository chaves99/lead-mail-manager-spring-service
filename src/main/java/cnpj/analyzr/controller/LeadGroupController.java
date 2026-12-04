package cnpj.analyzr.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import cnpj.analyzr.payload.LeadGroupRecord;
import cnpj.analyzr.repository.LeadGroupRepository;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/group")
public class LeadGroupController {

    private final LeadGroupRepository groupRepository;

    @GetMapping
    public ResponseEntity<List<LeadGroupRecord>> getAll() {
        return ResponseEntity.ok(groupRepository.findAll());
    }

    @PostMapping
    public ResponseEntity<?> create(@RequestBody(required = true) String name) {
        if (name == null || name.isBlank()) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(groupRepository.insert(name.trim()));
    }

    @DeleteMapping("/{groupId}")
    public ResponseEntity<?> delete(@PathVariable Long groupId) {
        try {
            groupRepository.delete(groupId);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{groupId}/lead")
    public ResponseEntity<?> getLeads(@PathVariable Long groupId) {
        return ResponseEntity.ok(groupRepository.findLeads(groupId));
    }

    @PostMapping("/{groupId}/lead/{leadId}")
    public ResponseEntity<?> addLead(@PathVariable Long groupId, @PathVariable Long leadId) {
        groupRepository.addLead(groupId, leadId);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{groupId}/lead/{leadId}")
    public ResponseEntity<?> removeLead(@PathVariable Long groupId, @PathVariable Long leadId) {
        groupRepository.removeLead(groupId, leadId);
        return ResponseEntity.ok().build();
    }

}
