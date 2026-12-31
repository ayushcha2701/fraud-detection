package com.fraud_detection.tool;

import java.util.List;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.stereotype.Component;

import com.fraud_detection.entity.Transaction;
import com.fraud_detection.exception.CaseDoesNotExist;
import com.fraud_detection.exception.NoTransactionExist;
import com.fraud_detection.repository.FraudCaseRepository;
import com.fraud_detection.repository.TransactionRepository;

@Component
public class CaseTool {
   
    private final FraudCaseRepository  fraudCaseRepository;
    private final TransactionRepository transactionRepository;
   
    CaseTool(FraudCaseRepository  fraudCaseRepository, TransactionRepository transactionRepository ){
         this.fraudCaseRepository = fraudCaseRepository;
         this.transactionRepository = transactionRepository;
    }
    
    private Transaction findPayment(Long caseId){
        var fraudCase = fraudCaseRepository.findById(caseId).orElseThrow(()->
           new CaseDoesNotExist("There is no case exist with this "+ caseId));
        var payment = transactionRepository.findByTransactionId(fraudCase.getTransactionId()).orElseThrow(()->
            new NoTransactionExist("There is no transaction exist")
        );
        return payment;
    }

    @McpTool(name = "customer_history", description = "The latest 20 payments of the customer in this case")
    public List<PastPayment> customerHistory(Long caseId) {

       var payment = findPayment(caseId);
       
        return transactionRepository. findTop20ByCustomerIdOrderByOccurredAtDesc(payment.getCustomerId())
                                    .stream()
                                .map(t ->new PastPayment(t.getTransactionId(), t.getAmount(),
                                          t.getMerchantName(), t.getOccurredAt()))
                .toList();
    }

    @McpTool(name = "merchant_details", description = "Get the merchant details where fraud case happened")
    public MerchantDetails merchantDetails(Long caseId){
        var payment = findPayment(caseId);
          return new MerchantDetails(
              payment.getMerchantName(),
              transactionRepository.countByMerchantName(payment.getMerchantName()),
              transactionRepository.countByMerchantNameAndFlaggedTrue(payment.getMerchantName())
          );
    }

    @McpTool(name = "case_payment", description = "Get the details for the suspicious payment that opened the case ")
    public PastPayment casePayment(Long caseId){
    
         var payment = findPayment(caseId);

         return new PastPayment(
            payment.getTransactionId(),
            payment.getAmount(),
            payment.getMerchantName(),
            payment.getOccurredAt()
         );
    }

}
