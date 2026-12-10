package cnpj.analyzr.controller;

import java.util.List;
import java.util.Optional;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import cnpj.analyzr.payload.LeadGroupRecord;
import cnpj.analyzr.payload.LeadRecord;
import cnpj.analyzr.repository.LeadGroupRepository;
import cnpj.analyzr.repository.LeadRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/group")
public class LeadGroupController {

    private final LeadGroupRepository groupRepository;
    private final LeadRepository leadRepository;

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

    @PostMapping("/{groupId}/lead")
    public ResponseEntity<?> addNewLeadToGroup(@PathVariable Long groupId, @RequestBody AddNewLeadRecord body) {
        log.info("addNewLeadToGroup - groupId:{} body:{}", groupId, body);
        try {
            Optional<LeadRecord> optionalLead = leadRepository.find(body.email());
            if (optionalLead.isPresent()) {
                var lead = optionalLead.get();
                log.info("addNewLeadToGroup - lead exist:{}", lead);
                leadRepository.updateName(lead.id(), body.name());
                groupRepository.addLead(groupId, lead.id());
            } else {
                Long id = leadRepository.insert(body.email(), body.name());
                log.info("addNewLeadToGroup - lead not exist - new:{}", id);
                groupRepository.addLead(groupId, id);
            }
        } catch (Exception e) {
            log.error("addNewLead - excpetion: " + e);
        }
        return ResponseEntity.ok().build();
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

    @DeleteMapping("/lead/{email}")
    public ResponseEntity<?> removeLeadFromAllGroups(@PathVariable String email) {
        leadRepository.find(email).ifPresent(lead -> groupRepository.removeLeadFromAllGroups(lead.id()));
        return ResponseEntity.ok().build();
    }

    public static record AddNewLeadRecord(String email, String name) {
    }

}
