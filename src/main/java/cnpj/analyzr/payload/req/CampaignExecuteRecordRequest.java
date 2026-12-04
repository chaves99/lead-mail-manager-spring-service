package cnpj.analyzr.payload.req;

import java.util.List;

import cnpj.analyzr.payload.LeadFilterRecord;

public record CampaignExecuteRecordRequest(String description,
        Long templateId,
        Integer limit,
        LeadFilterRecord filter,
        List<Long> leadIds) {

    public boolean isValidForExecuteCampaign() {
        if (filter == null && (leadIds == null || leadIds.isEmpty())) {
            return false;
        }

        if (filter != null && (limit == null || limit.equals(0))) {
            return false;
        }
        return true;
    }
}
