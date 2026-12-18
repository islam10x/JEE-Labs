package com.example.lab2jee.messaging;

import com.example.lab2jee.domain.Loan;
import jakarta.annotation.Resource;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.jms.JMSContext;
import jakarta.jms.Queue;

@ApplicationScoped
public class LoanEvents {
    @Inject JMSContext jms;

    @Resource(lookup = LoanEventListener.QUEUE)
    Queue queue;

    // the injected JMSContext joins the current JTA transaction,
    // so the message is only really sent when the transaction commits
    public void loanCreated(Loan loan) {
        jms.createProducer().send(queue,
                "loan " + loan.getId() + " created: book " + loan.getBookId()
                        + " -> member " + loan.getMemberId());
    }
}
