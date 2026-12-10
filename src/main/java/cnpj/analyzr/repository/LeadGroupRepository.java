package cnpj.analyzr.repository;

import java.util.List;
import java.util.Map;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import cnpj.analyzr.payload.LeadGroupRecord;
import cnpj.analyzr.payload.LeadRecord;
import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
public class LeadGroupRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public Long insert(String name) {
        String sql = "INSERT INTO lead_group(name) VALUES (:name)";

        GeneratedKeyHolder generatedKeyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(sql, new MapSqlParameterSource("name", name), generatedKeyHolder);
        return Long.valueOf(generatedKeyHolder.getKeys().get("id").toString());
    }

    public List<LeadGroupRecord> findAll() {
        String sql = "SELECT * FROM lead_group";
        return jdbcTemplate.query(sql, (rs, rn) -> {
            return LeadGroupRecord.builder()
                    .id(rs.getLong("id"))
                    .name(rs.getString("name"))
                    .build();
        });
    }

    public void addLead(Long groupId, Long leadId) {
        try {
            String sql = "INSERT INTO group_lead_relation(group_id, lead_id) VALUES(:groupId, :leadId)";
            jdbcTemplate.update(sql, Map.of("groupId", groupId, "leadId", leadId));
        } catch (DuplicateKeyException ignored) {
            // lead on group already
        }
    }

    public void removeLead(Long groupId, Long leadId) {
        String sql = "DELETE FROM group_lead_relation WHERE group_id = :groupId AND lead_id = :leadId";
        jdbcTemplate.update(sql, Map.of("groupId", groupId, "leadId", leadId));
    }

    public List<LeadRecord> findLeads(Long groupId) {
        String sql = """
                SELECT l.* FROM lead_group lg
                JOIN group_lead_relation lgr ON (lg.id = lgr.group_id)
                JOIN lead l ON (l.id = lgr.lead_id)
                WHERE lg.id = :groupId;
                """;

        return jdbcTemplate.query(sql, Map.of("groupId", groupId), (rs, n) -> {
            return LeadRecord.builder()
                    .id(rs.getLong("id"))
                    .email(rs.getString("email"))
                    .name(rs.getString("name"))
                    .build();
        });
    }

    @Transactional
    public void delete(Long groupId) {
        String sqlRelation = "DELETE FROM group_lead_relation WHERE group_id = :groupId";
        String sqlGroupTable = "DELETE FROM lead_group WHERE id = :groupId";
        jdbcTemplate.update(sqlRelation, Map.of("groupId", groupId));
        jdbcTemplate.update(sqlGroupTable, Map.of("groupId", groupId));
    }

    public void removeLeadFromAllGroups(Long leadId) {
        jdbcTemplate.update(
                "DELETE FROM group_lead_relation WHERE lead_id = :leadId",
                Map.of("leadId", leadId));
    }
}
