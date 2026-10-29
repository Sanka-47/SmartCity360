package com.smartcity360.payments;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.util.UUID;

@ApplicationScoped
public class PaymentService {

    @PersistenceContext(unitName = "smartcity360PU")
    private EntityManager em;

    @Transactional
    public PaymentRecord processPayment(String payerName, BigDecimal amount, String paymentType) {
        String ref = "TXN-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
        PaymentRecord record = new PaymentRecord(ref, payerName, amount, "USD", paymentType, "COMPLETED");
        em.persist(record);
        return record;
    }
}
