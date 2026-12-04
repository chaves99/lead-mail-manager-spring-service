package cnpj.analyzr.service;

import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import cnpj.analyzr.payload.CampaignRow;
import cnpj.analyzr.payload.LeadRecord;
import cnpj.analyzr.payload.Template;
import cnpj.analyzr.payload.aws.AwsSesHeaderRequest;
import cnpj.analyzr.payload.req.CampaignExecuteRecordRequest;
import cnpj.analyzr.payload.res.CampaignDetailsRecordResponse;
import cnpj.analyzr.repository.CampaignRepository;
import cnpj.analyzr.repository.CampaignRowRepository;
import cnpj.analyzr.repository.CampaignRowRepository.CampaignRowTotalsRecord;
import cnpj.analyzr.repository.LeadRepository;
import cnpj.analyzr.repository.TemplateRepository;
import cnpj.analyzr.utils.EmailUtils;
import cnpj.analyzr.utils.EmailUtils.EmailOperationException;
import jakarta.mail.internet.AddressException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class CampaignService {

    private final AwsSesEmailServiceImpl awsSesEmailServiceImpl;

    private final LeadRepository leadRepository;
    private final TemplateRepository templateRepository;
    private final CampaignRepository campaignRepository;
    private final CampaignRowRepository campaignRowRepository;

    @Async("threadPoolTaskExecutor")
    public void execute(CampaignExecuteRecordRequest body) {
        log.info("execute - body:{}", body);
        if (!body.isValidForExecuteCampaign()) {
            throw new ResponseStatusException(HttpStatusCode.valueOf(400));
        }
        try {
            long startTime = System.currentTimeMillis();
            Template template = templateRepository.find(body.templateId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatusCode.valueOf(400)));

            List<LeadRecord> leads = body.leadIds() != null && !body.leadIds().isEmpty()
                    ? leadRepository.find(body.leadIds())
                    : leadRepository.find(body.filter().withLimit(body.limit()));

            Long campaignId = campaignRepository.insert(body.description(), template.id(), leads.size());

            log.info("execute - sending email for {} customers, template_id: {}", leads.size(), template.id());

            int counter = 0;

            for (LeadRecord lead : leads) {
                long rowId = campaignRowRepository.insertRow(campaignId, lead.id());

                try {
                    String emailBody = EmailUtils.prepareEmailBody(lead, rowId, template.body());

                    String subject = EmailUtils.replaceLeadValues(lead, template.subject());
                    awsSesEmailServiceImpl.send(lead, subject, emailBody,
                            new AwsSesHeaderRequest(rowId));

                    campaignRowRepository.updateEmailStatus(rowId, CampaignRow.Status.PENDING);
                    int sendQuantity = lead.send() == null ? 1 : (lead.send() + 1);
                    leadRepository.updatePlusCounter(lead.id(), sendQuantity);
                    counter++;
                } catch (AddressException e) {
                    log.warn("execute - AddressException:{} email:{}", e.getMessage(), lead.email());
                    leadRepository.unsubscribe(lead.id());
                } catch (EmailOperationException e) {
                    log.error("execute - lead:{} EmailOperationException: ", lead, e);
                }
            }

            long endTime = ((System.currentTimeMillis() - startTime) / 1000);

            log.info("execute - finished in {} seconds counter:{}", endTime, counter);
        } catch (Exception e) {
            log.error("execute: ", e);
        }
    }

    @Transactional
    public void undo(Long id) {
        log.info("undo - id:{}", id);
        campaignRepository.find(id).ifPresent(campaign -> {
            List<CampaignRow> campaignRows = campaignRowRepository.findAll(id);
            List<LeadRecord> leads = leadRepository.find(campaignRows.stream().map(CampaignRow::leadId).toList());

            leads.forEach(lead -> {
                Integer send = lead.send();
                if (send > 0) {
                    leadRepository.updateCounter(lead.id(), send - 1);
                }
            });

            log.info("undo - campaignRows:{} leads:{}", campaignRows.size(), leads.size());

            campaignRowRepository.deleteAll(id);
            campaignRepository.update(id, campaign.description() + " - [UNDO]");
        });
    }

    public CampaignDetailsRecordResponse getDetails(Long campaignId) {
        return campaignRepository
                .find(campaignId)
                .map(campaign -> {
                    CampaignRowTotalsRecord totalsByCampaignid = campaignRowRepository
                            .findTotalsByCampaignid(campaignId);
                    String templateName = null;
                    Optional<Template> template = templateRepository.find(campaign.templateId());
                    if (template.isPresent())
                        templateName = template.get().name();

                    campaign.templateId();
                    return new CampaignDetailsRecordResponse(campaign, templateName, totalsByCampaignid);
                }).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

}
