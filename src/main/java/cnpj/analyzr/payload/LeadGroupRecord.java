package cnpj.analyzr.payload;

import lombok.Builder;

@Builder
public record LeadGroupRecord(Long id, String name){
}
