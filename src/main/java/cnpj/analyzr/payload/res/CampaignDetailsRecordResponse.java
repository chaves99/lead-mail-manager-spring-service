package cnpj.analyzr.payload.res;

import cnpj.analyzr.payload.Campaign;
import cnpj.analyzr.repository.CampaignRowRepository.CampaignRowTotalsRecord;
import lombok.Builder;

@Builder
public record CampaignDetailsRecordResponse(Campaign campaign, String templateName, CampaignRowTotalsRecord rowsTotal) {
}
